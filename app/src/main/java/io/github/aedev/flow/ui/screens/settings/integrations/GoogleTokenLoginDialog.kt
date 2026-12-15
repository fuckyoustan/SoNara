package io.github.aedev.flow.ui.screens.settings.integrations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.googlelogin.GoogleLoginViewModel
import io.github.aedev.flow.ui.components.shared.FlowAlertDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val TokenSpacing = 4.dp

/**
 * Metrolist method: the sign-in as editable token text. A signed-in session is pre-filled as the
 * `***FIELD*** =value` lines another install (or Metrolist) can paste; a pasted token is parsed,
 * validated against the account header and stored, replacing whatever was signed in before.
 */
@Composable
internal fun GoogleTokenLoginDialog(
    onDismiss: () -> Unit,
    viewModel: GoogleLoginViewModel = hiltViewModel(),
) {
    var tokenText by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by rememberSaveable { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (tokenText == null) tokenText = viewModel.tokenText() ?: ""
    }

    FlowAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.google_token_login_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(TokenSpacing),
            ) {
                Text(stringResource(R.string.google_token_login_body), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = tokenText.orEmpty(),
                    onValueChange = {
                        tokenText = it
                        failed = false
                    },
                    label = { Text(stringResource(R.string.google_token_login_hint)) },
                    isError = failed,
                    supportingText =
                        if (failed) {
                            { Text(stringResource(R.string.google_token_login_failed)) }
                        } else {
                            null
                        },
                    minLines = 4,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && !tokenText.isNullOrBlank(),
                onClick = {
                    val text = tokenText.orEmpty()
                    saving = true
                    failed = false
                    scope.launch {
                        try {
                            viewModel.signInWithToken(text)
                            onDismiss()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            failed = true
                        } finally {
                            saving = false
                        }
                    }
                },
            ) { Text(stringResource(R.string.google_token_login_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
