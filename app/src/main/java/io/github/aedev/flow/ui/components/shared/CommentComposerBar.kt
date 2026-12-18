package io.github.aedev.flow.ui.components.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.aedev.flow.R
import kotlinx.coroutines.launch

/** What lets a comments sheet post: the signed-in account's avatar and the call that sends the text. */
class CommentComposer(
    val avatarUrl: String?,
    val onPost: suspend (String) -> Boolean,
)

@Composable
fun CommentComposerBar(
    composer: CommentComposer,
    modifier: Modifier = Modifier,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var posting by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Row(
        modifier = modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        composer.avatarUrl?.let { url ->
            AsyncImage(model = url, contentDescription = null, modifier = Modifier.size(36.dp).clip(CircleShape))
        }
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                failed = false
            },
            modifier = Modifier.weight(1f),
            placeholder = { Text(stringResource(R.string.add_comment_placeholder)) },
            isError = failed,
            supportingText = if (failed) ({ Text(stringResource(R.string.comment_post_failed)) }) else null,
            enabled = !posting,
            maxLines = 4,
        )
        IconButton(
            enabled = !posting && text.isNotBlank(),
            onClick = {
                posting = true
                scope.launch {
                    if (composer.onPost(text.trim())) text = "" else failed = true
                    posting = false
                }
            },
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.comment_post))
        }
    }
}
