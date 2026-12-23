package io.github.aedev.flow.data.images

import android.os.SystemClock
import android.util.Log
import coil3.EventListener
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult

/**
 * Warns when one image takes [SLOW_MS] or more to arrive, with where it came from, so a slow avatar
 * or thumbnail shows up in the diagnostics report as network, disk or decode time rather than a guess.
 */
internal class SlowImageListener : EventListener() {
    private var startedAt = 0L

    override fun onStart(request: ImageRequest) {
        startedAt = SystemClock.elapsedRealtime()
    }

    override fun onSuccess(
        request: ImageRequest,
        result: SuccessResult,
    ) {
        val elapsed = SystemClock.elapsedRealtime() - startedAt
        if (startedAt != 0L && elapsed >= SLOW_MS) {
            Log.w(TAG, "slow image ${elapsed}ms from ${result.dataSource} ${hostOf(request.data)}")
        }
    }

    override fun onError(
        request: ImageRequest,
        result: ErrorResult,
    ) {
        val elapsed = SystemClock.elapsedRealtime() - startedAt
        Log.w(TAG, "image failed after ${elapsed}ms ${hostOf(request.data)}: ${result.throwable.javaClass.simpleName}")
    }

    private fun hostOf(data: Any): String =
        runCatching {
            android.net.Uri
                .parse(data.toString())
                .host
        }.getOrNull() ?: data.javaClass.simpleName

    companion object Factory : EventListener.Factory {
        private const val TAG = "SlowImage"
        private const val SLOW_MS = 1_500L

        override fun create(request: ImageRequest): EventListener = SlowImageListener()
    }
}
