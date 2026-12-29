package io.github.aedev.flow.ui.components.shared

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.carousel.CarouselDefaults
import androidx.compose.material3.carousel.CarouselItemScope
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.aedev.flow.ui.theme.Dimensions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> MediaCarousel(
    items: List<T>,
    preferredItemWidth: Dp,
    modifier: Modifier = Modifier,
    itemContent: @Composable CarouselItemScope.(T) -> Unit,
) {
    if (items.isEmpty()) return
    val state = rememberCarouselState { items.size }
    HorizontalMultiBrowseCarousel(
        state = state,
        preferredItemWidth = preferredItemWidth,
        itemSpacing = Dimensions.ItemSpacing,
        flingBehavior = rememberGalleryFlingBehavior(CarouselDefaults.multiBrowseFlingBehavior(state)),
        contentPadding = PaddingValues(horizontal = Dimensions.ContentPaddingHorizontal),
        modifier = modifier.fillMaxWidth().padding(bottom = Dimensions.ContentPaddingVertical),
    ) { index ->
        itemContent(items[index])
    }
}
