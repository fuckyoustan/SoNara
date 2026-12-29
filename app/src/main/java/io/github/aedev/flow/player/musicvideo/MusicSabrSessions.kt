package io.github.aedev.flow.player.musicvideo

import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.MediaSource
import io.github.aedev.flow.player.sabr.integration.SabrMediaSourceFactory
import io.github.aedev.flow.player.sabr.integration.SabrOrchestrator
import io.github.aedev.flow.player.sabr.integration.SabrStreamInfo

/**
 * The SABR sessions behind age-restricted songs. A session is a live conversation with the
 * streaming server that only its own source can read, so each song gets one, a rebuilt source
 * replaces (and stops) the previous session of the same song, and only the few most recent
 * sessions are kept alive instead of one leaking per queue rebuild.
 */
@UnstableApi
internal object MusicSabrSessions {
    private const val TAG = "MusicSabr"
    private const val MAX_LIVE = 2

    private val live = LinkedHashMap<String, SabrOrchestrator>()

    @Synchronized
    fun open(
        mediaItem: MediaItem,
        info: SabrStreamInfo,
    ): MediaSource? {
        val id = mediaItem.mediaId
        return try {
            live.remove(id)?.release()
            val result =
                SabrMediaSourceFactory.create(
                    info = info,
                    videoId = id,
                    durationMs = info.durationMs,
                    mediaId = id,
                    mediaMetadata = mediaItem.mediaMetadata,
                    audioOnly = true,
                )
            result.orchestrator.onError = { code, msg, recoverable ->
                Log.w(TAG, "$id SABR error code=$code recoverable=$recoverable: $msg")
            }
            result.orchestrator.onFormatInitialized = { meta ->
                Log.w(TAG, "$id format ready: ${meta.mimeType} ${meta.codecs}")
            }
            result.orchestrator.onEndOfTrack = { Log.w(TAG, "$id end of track") }
            result.orchestrator.start()
            live[id] = result.orchestrator
            while (live.size > MAX_LIVE) {
                val oldest = live.keys.first()
                live.remove(oldest)?.release()
            }
            Log.w(TAG, "$id playing as a SABR audio session (audioItag=${info.audioItag} ${info.audioMimeType})")
            result.mediaSource
        } catch (e: Exception) {
            Log.w(TAG, "SABR audio source failed for $id", e)
            null
        }
    }

    @Synchronized
    fun isLive(mediaId: String?): Boolean = mediaId != null && live.containsKey(mediaId)

    /** The server paces its delivery to the playhead, so the playing song reports where it is. */
    @Synchronized
    fun updatePlayhead(
        mediaId: String?,
        positionMs: Long,
    ) {
        if (mediaId == null) return
        live[mediaId]?.updatePlayhead(positionMs)
    }

    @Synchronized
    fun releaseAll() {
        live.values.forEach { it.release() }
        live.clear()
    }
}
