package io.github.aedev.flow.ui.screens.player.content

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.screens.player.VideoPlayerViewModel
import kotlinx.coroutines.launch

/** The message box and heart button under a live chat, or why they are not there. */
@Composable
internal fun LiveChatComposerBar(viewModel: VideoPlayerViewModel) {
    val composer by viewModel.liveChatComposer.collectAsStateWithLifecycle()
    if (!viewModel.isSignedInToYouTube) {
        ComposerNote(stringResource(R.string.live_chat_sign_in))
        return
    }
    val current = composer ?: return
    current.restriction?.takeIf { it.isNotBlank() }?.let { ComposerNote(it) }

    var text by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (current.sendParams != null) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it.take(current.maxLength)
                        failed = false
                    },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(stringResource(R.string.live_chat_say_something)) },
                    enabled = !sending,
                    maxLines = 3,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedBorderColor = Color.Transparent,
                        ),
                )
                IconButton(
                    onClick = {
                        sending = true
                        scope.launch {
                            if (viewModel.sendLiveChatMessage(text)) text = "" else failed = true
                            sending = false
                        }
                    },
                    enabled = !sending && text.isNotBlank(),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, stringResource(R.string.live_chat_send))
                }
            }
            if (current.heartToken != null) HeartButton(onSend = viewModel::sendLiveChatHeart)
        }
        if (failed) {
            Text(
                text = stringResource(R.string.live_chat_send_failed),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun ComposerNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/** Every tap floats a heart; one request at a time goes out, as YouTube counts a burst once. */
@Composable
private fun HeartButton(onSend: suspend () -> Boolean) {
    val scope = rememberCoroutineScope()
    val hearts = remember { mutableStateListOf<Int>() }
    var nextHeart by remember { mutableIntStateOf(0) }
    var sending by remember { mutableStateOf(false) }

    Box(contentAlignment = Alignment.Center) {
        hearts.forEach { id ->
            key(id) { FloatingHeart(onDone = { hearts.remove(id) }) }
        }
        IconButton(
            onClick = {
                hearts.add(nextHeart++)
                if (!sending) {
                    sending = true
                    scope.launch {
                        onSend()
                        sending = false
                    }
                }
            },
        ) {
            Icon(Icons.Rounded.FavoriteBorder, stringResource(R.string.live_chat_send_heart))
        }
    }
}

@Composable
private fun FloatingHeart(onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 900))
        onDone()
    }
    Icon(
        imageVector = Icons.Rounded.Favorite,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
        modifier =
            Modifier
                .offset { IntOffset(0, -(96.dp.toPx() * progress.value).toInt()) }
                .graphicsLayer { alpha = 1f - progress.value },
    )
}
