@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.aedev.flow.ui.components.shared

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.carousel.CarouselItemDrawInfo
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.layout
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Where a carousel item's caption sits and how visible it is for the item's sliding mask.
 *
 * The caption starts at the mask's left edge, is never narrower than half the item, and fades as
 * less of the item is visible, so a caption travels and reads like the picture above it.
 */
internal data class CarouselCaptionLayout(
    val left: Int,
    val width: Int,
    val alpha: Float,
)

internal fun carouselCaptionLayout(
    mask: Rect,
    itemWidth: Int,
): CarouselCaptionLayout {
    val left = ceil(mask.left).toInt().coerceIn(0, itemWidth)
    val right = floor(mask.right).toInt().coerceIn(left, itemWidth)
    val visibleWidth = right - left
    val minimumWidth = itemWidth / 2
    val alpha =
        if (itemWidth > 0) {
            ((visibleWidth.toFloat() / itemWidth - 0.5f) * 2f).coerceIn(0f, 1f)
        } else {
            0f
        }
    return CarouselCaptionLayout(
        left = left,
        width = maxOf(visibleWidth, minimumWidth),
        alpha = alpha,
    )
}

/** Shifts the caption with the carousel mask beside its picture and fades it with the mask. */
internal fun Modifier.carouselCaption(info: CarouselItemDrawInfo?): Modifier = if (info == null) this else carouselCaption { info.maskRect }

internal fun Modifier.carouselCaption(mask: () -> Rect): Modifier =
    layout { measurable, constraints ->
        val caption = carouselCaptionLayout(mask(), constraints.maxWidth)
        val placeable =
            measurable.measure(
                constraints.copy(minWidth = caption.width, maxWidth = caption.width),
            )
        layout(constraints.maxWidth, placeable.height) {
            placeable.placeWithLayer(caption.left, 0) {
                alpha = caption.alpha
            }
        }
    }
