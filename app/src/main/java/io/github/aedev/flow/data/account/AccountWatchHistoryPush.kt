package io.github.aedev.flow.data.account

import android.util.Log
import io.github.aedev.flow.innertube.YouTube
import io.github.aedev.flow.innertube.models.YouTubeClient
import io.github.aedev.flow.innertube.models.response.PlayerResponse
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
 *
 * The pings go to the tracking URLs of the player response the playback was resolved from, handed over by
 * [supply] while the streams were being resolved — that response is already in hand there, so no second
 * player request is spent fetching the same URLs again. Only a playback that started without a handed-over
 * response (an offline copy, or a stream resolved outside the extractor) falls back to one fresh request.
 */
object AccountWatchHistoryPush {
    private const val TAG = "AccountWatchHistoryPush"

    /** How many handed-over tracking sets to keep; the newest resolutions stay, the rest age out. */
    private const val MAX_HANDED_OVER = 8

    private class Started(
        val cpn: String,
        val watchtimeUrl: String?,
        val client: YouTubeClient?,
    )

    /** The tracking URLs of one resolved playback, keyed by the video they report on. */
    private class HandedOver(
        val playbackUrl: String,
        val watchtimeUrl: String?,
        val client: YouTubeClient,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val started = ConcurrentHashMap<String, CompletableDeferred<Started?>>()
    private val handedOver = LinkedHashMap<String, HandedOver>()

    /**
     * Hands over the tracking URLs of the player response a playback was resolved from, so the start
     * ping reuses them instead of asking for the same response again. A response without a playback
     * stats URL, or a video the account must not hear about, is a no-op.
     */
    fun supply(
        videoId: String,
        tracking: PlayerResponse.PlaybackTracking?,
        client: YouTubeClient,
    ) {
        if (!shouldReport(videoId, signedIn = YouTube.cookie != null)) return
        val playbackUrl = tracking?.videostatsPlaybackUrl?.baseUrl?.takeIf { it.isNotBlank() } ?: return
        val watchtimeUrl = tracking.videostatsWatchtimeUrl?.baseUrl?.takeIf { it.isNotBlank() }
        synchronized(handedOver) {
            handedOver[videoId] = HandedOver(playbackUrl, watchtimeUrl, client)
            while (handedOver.size > MAX_HANDED_OVER) {
                val eldest = handedOver.keys.firstOrNull() ?: break
                handedOver.remove(eldest)
            }
        }
    }

    fun started(videoId: String) {
        if (!shouldReport(videoId, signedIn = YouTube.cookie != null)) return
        val pending = CompletableDeferred<Started?>()
        if (started.putIfAbsent(videoId, pending) != null) return
        scope.launch {
            val result =
                runCatching {
                    val resolved = synchronized(handedOver) { handedOver.remove(videoId) }
                    val playbackUrl: String
                    val watchtimeUrl: String?
                    val client: YouTubeClient?
                    if (resolved != null) {
                        playbackUrl = resolved.playbackUrl
                        watchtimeUrl = resolved.watchtimeUrl
                        client = resolved.client
                    } else {
                        // No resolved playback handed over its tracking URLs, so the only source
                        // left is a player request of the music client, as this flow began with.
                        val tracking =
                            YouTube.player(videoId, client = YouTubeClient.WEB_REMIX).getOrThrow().playbackTracking
                        playbackUrl = tracking?.videostatsPlaybackUrl?.baseUrl ?: return@runCatching null
                        watchtimeUrl = tracking.videostatsWatchtimeUrl?.baseUrl
                        client = null
                    }
                    val cpn = YouTube.newClientPlaybackNonce()
                    YouTube
                        .registerPlayback(
                            playbackTracking = statsUrl(playbackUrl, client),
                            cpn = cpn,
                            client = client,
                        ).getOrThrow()
                    Started(cpn = cpn, watchtimeUrl = watchtimeUrl?.let { statsUrl(it, client) }, client = client)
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
                .registerWatchtime(url, ping.cpn, position, durationMs / 1000.0, client = ping.client)
                .onFailure { Log.w(TAG, "Could not report watch time of $videoId: ${it.message}") }
        }
    }

    /**
     * The music flow reports on the music host; a resolved playback of any other client reports on the
     * host its own tracking URLs already name, exactly as that client would.
     */
    private fun statsUrl(
        url: String,
        client: YouTubeClient?,
    ): String =
        if (client == null || client == YouTubeClient.WEB_REMIX) {
            url.replace("https://s.youtube.com", "https://music.youtube.com")
        } else {
            url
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
