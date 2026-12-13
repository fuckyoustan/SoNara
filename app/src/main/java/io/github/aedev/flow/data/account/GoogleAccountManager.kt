package io.github.aedev.flow.data.account

import android.util.Log
import android.webkit.CookieManager
import io.github.aedev.flow.innertube.YouTube
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class GoogleAccountState(
    val signedIn: Boolean = false,
    val profile: GoogleProfile? = null,
)

/**
 * Signs Flow in to YouTube with a Google account. The sign-in itself happens on Google's own pages in a
 * WebView (see GoogleLoginDialog); this class keeps what it returned and hands it to InnerTube, which signs
 * every account request with SAPISIDHASH from the cookie. Flow never sees the Google password.
 */
@Singleton
class GoogleAccountManager
    @Inject
    constructor(
        private val store: GoogleAccountStore,
    ) {
        private val _state = MutableStateFlow(GoogleAccountState())
        val state: StateFlow<GoogleAccountState> = _state.asStateFlow()

        /** Applies the saved session at startup. Safe to call with nobody signed in. */
        suspend fun restore() {
            val session = store.session() ?: return
            apply(session)
            _state.value = GoogleAccountState(signedIn = true, profile = store.profile())
            refreshProfile()
        }

        suspend fun promptAnswered(): Boolean = store.promptAnswered()

        suspend fun markPromptAnswered() = store.markPromptAnswered()

        suspend fun signIn(session: GoogleSession) {
            val clean = session.copy(dataSyncId = normaliseDataSyncId(session.dataSyncId))
            store.saveSession(clean)
            apply(clean)
            _state.value = GoogleAccountState(signedIn = true, profile = null)
            refreshProfile()
        }

        suspend fun signOut() {
            store.clear()
            YouTube.cookie = null
            YouTube.dataSyncId = null
            YouTube.useLoginForBrowse = false
            withContext(Dispatchers.Main) { expireSignInCookies() }
            _state.value = GoogleAccountState()
        }

        private fun apply(session: GoogleSession) {
            YouTube.cookie = session.cookie
            YouTube.dataSyncId = session.dataSyncId
            YouTube.useLoginForBrowse = true
        }

        /** A failed lookup keeps the session: the cookie may be fine and the network not. */
        private suspend fun refreshProfile() {
            YouTube
                .accountInfo()
                .onSuccess { info ->
                    val profile = GoogleProfile(info.name, info.email, info.channelHandle, info.thumbnailUrl)
                    store.saveProfile(profile)
                    _state.update { if (it.signedIn) it.copy(profile = profile) else it }
                }.onFailure { Log.w(TAG, "Account lookup failed: ${it.message}") }
        }

        /**
         * Removes the Google and YouTube sign-in cookies from the WebView, and only those: the other YouTube
         * cookies carry the visitor identity that playback depends on (see ProfileWebView).
         */
        private fun expireSignInCookies() {
            val cookies = CookieManager.getInstance()
            for ((origin, expireAll) in COOKIE_ORIGINS) {
                val host = origin.removePrefix("https://")
                val root = ".${host.split('.').takeLast(2).joinToString(".")}"
                val names =
                    cookies
                        .getCookie(origin)
                        ?.split("; ")
                        ?.map { it.substringBefore('=') }
                        ?.filter { it.isNotEmpty() && (expireAll || isSignInCookie(it)) }
                        .orEmpty()
                for (name in names) {
                    cookies.setCookie(origin, "$name=; Max-Age=0; Path=/")
                    cookies.setCookie(origin, "$name=; Max-Age=0; Domain=$root; Path=/")
                }
            }
            cookies.flush()
        }

        private companion object {
            const val TAG = "GoogleAccount"

            /** Each origin with whether every one of its cookies goes: Google's account pages hold nothing but the sign-in. */
            val COOKIE_ORIGINS =
                listOf(
                    "https://accounts.google.com" to true,
                    "https://www.youtube.com" to false,
                    "https://music.youtube.com" to false,
                )
            val SIGN_IN_COOKIE =
                Regex("^(__Secure-(1|3))?(P?SID|HSID|SSID|APISID|SAPISID|PAPISID|SIDCC|PSIDCC|PSIDTS|PSIDRTS)$|^LOGIN_INFO$")

            fun isSignInCookie(name: String) = SIGN_IN_COOKIE.matches(name)

            /**
             * YouTube's DATASYNC_ID is "<account>||" for the main account and "<channel>||<account>" for a
             * brand channel; requests act on behalf of the part that is present, the channel first.
             */
            fun normaliseDataSyncId(raw: String?): String? {
                val id = raw?.trim()?.takeIf(String::isNotEmpty) ?: return null
                if ("||" !in id) return id
                val head = id.substringBefore("||")
                val tail = id.substringAfter("||")
                return head.takeIf(String::isNotEmpty) ?: tail.takeIf(String::isNotEmpty)
            }
        }
    }
