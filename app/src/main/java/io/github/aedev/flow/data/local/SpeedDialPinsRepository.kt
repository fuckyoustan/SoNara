package io.github.aedev.flow.data.local

import io.github.aedev.flow.data.music.model.MusicTrack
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

internal val SpeedDialPinsJson =
    Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

enum class SpeedDialPinKind {
    SONG,
    ALBUM,
    PLAYLIST,
}

data class SpeedDialPinIdentity(
    val kind: SpeedDialPinKind,
    val id: String,
)

/** A pinned music item, with full song data so its tile can play while recommendations are unavailable. */
@Serializable
data class PinnedSpeedDialItem(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
    val kind: SpeedDialPinKind = SpeedDialPinKind.PLAYLIST,
    val track: MusicTrack? = null,
) {
    val identity: SpeedDialPinIdentity get() = SpeedDialPinIdentity(kind, id)
}

/** The songs, albums and playlists pinned to the speed dial, in the order they were pinned. */
@Singleton
class SpeedDialPinsRepository
    @Inject
    constructor(
        private val preferences: PlayerPreferences,
    ) {
        val pinned: Flow<List<PinnedSpeedDialItem>> =
            preferences.speedDialPinsJson
                .map(::parse)
                .distinctUntilChanged()

        suspend fun isPinned(identity: SpeedDialPinIdentity): Boolean = pinned.first().any { it.identity == identity }

        /** Pins [item] at the end, or unpins it when already pinned. Returns whether it is pinned afterwards, or null when full. */
        suspend fun toggle(item: PinnedSpeedDialItem): Boolean? {
            var pinnedAfter: Boolean? = null
            preferences.editSpeedDialPins { stored ->
                val current = parse(stored)
                val wasPinned = current.any { it.identity == item.identity }
                val next =
                    when {
                        wasPinned -> current.filterNot { it.identity == item.identity }
                        current.size >= MAX_PINNED_ITEMS -> current
                        else -> current + item
                    }
                pinnedAfter = if (!wasPinned && next.size == current.size) null else !wasPinned
                SpeedDialPinsJson.encodeToString(next)
            }
            return pinnedAfter
        }

        private fun parse(json: String?): List<PinnedSpeedDialItem> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching { SpeedDialPinsJson.decodeFromString<List<PinnedSpeedDialItem>>(json) }.getOrDefault(emptyList())
        }

        companion object {
            /** Leaves room for the surprise tile at the end of the first page. */
            const val MAX_PINNED_ITEMS = 26
        }
    }
