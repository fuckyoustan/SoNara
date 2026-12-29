package io.github.aedev.flow.ui.components.profiles

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.aedev.flow.R
import io.github.aedev.flow.data.account.GoogleAccountState
import io.github.aedev.flow.data.account.SavedGoogleAccount
import io.github.aedev.flow.ui.components.shared.FlowNavRow
import io.github.aedev.flow.ui.components.shared.quickactions.QuickActionRow
import io.github.aedev.flow.ui.components.shared.quickactions.QuickActionsGroup

private val AccountAvatarSize = 40.dp

/**
 * The Google accounts under the profile sheet: sign in when nobody is, otherwise every saved account with the
 * active one marked, and a row to add another without signing out of these.
 */
@Composable
internal fun GoogleAccountGroup(
    state: GoogleAccountState,
    onSignIn: () -> Unit,
    onSwitch: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val rows =
        if (!state.signedIn) {
            listOf(
                QuickActionRow("google.sign_in") { shape ->
                    FlowNavRow(
                        title = stringResource(R.string.google_account_sign_in),
                        supportingText = stringResource(R.string.google_account_sign_in_summary),
                        onClick = onSignIn,
                        showChevron = false,
                        leadingIcon = Icons.Outlined.AccountCircle,
                        shape = shape,
                    )
                },
            )
        } else {
            state.accounts.map { account ->
                QuickActionRow("google.account.${account.id}") { shape ->
                    FlowNavRow(
                        title = account.profile?.name ?: stringResource(R.string.google_account_title),
                        supportingText = account.profile?.email,
                        onClick = { onSwitch(account.id) },
                        selected = account.id == state.activeId,
                        showChevron = false,
                        leadingContent = { GoogleAccountAvatar(account) },
                        shape = shape,
                    )
                }
            } +
                QuickActionRow("google.add") { shape ->
                    FlowNavRow(
                        title = stringResource(R.string.google_account_add),
                        onClick = onAdd,
                        showChevron = false,
                        leadingIcon = Icons.Outlined.PersonAdd,
                        shape = shape,
                    )
                }
        }
    QuickActionsGroup(title = null, rows = rows)
}

@Composable
private fun GoogleAccountAvatar(account: SavedGoogleAccount) {
    val photo = account.profile?.thumbnailUrl?.takeIf { it.isNotBlank() }
    if (photo != null) {
        AsyncImage(
            model = photo,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(AccountAvatarSize).clip(CircleShape),
        )
    } else {
        Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(AccountAvatarSize))
    }
}
