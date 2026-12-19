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
internal const val SPEED_DIAL_MAX_ENTRIES = 26

/** One tile of the speed dial. */
internal sealed interface SpeedDialCell {
    data class Song(
        val track: MusicTrack,
    ) : SpeedDialCell

    data class Pinned(
        val pin: SpeedDialPin,
    ) : SpeedDialCell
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
        }
    }

internal fun MusicTrack.toSpeedDialPin(): SpeedDialPin =
    SpeedDialPin(kind = SpeedDialPinKind.SONG, id = videoId, title = title, subtitle = artist, thumbnailUrl = thumbnailUrl)

internal fun SpeedDialPin.toTrack(): MusicTrack =
    MusicTrack(videoId = id, title = title, artist = subtitle, thumbnailUrl = thumbnailUrl.orEmpty(), duration = 0)

/** Where the dice sits among the slots: after the last entry, or at the end of the first page when entries overflow it. */
internal data class SpeedDialSlots(
    val surpriseIndex: Int,
    val totalSlots: Int,
    val pageCount: Int,
)

internal fun speedDialSlots(
    entryCount: Int,
    pageSize: Int,
): SpeedDialSlots {
    val totalSlots = entryCount + 1
    return SpeedDialSlots(
        surpriseIndex = entryCount.coerceAtMost(pageSize - 1),
        totalSlots = totalSlots,
        pageCount = (totalSlots + pageSize - 1) / pageSize,
    )
}

/** The entry a slot shows: slots after the dice are shifted back by one. */
internal fun speedDialEntryIndex(
    slot: Int,
    surpriseIndex: Int,
): Int = if (slot < surpriseIndex) slot else slot - 1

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
