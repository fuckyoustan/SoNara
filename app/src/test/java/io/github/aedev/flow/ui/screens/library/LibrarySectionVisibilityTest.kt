package io.github.aedev.flow.ui.screens.library

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.ui.components.library.LibrarySection
import org.junit.Test

class LibrarySectionVisibilityTest {
    @Test
    fun `history is separate from ordered shortcuts and favorites`() {
        val groups = libraryGroups(visibleContentSections(emptySet(), separatePlaylistKinds = false, shortsEnabled = true))
        assertThat(groups.showHistory).isTrue()
        assertThat(groups.shortcuts)
            .containsExactly(LibrarySection.PLAYLISTS, LibrarySection.WATCH_LATER, LibrarySection.DOWNLOADS, LibrarySection.SAVED_SHORTS)
            .inOrder()
        assertThat(groups.favorites).containsExactly(LibrarySection.LIKED_VIDEOS, LibrarySection.LIKED_MUSIC).inOrder()
    }

    @Test
    fun `hidden history and disabled shorts stay out of split playlist groups`() {
        val hidden = setOf(LibrarySection.HISTORY, LibrarySection.LIKED_MUSIC, LibrarySection.WATCH_LATER)
        val groups = libraryGroups(visibleContentSections(hidden, separatePlaylistKinds = true, shortsEnabled = false))
        assertThat(groups.showHistory).isFalse()
        assertThat(groups.shortcuts)
            .containsExactly(LibrarySection.VIDEO_PLAYLISTS, LibrarySection.MUSIC_PLAYLISTS, LibrarySection.DOWNLOADS)
            .inOrder()
        assertThat(groups.favorites).containsExactly(LibrarySection.LIKED_VIDEOS)
    }

    @Test
    fun `overview merges split playlist kinds into four shortcuts`() {
        val sections = visibleContentSections(emptySet(), separatePlaylistKinds = true, shortsEnabled = true)
        assertThat(libraryGroups(mergePlaylistKinds(sections)).shortcuts)
            .containsExactly(LibrarySection.PLAYLISTS, LibrarySection.WATCH_LATER, LibrarySection.DOWNLOADS, LibrarySection.SAVED_SHORTS)
            .inOrder()
    }

    @Test
    fun `nothing hidden shows every content section in order`() {
        assertThat(visibleContentSections(emptySet(), separatePlaylistKinds = false, shortsEnabled = true))
            .containsExactly(
                LibrarySection.HISTORY,
                LibrarySection.PLAYLISTS,
                LibrarySection.WATCH_LATER,
                LibrarySection.LIKED_VIDEOS,
                LibrarySection.LIKED_MUSIC,
                LibrarySection.DOWNLOADS,
                LibrarySection.SAVED_SHORTS,
            ).inOrder()
    }

    @Test
    fun `a hidden section is left out`() {
        assertThat(visibleContentSections(setOf(LibrarySection.LIKED_VIDEOS), separatePlaylistKinds = false, shortsEnabled = true))
            .doesNotContain(LibrarySection.LIKED_VIDEOS)
    }

    @Test
    fun `separate playlist kinds replace the combined section and hide independently`() {
        val visible =
            visibleContentSections(setOf(LibrarySection.MUSIC_PLAYLISTS), separatePlaylistKinds = true, shortsEnabled = true)

        assertThat(visible).contains(LibrarySection.VIDEO_PLAYLISTS)
        assertThat(visible).containsNoneOf(LibrarySection.PLAYLISTS, LibrarySection.MUSIC_PLAYLISTS)
    }

    @Test
    fun `saved shorts follows the shorts content switch`() {
        assertThat(visibleContentSections(emptySet(), separatePlaylistKinds = false, shortsEnabled = false))
            .doesNotContain(LibrarySection.SAVED_SHORTS)
    }

    @Test
    fun `notes follows the notes switch and every settings row can be hidden`() {
        assertThat(visibleSettingsSections(emptySet(), notesEnabled = false))
            .containsExactly(LibrarySection.LOCAL_MEDIA, LibrarySection.SETTINGS)
            .inOrder()
        assertThat(visibleSettingsSections(LibrarySection.settingsAndData.toSet(), notesEnabled = true)).isEmpty()
    }

    @Test
    fun `stored names that no longer exist are ignored`() {
        assertThat(LibrarySection.fromStored(setOf("LIKED_VIDEOS", "GONE"))).containsExactly(LibrarySection.LIKED_VIDEOS)
    }
}
