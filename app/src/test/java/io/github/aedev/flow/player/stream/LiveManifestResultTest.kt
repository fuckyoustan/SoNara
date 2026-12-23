package io.github.aedev.flow.player.stream

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.innertube.models.ResponseContext
import io.github.aedev.flow.innertube.models.YouTubeClient
import io.github.aedev.flow.innertube.models.response.PlayerResponse
import org.junit.Test

class LiveManifestResultTest {
    @Test
    fun `a walled broadcast plays the manifest its own SABR answer carries`() {
        val result = sabrResult(hls = HLS).asLiveSession()

        assertThat(result.isLive).isTrue()
        assertThat(result.liveHlsUrl).isEqualTo(HLS)
        assertThat(PlaybackLoadResolver.innerTubeCanStartPlayback(result)).isTrue()
    }

    @Test
    fun `an answer without a manifest stays marked live`() {
        val result = sabrResult(hls = null).asLiveSession()

        assertThat(result.isLive).isTrue()
        assertThat(result.liveHlsUrl).isNull()
        assertThat(PlaybackLoadResolver.innerTubeCanStartPlayback(result)).isFalse()
    }

    private fun sabrResult(hls: String?) =
        InnerTubeVideoStreamExtractor.VideoExtractionResult(
            videoFormats = emptyList(),
            audioFormats = emptyList(),
            playerResponse =
                PlayerResponse(
                    responseContext = ResponseContext(visitorData = null, serviceTrackingParams = null),
                    playabilityStatus = PlayerResponse.PlayabilityStatus(status = "OK", reason = null),
                    playerConfig = null,
                    streamingData =
                        PlayerResponse.StreamingData(
                            formats = null,
                            adaptiveFormats = emptyList(),
                            expiresInSeconds = 3600,
                            hlsManifestUrl = hls,
                        ),
                    videoDetails = null,
                    playbackTracking = null,
                ),
            usedClient = YouTubeClient.MWEB,
            sabrInfo = null,
        )

    private companion object {
        const val HLS = "https://example.invalid/live.m3u8"
    }
}
