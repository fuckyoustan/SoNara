package io.github.aedev.flow.ui.components.library

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import io.github.aedev.flow.ui.components.shared.carouselCaptionLayout

internal class LibraryHistoryMask(
    private val state: LazyListState,
    private val key: String,
) {
    fun bounds(direction: LayoutDirection): Rect {
        val layout = state.layoutInfo
        val item = layout.visibleItemsInfo.firstOrNull { it.key == key } ?: return Rect.Zero
        val viewport = layout.viewportSize.width - layout.beforeContentPadding - layout.afterContentPadding
        val range = historyMask(item.offset, item.size, viewport, direction == LayoutDirection.Rtl)
        return Rect(range.first.toFloat(), 0f, (range.last + 1).toFloat(), item.size.toFloat())
    }
}

@Composable
internal fun Modifier.libraryArtwork(mask: LibraryHistoryMask?): Modifier {
    if (mask == null) return clip(MaterialTheme.shapes.medium)
    val shape = MaterialTheme.shapes.large
    return drawWithCache {
        val path = Path()
        onDrawWithContent {
            val bounds = mask.bounds(layoutDirection)
            if (bounds.width > 0f) {
                path.reset()
                path.addOutline(shape.createOutline(Size(bounds.width, size.height), layoutDirection, this))
                path.translate(Offset(bounds.left, 0f))
                clipPath(path) { this@onDrawWithContent.drawContent() }
            }
        }
    }
}

@Composable
internal fun Modifier.libraryCaption(mask: LibraryHistoryMask?): Modifier {
    if (mask == null) return this
    val direction = LocalLayoutDirection.current
    return clipToBounds().graphicsLayer {
        val caption = carouselCaptionLayout(mask.bounds(direction), size.width.toInt())
        translationX = caption.left.toFloat()
        alpha = caption.alpha
    }
}
