package io.github.aedev.flow.ui.screens.home

import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.data.local.HomeFeedColumns
import io.github.aedev.flow.ui.components.feedGridLayoutFor
import org.junit.Test

class HomeFeedLayoutTest {
    @Test
    fun automaticPhoneGridHasRoomForThreeIndependentActions() {
        for (width in listOf(320, 360, 390, 599)) {
            val layout = homeFeedGridLayoutFor(width.dp)
            assertThat(layout.columns).isEqualTo(2)
            assertThat(layout.thumbnailWidth).isAtLeast(148.dp)
            assertThat(layout.cardInset * 2).isEqualTo(12.dp)
        }
    }

    @Test
    fun veryNarrowWindowsRetainOneUsableColumn() {
        assertThat(homeFeedGridLayoutFor(288.dp).columns).isEqualTo(1)
    }

    @Test
    fun pinnedColumnsAreNotReplacedByTheAutomaticChoice() {
        for (preference in listOf(HomeFeedColumns.ONE, HomeFeedColumns.TWO, HomeFeedColumns.THREE)) {
            assertThat(homeFeedGridLayoutFor(390.dp, preference).columns).isEqualTo(preference.fixedCount)
        }
        assertThat(homeFeedGridLayoutFor(390.dp, HomeFeedColumns.THREE).dense).isTrue()
    }

    @Test
    fun listAndDpadKeepTheSharedFeedGeometry() {
        val shared = feedGridLayoutFor(390.dp)
        assertThat(homeFeedGridLayoutFor(390.dp, tonal = false)).isEqualTo(shared)
        val wide = feedGridLayoutFor(840.dp)
        assertThat(homeFeedGridLayoutFor(840.dp)).isEqualTo(wide)
    }
}
