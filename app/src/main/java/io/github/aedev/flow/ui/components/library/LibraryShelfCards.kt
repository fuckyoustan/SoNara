@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.aedev.flow.ui.components.library

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.CarouselItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.aedev.flow.R
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.ui.components.shared.DurationBadge
import io.github.aedev.flow.ui.components.shared.MediaIconBadge
import io.github.aedev.flow.ui.components.shared.ThumbnailWatchProgress
import io.github.aedev.flow.ui.components.shared.VideoThumbnailImage
import io.github.aedev.flow.ui.components.shared.card.LocalVideoCardPreferences
import io.github.aedev.flow.ui.components.shared.card.rememberCardTitle
import io.github.aedev.flow.ui.components.shared.carouselCaption
import io.github.aedev.flow.ui.components.shared.feedStripCardWidth
import io.github.aedev.flow.ui.components.shared.focusLift
import io.github.aedev.flow.ui.components.shared.onMenuKey

internal val LibraryShelfCardWidth = 220.dp
internal val LibraryShelfArtworkHeight = LibraryShelfCardWidth * 9f / 16f

/** A shelf card's width: the phone's pinned width, derived from the shelf's own width once it widens. */
internal fun libraryShelfCardWidth(availableWidth: Dp): Dp = feedStripCardWidth(availableWidth, LibraryShelfCardWidth)

@Composable
private fun Modifier.libraryArtwork(scope: CarouselItemScope?): Modifier {
    if (scope == null) return clip(MaterialTheme.shapes.medium)
    val shape = MaterialTheme.shapes.large
    return with(scope) { this@libraryArtwork.maskClip(shape) }
}

@Composable
internal fun LibraryShelfVideoCard(
    video: Video,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = LibraryShelfCardWidth,
    carouselItemScope: CarouselItemScope? = null,
) {
    Column(
        modifier =
            modifier
                .then(if (carouselItemScope == null) Modifier.width(width) else Modifier.fillMaxWidth())
                .clickable(onClick = onClick)
                .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .libraryArtwork(carouselItemScope)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            VideoThumbnailImage(
                videoId = video.id,
                model = video.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )

            if (carouselItemScope != null && LocalVideoCardPreferences.current.showWatchProgress) {
                ThumbnailWatchProgress(video.id, Modifier.align(Alignment.BottomCenter))
            }
            if (video.duration > 0) {
                DurationBadge(
                    seconds = video.duration,
                    modifier =
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().carouselCaption(carouselItemScope?.carouselItemDrawInfo),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = rememberCardTitle(video),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = video.channelName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun LibraryAlbumCard(
    title: String,
    subtitle: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    isDownloaded: Boolean = false,
    modifier: Modifier = Modifier,
    artworkSize: Dp = LibraryShelfArtworkHeight,
    carouselItemScope: CarouselItemScope? = null,
    wideFrame: Boolean = false,
    videoId: String? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier =
            modifier
                .then(if (carouselItemScope == null) Modifier.width(artworkSize) else Modifier.fillMaxWidth())
                .focusLift(interactionSource)
                .then(if (onLongClick != null) Modifier.onMenuKey(onLongClick) else Modifier)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick,
                    onLongClick = onLongClick,
                ).padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val wide = carouselItemScope != null && wideFrame
        Surface(
            modifier = Modifier.fillMaxWidth().aspectRatio(if (wide) 16f / 9f else 1f).libraryArtwork(carouselItemScope),
            shape = if (carouselItemScope == null) MaterialTheme.shapes.medium else MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 2.dp,
        ) {
            Box {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = null,
                    modifier = if (wide) Modifier.align(Alignment.Center).fillMaxHeight().aspectRatio(1f) else Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )

                if (carouselItemScope != null && videoId != null && LocalVideoCardPreferences.current.showWatchProgress) {
                    ThumbnailWatchProgress(videoId, Modifier.align(Alignment.BottomCenter))
                }
                if (isDownloaded) {
                    MediaIconBadge(
                        icon = Icons.Rounded.OfflinePin,
                        contentDescription = stringResource(R.string.status_downloaded),
                        modifier =
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().carouselCaption(carouselItemScope?.carouselItemDrawInfo),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
