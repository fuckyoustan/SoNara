package io.github.aedev.flow.ui.screens.settings.integrations

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.aedev.flow.R
import io.github.aedev.flow.data.account.GoogleAccountState
import io.github.aedev.flow.ui.components.settings.SettingsListScope
import io.github.aedev.flow.ui.components.settings.notice
import io.github.aedev.flow.ui.components.shared.FlowNavRow
import io.github.aedev.flow.ui.screens.settings.index.IntegrationsIndex

internal fun SettingsListScope.googleAccountSection(
    state: GoogleAccountState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onTokenSignIn: (() -> Unit)? = null,
    syncing: Boolean = false,
    onSync: (() -> Unit)? = null,
) {
    if (state.sessionExpired) {
        notice(
            key = "integrations.google.expired",
            title = { stringResource(R.string.google_account_expired_title) },
            text = { stringResource(R.string.google_account_expired_body) },
            icon = Icons.Outlined.WarningAmber,
            isWarning = true,
        )
    }
    group(key = "integrations.google.group", header = R.string.google_account_title) {
        row(IntegrationsIndex.googleAccount.key) { shape ->
            if (state.signedIn) {
                val profile = state.profile
                FlowNavRow(
                    title = profile?.name ?: stringResource(R.string.google_account_signed_in),
                    supportingText = profile?.email ?: profile?.channelHandle,
                    leadingIcon = Icons.Outlined.AccountCircle,
                    showChevron = false,
                    onClick = {},
                    shape = shape,
                )
            } else {
                FlowNavRow(
                    title = stringResource(R.string.google_account_sign_in),
                    supportingText = stringResource(R.string.google_account_sign_in_summary),
                    leadingIcon = Icons.Outlined.AccountCircle,
                    onClick = onSignIn,
                    shape = shape,
                )
            }
        }
        if (onTokenSignIn != null) {
            row("integrations.google.token") { shape ->
                FlowNavRow(
                    title = stringResource(R.string.google_token_login_title),
                    supportingText = stringResource(R.string.google_token_login_summary),
                    leadingIcon = Icons.Outlined.Key,
                    onClick = onTokenSignIn,
                    shape = shape,
                )
            }
        }
        if (state.signedIn && onSync != null) {
            row("integrations.google.sync") { shape ->
                FlowNavRow(
                    title = stringResource(if (syncing) R.string.google_sync_running else R.string.google_sync_now),
                    supportingText = stringResource(R.string.google_sync_now_summary),
                    leadingIcon = Icons.Outlined.Sync,
                    showChevron = false,
                    onClick = { if (!syncing) onSync() },
                    shape = shape,
                )
            }
        }
        if (state.signedIn) {
            row(IntegrationsIndex.googleSignOut.key) { shape ->
                FlowNavRow(
                    title = stringResource(R.string.google_account_sign_out),
                    leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                    showChevron = false,
                    destructive = true,
                    onClick = onSignOut,
                    shape = shape,
                )
            }
        }
    }
    notice(
        key = "integrations.google.privacy",
        title = { stringResource(R.string.google_account_privacy_title) },
        text = { stringResource(R.string.google_account_privacy_body) },
        icon = Icons.Outlined.Security,
    )
}
