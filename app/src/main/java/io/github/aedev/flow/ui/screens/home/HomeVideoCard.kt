package io.github.aedev.flow.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aedev.flow.R
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.ui.components.shared.ChannelAvatarStack
import io.github.aedev.flow.ui.components.shared.SaveVideoSheet
import io.github.aedev.flow.ui.components.shared.card.CardReasonLabel
import io.github.aedev.flow.ui.components.shared.card.LocalVideoCardActions
import io.github.aedev.flow.ui.components.shared.card.LocalVideoCardPreferences
import io.github.aedev.flow.ui.components.shared.card.MembersOnlyLabel
import io.github.aedev.flow.ui.components.shared.card.VideoCardDefaults
import io.github.aedev.flow.ui.components.shared.card.VideoCardFeedback
import io.github.aedev.flow.ui.components.shared.card.VideoCardSheets
import io.github.aedev.flow.ui.components.shared.card.VideoCardState
import io.github.aedev.flow.ui.components.shared.card.VideoCardThumbnail
import io.github.aedev.flow.ui.components.shared.card.rememberAiListLabel
import io.github.aedev.flow.ui.components.shared.card.rememberVideoCardState
import io.github.aedev.flow.ui.components.shared.card.videoCardChannelClickable
import io.github.aedev.flow.ui.components.shared.card.videoCardClickable
import io.github.aedev.flow.ui.components.shared.quickactions.sharedQuickActionsViewModel
import io.github.aedev.flow.ui.components.shared.videoMetadataLine

/**
 * Home's own card: one contained surface, coloured like the settings cards, holding an inset
 * thumbnail, the title, the channel and the video's actions. Other screens keep the shared card.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HomeVideoCard(
    video: Video,
    onClick: () -> Unit,
    reason: String?,
    whyShown: String?,
    modifier: Modifier = Modifier,
) {
    val state = rememberVideoCardState(video)
    val cardPreferences = LocalVideoCardPreferences.current

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .videoCardClickable(state, onClick)
                .padding(6.dp),
    ) {
        VideoCardThumbnail(
            state = state,
            isUpcoming = video.isUpcoming,
            shape = MaterialTheme.shapes.largeIncreased,
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = state.title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 12.dp),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp),
        ) {
            ChannelAvatarStack(
                urls = state.avatarUrls,
                contentDescription = state.channelName,
                avatarSize = VideoCardDefaults.AvatarSize,
                modifier =
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .videoCardChannelClickable(state),
            )
            HomeCardByline(video = video, state = state, reason = reason, modifier = Modifier.weight(1f).padding(start = 8.dp))
        }

        HomeCardActions(video = video, state = state)

        val showRating = cardPreferences.actionsEnabled && !video.fromAccount
        if (showRating || cardPreferences.markWatchedEnabled) {
            VideoCardFeedback(
                state = state,
                showRating = showRating,
                showWatched = cardPreferences.markWatchedEnabled,
                actions = LocalVideoCardActions.current,
                modifier = Modifier.fillMaxWidth().padding(4.dp),
            )
        }
    }

    VideoCardSheets(state = state, showChannel = true, whyShown = whyShown)
}

@Composable
private fun HomeCardByline(
    video: Video,
    state: VideoCardState,
    reason: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = state.channelName,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = videoMetadataLine(video = video, isUpcoming = video.isUpcoming, channelName = state.channelName),
            style = MaterialTheme.typography.bodySmall,
            color = if (video.isUpcoming) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        MembersOnlyLabel(video)
        (rememberAiListLabel(video) ?: reason)?.let { CardReasonLabel(it) }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeCardActions(
    video: Video,
    state: VideoCardState,
) {
    val quickActions = sharedQuickActionsViewModel()
    val likeState by remember(video.id) { quickActions.likeState(video.id) }.collectAsStateWithLifecycle(null)
    var showSaveSheet by remember { mutableStateOf(false) }
    val liked = likeState == "LIKED"
    val container = MaterialTheme.colorScheme.surfaceContainerHighest
    val content = MaterialTheme.colorScheme.onSurface

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(4.dp),
    ) {
        ToggleButton(
            checked = liked,
            onCheckedChange = { quickActions.setLiked(video, it) },
            colors = ToggleButtonDefaults.toggleButtonColors(containerColor = container, contentColor = content),
            modifier = Modifier.weight(1f, fill = false).heightIn(min = 48.dp),
        ) {
            HomeCardLabel(icon = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp, text = stringResource(R.string.like))
        }
        Button(
            onClick = { showSaveSheet = true },
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
            modifier = Modifier.weight(1f, fill = false).heightIn(min = 48.dp),
        ) {
            HomeCardLabel(icon = Icons.Outlined.BookmarkBorder, text = stringResource(R.string.save))
        }
        Spacer(modifier = Modifier.weight(1f))
        FilledIconButton(
            onClick = { state.sheets.showQuickActions = true },
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = container, contentColor = content),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(imageVector = Icons.Rounded.MoreHoriz, contentDescription = stringResource(R.string.more_options))
        }
    }

    if (showSaveSheet) {
        SaveVideoSheet(video = video, onDismiss = { showSaveSheet = false })
    }
}

@Composable
private fun HomeCardLabel(
    icon: ImageVector,
    text: String,
) {
    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
    Spacer(modifier = Modifier.width(8.dp))
    Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
