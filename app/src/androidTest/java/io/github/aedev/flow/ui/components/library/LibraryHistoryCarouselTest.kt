package io.github.aedev.flow.ui.components.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import io.github.aedev.flow.data.music.model.MusicTrack
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LibraryHistoryCarouselTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun swipingToTheLastAlbumOpensItWithTheHistoryQueue() {
        val tracks = List(5) { MusicTrack("id$it", "Album $it", "Artist", "", 180) }
        var played: MusicTrack? = null
        var queue: List<MusicTrack> = emptyList()
        var historyOpened = false
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(320.dp)) {
                    LibraryMediaShelf(
                        title = "History",
                        icon = Icons.Outlined.History,
                        items = (tracks + tracks.last()).map { LibraryMediaItem.MusicItem(it) },
                        sourceName = "History",
                        onTitleClick = { historyOpened = true },
                        onVideoClick = { error("Unexpected video") },
                        onMusicClick = { track, items, _ ->
                            played = track
                            queue = items
                        },
                        onDownloadedVideoClick = { _, _ -> },
                        onDownloadedMusicClick = { _, _ -> },
                        carousel = true,
                    )
                }
            }
        }

        compose.onNodeWithText("Album 0").assertIsDisplayed()
        repeat(4) {
            compose.onNode(hasScrollAction()).performTouchInput { swipeLeft() }
            compose.waitForIdle()
        }
        compose.onNodeWithText("Album 4").assertIsDisplayed().performClick()
        compose.onNodeWithText("History").performClick()
        compose.runOnIdle {
            assertEquals(tracks.last(), played)
            assertEquals(tracks, queue)
            assertEquals(true, historyOpened)
        }
    }
}
