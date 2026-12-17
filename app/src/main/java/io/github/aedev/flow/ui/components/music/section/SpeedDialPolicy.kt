/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/Flow-Tube/Flow).
 */

package io.github.aedev.flow.ui.components.music.section

import io.github.aedev.flow.data.music.model.MusicPlaylist
import io.github.aedev.flow.data.music.model.MusicTrack

internal const val SPEED_DIAL_MAX_PINS = 8
internal const val SPEED_DIAL_PAGE_SIZE = 9
internal const val SPEED_DIAL_MAX_ENTRIES = 17

/** One tile of the speed dial. */
internal sealed interface SpeedDialCell {
    data class Song(
        val track: MusicTrack,
    ) : SpeedDialCell

    data class Playlist(
        val playlist: MusicPlaylist,
        val pinned: Boolean,
    ) : SpeedDialCell

    data object Shuffle : SpeedDialCell
}

internal sealed interface PinResult {
    data class Changed(
        val ids: List<String>,
    ) : PinResult

    data object Full : PinResult
}

/** Pinned playlists first in pin order (pins whose playlist left the library are skipped), then the ranked songs. */
internal fun speedDialEntries(
    pinnedIds: List<String>,
    library: List<MusicPlaylist>,
    songs: List<MusicTrack>,
): List<SpeedDialCell> {
    val byId = library.associateBy { it.id }
    val pins = pinnedIds.distinct().mapNotNull { byId[it] }.map { SpeedDialCell.Playlist(it, pinned = true) }
    val ranked = songs.distinctBy { it.videoId }.map { SpeedDialCell.Song(it) }
    return (pins + ranked).take(SPEED_DIAL_MAX_ENTRIES)
}

/** Page one ends with the shuffle tile; page two takes what is left. */
internal fun speedDialPages(entries: List<SpeedDialCell>): List<List<SpeedDialCell>> {
    if (entries.isEmpty()) return emptyList()
    val firstSize = SPEED_DIAL_PAGE_SIZE - 1
    val pages = mutableListOf(entries.take(firstSize) + SpeedDialCell.Shuffle)
    val rest = entries.drop(firstSize)
    if (rest.isNotEmpty()) pages += rest.take(SPEED_DIAL_PAGE_SIZE)
    return pages
}

internal fun togglePin(
    pinned: List<String>,
    id: String,
): PinResult =
    when {
        id in pinned -> PinResult.Changed(pinned - id)
        pinned.size >= SPEED_DIAL_MAX_PINS -> PinResult.Full
        else -> PinResult.Changed(pinned + id)
    }
