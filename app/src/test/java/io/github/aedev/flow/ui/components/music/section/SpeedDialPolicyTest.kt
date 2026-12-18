package io.github.aedev.flow.ui.components.music.section

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.data.music.model.MusicTrack
import io.github.aedev.flow.data.music.model.SpeedDialPin
import io.github.aedev.flow.data.music.model.SpeedDialPinKind
import org.junit.Test

class SpeedDialPolicyTest {
    private fun pin(
        id: String,
        kind: SpeedDialPinKind = SpeedDialPinKind.PLAYLIST,
    ) = SpeedDialPin(kind = kind, id = id, title = "P$id")

    private fun song(id: String) = MusicTrack(videoId = id, title = "S$id", artist = "", thumbnailUrl = "", duration = 0)

    private fun songs(count: Int) = (1..count).map { song("s$it") }

    private fun ids(cells: List<SpeedDialCell>) =
        cells.map {
            when (it) {
                is SpeedDialCell.Song -> it.track.videoId
                is SpeedDialCell.Pinned -> it.pin.id
                SpeedDialCell.Shuffle -> "shuffle"
            }
        }

    @Test
    fun pinsOfEveryKindComeFirstInPinOrder() {
        val pins = listOf(pin("b"), pin("a", SpeedDialPinKind.ALBUM), pin("c", SpeedDialPinKind.SONG))
        assertThat(ids(speedDialEntries(pins, songs(2)))).containsExactly("b", "a", "c", "s1", "s2").inOrder()
    }

    @Test
    fun aPinnedSongIsNotListedAgainAmongTheRankedSongs() {
        val result = speedDialEntries(listOf(pin("s1", SpeedDialPinKind.SONG)), songs(2))
        assertThat(ids(result)).containsExactly("s1", "s2").inOrder()
    }

    @Test
    fun rankedSongsDedupe() {
        assertThat(ids(speedDialEntries(emptyList(), listOf(song("x"), song("x"), song("y"))))).containsExactly("x", "y").inOrder()
    }

    @Test
    fun entriesAreCappedAtSeventeen() {
        assertThat(speedDialEntries(emptyList(), songs(40))).hasSize(SPEED_DIAL_MAX_ENTRIES)
    }

    @Test
    fun songsOfTheDialCoverPinnedSongsAndRankedOnes() {
        val entries = speedDialEntries(listOf(pin("p"), pin("v1", SpeedDialPinKind.SONG)), songs(1))
        assertThat(speedDialSongs(entries).map { it.videoId }).containsExactly("v1", "s1").inOrder()
    }

    @Test
    fun noEntriesNoPages() {
        assertThat(speedDialPages(emptyList())).isEmpty()
    }

    @Test
    fun firstPageHoldsEightEntriesThenShuffle() {
        val pages = speedDialPages(speedDialEntries(emptyList(), songs(12)))
        assertThat(pages[0]).hasSize(SPEED_DIAL_PAGE_SIZE)
        assertThat(pages[0].last()).isEqualTo(SpeedDialCell.Shuffle)
        assertThat(ids(pages[0]).dropLast(1)).containsExactlyElementsIn((1..8).map { "s$it" }).inOrder()
    }

    @Test
    fun fewEntriesPutShuffleAfterTheLastEntry() {
        val pages = speedDialPages(speedDialEntries(emptyList(), songs(3)))
        assertThat(pages).hasSize(1)
        assertThat(ids(pages[0])).containsExactly("s1", "s2", "s3", "shuffle").inOrder()
    }

    @Test
    fun secondPageHoldsTheNextNine() {
        val pages = speedDialPages(speedDialEntries(emptyList(), songs(17)))
        assertThat(pages).hasSize(2)
        assertThat(ids(pages[1])).containsExactlyElementsIn((9..17).map { "s$it" }).inOrder()
    }

    @Test
    fun toggleAddsThenRemoves() {
        val added = togglePin(listOf(pin("a")), pin("b")) as PinResult.Changed
        assertThat(added.pins.map { it.id }).containsExactly("a", "b").inOrder()
        val removed = togglePin(added.pins, pin("a")) as PinResult.Changed
        assertThat(removed.pins.map { it.id }).containsExactly("b")
    }

    @Test
    fun sameIdOfAnotherKindIsAnotherPin() {
        val added = togglePin(listOf(pin("x")), pin("x", SpeedDialPinKind.ALBUM)) as PinResult.Changed
        assertThat(added.pins).hasSize(2)
    }

    @Test
    fun ninthPinIsRejected() {
        val full = (1..SPEED_DIAL_MAX_PINS).map { pin("p$it") }
        assertThat(togglePin(full, pin("extra"))).isEqualTo(PinResult.Full)
        assertThat(togglePin(full, pin("p1"))).isInstanceOf(PinResult.Changed::class.java)
    }
}
