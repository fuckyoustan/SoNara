package io.github.aedev.flow.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aedev.flow.R
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.ui.components.shared.ChannelAvatarStack
import io.github.aedev.flow.ui.components.shared.MediaArtworkTint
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
import io.github.aedev.flow.ui.theme.ensureContrastOn

private const val TEXT_CONTRAST = 4.5f

@Composable
internal fun HomeVideoCard(
    video: Video,
    cardWidth: Dp,
    onClick: () -> Unit,
    reason: String?,
    whyShown: String?,
    modifier: Modifier = Modifier,
) {
    val state = rememberVideoCardState(video)
    val quickActions = sharedQuickActionsViewModel()
    val likeState by remember(video.id) { quickActions.likeState(video.id) }.collectAsStateWithLifecycle(null)
    var showSaveSheet by remember(video.id) { mutableStateOf(false) }
    val saved by remember(video.id) { quickActions.savedState(video.id) }.collectAsStateWithLifecycle(false)
    var shownSaved by remember(video.id) { mutableStateOf(false) }
    // Held while the sheet covers the card, so the button animates where the viewer can see it.
    LaunchedEffect(saved, showSaveSheet) { if (!showSaveSheet) shownSaved = saved }
    val commentsViewModel: HomeCommentsViewModel = hiltViewModel()

    HomeVideoCardContent(
        state = state,
        cardWidth = cardWidth,
        liked = likeState == "LIKED",
        saved = shownSaved,
        onLikedChange = { quickActions.setLiked(video, it) },
        onComments = { commentsViewModel.open(video.id) },
        onSave = { showSaveSheet = true },
        onClick = onClick,
        reason = reason,
        modifier = modifier,
    )
    if (showSaveSheet) {
        SaveVideoSheet(video = video, onDismiss = { showSaveSheet = false })
    }
    VideoCardSheets(state = state, showChannel = true, whyShown = whyShown)
}

/** The settings cards' surface colours, not the artwork's. */
@Composable
internal fun rememberHomeCardTint(): MediaArtworkTint {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) {
        MediaArtworkTint(
            container = scheme.surfaceContainerHigh,
            onContainer = scheme.onSurface,
            accent = ensureContrastOn(scheme.primary, scheme.surfaceContainerHigh, TEXT_CONTRAST),
            raised = scheme.surfaceContainerHighest,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HomeVideoCardContent(
    state: VideoCardState,
    cardWidth: Dp,
    liked: Boolean,
    onLikedChange: (Boolean) -> Unit,
    onComments: () -> Unit,
    onSave: () -> Unit,
    saved: Boolean = false,
    onClick: () -> Unit,
    reason: String?,
    modifier: Modifier = Modifier,
) {
    val video = state.video
    val cardPreferences = LocalVideoCardPreferences.current
    val tint = rememberHomeCardTint()
    val actionInk = remember(tint) { ensureContrastOn(tint.onContainer, tint.raised, TEXT_CONTRAST) }
    val compact = cardWidth < 384.dp
    val inset = if (cardWidth < 200.dp) 8.dp else 12.dp
    val onMore = { state.sheets.showQuickActions = true }

    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .videoCardClickable(state, onClick),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = tint.container, contentColor = tint.onContainer),
    ) {
        VideoCardThumbnail(
            state = state,
            isUpcoming = video.isUpcoming,
            shape = MaterialTheme.shapes.medium,
            aspectRatio = if (compact) 16f / 10f else 16f / 9f,
            modifier = Modifier.fillMaxWidth().padding(start = inset, end = inset, top = inset),
        )

        Text(
            text = state.title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = tint.onContainer,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = inset, end = inset, top = 12.dp),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = inset, end = inset, top = 4.dp),
        ) {
            Row(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).videoCardChannelClickable(state),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ChannelAvatarStack(
                    urls = state.avatarUrls,
                    contentDescription = state.channelName,
                    avatarSize = 24.dp,
                    ringColor = tint.container,
                )
                Text(
                    text = state.channelName,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            IconButton(
                onClick = onMore,
                colors = IconButtonDefaults.iconButtonColors(contentColor = tint.onContainer),
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Rounded.MoreHoriz, contentDescription = stringResource(R.string.more_options))
            }
        }
        HomeCardByline(state, reason, tint, Modifier.padding(horizontal = inset).padding(bottom = 12.dp))

        HomeCardActions(
            liked = liked,
            onLikedChange = onLikedChange,
            onComments = onComments,
            onSave = onSave,
            saved = saved,
            tint = tint,
            ink = actionInk,
            modifier = Modifier.padding(horizontal = if (cardWidth < 164.dp) 0.dp else inset).padding(bottom = 12.dp),
        )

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
}

@Composable
private fun HomeCardByline(
    state: VideoCardState,
    reason: String?,
    tint: MediaArtworkTint,
    modifier: Modifier = Modifier,
) {
    val video = state.video
    val metadata = videoMetadataLine(video, isUpcoming = video.isUpcoming, compactViews = true)
    val ink =
        remember(tint) {
            val muted = tint.onContainer.copy(alpha = 0.8f).compositeOver(tint.container)
            ensureContrastOn(muted, tint.container, TEXT_CONTRAST)
        }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val style = MaterialTheme.typography.bodySmall
        if (metadata.isNotBlank()) {
            Text(metadata, style = style, color = if (video.isUpcoming) tint.accent else ink)
        }
        MembersOnlyLabel(video)
        (rememberAiListLabel(video) ?: reason)?.let { CardReasonLabel(it) }
    }
}
