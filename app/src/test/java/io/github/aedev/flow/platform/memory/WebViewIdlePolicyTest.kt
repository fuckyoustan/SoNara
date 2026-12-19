package io.github.aedev.flow.platform.memory

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class WebViewIdlePolicyTest {
    @Test
    fun `a hidden app with nothing playing may release`() {
        assertThat(WebViewIdlePolicy.mayRelease(appVisible = false, playing = false)).isTrue()
    }

    @Test
    fun `playback keeps the WebViews even while hidden`() {
        assertThat(WebViewIdlePolicy.mayRelease(appVisible = false, playing = true)).isFalse()
    }

    @Test
    fun `a visible app never releases`() {
        assertThat(WebViewIdlePolicy.mayRelease(appVisible = true, playing = false)).isFalse()
    }
}
