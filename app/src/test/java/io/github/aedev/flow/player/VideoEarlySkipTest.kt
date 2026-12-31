package io.github.aedev.flow.player

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.data.recommendation.NeuroScoring
import org.junit.Test

class VideoEarlySkipTest {
    @Test
    fun `only an early next on a healthy recorded video counts`() {
        assertThat(VideoEarlySkip.counts(5_000L, 100_000L, isLive = false, failed = false)).isTrue()
        assertThat(VideoEarlySkip.counts(15_000L, 100_000L, isLive = false, failed = false)).isFalse()
        assertThat(VideoEarlySkip.counts(5_000L, 100_000L, isLive = true, failed = false)).isFalse()
        assertThat(VideoEarlySkip.counts(5_000L, 100_000L, isLive = false, failed = true)).isFalse()
        assertThat(VideoEarlySkip.counts(0L, -1L, isLive = false, failed = false)).isFalse()
    }

    @Test
    fun `a skipped video ranks lower for a week`() {
        val week = NeuroScoring.SKIPPED_COOLDOWN_MS
        assertThat(NeuroScoring.calculateSkippedPenalty(null, week)).isEqualTo(1.0)
        assertThat(NeuroScoring.calculateSkippedPenalty(1L, week)).isEqualTo(NeuroScoring.SKIPPED_PENALTY)
        assertThat(NeuroScoring.calculateSkippedPenalty(1L, week + 1)).isEqualTo(1.0)
    }
}
