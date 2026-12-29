package io.github.aedev.flow.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.shared.MediaArtworkTint
import io.github.aedev.flow.ui.components.shared.connectedButtonShapes

private val ActionSize = 48.dp
private val ActionPadding = PaddingValues(horizontal = 4.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HomeCardActions(
    liked: Boolean,
    onLikedChange: (Boolean) -> Unit,
    onComments: () -> Unit,
    onSave: () -> Unit,
    saved: Boolean,
    tint: MediaArtworkTint,
    ink: Color,
    modifier: Modifier = Modifier,
) {
    val toggleColors =
        ToggleButtonDefaults.colors(
            containerColor = tint.raised,
            contentColor = ink,
            checkedContainerColor = tint.accent,
            checkedContentColor = tint.container,
        )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToggleButton(
            checked = liked,
            onCheckedChange = onLikedChange,
            shapes = connectedButtonShapes(index = 0, count = 3),
            colors = toggleColors,
            contentPadding = ActionPadding,
            modifier = Modifier.weight(1f).heightIn(min = ActionSize),
        ) {
            Icon(
                imageVector = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                contentDescription = stringResource(R.string.like),
            )
        }
        val middle = connectedButtonShapes(index = 1, count = 3)
        FilledTonalButton(
            onClick = onComments,
            shapes = ButtonShapes(middle.shape, middle.pressedShape),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = tint.raised, contentColor = ink),
            contentPadding = ActionPadding,
            modifier = Modifier.weight(1f).heightIn(min = ActionSize),
        ) {
            Icon(Icons.AutoMirrored.Outlined.Comment, contentDescription = stringResource(R.string.comments))
        }
        ToggleButton(
            checked = saved,
            onCheckedChange = { onSave() },
            shapes = connectedButtonShapes(index = 2, count = 3),
            colors = toggleColors,
            contentPadding = ActionPadding,
            modifier = Modifier.weight(1f).heightIn(min = ActionSize),
        ) {
            Icon(
                imageVector = if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = stringResource(R.string.save),
            )
        }
    }
}
