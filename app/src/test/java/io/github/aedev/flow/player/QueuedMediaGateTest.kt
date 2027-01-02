package io.github.aedev.flow.player

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class QueuedMediaGateTest {
    private val gate = QueuedMediaGate()

    @Test
    fun `the item left behind by another video can neither be prepared nor report progress`() {
        gate.onVideoReplaced()

        assertThat(gate.mayPrepare).isFalse()
        assertThat(gate.mayReportProgress).isFalse()
    }

    @Test
    fun `the new item can be prepared as soon as it is set, and reports once ready`() {
        gate.onVideoReplaced()
        gate.onItemSet()

        assertThat(gate.mayPrepare).isTrue()
        assertThat(gate.mayReportProgress).isFalse()

        gate.onReady()

        assertThat(gate.mayReportProgress).isTrue()
    }

    @Test
    fun `a late ready from the old item does not open it again`() {
        gate.onVideoReplaced()
        gate.onReady()

        assertThat(gate.mayPrepare).isFalse()
        assertThat(gate.mayReportProgress).isFalse()
    }

    @Test
    fun `moving into a preloaded window without replacing the video keeps reporting`() {
        gate.onItemSet()

        assertThat(gate.mayReportProgress).isTrue()
    }
}
