package io.github.aedev.flow.data.account

import android.util.Log
import io.github.aedev.flow.innertube.YouTube
import io.github.aedev.flow.innertube.models.YouTubeClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Tells the signed-in YouTube account what the app played, so it lands in the account's watch history the
 * way the official client's playback pings do: one ping when playback starts, one with how far it got when
 * it ends. Fire and forget; nothing here blocks or fails playback.
 */
object AccountWatchHistoryPush {
    private const val TAG = "AccountWatchHistoryPush"

    private class Started(
        val cpn: String,
        val watchtimeUrl: String?,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val started = ConcurrentHashMap<String, CompletableDeferred<Started?>>()

    fun started(videoId: String) {
        if (!shouldReport(videoId, signedIn = YouTube.cookie != null)) return
        val pending = CompletableDeferred<Started?>()
        if (started.putIfAbsent(videoId, pending) != null) return
        scope.launch {
            val result =
                runCatching {
                    val tracking = YouTube.player(videoId, client = YouTubeClient.WEB_REMIX).getOrThrow().playbackTracking
                    val playbackUrl = tracking?.videostatsPlaybackUrl?.baseUrl ?: return@runCatching null
                    val cpn = YouTube.newClientPlaybackNonce()
                    YouTube.registerPlayback(playbackTracking = playbackUrl, cpn = cpn).getOrThrow()
                    Started(cpn, tracking.videostatsWatchtimeUrl?.baseUrl)
                }.onFailure { Log.w(TAG, "Could not report playback of $videoId: ${it.message}") }
                    .getOrNull()
            if (result == null) started.remove(videoId, pending)
            pending.complete(result)
        }
    }

    fun finished(
        videoId: String,
        positionMs: Long,
        durationMs: Long,
    ) {
        val pending = started.remove(videoId) ?: return
        if (YouTube.cookie == null) return
        scope.launch {
            val ping = pending.await() ?: return@launch
            val url = ping.watchtimeUrl ?: return@launch
            val position = watchtimeSeconds(positionMs, durationMs)
            YouTube
                .registerWatchtime(url, ping.cpn, position, durationMs / 1000.0)
                .onFailure { Log.w(TAG, "Could not report watch time of $videoId: ${it.message}") }
        }
    }
}

/** Only real YouTube video ids, and only with an account signed in; device files and blanks never go. */
internal fun shouldReport(
    videoId: String,
    signedIn: Boolean,
): Boolean = signedIn && videoId.length == 11 && videoId.all { it.isLetterOrDigit() || it == '-' || it == '_' }

/** The reported position, kept inside the video's length so a position past the end cannot be sent. */
internal fun watchtimeSeconds(
    positionMs: Long,
    durationMs: Long,
): Double = maxOf(0L, if (durationMs > 0) minOf(positionMs, durationMs) else positionMs) / 1000.0
