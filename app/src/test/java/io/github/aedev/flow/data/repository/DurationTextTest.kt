package io.github.aedev.flow.data.repository

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DurationTextTest {
    @Test
    fun readsColonAndDotClocks() {
        assertThat(parseDurationTextToSeconds("3:29")).isEqualTo(209)
        assertThat(parseDurationTextToSeconds("3.29")).isEqualTo(209)
        assertThat(parseDurationTextToSeconds("1.02.15")).isEqualTo(3735)
    }

    @Test
    fun textThatIsNoClockReadsAsZero() {
        assertThat(parseDurationTextToSeconds(null)).isEqualTo(0)
        assertThat(parseDurationTextToSeconds("SHORTS")).isEqualTo(0)
    }
}
