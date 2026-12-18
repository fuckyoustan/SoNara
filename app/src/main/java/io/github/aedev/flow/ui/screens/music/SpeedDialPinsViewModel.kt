/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/Flow-Tube/Flow).
 */

package io.github.aedev.flow.ui.screens.music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.aedev.flow.R
import io.github.aedev.flow.data.local.PlayerPreferences
import io.github.aedev.flow.data.music.model.SpeedDialPin
import io.github.aedev.flow.ui.components.music.section.PinResult
import io.github.aedev.flow.ui.components.music.section.togglePin
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the song, album and playlist menus share to pin an item to the music speed dial or take it off. */
@HiltViewModel
class SpeedDialPinsViewModel
    @Inject
    constructor(
        private val preferences: PlayerPreferences,
    ) : ViewModel() {
        val pins: StateFlow<List<SpeedDialPin>> =
            preferences.speedDialPins.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

        fun toggle(
            pin: SpeedDialPin,
            announce: (Int) -> Unit,
        ) {
            viewModelScope.launch {
                when (val result = togglePin(preferences.speedDialPins.first(), pin)) {
                    is PinResult.Changed -> preferences.setSpeedDialPins(result.pins)
                    PinResult.Full -> announce(R.string.speed_dial_pins_full)
                }
            }
        }
    }
