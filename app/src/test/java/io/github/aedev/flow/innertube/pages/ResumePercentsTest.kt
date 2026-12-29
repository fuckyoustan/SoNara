package io.github.aedev.flow.innertube.pages

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ResumePercentsTest {
    private fun percents(json: String) = Json.parseToJsonElement(json).resumePercents()

    @Test
    fun `reads the progress of a classic video renderer`() {
        val json =
            """{"videoRenderer":{"videoId":"aaaaaaaaaaa","thumbnailOverlays":[
                {"thumbnailOverlayResumePlaybackRenderer":{"percentDurationWatched":42}}]}}"""
        assertEquals(mapOf("aaaaaaaaaaa" to 42), percents(json))
    }

    @Test
    fun `reads the progress of a video lockup`() {
        val json =
            """{"lockupViewModel":{"contentId":"bbbbbbbbbbb","contentType":"LOCKUP_CONTENT_TYPE_VIDEO","contentImage":{"overlays":[
                {"thumbnailBottomOverlayViewModel":{"progressBar":{"thumbnailOverlayProgressBarViewModel":{"startPercent":87}}}}]}}}"""
        assertEquals(mapOf("bbbbbbbbbbb" to 87), percents(json))
    }

    @Test
    fun `a video without a progress bar has no entry and neighbours keep their own`() {
        val json =
            """[{"videoRenderer":{"videoId":"ccccccccccc"}},
                {"videoRenderer":{"videoId":"ddddddddddd","thumbnailOverlays":[
                {"thumbnailOverlayResumePlaybackRenderer":{"percentDurationWatched":100}}]}}]"""
        assertEquals(mapOf("ddddddddddd" to 100), percents(json))
    }
}
