package io.github.aedev.flow.data.account

import io.github.aedev.flow.innertube.YouTube
import io.github.aedev.flow.innertube.models.response.PlayerResponse
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Sends one authenticated playback registration for each resolved online video load. */
class YouTubeWatchHistorySync(
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher,
) {
    private var submittedKey: String? = null

    @Synchronized
    fun submit(
        videoId: String,
        loadToken: Long,
        tracking: PlayerResponse.PlaybackTracking?,
    ) {
        if (!YouTube.useLoginForBrowse) return
        val url = tracking?.videostatsPlaybackUrl?.baseUrl?.takeIf(String::isNotBlank) ?: return
        val key = "$videoId:$loadToken"
        if (submittedKey == key) return
        submittedKey = key
        scope.launch(dispatcher) {
            YouTube.registerPlayback(playbackTracking = url)
        }
    }

    @Synchronized
    fun clear() {
        submittedKey = null
    }
}
