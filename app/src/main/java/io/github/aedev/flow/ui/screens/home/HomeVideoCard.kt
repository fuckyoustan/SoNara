package io.github.aedev.flow.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import io.github.aedev.flow.ui.components.shared.connectedButtonShapes
import io.github.aedev.flow.ui.components.shared.quickactions.sharedQuickActionsViewModel
import io.github.aedev.flow.ui.components.shared.videoMetadataLine
import io.github.aedev.flow.ui.theme.SonaraCorners
import io.github.aedev.flow.ui.theme.ensureContrastOn

private val ThumbnailInset = SonaraCorners.ExtraSmall
private val ThumbnailShape = RoundedCornerShape(SonaraCorners.ExtraLarge - ThumbnailInset)
private val ActionSize = 48.dp
private val ActionPadding = PaddingValues(horizontal = 8.dp)
private val InlineMenuMinWidth = 200.dp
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
    val narrow = cardWidth < InlineMenuMinWidth
    val onMore = { state.sheets.showQuickActions = true }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge)
                .background(tint.container)
                .videoCardClickable(state, onClick),
    ) {
        VideoCardThumbnail(
            state = state,
            isUpcoming = video.isUpcoming,
            shape = ThumbnailShape,
            modifier = Modifier.fillMaxWidth().padding(start = ThumbnailInset, end = ThumbnailInset, top = ThumbnailInset),
        )

        Text(
            text = state.title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = tint.onContainer,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
        ) {
            ChannelAvatarStack(
                urls = state.avatarUrls,
                contentDescription = state.channelName,
                avatarSize = 32.dp,
                ringColor = tint.container,
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .videoCardChannelClickable(state)
                        .padding(8.dp),
            )
            if (narrow) {
                HomeMoreButton(tint, actionInk, onMore)
            } else {
                HomeCardByline(state, reason, tint, Modifier.weight(1f).padding(start = 4.dp))
            }
        }
        if (narrow) {
            HomeCardByline(state, reason, tint, Modifier.padding(horizontal = 12.dp).padding(bottom = 8.dp))
        }

        HomeCardActions(
            liked = liked,
            onLikedChange = onLikedChange,
            onComments = onComments,
            onSave = onSave,
            saved = saved,
            onMore = if (narrow) null else onMore,
            tint = tint,
            ink = actionInk,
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
    val channel = state.channelName
    val ink =
        remember(tint) {
            val muted = tint.onContainer.copy(alpha = 0.8f).compositeOver(tint.container)
            ensureContrastOn(muted, tint.container, TEXT_CONTRAST)
        }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val style = MaterialTheme.typography.bodyMedium
        if (channel.isNotBlank()) {
            Text(channel, style = style, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (metadata.isNotBlank()) {
            Text(metadata, style = style, color = if (video.isUpcoming) tint.accent else ink)
        }
        MembersOnlyLabel(video)
        (rememberAiListLabel(video) ?: reason)?.let { CardReasonLabel(it) }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeCardActions(
    liked: Boolean,
    onLikedChange: (Boolean) -> Unit,
    onComments: () -> Unit,
    onSave: () -> Unit,
    saved: Boolean,
    onMore: (() -> Unit)?,
    tint: MediaArtworkTint,
    ink: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = if (onMore == null) 4.dp else 16.dp).padding(bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToggleButton(
                checked = liked,
                onCheckedChange = onLikedChange,
                shapes = connectedButtonShapes(index = 0, count = 3),
                colors =
                    ToggleButtonDefaults.colors(
                        containerColor = tint.raised,
                        contentColor = ink,
                        checkedContainerColor = tint.accent,
                        checkedContentColor = tint.container,
                    ),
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
            val trailing = connectedButtonShapes(index = 2, count = 3)
            ToggleButton(
                checked = saved,
                // Both directions open the sheet; the saved state itself comes back from the store.
                onCheckedChange = { onSave() },
                shapes = trailing,
                colors =
                    ToggleButtonDefaults.colors(
                        containerColor = tint.raised,
                        contentColor = ink,
                        checkedContainerColor = tint.accent,
                        checkedContentColor = tint.container,
                    ),
                contentPadding = ActionPadding,
                modifier = Modifier.weight(1f).heightIn(min = ActionSize),
            ) {
                Icon(
                    imageVector = if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(R.string.save),
                )
            }
        }
        if (onMore != null) HomeMoreButton(tint, ink, onMore)
    }
}

@Composable
private fun HomeMoreButton(
    tint: MediaArtworkTint,
    ink: Color,
    onMore: () -> Unit,
) {
    FilledTonalIconButton(
        onClick = onMore,
        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = tint.raised, contentColor = ink),
        modifier = Modifier.size(ActionSize),
    ) {
        Icon(Icons.Rounded.MoreHoriz, contentDescription = stringResource(R.string.more_options))
    }
}
