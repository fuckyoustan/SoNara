package io.github.aedev.flow.data.account

import android.util.Log
import io.github.aedev.flow.data.local.ChannelSubscription
import io.github.aedev.flow.data.local.LikedVideoInfo
import io.github.aedev.flow.data.local.LikedVideosRepository
import io.github.aedev.flow.data.local.PlaylistRepository
import io.github.aedev.flow.data.local.SubscriptionRepository
import io.github.aedev.flow.data.local.VideoHistoryEntry
import io.github.aedev.flow.data.local.ViewHistory
import io.github.aedev.flow.data.model.Channel
import io.github.aedev.flow.data.model.Playlist
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.data.newmusic.InnertubeMusicService
import io.github.aedev.flow.data.repository.YouTubePlaylistRepository
import io.github.aedev.flow.innertube.YouTube
import io.github.aedev.flow.innertube.models.PlaylistItem
import io.github.aedev.flow.ui.screens.music.collection.toStoredVideo
import io.github.aedev.flow.ui.screens.music.convertSongToMusicTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import io.github.aedev.flow.data.music.PlaylistRepository as MusicPlaylistRepository

/** What one sync brought in. */
data class GoogleSyncReport(
    val playlists: Int = 0,
    val likedSongs: Int = 0,
    val watchLater: Int = 0,
    val history: Int = 0,
    val subscriptions: Int = 0,
    val failed: Boolean = false,
)

/**
 * Copies the signed-in account's library into the app: its playlists (YouTube and YouTube Music share
 * one list), its liked songs and videos and Watch later. Playlists are saved by reference, so they open with the
 * account's cookies and always show what the account holds now; sync only adds what is missing.
 */
@Singleton
class GoogleLibrarySync
    @Inject
    constructor(
        private val playlists: PlaylistRepository,
        private val musicPlaylists: MusicPlaylistRepository,
        private val remotePlaylists: YouTubePlaylistRepository,
        private val viewHistory: ViewHistory,
        private val subscriptions: SubscriptionRepository,
        private val pendingEngagement: GooglePendingEngagementStore,
        private val likedVideos: LikedVideosRepository,
    ) {
        private val lock = Mutex()
        private val _syncing = MutableStateFlow(false)
        val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

        // Parsing a few hundred history rows on the caller's Main thread froze scrolling, so it runs off it.
        suspend fun sync(): GoogleSyncReport = withContext(Dispatchers.Default) { syncLocked() }

        private var filledThisProcess = false

        /**
         * Stores the songs of saved playlists that were never opened, so the library counts them
         * without a tap on the sync button. Once per app start, and only for a signed-in account.
         */
        suspend fun fillEmptyPlaylists() {
            if (filledThisProcess || !YouTube.useLoginForBrowse) return
            filledThisProcess = true
            withContext(Dispatchers.Default) { lock.withLock { step { syncPlaylists() } } }
        }

        private suspend fun syncLocked(): GoogleSyncReport =
            lock.withLock {
                _syncing.value = true
                try {
                    // The lists are independent requests, so they load side by side instead of one after another.
                    val results =
                        coroutineScope {
                            listOf(
                                async { step { syncPlaylists() } },
                                async { step { syncLikedSongs() } },
                                async { step { syncWatchLater() } },
                                async { step { historyLock.withLock { syncHistory(MAX_LIBRARY_PAGES) } } },
                                async { step { syncSubscriptions() } },
                            ).awaitAll()
                        }
                    // After the liked songs are in, so they can be told apart from liked videos.
                    val likedVideoCount = step { syncLikedVideos() }
                    val failed = results.any { it == null } || likedVideoCount == null
                    val (playlistCount, liked, later, history, subs) = results.map { it ?: 0 }
                    GoogleSyncReport(playlistCount, liked, later, history, subs, failed)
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
            val toFill = mutableListOf<String>()
            for (item in found.distinctBy { it.id }) {
                if (item.id in BUILT_IN_LISTS) continue
                // Without its videos stored the library lists the playlist as empty until it is opened once,
                // so a playlist saved earlier but never filled is filled now too.
                if (playlists.isExternalPlaylistSaved(item.id)) {
                    if (toFill.size < MAX_FILLED_PLAYLISTS && playlists.getPlaylistVideoIds(item.id).isEmpty()) toFill += item.id
                    continue
                }
                playlists.saveExternalMusicPlaylist(item.id, item.title, "", item.thumbnail.orEmpty())
                added++
                if (toFill.size < MAX_FILLED_PLAYLISTS) toFill += item.id
            }
            // The YouTube Music library leaves out playlists without music, so the site's own list adds those.
            val videoIds = mutableSetOf<String>()
            val musicIds = found.mapTo(HashSet()) { it.id }
            step {
                for (item in accountPlaylists()) {
                    if (item.id in musicIds || item.id in BUILT_IN_LISTS || item.id.startsWith(MIX_PREFIX)) continue
                    videoIds += item.id
                    val saved = playlists.isExternalPlaylistSaved(item.id)
                    if (!saved) {
                        playlists.saveExternalVideoPlaylist(item.id, item.name, "", item.thumbnailUrl)
                        added++
                    }
                    if (toFill.size < MAX_FILLED_PLAYLISTS && (!saved || playlists.getPlaylistVideoIds(item.id).isEmpty())) {
                        toFill += item.id
                    }
                }
                videoIds.size
            }
            val gate = Semaphore(FILL_PARALLELISM)
            coroutineScope { toFill.forEach { id -> launch { gate.withPermit { fillPlaylist(id, id in videoIds) } } } }
            return added
        }

        private suspend fun accountPlaylists(): List<Playlist> {
            var page = YouTube.accountFeedPage(ALL_PLAYLISTS).getOrThrow()
            val found = page.playlists.toMutableList()
            var token = page.continuation
            var pages = 0
            while (token != null && pages++ < MAX_LIBRARY_PAGES) {
                page = YouTube.accountFeedPage(ALL_PLAYLISTS, token).getOrThrow()
                found += page.playlists
                token = page.continuation
            }
            return found.distinctBy { it.id }
        }

        private suspend fun fillPlaylist(
            id: String,
            videoOnly: Boolean,
        ) {
            try {
                // Opening a saved music playlist loads it from the music endpoint, and that is the one that
                // answers for these lists; the video endpoint used here before came back empty for them, which
                // left them at 0 songs until opened. The video endpoint stays as the second try.
                val songs = if (videoOnly) emptyList() else musicPlaylistSongs(id)
                if (songs.isNotEmpty()) {
                    playlists.syncSavedPlaylistVideos(id, songs)
                    Log.w(TAG, "Playlist $id filled from the music endpoint: ${songs.size} songs")
                    return
                }
                // The whole list when every page arrives. One page that fails voids it, so the first page alone
                // is kept in that case; opening the playlist later completes it.
                val page = remotePlaylists.complete(id) ?: remotePlaylists.firstPage(id)
                if (page == null || page.videos.isEmpty()) {
                    Log.w(TAG, "Playlist $id has no videos from either endpoint")
                    return
                }
                playlists.syncSavedPlaylistVideos(id, page.videos)
                Log.w(TAG, "Playlist $id filled from the video endpoint: ${page.videos.size} videos")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Videos of playlist $id not stored: ${e.message}")
            }
        }

        private suspend fun musicPlaylistSongs(id: String): List<Video> {
            val first = InnertubeMusicService.fetchPlaylistDetails(id) ?: return emptyList()
            val tracks = first.tracks.toMutableList()
            var token = first.continuation
            var pages = 0
            while (token != null && pages++ < MAX_FILL_PAGES) {
                val (more, next) = InnertubeMusicService.fetchPlaylistContinuation(id, token)
                if (more.isEmpty()) break
                tracks += more
                token = next
            }
            return tracks.distinctBy { it.videoId }.map { it.toStoredVideo() }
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
            val videos = accountListVideos(WATCH_LATER)
            return playlists.importIntoFixedList(PlaylistRepository.WATCH_LATER_ID, videos)
        }

        private suspend fun syncLikedVideos(): Int {
            val songs = musicPlaylists.favorites.first().mapTo(HashSet()) { it.videoId }
            val now = System.currentTimeMillis()
            val likes =
                accountListVideos(LIKED_VIDEOS)
                    .filter { it.id !in songs }
                    .mapIndexed { index, video ->
                        LikedVideoInfo(
                            videoId = video.id,
                            title = video.title,
                            thumbnail = video.thumbnailUrl,
                            channelName = video.channelName,
                            channelId = video.channelId.takeIf(String::isNotBlank),
                            durationSeconds = video.duration,
                            likedAt = now - index * 1_000L,
                        )
                    }
            return likedVideos.importLikes(likes).size
        }

        /** The whole list, or its first page when a later one fails; no answer at all counts as a failed step. */
        private suspend fun accountListVideos(listId: String): List<Video> =
            (remotePlaylists.complete(listId) ?: remotePlaylists.firstPage(listId))?.videos
                ?: error("Account list $listId did not load")

        /** The account's watch history, newest first, filed as stubs that never overwrite real progress. */
        private val historyLock = Mutex()
        private val seenRemoteHistory = HashSet<String>()

        /**
         * Pulls just the top of the account's watch history, so what was watched on YouTube a moment ago shows
         * here without waiting for a full sync. Skipped while another history pull is running.
         */
        suspend fun refreshHistory(): Int =
            withContext(Dispatchers.Default) {
                if (!YouTube.useLoginForBrowse || !historyLock.tryLock()) return@withContext 0
                try {
                    step { syncHistory(REFRESH_PAGES) } ?: 0
                } finally {
                    historyLock.unlock()
                }
            }

        /**
         * Adds what the account watched and carries its resume points over. A position only moves forward: the
         * account's progress replaces a smaller local one, never a larger, and a video the account just advanced
         * returns to the top of the list.
         */
        private suspend fun syncHistory(maxPages: Int): Int {
            var page = YouTube.accountFeedPage("FEhistory").getOrThrow()
            val videos = page.videos.toMutableList()
            val percents = page.resumePercents.toMutableMap()
            var token = page.continuation
            var pages = 1
            while (token != null && videos.size < MAX_HISTORY_VIDEOS && pages++ < maxPages) {
                page = YouTube.accountFeedPage("FEhistory", token).getOrThrow()
                videos += page.videos
                percents += page.resumePercents
                token = page.continuation
            }
            val base = System.currentTimeMillis()
            val remote = videos.distinctBy { it.id }.filter { !it.isShort }
            val known = viewHistory.getEntries(remote.map { it.id }).associateBy { it.videoId }
            val written = mutableListOf<VideoHistoryEntry>()
            var added = 0
            remote.forEachIndexed { index, video ->
                val duration = video.duration.toLong() * 1000L
                val position = percents[video.id]?.let { duration * it / 100L } ?: 0L
                // Keeps the account's order: the newest watch gets the newest stamp.
                val stamp = base - index * 1_000L
                val local = known[video.id]
                if (local == null) {
                    // A video already seen in an earlier pull is not added again, so one deleted here stays deleted.
                    if (video.id !in seenRemoteHistory) {
                        added++
                        written += video.toEntry(position, duration, stamp)
                    }
                } else if (position > local.position) {
                    written +=
                        local.copy(position = position, duration = local.duration.takeIf { it > 0 } ?: duration, timestamp = stamp)
                }
            }
            viewHistory.upsertEntries(written)
            seenRemoteHistory += remote.map { it.id }
            return added
        }

        private fun Video.toEntry(
            position: Long,
            duration: Long,
            stamp: Long,
        ) = VideoHistoryEntry(
            videoId = id,
            position = position,
            duration = duration,
            timestamp = stamp,
            title = title,
            thumbnailUrl = thumbnailUrl,
            channelName = channelName,
            channelId = channelId,
        )

        private suspend fun syncSubscriptions(): Int {
            retryPendingSubscriptions()
            val pendingUnsubscribes =
                pendingEngagement
                    .operations()
                    .filterNot { it.subscribed }
                    .mapTo(HashSet()) { it.channelId }
            val channels = mutableListOf<Channel>()
            var page = YouTube.accountFeedPage("FEchannels").getOrThrow()
            channels += page.channels
            var token = page.continuation
            var pages = 0
            while (token != null && pages++ < MAX_LIBRARY_PAGES) {
                page = YouTube.accountFeedPage("FEchannels", token).getOrThrow()
                channels += page.channels
                token = page.continuation
            }
            val present = subscriptions.getAllSubscriptions().first().mapTo(HashSet()) { it.channelId }
            val fresh =
                channels
                    .distinctBy { it.id }
                    .filter { it.id.isNotBlank() && it.id !in present && it.id !in pendingUnsubscribes }
                    .map { ChannelSubscription(channelId = it.id, channelName = it.name, channelThumbnail = it.thumbnailUrl) }
            subscriptions.subscribeAll(fresh)
            return fresh.size
        }

        private suspend fun retryPendingSubscriptions() {
            if (!YouTube.useLoginForBrowse) return
            for (operation in pendingEngagement.operations()) {
                val result = YouTube.subscribeChannel(operation.channelId, operation.subscribed)
                if (result.isSuccess) {
                    pendingEngagement.remove(operation.channelId)
                } else {
                    pendingEngagement.put(operation.copy(lastAttemptAt = System.currentTimeMillis()))
                }
            }
        }

        private suspend fun collectVideos(browseId: String): List<Video> {
            val videos = mutableListOf<Video>()
            var page = YouTube.accountFeedPage(browseId).getOrThrow()
            videos += page.videos
            var token = page.continuation
            var pages = 0
            while (token != null && videos.size < MAX_HISTORY_VIDEOS && pages++ < MAX_LIBRARY_PAGES) {
                page = YouTube.accountFeedPage(browseId, token).getOrThrow()
                videos += page.videos
                token = page.continuation
            }
            return videos.distinctBy { it.id }
        }

        private companion object {
            const val MAX_HISTORY_VIDEOS = 400
            const val REFRESH_PAGES = 1
            const val TAG = "GoogleLibrarySync"
            const val LIBRARY_PLAYLISTS = "FEmusic_liked_playlists"
            const val LIKED_MUSIC = "LM"
            const val WATCH_LATER = "WL"
            const val LIKED_VIDEOS = "LL"
            const val ALL_PLAYLISTS = "FEplaylist_aggregation"
            const val MIX_PREFIX = "RD"
            const val MAX_LIBRARY_PAGES = 20
            const val MAX_FILLED_PLAYLISTS = 150
            const val MAX_FILL_PAGES = 30
            const val FILL_PARALLELISM = 4
            const val MAX_LIKED_SONGS = 1_000

            /** Lists the account has but the app builds itself from its own stores. */
            val BUILT_IN_LISTS = setOf("LM", "WL", "LL", "SE", "RDPN")
        }
    }
