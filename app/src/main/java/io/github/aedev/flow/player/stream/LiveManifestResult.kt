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

private val MANIFEST_N_REGEX = Regex("""/n/([^/?]+)""")
private val MANIFEST_SUFFIX_REGEX = Regex("""/(?:file|playlist)/index\.m3u8$""")

/** The throttling challenge a manifest URL carries in its path, rather than in its query. */
internal fun manifestNChallenge(url: String): String? = MANIFEST_N_REGEX.find(url.substringBefore('?'))?.groupValues?.get(1)

/**
 * A web client's manifest URL as GVS serves its segments: the solved `n` and the streaming PoToken
 * both go in the path, the token ahead of the playlist file name. Without them segments answer 403.
 */
internal fun protectedManifestUrl(
    url: String,
    solvedN: String?,
    pot: String?,
): String {
    val query = url.indexOf('?').let { if (it < 0) "" else url.substring(it) }
    var path = url.substring(0, url.length - query.length)
    val challenge = manifestNChallenge(url)
    if (challenge != null && solvedN != null) path = path.replaceFirst("/n/$challenge", "/n/$solvedN")
    if (!pot.isNullOrEmpty() && "/pot/" !in path) {
        val suffix = MANIFEST_SUFFIX_REGEX.find(path)?.value.orEmpty()
        path = path.removeSuffix(suffix).trimEnd('/') + "/pot/$pot" + suffix
    }
    return path + query
}
