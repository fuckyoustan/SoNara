/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/Flow-Tube/Flow).
 */

package io.github.aedev.flow.data.music.model

import kotlinx.serialization.Serializable

@Serializable
enum class SpeedDialPinKind { SONG, ALBUM, PLAYLIST }

/**
 * One item pinned to the music speed dial. The pin keeps the title and artwork it was pinned with, so its tile
 * draws without the item being in the library or fetched again.
 */
@Serializable
data class SpeedDialPin(
    val kind: SpeedDialPinKind,
    val id: String,
    val title: String,
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
)
