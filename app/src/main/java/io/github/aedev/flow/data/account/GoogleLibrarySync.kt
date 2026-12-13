package io.github.aedev.flow.data.account

import android.util.Log
import io.github.aedev.flow.data.local.PlaylistRepository
import io.github.aedev.flow.data.repository.YouTubePlaylistRepository
import io.github.aedev.flow.innertube.YouTube
import io.github.aedev.flow.innertube.models.PlaylistItem
import io.github.aedev.flow.ui.screens.music.convertSongToMusicTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton
import io.github.aedev.flow.data.music.PlaylistRepository as MusicPlaylistRepository

/** What one sync brought in. */
data class GoogleSyncReport(
    val playlists: Int = 0,
    val likedSongs: Int = 0,
    val watchLater: Int = 0,
    val failed: Boolean = false,
)

/**
 * Copies the signed-in account's library into the app: its playlists (YouTube and YouTube Music share
 * one list), its liked songs and Watch later. Playlists are saved by reference, so they open with the
 * account's cookies and always show what the account holds now; sync only adds what is missing.
 */
@Singleton
class GoogleLibrarySync
    @Inject
    constructor(
        private val playlists: PlaylistRepository,
        private val musicPlaylists: MusicPlaylistRepository,
        private val remotePlaylists: YouTubePlaylistRepository,
    ) {
        private val lock = Mutex()
        private val _syncing = MutableStateFlow(false)
        val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

        suspend fun sync(): GoogleSyncReport =
            lock.withLock {
                _syncing.value = true
                try {
                    var failed = false
                    val playlistCount = step { syncPlaylists() }.also { if (it == null) failed = true } ?: 0
                    val liked = step { syncLikedSongs() }.also { if (it == null) failed = true } ?: 0
                    val later = step { syncWatchLater() }.also { if (it == null) failed = true } ?: 0
                    GoogleSyncReport(playlistCount, liked, later, failed)
                } finally {
                    _syncing.value = false
                }
            }

        /** A step that fails leaves the others running: the account may refuse one list and serve the rest. */
        private suspend fun step(block: suspend () -> Int): Int? =
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Sync step failed: ${e.message}")
                null
            }

        private suspend fun syncPlaylists(): Int {
            val found = mutableListOf<PlaylistItem>()
            var page = YouTube.library(LIBRARY_PLAYLISTS).getOrThrow()
            found += page.items.filterIsInstance<PlaylistItem>()
            var token = page.continuation
            var pages = 0
            while (token != null && pages++ < MAX_LIBRARY_PAGES) {
                val next = YouTube.libraryContinuation(token).getOrThrow()
                found += next.items.filterIsInstance<PlaylistItem>()
                token = next.continuation
            }
            var added = 0
            for (item in found.distinctBy { it.id }) {
                if (item.id in BUILT_IN_LISTS || playlists.isExternalPlaylistSaved(item.id)) continue
                playlists.saveExternalMusicPlaylist(item.id, item.title, "", item.thumbnail.orEmpty())
                added++
            }
            return added
        }

        private suspend fun syncLikedSongs(): Int {
            val known = musicPlaylists.favorites.first().mapTo(HashSet()) { it.videoId }
            val first = YouTube.playlist(LIKED_MUSIC).getOrThrow()
            val songs = first.songs.toMutableList()
            var token = first.songsContinuation ?: first.continuation
            var pages = 0
            while (token != null && songs.size < MAX_LIKED_SONGS && pages++ < MAX_LIBRARY_PAGES) {
                val next = YouTube.playlistContinuation(token).getOrThrow()
                songs += next.songs
                token = next.continuation
            }
            // The account lists newest first; favorites also put the newest on top, so add oldest first.
            var added = 0
            for (song in songs.asReversed()) {
                if (song.id in known) continue
                musicPlaylists.addToFavorites(convertSongToMusicTrack(song))
                added++
            }
            return added
        }

        private suspend fun syncWatchLater(): Int {
            val page = remotePlaylists.complete(WATCH_LATER) ?: return 0
            return playlists.importIntoFixedList(PlaylistRepository.WATCH_LATER_ID, page.videos)
        }

        private companion object {
            const val TAG = "GoogleLibrarySync"
            const val LIBRARY_PLAYLISTS = "FEmusic_liked_playlists"
            const val LIKED_MUSIC = "LM"
            const val WATCH_LATER = "WL"
            const val MAX_LIBRARY_PAGES = 20
            const val MAX_LIKED_SONGS = 1_000

            /** Lists the account has but the app builds itself from its own stores. */
            val BUILT_IN_LISTS = setOf("LM", "WL", "LL", "SE", "RDPN")
        }
    }
