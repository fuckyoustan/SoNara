package io.github.aedev.flow.data.local

import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.junit.Test

class SpeedDialPinsRepositoryTest {
    @Test
    fun decodesPlaylistJsonWrittenByGson() {
        val json =
            """[{"id":"playlist-1","title":"Favorites","subtitle":"12 tracks"}]"""

        val playlists = SpeedDialPinsJson.decodeFromString<List<PinnedPlaylist>>(json)

        assertThat(playlists).containsExactly(PinnedPlaylist("playlist-1", "Favorites", "12 tracks", null))
    }

    @Test
    fun roundTripsPinnedPlaylistWithGsonCompatibleFields() {
        val playlist = PinnedPlaylist("playlist-1", "Favorites")

        val encoded = SpeedDialPinsJson.encodeToString(listOf(playlist))

        assertThat(SpeedDialPinsJson.decodeFromString<List<PinnedPlaylist>>(encoded)).containsExactly(playlist)
        assertThat(encoded).contains("\"id\"")
        assertThat(encoded).contains("\"title\"")
        assertThat(encoded).contains("\"subtitle\"")
        assertThat(encoded).doesNotContain("thumbnailUrl")
    }
}
