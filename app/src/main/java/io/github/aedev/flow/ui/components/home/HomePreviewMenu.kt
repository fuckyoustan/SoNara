package io.github.aedev.flow.ui.components.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.shared.FlowSpinner
import io.github.aedev.flow.ui.theme.PlayerScrimAffordance
import io.github.aedev.flow.ui.theme.PlayerScrimContent
import io.github.aedev.flow.utils.formatDuration

@Composable
internal fun HomePreviewMenu(
    state: HomePreviewControlsState,
    remainingSeconds: Int,
    onToggleMute: () -> Unit,
    onToggleCaptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val muteLabel = stringResource(if (state.muted) R.string.home_preview_unmute else R.string.home_preview_mute)
    val captionsLabel = stringResource(if (state.captionsOn) R.string.home_preview_captions_off else R.string.home_preview_captions_on)
    Box(modifier) {
        FilledIconButton(
            onClick = { expanded = true },
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = PlayerScrimAffordance, contentColor = PlayerScrimContent),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(Icons.Rounded.MoreHoriz, stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.buffering) FlowSpinner(modifier = Modifier.size(14.dp))
                Text(formatDuration(remainingSeconds), style = MaterialTheme.typography.labelMedium)
            }
            DropdownMenuItem(
                text = { Text(muteLabel) },
                leadingIcon = {
                    Icon(if (state.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp, null)
                },
                onClick = {
                    expanded = false
                    onToggleMute()
                },
                modifier = Modifier.heightIn(min = 48.dp),
            )
            if (state.hasCaptions) {
                DropdownMenuItem(
                    text = { Text(captionsLabel) },
                    leadingIcon = { Icon(if (state.captionsOn) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionOff, null) },
                    onClick = {
                        expanded = false
                        onToggleCaptions()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}
