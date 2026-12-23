package io.github.aedev.flow.player.stream

import io.github.aedev.flow.innertube.models.YouTubeClient
import io.github.aedev.flow.innertube.models.response.PlayerResponse

/** The response's own live manifests as a result, or null when it carries neither. */
internal fun PlayerResponse.toLiveResultOrNull(client: YouTubeClient): InnerTubeVideoStreamExtractor.VideoExtractionResult? {
    val hls = streamingData?.hlsManifestUrl?.takeIf { it.isNotBlank() }
    val dash = streamingData?.dashManifestUrl?.takeIf { it.isNotBlank() }
    if (hls == null && dash == null) return null
    return InnerTubeVideoStreamExtractor.VideoExtractionResult(
        videoFormats = emptyList(),
        audioFormats = emptyList(),
        playerResponse = this,
        usedClient = client,
        sabrInfo = null,
        isLive = true,
        liveHlsUrl = hls,
        liveDashUrl = dash,
    )
}

/**
 * A SABR answer for a broadcast the live clients could not serve. A result marked live is only
 * playable through a manifest, so the answer's own one is used; without it the load has nothing.
 */
internal fun InnerTubeVideoStreamExtractor.VideoExtractionResult.asLiveSession(): InnerTubeVideoStreamExtractor.VideoExtractionResult =
    playerResponse.toLiveResultOrNull(usedClient) ?: copy(isLive = true)
