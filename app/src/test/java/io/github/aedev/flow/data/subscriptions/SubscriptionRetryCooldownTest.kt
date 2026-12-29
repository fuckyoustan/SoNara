package io.github.aedev.flow.data.subscriptions

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.data.local.ChannelSubscription
import org.junit.Test

class SubscriptionRetryCooldownTest {
    private val cooldown = SubscriptionRetryCooldown(cooldownMs = 100L)
    private val plan = SubscriptionRefreshPlan(channelIds = listOf("a", "b"), isFullRefresh = true)

    @Test
    fun `a missed channel waits out the cooldown`() {
        cooldown.record(attempted = listOf("a", "b"), missed = setOf("a"), now = 1_000L)

        val held = cooldown.apply(plan, subscriptions(), now = 1_099L)

        assertThat(held.channelIds).containsExactly("b")
        assertThat(held.isFullRefresh).isFalse()
        assertThat(cooldown.apply(plan, subscriptions(), now = 1_100L)).isEqualTo(plan)
    }

    @Test
    fun `an upload seen after the miss ends the wait`() {
        cooldown.record(attempted = listOf("a"), missed = setOf("a"), now = 1_000L)

        assertThat(cooldown.apply(plan, subscriptions(lastCheckTime = 1_001L), now = 1_050L)).isEqualTo(plan)
    }

    @Test
    fun `a later good read clears the miss`() {
        cooldown.record(attempted = listOf("a"), missed = setOf("a"), now = 1_000L)
        cooldown.record(attempted = listOf("a"), missed = emptySet(), now = 1_010L)

        assertThat(cooldown.apply(plan, subscriptions(), now = 1_020L)).isEqualTo(plan)
    }

    @Test
    fun `nothing answering across many channels is not held against them`() {
        val ids = listOf("a", "b", "c", "d", "e")
        cooldown.record(attempted = ids, missed = ids.toSet(), now = 1_000L)

        assertThat(cooldown.apply(plan, subscriptions(), now = 1_001L)).isEqualTo(plan)
    }

    private fun subscriptions(lastCheckTime: Long = 0L) =
        listOf(ChannelSubscription(channelId = "a", channelName = "A", channelThumbnail = "", lastCheckTime = lastCheckTime))
}
