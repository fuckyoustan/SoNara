package io.github.aedev.flow.data.account

import android.content.Context
import android.util.Log
import android.webkit.CookieManager
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.aedev.flow.data.local.HomeFeedCacheRepository
import io.github.aedev.flow.innertube.YouTube
import io.github.aedev.flow.ui.screens.home.HomeFeedCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class GoogleAccountState(
    val signedIn: Boolean = false,
    val profile: GoogleProfile? = null,
    val activeId: String? = null,
    val accounts: List<SavedGoogleAccount> = emptyList(),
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
        @ApplicationContext private val context: Context,
        private val store: GoogleAccountStore,
        private val pendingEngagement: GooglePendingEngagementStore,
    ) {
        private val _state = MutableStateFlow(GoogleAccountState())
        val state: StateFlow<GoogleAccountState> = _state.asStateFlow()

        private val lock = Mutex()

        /** Applies the active saved account at startup. Safe to call with nobody signed in. */
        suspend fun restore() {
            val accounts = store.accounts()
            val active = accounts.firstOrNull { it.id == store.activeId() } ?: accounts.firstOrNull() ?: return
            activate(accounts, active)
        }

        suspend fun promptAnswered(): Boolean = store.promptAnswered()

        suspend fun markPromptAnswered() = store.markPromptAnswered()

        /** Adds the account, or refreshes its session when it is already saved, and makes it the active one. */
        suspend fun signIn(session: GoogleSession) {
            val clean = session.copy(dataSyncId = normaliseDataSyncId(session.dataSyncId))
            val id = accountId(clean)
            val accounts =
                lock.withLock {
                    val kept = store.accounts()
                    val existing = kept.firstOrNull { it.id == id }
                    val account = SavedGoogleAccount(id, clean, existing?.profile)
                    kept.filterNot { it.id == id } + account
                }
            activate(accounts, accounts.first { it.id == id })
        }

        /** Makes a saved account the active one; the others stay signed in. */
        suspend fun switchTo(id: String) {
            val accounts = store.accounts()
            val target = accounts.firstOrNull { it.id == id } ?: return
            if (id == _state.value.activeId) return
            activate(accounts, target)
        }

        /** Signs the active account out; the next saved account, if any, takes over. */
        suspend fun signOut() {
            val active = _state.value.activeId ?: return signOutAll()
            removeAccount(active)
        }

        suspend fun removeAccount(id: String) {
            val rest = store.accounts().filterNot { it.id == id }
            if (rest.isEmpty()) return signOutAll()
            if (id != _state.value.activeId) {
                store.save(rest, _state.value.activeId)
                _state.update { it.copy(accounts = rest) }
                // The WebView may still hold the removed account's sign-in.
                withContext(Dispatchers.Main) { expireSignInCookies() }
                return
            }
            withContext(Dispatchers.Main) { expireSignInCookies() }
            activate(rest, rest.first())
        }

        /**
         * Clears the WebView's sign-in cookies so the next Google login starts on an empty page and returns
         * only the new account. The saved sessions stay in the store.
         */
        suspend fun prepareAddAccount() {
            withContext(Dispatchers.Main) { expireSignInCookies() }
        }

        private suspend fun signOutAll() {
            store.clear()
            pendingEngagement.clear()
            YouTube.cookie = null
            YouTube.dataSyncId = null
            YouTube.useLoginForBrowse = false
            withContext(Dispatchers.Main) { expireSignInCookies() }
            _state.value = GoogleAccountState()
            forgetAccountFeeds()
        }

        /** Home holds the leaving account's recommendations, on disk and in memory. */
        private suspend fun forgetAccountFeeds() {
            HomeFeedCache.clear()
            HomeFeedCacheRepository(context).clearAll()
        }

        private suspend fun activate(
            accounts: List<SavedGoogleAccount>,
            account: SavedGoogleAccount,
        ) {
            // Waiting changes belong to the account that made them; startup, with no active account yet, keeps them.
            _state.value.activeId
                ?.takeIf { it != account.id }
                ?.let {
                    pendingEngagement.clear()
                    forgetAccountFeeds()
                }
            store.save(accounts, account.id)
            apply(account.session)
            _state.value = GoogleAccountState(signedIn = true, profile = account.profile, activeId = account.id, accounts = accounts)
            refreshProfile(account.id)
        }

        private fun apply(session: GoogleSession) {
            YouTube.cookie = session.cookie
            YouTube.dataSyncId = session.dataSyncId
            YouTube.useLoginForBrowse = true
        }

        /** A failed lookup keeps the session: the cookie may be fine and the network not. */
        private suspend fun refreshProfile(id: String) {
            YouTube
                .accountInfo()
                .onSuccess { info ->
                    if (_state.value.activeId != id) return@onSuccess
                    val profile = GoogleProfile(info.name, info.email, info.channelHandle, info.thumbnailUrl)
                    val accounts =
                        lock.withLock {
                            store
                                .accounts()
                                .map { if (it.id == id) it.copy(profile = profile) else it }
                                .also { store.save(it, store.activeId()) }
                        }
                    _state.update { if (it.activeId == id) it.copy(profile = profile, accounts = accounts) else it }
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
                    cookies.setCookie(origin, "$name=; Max-Age=0; Path=/; Secure")
                    cookies.setCookie(origin, "$name=; Max-Age=0; Domain=$root; Path=/; Secure")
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
