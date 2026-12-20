package io.github.aedev.flow.player.shorts

import android.os.SystemClock
import android.util.Log
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.LoadEventInfo
import androidx.media3.exoplayer.source.MediaLoadData
import io.github.aedev.flow.player.error.PlayerDiagnostics
import java.io.IOException

/**
 * Says in the diagnostics report why a reel waited: how long it sat buffering, what the network
 * delivered meanwhile, and which request failed. The report keeps warnings only, so a stall that
 * leaves no warning would be invisible there.
 */
@UnstableApi
internal class ShortsStallDiagnostics(
    private val videoIdProvider: () -> String?,
) : AnalyticsListener {
    private var bufferingSinceMs = 0L
    private var lastBitrateBps = 0L
    private var lastBandwidthLoadMs = 0L

    override fun onBandwidthEstimate(
        eventTime: AnalyticsListener.EventTime,
        totalLoadTimeMs: Int,
        totalBytesLoaded: Long,
        bitrateEstimate: Long,
    ) {
        lastBitrateBps = bitrateEstimate
        lastBandwidthLoadMs = totalLoadTimeMs.toLong()
    }

    override fun onPlaybackStateChanged(
        eventTime: AnalyticsListener.EventTime,
        state: Int,
    ) {
        if (state == Player.STATE_BUFFERING) {
            bufferingSinceMs = SystemClock.elapsedRealtime()
            return
        }
        val since = bufferingSinceMs
        bufferingSinceMs = 0L
        if (state != Player.STATE_READY || since == 0L) return
        val waited = SystemClock.elapsedRealtime() - since
        if (waited >= SLOW_MS) {
            warn(
                "reel ${videoIdProvider() ?: "unknown"} buffered ${waited}ms before ready; " +
                    "estimate=${lastBitrateBps / 1000}kbps, last load ${lastBandwidthLoadMs}ms",
            )
        }
    }

    override fun onLoadCompleted(
        eventTime: AnalyticsListener.EventTime,
        loadEventInfo: LoadEventInfo,
        mediaLoadData: MediaLoadData,
    ) {
        if (loadEventInfo.loadDurationMs >= SLOW_LOAD_MS && loadEventInfo.bytesLoaded > 0) {
            val kbps = loadEventInfo.bytesLoaded * 8L / loadEventInfo.loadDurationMs
            warn(
                "reel ${videoIdProvider() ?: "unknown"} slow load: ${loadEventInfo.bytesLoaded}B in " +
                    "${loadEventInfo.loadDurationMs}ms (${kbps}kbps) type=${mediaLoadData.trackType} host=${loadEventInfo.uri.host}",
            )
        }
    }

    override fun onLoadError(
        eventTime: AnalyticsListener.EventTime,
        loadEventInfo: LoadEventInfo,
        mediaLoadData: MediaLoadData,
        error: IOException,
        wasCanceled: Boolean,
    ) {
        if (wasCanceled) return
        warn(
            "reel ${videoIdProvider() ?: "unknown"} load error type=${mediaLoadData.trackType} " +
                "host=${loadEventInfo.uri.host}: ${error.javaClass.simpleName} ${error.message}",
        )
    }

    override fun onPlayerError(
        eventTime: AnalyticsListener.EventTime,
        error: PlaybackException,
    ) {
        warn("reel ${videoIdProvider() ?: "unknown"} playback error ${error.errorCodeName}")
    }

    /** Logcat as well as the in-app buffer: the diagnostics report reads logcat warnings. */
    private fun warn(message: String) {
        Log.w(TAG, message)
        PlayerDiagnostics.logWarning(TAG, message)
    }

    private companion object {
        const val TAG = "ShortsStall"
        const val SLOW_MS = 1_500L
        const val SLOW_LOAD_MS = 1_500L
    }
}
