package io.github.aedev.flow.ui.components.music.section

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.data.music.model.MusicPlaylist
import io.github.aedev.flow.data.music.model.MusicTrack
import org.junit.Test

class SpeedDialPolicyTest {
    private fun playlist(id: String) = MusicPlaylist(id = id, title = "P$id", thumbnailUrl = "")

    private fun song(id: String) = MusicTrack(videoId = id, title = "S$id", artist = "", thumbnailUrl = "", duration = 0)

    private fun songs(count: Int) = (1..count).map { song("s$it") }

    private fun ids(cells: List<SpeedDialCell>) =
        cells.map {
            when (it) {
                is SpeedDialCell.Song -> it.track.videoId
                is SpeedDialCell.Playlist -> it.playlist.id
                SpeedDialCell.Shuffle -> "shuffle"
            }
        }

    @Test
    fun pinnedComeFirstInPinOrder() {
        val result = speedDialEntries(listOf("b", "a"), listOf(playlist("a"), playlist("b")), songs(2))
        assertThat(ids(result)).containsExactly("b", "a", "s1", "s2").inOrder()
        assertThat((result.first() as SpeedDialCell.Playlist).pinned).isTrue()
    }

    @Test
    fun unresolvedPinsAreDropped() {
        val result = speedDialEntries(listOf("gone", "a"), listOf(playlist("a")), songs(1))
        assertThat(ids(result)).containsExactly("a", "s1").inOrder()
    }

    @Test
    fun songsFillAfterPinsAndDedupe() {
        val result = speedDialEntries(listOf("a"), listOf(playlist("a")), listOf(song("x"), song("x"), song("y")))
        assertThat(ids(result)).containsExactly("a", "x", "y").inOrder()
    }

    @Test
    fun entriesAreCappedAtSeventeen() {
        assertThat(speedDialEntries(emptyList(), emptyList(), songs(40))).hasSize(SPEED_DIAL_MAX_ENTRIES)
    }

    @Test
    fun noEntriesNoPages() {
        assertThat(speedDialPages(emptyList())).isEmpty()
    }

    @Test
    fun firstPageHoldsEightEntriesThenShuffle() {
        val pages = speedDialPages(speedDialEntries(emptyList(), emptyList(), songs(12)))
        assertThat(pages[0]).hasSize(SPEED_DIAL_PAGE_SIZE)
        assertThat(pages[0].last()).isEqualTo(SpeedDialCell.Shuffle)
        assertThat(ids(pages[0]).dropLast(1)).containsExactlyElementsIn((1..8).map { "s$it" }).inOrder()
    }

    @Test
    fun fewEntriesPutShuffleAfterTheLastEntry() {
        val pages = speedDialPages(speedDialEntries(emptyList(), emptyList(), songs(3)))
        assertThat(pages).hasSize(1)
        assertThat(ids(pages[0])).containsExactly("s1", "s2", "s3", "shuffle").inOrder()
    }

    @Test
    fun secondPageHoldsTheNextNine() {
        val pages = speedDialPages(speedDialEntries(emptyList(), emptyList(), songs(17)))
        assertThat(pages).hasSize(2)
        assertThat(ids(pages[1])).containsExactlyElementsIn((9..17).map { "s$it" }).inOrder()
    }

    @Test
    fun toggleAddsThenRemoves() {
        val added = togglePin(listOf("a"), "b") as PinResult.Changed
        assertThat(added.ids).containsExactly("a", "b").inOrder()
        val removed = togglePin(added.ids, "a") as PinResult.Changed
        assertThat(removed.ids).containsExactly("b")
    }

    @Test
    fun ninthPinIsRejected() {
        val full = (1..SPEED_DIAL_MAX_PINS).map { "p$it" }
        assertThat(togglePin(full, "extra")).isEqualTo(PinResult.Full)
        assertThat(togglePin(full, "p1")).isInstanceOf(PinResult.Changed::class.java)
    }
}
