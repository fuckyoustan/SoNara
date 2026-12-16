package io.github.aedev.flow.ui.components.googlelogin

import androidx.activity.ComponentActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.layout.LocalFlowSnackbarHostState
import io.github.aedev.flow.ui.components.shared.FlowAlertDialog
import io.github.aedev.flow.ui.screens.settings.integrations.GoogleLoginDialog

/** Offers the Google sign-in once, when the app opens: log in now or carry on without an account. */
@Composable
fun GoogleLoginPromptHost(enabled: Boolean) {
    val activity = LocalContext.current as? ComponentActivity ?: return
    val viewModel: GoogleLoginViewModel = hiltViewModel(activity)
    val visible by viewModel.promptVisible.collectAsStateWithLifecycle()
    var showLogin by rememberSaveable { mutableStateOf(false) }
    val account by viewModel.state.collectAsStateWithLifecycle()
    val report by viewModel.report.collectAsStateWithLifecycle()
    val snackbarHostState = LocalFlowSnackbarHostState.current
    val doneText =
        report
            ?.takeIf {
                !it.failed
            }?.let { stringResource(R.string.google_sync_done, it.playlists, it.likedSongs, it.watchLater, it.history, it.subscriptions) }
    val failedText = report?.takeIf { it.failed }?.let { stringResource(R.string.google_sync_failed) }
    LaunchedEffect(enabled) { if (enabled) viewModel.evaluate() }
    LaunchedEffect(enabled, account.signedIn) { if (enabled && account.signedIn) viewModel.ensureSynced() }
    LaunchedEffect(report) {
        val text = doneText ?: failedText ?: return@LaunchedEffect
        try {
            snackbarHostState?.showSnackbar(text)
        } finally {
            viewModel.consumeReport()
        }
    }

    if (showLogin) {
        GoogleLoginDialog(
            onFinished = { showLogin = false },
            onDismiss = { showLogin = false },
            viewModel = viewModel,
        )
        return
    }
    if (!visible) return

    FlowAlertDialog(
        onDismissRequest = viewModel::dismissPrompt,
        icon = { Icon(Icons.Outlined.AccountCircle, contentDescription = null) },
        title = { Text(stringResource(R.string.google_prompt_title)) },
        text = { Text(stringResource(R.string.google_prompt_message)) },
        confirmButton = { TextButton(onClick = { showLogin = true }) { Text(stringResource(R.string.google_account_sign_in)) } },
        dismissButton = { TextButton(onClick = viewModel::dismissPrompt) { Text(stringResource(R.string.google_prompt_skip)) } },
    )
}
