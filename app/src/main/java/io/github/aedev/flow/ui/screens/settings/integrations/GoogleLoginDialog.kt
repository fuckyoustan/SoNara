package io.github.aedev.flow.ui.screens.settings.integrations

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.aedev.flow.R
import io.github.aedev.flow.data.account.GoogleSession
import io.github.aedev.flow.ui.components.shared.FlowLoadingIndicator

private const val LOGIN_URL =
    "https://accounts.google.com/ServiceLogin?service=youtube&uilel=3&passive=true" +
        "&continue=https%3A%2F%2Fwww.youtube.com%2Fsignin%3Faction_handle_signin%3Dtrue%26next%3D%252F"

private const val READ_DATA_SYNC_ID =
    "(function(){try{var c=window.ytcfg;var v=c&&c.get?c.get('DATASYNC_ID'):(window.yt&&yt.config_&&yt.config_.DATASYNC_ID);" +
        "return v||'';}catch(e){return '';}})()"

/**
 * Google's own sign-in page in a full-screen WebView. Flow never sees the password: once the page lands back
 * on YouTube with the SAPISID cookie set, the cookies and the account id are handed to [onSession] and the
 * dialog is done.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GoogleLoginDialog(
    onSession: (GoogleSession) -> Unit,
    onDismiss: () -> Unit,
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var delivered by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false),
    ) {
        BackHandler {
            val view = webView
            if (view != null && view.canGoBack()) view.goBack() else onDismiss()
        }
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
                                    if (delivered || url == null || !isSignedInLanding(url)) return
                                    val cookie = CookieManager.getInstance().getCookie(YOUTUBE_ORIGIN)
                                    if (cookie.isNullOrBlank() || "SAPISID=" !in cookie) return
                                    delivered = true
                                    view.evaluateJavascript(READ_DATA_SYNC_ID) { raw ->
                                        onSession(GoogleSession(cookie = cookie, dataSyncId = unquote(raw)))
                                    }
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
        }
    }
}

private const val YOUTUBE_ORIGIN = "https://www.youtube.com"

/** YouTube's own pages after the sign-in hand-off; the hand-off URL itself (`/signin`) is not yet settled. */
private fun isSignedInLanding(url: String): Boolean {
    val uri = android.net.Uri.parse(url)
    val host = uri.host ?: return false
    return (host == "youtube.com" || host.endsWith(".youtube.com")) && uri.path?.startsWith("/signin") != true
}

/** evaluateJavascript hands a string back JSON-quoted; empty and `null` both mean YouTube had no id to give. */
private fun unquote(raw: String?): String? =
    raw
        ?.trim()
        ?.removeSurrounding("\"")
        ?.takeIf { it.isNotEmpty() && it != "null" }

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
