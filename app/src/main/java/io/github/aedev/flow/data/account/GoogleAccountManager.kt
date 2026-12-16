package io.github.aedev.flow.data.account

import android.util.Log
import android.webkit.CookieManager
import io.github.aedev.flow.innertube.YouTube
import io.github.aedev.flow.innertube.models.response.AccountsListResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class GoogleAccountState(
    val signedIn: Boolean = false,
    val profile: GoogleProfile? = null,
    /** Metrolist method: a 401 from an authenticated request means the session is gone; the user must sign in again. */
    val sessionExpired: Boolean = false,
)

/** What the sign-in page handed over, not yet validated and not yet saved anywhere. */
data class GoogleLoginCandidate(
    val cookie: String,
    val visitorData: String?,
    val dataSyncId: String?,
    val authUser: String?,
)

/** One channel of the signed-in account: the personal account or a brand channel. */
data class GoogleChannel(
    val name: String,
    val byline: String?,
    val channelHandle: String?,
    val thumbnailUrl: String?,
    val isSelected: Boolean,
    val signinUrl: String?,
    val pageId: String?,
    val dataSyncId: String?,
) {
    val displayName: String
        get() = name.takeIf { it.isNotBlank() } ?: channelHandle ?: byline ?: "Account"

    /** The identity to act as: the live one when selected, else the channel's own, else its page. */
    fun selectionDataSyncId(currentDataSyncId: String): String? =
        currentDataSyncId
            .takeIf { isSelected }
            ?.let(GoogleTokenCodec::sanitizeDataSyncId)
            ?.takeIf(String::isNotBlank)
            ?: dataSyncId?.let(GoogleTokenCodec::sanitizeDataSyncId)?.takeIf(String::isNotBlank)
            ?: pageId?.takeIf(String::isNotBlank)
}

/**
 * Signs Flow in to YouTube with a Google account, Metrolist method. The sign-in itself happens on
 * Google's own pages in a WebView (see GoogleLoginDialog); what the page hands over — cookies,
 * visitor id, DATASYNC_ID and the session index — is validated against the account header before
 * it is stored, and brand channels found in the account list can be picked. Flow never sees the
 * Google password.
 */
@Singleton
class GoogleAccountManager
    @Inject
    constructor(
        private val store: GoogleAccountStore,
    ) {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        private val _state = MutableStateFlow(GoogleAccountState())
        val state: StateFlow<GoogleAccountState> = _state.asStateFlow()

        init {
            YouTube.onSessionExpired = { scope.launch { invalidateSession() } }
        }

        /** Applies the saved session at startup. Safe to call with nobody signed in. */
        suspend fun restore() {
            val session = store.session() ?: return
            apply(session)
            _state.value = GoogleAccountState(signedIn = true, profile = store.profile())
            refreshProfile()
        }

        suspend fun promptAnswered(): Boolean = store.promptAnswered()

        suspend fun markPromptAnswered() = store.markPromptAnswered()

        /**
         * Lists the account's channels with the candidate credentials, so the user can pick the
         * brand channel to act as. Nothing is saved.
         */
        suspend fun discoverChannels(candidate: GoogleLoginCandidate): Result<List<GoogleChannel>> =
            YouTube
                .accountsList(candidate.cookie, candidate.visitorData, candidate.authUser ?: "0")
                .mapCatching { accounts ->
                    val channels = accounts.map { it.toChannel() }
                    val selectable =
                        channels.filter {
                            it.selectionDataSyncId(candidate.dataSyncId.orEmpty()) != null || !it.signinUrl.isNullOrBlank()
                        }
                    Log.w(TAG, "Account discovery parsed=${channels.size} selectable=${selectable.size}")
                    selectable
                }

        /**
         * Validates the candidate against the account header and only then stores it (Metrolist
         * method: nothing is saved that YouTube does not answer for). A channel chosen from
         * discovery fixes the identity; otherwise a single account's identity is taken from the list.
         */
        suspend fun signInValidated(
            candidate: GoogleLoginCandidate,
            chosenChannel: GoogleChannel? = null,
        ): Result<GoogleProfile> {
            val authUser = GoogleTokenCodec.sanitizeAuthUser(candidate.authUser ?: "0")
            val info =
                YouTube
                    .accountInfo(candidate.cookie, candidate.visitorData, candidate.dataSyncId, authUser)
                    .getOrElse { failure ->
                        Log.w(TAG, "Credential validation failed: ${failure.message}")
                        return Result.failure(failure)
                    }
            val identity = resolveIdentity(candidate, chosenChannel)
            val session =
                GoogleSession(
                    cookie = candidate.cookie,
                    dataSyncId = identity.dataSyncId,
                    visitorData = candidate.visitorData,
                    authUser = authUser,
                    delegatedSessionId = identity.delegatedSessionId,
                )
            store.saveSession(session)
            apply(session)
            val profile = GoogleProfile(info.name, info.email, info.channelHandle, info.thumbnailUrl)
            store.saveProfile(profile)
            _state.value = GoogleAccountState(signedIn = true, profile = profile)
            return Result.success(profile)
        }

        /** Reads a pasted token and runs the same validated sign-in. */
        suspend fun signInWithToken(token: GoogleLoginToken): Result<GoogleProfile> {
            if (!GoogleTokenCodec.hasAuthCookie(token.cookie)) {
                return Result.failure(IllegalArgumentException("Token carries no sign-in cookie"))
            }
            return signInValidated(
                GoogleLoginCandidate(
                    cookie = token.cookie,
                    visitorData = token.visitorData,
                    dataSyncId = token.dataSyncId,
                    authUser = token.authUser,
                ),
            )
        }

        suspend fun signOut() {
            store.clear()
            clearLiveSession()
            withContext(Dispatchers.Main) { expireSignInCookies() }
            _state.value = GoogleAccountState()
        }

        /** A 401 answered while signed in: the session is dropped and the user is told to sign in again. */
        private suspend fun invalidateSession() {
            store.clear()
            clearLiveSession()
            _state.update { GoogleAccountState(signedIn = false, profile = null, sessionExpired = true) }
        }

        private fun clearLiveSession() {
            YouTube.cookie = null
            YouTube.dataSyncId = null
            YouTube.delegatedSessionId = null
            YouTube.authUser = "0"
            YouTube.useLoginForBrowse = false
        }

        private fun apply(session: GoogleSession) {
            YouTube.cookie = session.cookie
            YouTube.dataSyncId = session.dataSyncId
            YouTube.authUser = GoogleTokenCodec.sanitizeAuthUser(session.authUser ?: "0")
            YouTube.delegatedSessionId = session.delegatedSessionId
            session.visitorData?.takeIf(String::isNotBlank)?.let { YouTube.visitorData = it }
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
         * The identity a sign-in acts as: the chosen channel's, the candidate's when the page
         * named one, or the only/selected channel's when the page did not.
         */
        private suspend fun resolveIdentity(
            candidate: GoogleLoginCandidate,
            chosen: GoogleChannel?,
        ): Identity {
            val candidateId = candidate.dataSyncId?.let(GoogleTokenCodec::sanitizeDataSyncId).orEmpty()
            if (chosen != null) {
                val dataSyncId =
                    chosen.selectionDataSyncId(candidateId)?.takeIf(String::isNotBlank)
                        ?: chosen.dataSyncId?.let(GoogleTokenCodec::sanitizeDataSyncId).orEmpty()
                return Identity(dataSyncId, delegatedSessionIdFor(dataSyncId, listOf(chosen)))
            }
            if (candidateId.isNotBlank()) return Identity(candidateId, null)

            // The page named no identity: let the account list decide (Metrolist's active-account lookup).
            val accounts =
                YouTube
                    .accountsList(candidate.cookie, candidate.visitorData, candidate.authUser ?: "0")
                    .getOrElse { emptyList() }
                    .map { it.toChannel() }
            val dataSyncId =
                accounts.firstOrNull { it.isSelected }?.selectionDataSyncId(candidateId)
                    ?: accounts.singleOrNull()?.selectionDataSyncId(candidateId)
                    ?: return Identity(candidateId, null)
            return Identity(dataSyncId, delegatedSessionIdFor(dataSyncId, accounts))
        }

        /** Page id when [dataSyncId] is one of the account's brand channels; null for the personal account. */
        private fun delegatedSessionIdFor(
            dataSyncId: String,
            accounts: List<GoogleChannel>,
        ): String? {
            val identity = GoogleTokenCodec.sanitizeDataSyncId(dataSyncId).takeIf(String::isNotBlank) ?: return null
            val account = accounts.firstOrNull { it.selectionDataSyncId("") == identity } ?: return null
            val token = account.dataSyncId?.trim().orEmpty()
            return if ("||" in token) {
                GoogleTokenCodec.delegatedSessionIdFromDataSyncId(token)
            } else {
                account.pageId?.trim()
            }
        }

        /** The current session as token text, for moving the sign-in to another device. */
        suspend fun tokenText(): String? {
            val session = store.session() ?: return null
            return GoogleTokenCodec.build(session, store.profile())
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

        private data class Identity(
            val dataSyncId: String?,
            val delegatedSessionId: String?,
        )

        private fun AccountsListResponse.Account.toChannel() =
            GoogleChannel(
                name = name,
                byline = byline,
                channelHandle = channelHandle,
                thumbnailUrl = thumbnailUrl,
                isSelected = isSelected,
                signinUrl = signinUrl,
                pageId = pageId,
                dataSyncId = dataSyncId,
            )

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
        }
    }
