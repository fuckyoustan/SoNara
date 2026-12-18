package io.github.aedev.flow.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.aedev.flow.data.profile.StoreScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.speedDialPinsDataStore: DataStore<Preferences> by
    safePreferencesDataStore(name = "speed_dial_pins", scope = StoreScope.PROFILE_LIBRARY)

internal val SpeedDialPinsJson =
    Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

/** A playlist pinned to the music home's speed dial, kept with what the tile needs to draw itself. */
@Serializable
data class PinnedPlaylist(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
)

/** The playlists pinned to the speed dial, in the order they were pinned. */
@Singleton
class SpeedDialPinsRepository
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val dataStore = context.applicationContext.speedDialPinsDataStore

        val pinned: Flow<List<PinnedPlaylist>> =
            dataStore.data
                .map { prefs -> parse(prefs[PINNED_KEY]) }
                .distinctUntilChanged()

        suspend fun isPinned(playlistId: String): Boolean = pinned.first().any { it.id == playlistId }

        /** Pins [playlist] at the end, or unpins it when already pinned. Returns whether it is pinned afterwards. */
        suspend fun toggle(playlist: PinnedPlaylist): Boolean {
            var pinnedAfter = false
            dataStore.edit { prefs ->
                val current = parse(prefs[PINNED_KEY])
                val next =
                    if (current.any { it.id == playlist.id }) {
                        current.filterNot { it.id == playlist.id }
                    } else if (current.size >= MAX_PINNED_PLAYLISTS) {
                        current
                    } else {
                        current + playlist
                    }
                pinnedAfter = next.any { it.id == playlist.id }
                prefs[PINNED_KEY] = SpeedDialPinsJson.encodeToString(next)
            }
            return pinnedAfter
        }

        private fun parse(json: String?): List<PinnedPlaylist> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching { SpeedDialPinsJson.decodeFromString<List<PinnedPlaylist>>(json) }.getOrDefault(emptyList())
        }

        companion object {
            /** Leaves room for the surprise tile at the end of the first page. */
            const val MAX_PINNED_PLAYLISTS = 26
            private val PINNED_KEY = stringPreferencesKey("pinned_playlists")
        }
    }
