/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/Flow-Tube/Flow).
 */

package io.github.aedev.flow.ui.components.music.section

import io.github.aedev.flow.data.music.model.MusicTrack
import io.github.aedev.flow.data.music.model.SpeedDialPin
import io.github.aedev.flow.data.music.model.SpeedDialPinKind

internal const val SPEED_DIAL_MAX_PINS = 8
internal const val SPEED_DIAL_PAGE_SIZE = 9
internal const val SPEED_DIAL_MAX_ENTRIES = 17

/** One tile of the speed dial. */
internal sealed interface SpeedDialCell {
    data class Song(
        val track: MusicTrack,
    ) : SpeedDialCell

    data class Pinned(
        val pin: SpeedDialPin,
    ) : SpeedDialCell

    data object Shuffle : SpeedDialCell
}

internal sealed interface PinResult {
    data class Changed(
        val pins: List<SpeedDialPin>,
    ) : PinResult

    data object Full : PinResult
}

/** Pins first in pin order, then the ranked songs that are not already pinned. */
internal fun speedDialEntries(
    pins: List<SpeedDialPin>,
    songs: List<MusicTrack>,
): List<SpeedDialCell> {
    val pinned = pins.distinctBy { it.kind to it.id }
    val pinnedSongIds = pinned.filter { it.kind == SpeedDialPinKind.SONG }.map { it.id }.toSet()
    val ranked = songs.distinctBy { it.videoId }.filter { it.videoId !in pinnedSongIds }
    return (pinned.map { SpeedDialCell.Pinned(it) } + ranked.map { SpeedDialCell.Song(it) }).take(SPEED_DIAL_MAX_ENTRIES)
}

/** The tracks a tap on a song tile queues and the dice shuffles: pinned songs, then the ranked ones. */
internal fun speedDialSongs(entries: List<SpeedDialCell>): List<MusicTrack> =
    entries.mapNotNull {
        when (it) {
            is SpeedDialCell.Song -> it.track
            is SpeedDialCell.Pinned -> it.pin.takeIf { pin -> pin.kind == SpeedDialPinKind.SONG }?.toTrack()
            SpeedDialCell.Shuffle -> null
        }
    }

internal fun MusicTrack.toSpeedDialPin(): SpeedDialPin =
    SpeedDialPin(kind = SpeedDialPinKind.SONG, id = videoId, title = title, subtitle = artist, thumbnailUrl = thumbnailUrl)

internal fun SpeedDialPin.toTrack(): MusicTrack =
    MusicTrack(videoId = id, title = title, artist = subtitle, thumbnailUrl = thumbnailUrl.orEmpty(), duration = 0)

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
    pinned: List<SpeedDialPin>,
    pin: SpeedDialPin,
): PinResult =
    when {
        pinned.any { it.isSame(pin) } -> PinResult.Changed(pinned.filterNot { it.isSame(pin) })
        pinned.size >= SPEED_DIAL_MAX_PINS -> PinResult.Full
        else -> PinResult.Changed(pinned + pin)
    }

internal fun SpeedDialPin.isSame(other: SpeedDialPin): Boolean = kind == other.kind && id == other.id
