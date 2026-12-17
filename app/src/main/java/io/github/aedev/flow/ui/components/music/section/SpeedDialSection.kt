package io.github.aedev.flow.ui.components.music.section

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.aedev.flow.R
import io.github.aedev.flow.data.local.PlaylistRepository
import io.github.aedev.flow.data.music.model.MusicPlaylist
import io.github.aedev.flow.data.music.model.MusicTrack
import io.github.aedev.flow.ui.components.music.common.MusicNowPlayingOverlay
import io.github.aedev.flow.ui.components.music.common.isTrackPlaying
import io.github.aedev.flow.ui.components.music.header.MusicSectionHeader
import io.github.aedev.flow.ui.components.shared.DownloadedBadge
import io.github.aedev.flow.ui.components.shared.onMenuKey
import io.github.aedev.flow.ui.theme.Dimensions

private val SpeedDialGap = 8.dp
private val SpeedDialPageIndicatorSize = 8.dp
private val SpeedDialMaxWidth = 520.dp
private const val SPEED_DIAL_COLUMNS = 3
private const val SPEED_DIAL_ROWS = 3

/**
 * Pages of three by three artwork tiles: the viewer's pinned playlists first, then the songs they reach for
 * most. The last tile of the first page is the dice, which plays a shuffle of the songs.
 */
@Composable
fun SpeedDialSection(
    speedDialTracks: List<MusicTrack>,
    library: MusicHomeLibrary,
    onSongClick: (MusicTrack, List<MusicTrack>, String?) -> Unit,
    modifier: Modifier = Modifier,
    downloadedTrackIds: Set<String> = emptySet(),
    onTrackMenu: (MusicTrack) -> Unit = {},
    onPlaylistMenu: (MusicPlaylist) -> Unit = {},
) {
    val entries =
        remember(library.pinnedIds, library.pinnable, speedDialTracks) {
            speedDialEntries(library.pinnedIds, library.pinnable, speedDialTracks)
        }
    if (entries.isEmpty()) return

    val pages = remember(entries) { speedDialPages(entries) }
    val songs = remember(entries) { entries.filterIsInstance<SpeedDialCell.Song>().map { it.track } }
    val likedTitle = stringResource(R.string.liked_music_playlist)
    val pagerState = rememberPagerState(pageCount = { pages.size })

    fun activate(cell: SpeedDialCell) {
        when (cell) {
            is SpeedDialCell.Song -> onSongClick(cell.track, songs, "speed_dial")
            is SpeedDialCell.Playlist -> library.onPlaylistClick(cell.playlist.id)
            SpeedDialCell.Shuffle -> Unit
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        MusicSectionHeader(title = stringResource(R.string.section_speed_dial))
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.widthIn(max = SpeedDialMaxWidth),
            contentPadding = PaddingValues(horizontal = Dimensions.ContentPaddingHorizontal),
            pageSpacing = SpeedDialGap,
            key = { it },
        ) { pageIndex ->
            val cells = pages[pageIndex]
            Column(verticalArrangement = Arrangement.spacedBy(SpeedDialGap)) {
                repeat(SPEED_DIAL_ROWS) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(SpeedDialGap)) {
                        repeat(SPEED_DIAL_COLUMNS) { column ->
                            val tile = Modifier.weight(1f).aspectRatio(1f)
                            when (val cell = cells.getOrNull(row * SPEED_DIAL_COLUMNS + column)) {
                                is SpeedDialCell.Song -> {
                                    SpeedDialArtworkTile(
                                        title = cell.track.title,
                                        thumbnailUrl = cell.track.thumbnailUrl,
                                        onClick = { activate(cell) },
                                        onLongClick = { onTrackMenu(cell.track) },
                                        modifier = tile,
                                        isPlaying = isTrackPlaying(cell.track.videoId),
                                        isDownloaded = downloadedTrackIds.contains(cell.track.videoId),
                                    )
                                }

                                is SpeedDialCell.Playlist -> {
                                    val isLiked = cell.playlist.id == PlaylistRepository.LIKED_MUSIC_ID
                                    SpeedDialArtworkTile(
                                        title = if (isLiked) likedTitle else cell.playlist.title,
                                        thumbnailUrl = cell.playlist.thumbnailUrl,
                                        onClick = { activate(cell) },
                                        onLongClick = {
                                            onPlaylistMenu(if (isLiked) cell.playlist.copy(title = likedTitle) else cell.playlist)
                                        },
                                        modifier = tile,
                                        isPinned = cell.pinned,
                                    )
                                }

                                SpeedDialCell.Shuffle -> {
                                    SpeedDialDiceTile(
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
                                }

                                null -> Spacer(modifier = tile)
                            }
                        }
                    }
                }
            }
        }
        if (pages.size > 1) {
            SpeedDialPageDots(count = pages.size, selected = pagerState.currentPage)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SpeedDialArtworkTile(
    title: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    isDownloaded: Boolean = false,
    isPinned: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier =
            modifier
                .clip(MaterialTheme.shapes.extraLarge)
                .background(scheme.surfaceContainerHigh)
                .onMenuKey(onLongClick)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        AsyncImage(
            model = thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (isPlaying) MusicNowPlayingOverlay()
        if (isPinned) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(scheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = null,
                    tint = scheme.onSecondaryContainer,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        if (isDownloaded) {
            DownloadedBadge(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelLargeEmphasized,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(scheme.surfaceContainerHighest)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun SpeedDialDiceTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.tertiaryContainer)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Casino,
            contentDescription = stringResource(R.string.shuffle_play),
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(48.dp),
        )
    }
}

@Composable
private fun SpeedDialPageDots(
    count: Int,
    selected: Int,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        modifier =
            Modifier
                .widthIn(max = SpeedDialMaxWidth)
                .fillMaxWidth()
                .padding(top = 12.dp),
    ) {
        repeat(count) { index ->
            Box(
                modifier =
                    Modifier
                        .size(SpeedDialPageIndicatorSize)
                        .clip(CircleShape)
                        .background(
                            if (index == selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
            )
        }
    }
}
