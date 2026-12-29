package io.github.aedev.flow.ui.components.shared

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aedev.flow.R
import io.github.aedev.flow.data.comments.CommentPostError

@Composable
internal fun CommentComposer(
    isPosting: Boolean,
    error: CommentPostError?,
    onPost: (String) -> Unit,
    onClearError: () -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var wasPosting by remember { mutableStateOf(false) }
    LaunchedEffect(isPosting, error) {
        if (wasPosting && !isPosting && error == null) text = ""
        wasPosting = isPosting
    }
    Column(modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    if (error != null) onClearError()
                },
                modifier = Modifier.weight(1f),
                placeholder = { Text(stringResource(R.string.comments_write_hint)) },
                enabled = !isPosting,
                singleLine = false,
                maxLines = 4,
                shape = MaterialTheme.shapes.extraLarge,
                colors =
                    OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedBorderColor = Color.Transparent,
                    ),
            )
            IconButton(
                onClick = { onPost(text) },
                enabled = !isPosting && text.isNotBlank(),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(if (isPosting) R.string.comments_posting else R.string.comments_post),
                )
            }
        }
        if (error != null) {
            Text(
                text =
                    stringResource(
                        when (error) {
                            CommentPostError.EMPTY -> R.string.comments_empty_error
                            CommentPostError.AUTH_REQUIRED -> R.string.comments_login_required
                            CommentPostError.FAILED -> R.string.comments_post_failed
                        },
                    ),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
