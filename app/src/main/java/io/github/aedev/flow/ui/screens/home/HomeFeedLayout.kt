package io.github.aedev.flow.ui.screens.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.aedev.flow.data.local.HomeFeedColumns
import io.github.aedev.flow.data.local.VideoCardStyle
import io.github.aedev.flow.ui.components.FeedGridLayout
import io.github.aedev.flow.ui.components.feedGridLayoutFor
import io.github.aedev.flow.ui.components.shared.LocalDpadNavigation
import io.github.aedev.flow.ui.components.shared.card.LocalVideoCardPreferences

internal fun homeFeedGridLayoutFor(
    maxWidth: Dp,
    columnPreference: HomeFeedColumns = HomeFeedColumns.AUTO,
    tonal: Boolean = true,
    cardStyle: VideoCardStyle = VideoCardStyle.ROUNDED,
): FeedGridLayout {
    val compactTonal = tonal && maxWidth >= 320.dp && maxWidth < 600.dp
    val columns = if (compactTonal && columnPreference == HomeFeedColumns.AUTO) HomeFeedColumns.TWO else columnPreference
    val layout = feedGridLayoutFor(maxWidth, columns, cardStyle = cardStyle)
    if (!compactTonal || layout.columns != 2) return layout
    val inset = 6.dp
    return layout.copy(cardInset = inset, thumbnailWidth = layout.cardWidth - inset * 2)
}

@Composable
internal fun rememberHomeFeedGridLayout(
    maxWidth: Dp,
    columnPreference: HomeFeedColumns,
    tonal: Boolean,
): FeedGridLayout {
    val cardStyle = LocalVideoCardPreferences.current.cardStyle
    val useTonal = tonal && !LocalDpadNavigation.current
    return remember(maxWidth, columnPreference, useTonal, cardStyle) {
        homeFeedGridLayoutFor(maxWidth, columnPreference, useTonal, cardStyle)
    }
}
