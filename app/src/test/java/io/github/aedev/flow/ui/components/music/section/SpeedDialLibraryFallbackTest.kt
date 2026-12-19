package io.github.aedev.flow.ui.components.music.section

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.data.music.model.MusicPlaylist
import org.junit.Test

class SpeedDialLibraryFallbackTest {
    private fun playlist(id: String) = MusicPlaylist(id = id, title = "T$id", thumbnailUrl = "u$id")

    @Test
    fun `liked music leads and carries the supplied title`() {
        val tiles = speedDialLibraryFallback(playlist("LM"), listOf(playlist("a")), emptySet(), likedTitle = "Liked")
        assertThat(tiles.map { it.id }).containsExactly("LM", "a").inOrder()
        assertThat(tiles.first().title).isEqualTo("Liked")
    }

    @Test
    fun `the fallback is capped`() {
        val tiles = speedDialLibraryFallback(null, (1..20).map { playlist("p$it") }, emptySet(), likedTitle = "Liked")
        assertThat(tiles).hasSize(SPEED_DIAL_FALLBACK_LIMIT)
    }

    @Test
    fun `no playlists give no tiles`() {
        assertThat(speedDialLibraryFallback(null, emptyList(), emptySet(), likedTitle = "Liked")).isEmpty()
    }

    @Test
    fun `a blank cover becomes null`() {
        val blank = MusicPlaylist(id = "x", title = "X", thumbnailUrl = "")
        assertThat(speedDialLibraryFallback(null, listOf(blank), emptySet(), likedTitle = "Liked").single().thumbnailUrl).isNull()
    }
}
