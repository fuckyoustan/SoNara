package io.github.aedev.flow.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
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
import io.github.aedev.flow.ui.components.shared.rememberMediaArtworkTint
import io.github.aedev.flow.ui.components.shared.videoMetadataLine
import io.github.aedev.flow.ui.theme.cardTitle

private const val PANEL_ALPHA = 0.6f

/**
 * Home's own card: the thumbnail across the card with a translucent panel tinted by it underneath,
 * holding the title, the channel and the video's actions. Other screens keep the shared card.
 */
@Composable
internal fun HomeVideoCard(
    video: Video,
    onClick: () -> Unit,
    edgeToEdge: Boolean,
    reason: String?,
    whyShown: String?,
    modifier: Modifier = Modifier,
) {
    val state = rememberVideoCardState(video)
    val cardPreferences = LocalVideoCardPreferences.current
    val tint = rememberMediaArtworkTint(state.thumbnailUrl)
    val rounded = MaterialTheme.shapes.large
    val shape = if (edgeToEdge) rounded.copy(topStart = CornerSize(0.dp), topEnd = CornerSize(0.dp)) else rounded

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(tint.container.copy(alpha = PANEL_ALPHA))
                .videoCardClickable(state, onClick),
    ) {
        VideoCardThumbnail(
            state = state,
            isUpcoming = video.isUpcoming,
            shape = RectangleShape,
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = state.title,
            style = MaterialTheme.typography.cardTitle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 8.dp),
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
            HomeCardByline(video = video, state = state, reason = reason, modifier = Modifier.weight(1f).padding(start = 4.dp))
            HomeCardActions(video = video, state = state)
        }

        val showRating = cardPreferences.actionsEnabled && !video.fromAccount
        if (showRating || cardPreferences.markWatchedEnabled) {
            VideoCardFeedback(
                state = state,
                showRating = showRating,
                showWatched = cardPreferences.markWatchedEnabled,
                actions = LocalVideoCardActions.current,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = VideoCardDefaults.Inset)
                        .padding(bottom = VideoCardDefaults.Inset),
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

@Composable
private fun HomeCardActions(
    video: Video,
    state: VideoCardState,
) {
    val quickActions = sharedQuickActionsViewModel()
    val likeState by remember(video.id) { quickActions.likeState(video.id) }.collectAsStateWithLifecycle(null)
    var showSaveSheet by remember { mutableStateOf(false) }
    val liked = likeState == "LIKED"

    IconToggleButton(checked = liked, onCheckedChange = { quickActions.setLiked(video, it) }) {
        HomeCardIcon(
            icon = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
            description = stringResource(R.string.like),
        )
    }
    IconButton(onClick = { showSaveSheet = true }) {
        HomeCardIcon(icon = Icons.Outlined.BookmarkBorder, description = stringResource(R.string.save_to))
    }
    IconButton(onClick = { state.sheets.showQuickActions = true }) {
        HomeCardIcon(icon = Icons.Rounded.MoreHoriz, description = stringResource(R.string.more_options))
    }

    if (showSaveSheet) {
        SaveVideoSheet(video = video, onDismiss = { showSaveSheet = false })
    }
}

@Composable
private fun HomeCardIcon(
    icon: ImageVector,
    description: String,
) {
    Icon(imageVector = icon, contentDescription = description, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}
