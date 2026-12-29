package io.github.aedev.flow.data.local

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.data.music.model.MusicTrack
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.junit.Test

class SpeedDialPinsRepositoryTest {
    @Test
    fun decodesPlaylistJsonWrittenBeforePinsHadKinds() {
        val json =
            """[{"id":"playlist-1","title":"Favorites","subtitle":"12 tracks"}]"""

        val pins = SpeedDialPinsJson.decodeFromString<List<PinnedSpeedDialItem>>(json)

        assertThat(pins.single().kind).isEqualTo(SpeedDialPinKind.PLAYLIST)
        assertThat(pins.single().id).isEqualTo("playlist-1")
        assertThat(pins.single().track).isNull()
    }

    @Test
    fun roundTripsPinnedSongWithPlaybackMetadata() {
        val track = MusicTrack("song-1", "Song", "Artist", "thumb", 180)
        val pin =
            PinnedSpeedDialItem(
                id = track.videoId,
                title = track.title,
                subtitle = track.artist,
                thumbnailUrl = track.thumbnailUrl,
                kind = SpeedDialPinKind.SONG,
                track = track,
            )

        val encoded = SpeedDialPinsJson.encodeToString(listOf(pin))
        val decoded = SpeedDialPinsJson.decodeFromString<List<PinnedSpeedDialItem>>(encoded).single()

        assertThat(decoded).isEqualTo(pin)
        assertThat(decoded.track).isEqualTo(track)
        assertThat(decoded.identity).isEqualTo(SpeedDialPinIdentity(SpeedDialPinKind.SONG, track.videoId))
        assertThat(encoded).contains("\"id\"")
        assertThat(encoded).contains("\"title\"")
        assertThat(encoded).contains("\"kind\":\"SONG\"")
    }

    @Test
    fun pinsWithSameIdButDifferentKindsHaveDifferentIdentities() {
        val song = PinnedSpeedDialItem(id = "same", title = "Song", kind = SpeedDialPinKind.SONG)
        val album = PinnedSpeedDialItem(id = "same", title = "Album", kind = SpeedDialPinKind.ALBUM)

        assertThat(song.identity).isNotEqualTo(album.identity)
    }
}
