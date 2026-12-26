package io.github.aedev.flow.data.account

import android.util.Log
import io.github.aedev.flow.innertube.YouTube
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

private const val TAG = "AccountLibraryPush"
private const val WATCH_LATER = "WL"
private const val ACCOUNT_PLAYLIST_PREFIX = "PL"

/** Mirrors likes and saves made in the app to the signed-in account. Signed out, it does nothing. */
object AccountLibraryPush {
    private val requests = Channel<suspend () -> Result<HttpResponse>>(Channel.UNLIMITED)

    init {
        // One at a time, so a like followed by an unlike cannot reach YouTube the other way round.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            for (request in requests) {
                request()
                    .onSuccess { if (!it.status.isSuccess()) Log.w(TAG, "YouTube refused a change: ${it.status}") }
                    .onFailure { Log.w(TAG, "Change not sent: ${it.message}") }
            }
        }
    }

    fun like(
        videoId: String,
        liked: Boolean,
    ) = enqueue { YouTube.likeVideo(videoId, liked) }

    fun watchLater(
        videoId: String,
        saved: Boolean,
    ) = edit(WATCH_LATER, videoId, saved)

    /** A playlist made in the app has a local id the account does not know, so it is skipped. */
    fun playlist(
        playlistId: String,
        videoId: String,
        saved: Boolean,
    ) {
        if (playlistId.startsWith(ACCOUNT_PLAYLIST_PREFIX)) edit(playlistId, videoId, saved)
    }

    private fun edit(
        playlistId: String,
        videoId: String,
        saved: Boolean,
    ) = enqueue {
        if (saved) YouTube.addToPlaylist(playlistId, videoId) else YouTube.removeVideoFromPlaylist(playlistId, videoId)
    }

    private fun enqueue(request: suspend () -> Result<HttpResponse>) {
        if (YouTube.useLoginForBrowse) requests.trySend(request)
    }
}
