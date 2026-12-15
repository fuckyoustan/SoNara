package io.github.aedev.flow.ui.screens.settings.integrations

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.aedev.flow.R
import io.github.aedev.flow.data.account.GoogleChannel
import io.github.aedev.flow.data.account.GoogleLoginCandidate
import io.github.aedev.flow.data.account.GoogleTokenCodec
import io.github.aedev.flow.ui.components.googlelogin.GoogleLoginViewModel
import io.github.aedev.flow.ui.components.shared.FlowChoice
import io.github.aedev.flow.ui.components.shared.FlowChoiceDialog
import io.github.aedev.flow.ui.components.shared.FlowLoadingIndicator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Google's own sign-in, handed over to YouTube Music. */
private const val LOGIN_URL =
    "https://accounts.google.com/ServiceLogin?continue=https%3A%2F%2Fmusic.youtube.com"

/** One page of music.youtube.com, the origin every sign-in value is read from. */
private const val MUSIC_ORIGIN = "https://music.youtube.com"

/** How long to wait for the page to answer one `window.yt.config_` read. */
private const val CONFIG_READ_TIMEOUT_MS = 5_000L

private enum class LoginStage {
    AUTHENTICATING,
    CHECKING_ACCOUNTS,
    SELECTING_ACCOUNT,
    COMPLETING,
}

/**
 * Google's own sign-in pages in a full-screen WebView, Metrolist method. Once the WebView is back
 * on YouTube Music, the cookies, the visitor id, the DATASYNC_ID and the session index are read
 * from the page, the account's channels are listed, and the chosen identity is validated against
 * the account header before anything is stored. Flow never sees the Google password.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GoogleLoginDialog(
    onFinished: () -> Unit,
    onDismiss: () -> Unit,
    viewModel: GoogleLoginViewModel = hiltViewModel(),
) {
    val scope = rememberCoroutineScope()
    val loginError = stringResource(R.string.google_login_failed)
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var stage by remember { mutableStateOf(LoginStage.AUTHENTICATING) }
    var candidate by remember { mutableStateOf<GoogleLoginCandidate?>(null) }
    var channels by remember { mutableStateOf<List<GoogleChannel>?>(null) }
    var selectedChannel by remember { mutableStateOf<GoogleChannel?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun fail() {
        errorMessage = loginError
        stage = LoginStage.AUTHENTICATING
    }

    fun completeSignIn(channel: GoogleChannel?) {
        stage = LoginStage.COMPLETING
        val data = candidate
        scope.launch {
            try {
                val authData = data ?: extractAuthData(webView) ?: return@launch fail()
                viewModel.completeSignIn(authData, channel)
                webView?.apply {
                    stopLoading()
                    clearHistory()
                    clearCache(true)
                    clearFormData()
                }
                onFinished()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail()
            }
        }
    }

    fun checkAvailableAccounts() {
        stage = LoginStage.CHECKING_ACCOUNTS
        scope.launch {
            try {
                val authData = extractAuthData(webView) ?: return@launch fail()
                candidate = authData
                val found =
                    try {
                        viewModel.discoverChannels(authData)
                    } catch (e: Exception) {
                        emptyList()
                    }
                if (found.size > 1) {
                    channels = found
                    selectedChannel = found.firstOrNull { it.isSelected } ?: found.first()
                    stage = LoginStage.SELECTING_ACCOUNT
                } else {
                    completeSignIn(found.singleOrNull())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail()
            }
        }
    }

    fun onPageFinished(url: String?) {
        val uri = runCatching { Uri.parse(url ?: return) }.getOrNull() ?: return
        if (uri.scheme != "https" || uri.host != "music.youtube.com") return
        if (stage != LoginStage.AUTHENTICATING) return
        checkAvailableAccounts()
    }

    BackHandler(enabled = webView?.canGoBack() == true && errorMessage == null && stage == LoginStage.AUTHENTICATING) {
        webView?.goBack()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.google_login_title)) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.google_login_close))
                        }
                    },
                    // Single-page navigations may never finish a page load, so the user can force the handover.
                    actions = {
                        if (stage == LoginStage.AUTHENTICATING) {
                            TextButton(enabled = !loading, onClick = { checkAvailableAccounts() }) {
                                Text(stringResource(R.string.google_login_complete_sign_in))
                            }
                        }
                    },
                )
            },
        ) { padding ->
            AndroidView(
                modifier = Modifier.fillMaxSize().padding(padding),
                factory = { context ->
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        configure()
                        webViewClient =
                            object : WebViewClient() {
                                override fun onPageStarted(
                                    view: WebView,
                                    url: String?,
                                    favicon: Bitmap?,
                                ) {
                                    loading = true
                                }

                                override fun onPageFinished(
                                    view: WebView,
                                    url: String?,
                                ) {
                                    loading = false
                                    errorMessage?.let { return }
                                    onPageFinished(url)
                                }
                            }
                        webView = this
                        loadUrl(LOGIN_URL)
                    }
                },
                onRelease = {
                    it.stopLoading()
                    it.destroy()
                    webView = null
                },
            )
            if (loading) FlowLoadingIndicator()
            errorMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier =
                        Modifier.padding(padding).padding(horizontal = 16.dp).widthIn(max = 480.dp),
                )
            }
        }
    }

    val accountList = channels
    if (stage == LoginStage.SELECTING_ACCOUNT && accountList != null) {
        FlowChoiceDialog(
            title = stringResource(R.string.google_login_choose_channel),
            description = stringResource(R.string.google_login_choose_channel_summary),
            options =
                accountList
                    .filter { it.selectionDataSyncId(candidate?.dataSyncId.orEmpty()) != null }
                    .map { channel ->
                        FlowChoice(
                            value = channel,
                            label = channel.displayName,
                            supportingText = channel.channelHandle ?: channel.byline,
                        )
                    },
            selected = selectedChannel,
            onSelect = { selectedChannel = it },
            onDismiss = {
                channels = null
                stage = LoginStage.AUTHENTICATING
            },
            dismissOnSelect = false,
            footer = {
                TextButton(
                    onClick = { completeSignIn(selectedChannel) },
                    enabled = selectedChannel != null,
                ) { Text(stringResource(R.string.google_login_continue)) }
            },
        )
    }
}

/** Reads one `window.yt.config_` key from the music page, with a timeout the page cannot hang. */
private fun readConfig(
    view: WebView,
    key: String,
): Deferred<String?> {
    val result = CompletableDeferred<String?>()
    view.evaluateJavascript(
        "window.location.origin === '$MUSIC_ORIGIN' && window.yt && window.yt.config_ ? window.yt.config_.$key : null",
    ) { value -> result.complete(unquote(value)) }
    return result
}

/**
 * What the signed-in music page hands over: the cookie jar, the visitor id, the DATASYNC_ID and
 * the session index. Nothing is kept when the page cannot name a visitor id — an anonymous page is
 * not a sign-in.
 */
private suspend fun extractAuthData(view: WebView?): GoogleLoginCandidate? {
    val page = view ?: return null
    val uri = runCatching { Uri.parse(page.url ?: return null) }.getOrNull() ?: return null
    if (uri.scheme != "https" || uri.host != "music.youtube.com") return null
    val cookie = CookieManager.getInstance().getCookie(MUSIC_ORIGIN)
    if (cookie.isNullOrBlank() || !GoogleTokenCodec.hasAuthCookie(cookie)) return null
    val visitorData =
        withTimeoutOrNull(CONFIG_READ_TIMEOUT_MS) { readConfig(page, "VISITOR_DATA").await() } ?: return null
    val dataSyncId = withTimeoutOrNull(CONFIG_READ_TIMEOUT_MS) { readConfig(page, "DATASYNC_ID").await() }
    val authUser = withTimeoutOrNull(CONFIG_READ_TIMEOUT_MS) { readConfig(page, "SESSION_INDEX").await() }
    return GoogleLoginCandidate(cookie = cookie, visitorData = visitorData, dataSyncId = dataSyncId, authUser = authUser)
}

/** evaluateJavascript hands a string back JSON-quoted; empty and `null` both mean the page had nothing. */
private fun unquote(raw: String?): String? =
    raw
        ?.trim()
        ?.removeSurrounding("\"")
        ?.takeIf { it.isNotEmpty() && it != "null" && it != "undefined" }

@SuppressLint("SetJavaScriptEnabled")
private fun WebView.configure() {
    settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        cacheMode = WebSettings.LOAD_DEFAULT
        // Google refuses sign-in from a WebView it can recognise by the "wv" marker in the user agent.
        userAgentString = userAgentString.replace("; wv", "")
    }
    CookieManager.getInstance().apply {
        setAcceptCookie(true)
        setAcceptThirdPartyCookies(this@configure, true)
    }
}
