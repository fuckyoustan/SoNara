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
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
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
import io.github.aedev.flow.data.local.PlaylistRepository
import io.github.aedev.flow.data.music.model.MusicTrack
import io.github.aedev.flow.data.music.model.SpeedDialPin
import io.github.aedev.flow.data.music.model.SpeedDialPinKind
import io.github.aedev.flow.ui.components.music.common.MusicNowPlayingOverlay
import io.github.aedev.flow.ui.components.music.common.isTrackPlaying
import io.github.aedev.flow.ui.components.music.common.rememberMusicArtworkColors
import io.github.aedev.flow.ui.components.music.sheet.MusicCollectionActionItem
import io.github.aedev.flow.ui.components.shared.DownloadedBadge
import io.github.aedev.flow.ui.components.shared.ExplicitBadge
import io.github.aedev.flow.ui.components.shared.onMenuKey
import io.github.aedev.flow.ui.theme.Dimensions

private val SpeedDialGap = 8.dp
private val SpeedDialPageSpacing = 16.dp
private val SpeedDialTileShape = RoundedCornerShape(12.dp)
private val SpeedDialTargetTile = 112.dp
private val SpeedDialIndicatorHeight = 22.dp
private val SpeedDialIndicatorSpacer = 8.dp
private const val SPEED_DIAL_MIN_COLUMNS = 3

/**
 * Metrolist's speed dial: a paged grid of square cover tiles led by what the listener pinned, then the songs
 * they reach for most, with a dice tile after the last entry or at the end of the first page.
 */
@Composable
fun SpeedDialSection(
    speedDialTracks: List<MusicTrack>,
    pins: List<SpeedDialPin>,
    onSongClick: (MusicTrack, List<MusicTrack>, String?) -> Unit,
    onAlbumClick: (String) -> Unit,
    onPlaylistClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    downloadedTrackIds: Set<String> = emptySet(),
    onTrackMenu: (MusicTrack) -> Unit = {},
    onCollectionMenu: (MusicCollectionActionItem) -> Unit = {},
) {
    val entries = remember(pins, speedDialTracks) { speedDialEntries(pins, speedDialTracks) }
    if (entries.isEmpty()) return

    val songs = remember(entries) { speedDialSongs(entries) }
    val likedTitle = stringResource(R.string.liked_music_playlist)

    fun activate(cell: SpeedDialCell) {
        when (cell) {
            is SpeedDialCell.Song -> onSongClick(cell.track, songs, "speed_dial")
            is SpeedDialCell.Pinned ->
                when (cell.pin.kind) {
                    SpeedDialPinKind.SONG -> onSongClick(cell.pin.toTrack(), songs, "speed_dial")
                    SpeedDialPinKind.ALBUM -> onAlbumClick(cell.pin.id)
                    SpeedDialPinKind.PLAYLIST -> onPlaylistClick(cell.pin.id)
                }
        }
    }

    fun menu(cell: SpeedDialCell) {
        when (cell) {
            is SpeedDialCell.Song -> onTrackMenu(cell.track)
            is SpeedDialCell.Pinned ->
                if (cell.pin.kind == SpeedDialPinKind.SONG) {
                    onTrackMenu(cell.pin.toTrack())
                } else {
                    val pin = cell.pin
                    val title = if (pin.id == PlaylistRepository.LIKED_MUSIC_ID) likedTitle else pin.title
                    val isAlbum = pin.kind == SpeedDialPinKind.ALBUM
                    onCollectionMenu(MusicCollectionActionItem(pin.id, title, pin.subtitle, pin.thumbnailUrl, isAlbum))
                }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val usable = (maxWidth - Dimensions.ContentPaddingHorizontal * 2f).coerceAtLeast(1.dp)
        val columns = ((usable + SpeedDialGap) / (SpeedDialTargetTile + SpeedDialGap)).toInt().coerceAtLeast(SPEED_DIAL_MIN_COLUMNS)
        val rows =
            when {
                columns >= 6 -> 1
                columns >= 4 -> 2
                else -> 3
            }
        val tileWidth = (usable - SpeedDialGap * (columns - 1).toFloat()) / columns.toFloat()
        val pageSize = columns * rows
        val slots = speedDialSlots(entries.size, pageSize)
        val pagerState = rememberPagerState(pageCount = { slots.pageCount })

        Column {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = Dimensions.ContentPaddingHorizontal),
                pageSpacing = SpeedDialPageSpacing,
                flingBehavior = PagerDefaults.flingBehavior(state = pagerState),
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                Column(verticalArrangement = Arrangement.spacedBy(SpeedDialGap)) {
                    repeat(rows) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(SpeedDialGap)) {
                            repeat(columns) { column ->
                                val slot = page * pageSize + row * columns + column
                                val tile = Modifier.width(tileWidth).aspectRatio(1f)
                                when {
                                    slot >= slots.totalSlots -> Spacer(tile)

                                    slot == slots.surpriseIndex ->
                                        SpeedDialSurpriseTile(
                                            onClick = {
                                                if (songs.isNotEmpty()) {
                                                    val shuffled = songs.shuffled()
                                                    onSongClick(shuffled.first(), shuffled, "speed_dial_shuffle")
                                                } else {
                                                    entries.randomOrNull()?.let(::activate)
                                                }
                                            },
                                            modifier = tile,
                                        )

                                    else ->
                                        when (val cell = entries.getOrNull(speedDialEntryIndex(slot, slots.surpriseIndex))) {
                                            is SpeedDialCell.Song ->
                                                SpeedDialArtworkTile(
                                                    title = cell.track.title,
                                                    thumbnailUrl = cell.track.thumbnailUrl,
                                                    isExplicit = cell.track.isExplicit == true,
                                                    isPlaying = isTrackPlaying(cell.track.videoId),
                                                    isDownloaded = downloadedTrackIds.contains(cell.track.videoId),
                                                    isPinned = false,
                                                    onClick = { activate(cell) },
                                                    onLongClick = { menu(cell) },
                                                    modifier = tile,
                                                )

                                            is SpeedDialCell.Pinned -> {
                                                val pin = cell.pin
                                                val isSong = pin.kind == SpeedDialPinKind.SONG
                                                SpeedDialArtworkTile(
                                                    title = if (pin.id == PlaylistRepository.LIKED_MUSIC_ID) likedTitle else pin.title,
                                                    thumbnailUrl = pin.thumbnailUrl,
                                                    isExplicit = false,
                                                    isPlaying = isSong && isTrackPlaying(pin.id),
                                                    isDownloaded = isSong && downloadedTrackIds.contains(pin.id),
                                                    isPinned = true,
                                                    onClick = { activate(cell) },
                                                    onLongClick = { menu(cell) },
                                                    modifier = tile,
                                                )
                                            }

                                            null -> Spacer(tile)
                                        }
                                }
                            }
                        }
                    }
                }
            }

            if (slots.pageCount > 1) {
                Spacer(Modifier.height(SpeedDialIndicatorSpacer))
                SpeedDialPageIndicator(pagerState = pagerState, pageCount = slots.pageCount)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpeedDialArtworkTile(
    title: String,
    thumbnailUrl: String?,
    isExplicit: Boolean,
    isPlaying: Boolean,
    isDownloaded: Boolean,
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
                .clip(SpeedDialTileShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .onMenuKey(onLongClick)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        AsyncImage(
            model = thumbnailUrl,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // The one place the app draws a gradient: the dark fade under the artwork that Metrolist's speed dial uses to carry the title.
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.82f))),
        )
        if (isPlaying) {
            MusicNowPlayingOverlay(waveformWidth = 20.dp, waveformHeight = 16.dp, color = highlight?.accent ?: Color.White)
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
                Icon(Icons.Filled.PushPin, contentDescription = pinnedLabel, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
        if (isDownloaded) {
            DownloadedBadge(modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
        }
        Row(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (isExplicit) ExplicitBadge(tint = Color.White)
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
                .clip(SpeedDialTileShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onClick)
                .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.55f)) {
            val radius = size.minDimension * 0.11f
            val pips = listOf(0.25f to 0.25f, 0.75f to 0.25f, 0.5f to 0.5f, 0.25f to 0.75f, 0.75f to 0.75f)
            for ((x, y) in pips) {
                drawCircle(color = Color.White, radius = radius, center = Offset(x * size.width, y * size.height))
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
    Canvas(modifier = Modifier.fillMaxWidth().height(SpeedDialIndicatorHeight)) {
        val dotRadius = 3.dp.toPx()
        val pitch = 12.dp.toPx()
        val centerY = size.height / 2f
        val firstX = size.width / 2f - pitch * (pageCount - 1) / 2f
        for (index in 0 until pageCount) {
            drawCircle(color = inactive, radius = dotRadius, center = Offset(firstX + index * pitch, centerY))
        }
        val position = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, (pageCount - 1).toFloat())
        drawCircle(color = active, radius = dotRadius, center = Offset(firstX + position * pitch, centerY))
    }
}
