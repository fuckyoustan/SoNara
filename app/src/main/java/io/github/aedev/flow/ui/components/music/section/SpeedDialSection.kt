package io.github.aedev.flow.ui.components.music.section

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.aedev.flow.R
import io.github.aedev.flow.data.local.PinnedSpeedDialItem
import io.github.aedev.flow.data.local.SpeedDialPinKind
import io.github.aedev.flow.data.music.model.MusicTrack
import io.github.aedev.flow.ui.components.music.common.MusicNowPlayingOverlay
import io.github.aedev.flow.ui.components.music.common.isTrackPlaying
import io.github.aedev.flow.ui.components.music.common.rememberMusicArtworkColors
import io.github.aedev.flow.ui.components.shared.ExplicitBadge
import io.github.aedev.flow.ui.components.shared.onMenuKey
import io.github.aedev.flow.ui.theme.Dimensions

private val SpeedDialGap = 8.dp
private val SpeedDialPageSpacing = 16.dp
private val SpeedDialTileShape = RoundedCornerShape(12.dp)
private val SpeedDialTargetTile = 112.dp
private val SpeedDialIndicatorHeight = 22.dp
private val SpeedDialIndicatorSpacer = 8.dp
private const val SPEED_DIAL_MAX_ENTRIES = 26
private const val SPEED_DIAL_MIN_COLUMNS = 3

private sealed interface SpeedDialEntry {
    data class Pin(
        val item: PinnedSpeedDialItem,
    ) : SpeedDialEntry

    data class Track(
        val track: MusicTrack,
    ) : SpeedDialEntry
}

/**
 * Metrolist-style speed dial: a paged grid of square cover tiles led by the listener's pinned
 * songs, albums and playlists, then the tracks they reach for most, with a surprise dice tile at
 * the end of the first page.
 */
@Composable
fun SpeedDialSection(
    speedDialTracks: List<MusicTrack>,
    onSongClick: (MusicTrack, List<MusicTrack>, String?) -> Unit,
    modifier: Modifier = Modifier,
    onTrackMenu: (MusicTrack) -> Unit = {},
    pinnedItems: List<PinnedSpeedDialItem> = emptyList(),
    onPlaylistClick: (String) -> Unit = {},
    onAlbumClick: (String) -> Unit = {},
    onPinnedSongMenu: (MusicTrack) -> Unit = {},
    onPinnedCollectionMenu: (PinnedSpeedDialItem) -> Unit = {},
) {
    if (speedDialTracks.isEmpty() && pinnedItems.isEmpty()) return

    val playableTracks =
        remember(speedDialTracks, pinnedItems) {
            val pinnedSongIds = pinnedItems.filter { it.kind == SpeedDialPinKind.SONG }.mapTo(HashSet()) { it.id }
            speedDialTracks.filterNot { it.videoId in pinnedSongIds }
        }
    val entries =
        remember(playableTracks, pinnedItems) {
            val out = ArrayList<SpeedDialEntry>(SPEED_DIAL_MAX_ENTRIES)
            val seenPins = HashSet<Any>()
            for (pin in pinnedItems) {
                if (out.size >= SPEED_DIAL_MAX_ENTRIES) break
                if (seenPins.add(pin.identity)) out += SpeedDialEntry.Pin(pin)
            }
            val seenTracks = HashSet<String>()
            for (track in playableTracks) {
                if (out.size >= SPEED_DIAL_MAX_ENTRIES) break
                if (seenTracks.add(track.videoId)) out += SpeedDialEntry.Track(track)
            }
            out
        }
    if (entries.isEmpty()) return

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val usable = (maxWidth - Dimensions.ContentPaddingHorizontal * 2f).coerceAtLeast(1.dp)
        val columns =
            ((usable + SpeedDialGap) / (SpeedDialTargetTile + SpeedDialGap))
                .toInt()
                .coerceAtLeast(SPEED_DIAL_MIN_COLUMNS)
        val rows =
            when {
                columns >= 6 -> 1
                columns >= 4 -> 2
                else -> 3
            }
        val tileWidth = (usable - SpeedDialGap * (columns - 1).toFloat()) / columns.toFloat()
        val pageSize = columns * rows
        val surpriseIndex = entries.size.coerceAtMost(pageSize - 1)
        val totalSlots = entries.size + 1
        val pageCount = (totalSlots + pageSize - 1) / pageSize
        val pagerState = rememberPagerState(pageCount = { pageCount })

        Column {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = Dimensions.ContentPaddingHorizontal),
                pageSpacing = SpeedDialPageSpacing,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                Column(verticalArrangement = Arrangement.spacedBy(SpeedDialGap)) {
                    for (row in 0 until rows) {
                        Row(horizontalArrangement = Arrangement.spacedBy(SpeedDialGap)) {
                            for (column in 0 until columns) {
                                val slot = page * pageSize + row * columns + column
                                val tileModifier = Modifier.width(tileWidth)
                                when {
                                    slot >= totalSlots -> {
                                        Spacer(tileModifier.aspectRatio(1f))
                                    }

                                    slot == surpriseIndex -> {
                                        SpeedDialSurpriseTile(
                                            onClick = {
                                                if (playableTracks.isNotEmpty()) {
                                                    val shuffled = playableTracks.shuffled()
                                                    onSongClick(shuffled.first(), shuffled, "speed_dial_shuffle")
                                                } else {
                                                    pinnedItems.randomOrNull()?.let { pin ->
                                                        when (pin.kind) {
                                                            SpeedDialPinKind.SONG -> {
                                                                pin.track?.let { onSongClick(it, listOf(it), "speed_dial_shuffle") }
                                                            }

                                                            SpeedDialPinKind.ALBUM -> {
                                                                onAlbumClick(pin.id)
                                                            }

                                                            SpeedDialPinKind.PLAYLIST -> {
                                                                onPlaylistClick(pin.id)
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            modifier = tileModifier,
                                        )
                                    }

                                    else -> {
                                        val index = if (slot < surpriseIndex) slot else slot - 1
                                        when (val entry = entries.getOrNull(index)) {
                                            is SpeedDialEntry.Pin -> {
                                                val pin = entry.item
                                                val track = pin.track
                                                SpeedDialArtworkTile(
                                                    title = pin.title,
                                                    thumbnailUrl = pin.thumbnailUrl,
                                                    isExplicit = track?.isExplicit == true,
                                                    isPlaying = track?.let { isTrackPlaying(it.videoId) } == true,
                                                    isPinned = true,
                                                    onClick = {
                                                        when (pin.kind) {
                                                            SpeedDialPinKind.SONG -> {
                                                                track?.let {
                                                                    onSongClick(
                                                                        it,
                                                                        listOf(it) + playableTracks,
                                                                        "speed_dial",
                                                                    )
                                                                }
                                                            }

                                                            SpeedDialPinKind.ALBUM -> {
                                                                onAlbumClick(pin.id)
                                                            }

                                                            SpeedDialPinKind.PLAYLIST -> {
                                                                onPlaylistClick(pin.id)
                                                            }
                                                        }
                                                    },
                                                    onLongClick = {
                                                        if (pin.kind == SpeedDialPinKind.SONG) {
                                                            track?.let(onPinnedSongMenu)
                                                        } else {
                                                            onPinnedCollectionMenu(pin)
                                                        }
                                                    },
                                                    modifier = tileModifier,
                                                )
                                            }

                                            is SpeedDialEntry.Track -> {
                                                val track = entry.track
                                                SpeedDialArtworkTile(
                                                    title = track.title,
                                                    thumbnailUrl = track.thumbnailUrl,
                                                    isExplicit = track.isExplicit == true,
                                                    isPlaying = isTrackPlaying(track.videoId),
                                                    isPinned = false,
                                                    onClick = { onSongClick(track, playableTracks, "speed_dial") },
                                                    onLongClick = { onTrackMenu(track) },
                                                    modifier = tileModifier,
                                                )
                                            }

                                            null -> {
                                                Spacer(tileModifier.aspectRatio(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (pageCount > 1) {
                Spacer(Modifier.height(SpeedDialIndicatorSpacer))
                SpeedDialPageIndicator(pagerState = pagerState, pageCount = pageCount)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SpeedDialArtworkTile(
    title: String,
    thumbnailUrl: String?,
    isExplicit: Boolean,
    isPlaying: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val highlight = if (isPlaying) rememberMusicArtworkColors(thumbnailUrl.orEmpty()) else null
    val pinnedLabel = stringResource(R.string.speed_dial_pinned_item)
    Box(
        modifier =
            modifier
                .aspectRatio(1f)
                .clip(SpeedDialTileShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .onMenuKey(onLongClick)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                ),
    ) {
        AsyncImage(
            model = thumbnailUrl,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.82f),
                        ),
                    ),
        )
        if (isPlaying) {
            MusicNowPlayingOverlay(
                waveformWidth = 20.dp,
                waveformHeight = 16.dp,
                color = highlight?.accent ?: Color.White,
            )
        }
        if (isPinned) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = pinnedLabel,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Row(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (isExplicit) {
                ExplicitBadge(tint = Color.White)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SpeedDialSurpriseTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.speed_dial_surprise)
    Box(
        modifier =
            modifier
                .aspectRatio(1f)
                .clip(SpeedDialTileShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onClick)
                .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.55f)) {
            val radius = size.minDimension * 0.11f
            val pips =
                listOf(
                    0.25f to 0.25f,
                    0.75f to 0.25f,
                    0.5f to 0.5f,
                    0.25f to 0.75f,
                    0.75f to 0.75f,
                )
            for ((x, y) in pips) {
                drawCircle(
                    color = Color.White,
                    radius = radius,
                    center = Offset(x * size.width, y * size.height),
                )
            }
        }
    }
}

@Composable
private fun SpeedDialPageIndicator(
    pagerState: PagerState,
    pageCount: Int,
) {
    val active = MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    Canvas(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(SpeedDialIndicatorHeight),
    ) {
        val dotRadius = 3.dp.toPx()
        val pitch = 12.dp.toPx()
        val centerY = size.height / 2f
        val firstX = size.width / 2f - pitch * (pageCount - 1) / 2f
        for (index in 0 until pageCount) {
            drawCircle(
                color = inactive,
                radius = dotRadius,
                center = Offset(firstX + index * pitch, centerY),
            )
        }
        val position = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, (pageCount - 1).toFloat())
        drawCircle(
            color = active,
            radius = dotRadius,
            center = Offset(firstX + position * pitch, centerY),
        )
    }
}
