package io.github.aedev.flow.ui.screens.library

import io.github.aedev.flow.ui.components.library.LibrarySection

internal data class LibraryGroups(
    val showHistory: Boolean,
    val shortcuts: List<LibrarySection>,
    val favorites: List<LibrarySection>,
)

internal fun libraryGroups(sections: List<LibrarySection>): LibraryGroups {
    val (favorites, shortcuts) =
        sections.filterNot { it == LibrarySection.HISTORY }.partition {
            it == LibrarySection.LIKED_VIDEOS || it == LibrarySection.LIKED_MUSIC
        }
    return LibraryGroups(LibrarySection.HISTORY in sections, shortcuts, favorites)
}

/** The overview has a single playlists shortcut, kept while either playlist kind is visible. */
internal fun mergePlaylistKinds(sections: List<LibrarySection>): List<LibrarySection> =
    sections
        .map {
            if (it == LibrarySection.VIDEO_PLAYLISTS || it == LibrarySection.MUSIC_PLAYLISTS) LibrarySection.PLAYLISTS else it
        }.distinct()

/** Saved Shorts goes with the Shorts content switch as well as its own. */
internal fun visibleContentSections(
    hidden: Set<LibrarySection>,
    separatePlaylistKinds: Boolean,
    shortsEnabled: Boolean,
): List<LibrarySection> =
    LibrarySection
        .content(separatePlaylistKinds)
        .filter { it !in hidden && (shortsEnabled || it != LibrarySection.SAVED_SHORTS) }

/** Notes goes with the notes switch in Content settings as well as its own. */
internal fun visibleSettingsSections(
    hidden: Set<LibrarySection>,
    notesEnabled: Boolean,
): List<LibrarySection> = LibrarySection.settingsAndData.filter { it !in hidden && (notesEnabled || it != LibrarySection.NOTES) }
