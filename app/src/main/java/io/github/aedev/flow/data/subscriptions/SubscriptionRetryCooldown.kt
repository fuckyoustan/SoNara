package io.github.aedev.flow.data.subscriptions

import io.github.aedev.flow.data.local.ChannelSubscription
import java.util.concurrent.ConcurrentHashMap

/** A plan this large in which nothing answered is a lost connection, not that many broken channels. */
private const val OUTAGE_MIN_CHANNELS = 5

/**
 * Holds automatic refreshes back from channels whose last read failed or was unfinished. Such a
 * channel is never stamped fresh (#1094), so without this every look at the screen reads it again.
 * Forced refreshes and the retry of failed channels do not ask it.
 */
internal class SubscriptionRetryCooldown(
    private val cooldownMs: Long = SubscriptionRefreshPlanner.CHANNEL_FEED_TTL_MS,
) {
    private val missedAt = ConcurrentHashMap<String, Long>()

    fun record(
        attempted: List<String>,
        missed: Set<String>,
        now: Long,
    ) {
        if (attempted.size >= OUTAGE_MIN_CHANNELS && missed.containsAll(attempted)) return
        attempted.forEach { if (it in missed) missedAt[it] = now else missedAt.remove(it) }
    }

    /** [plan] without the channels still cooling down; a new upload seen since the miss ends the wait. */
    fun apply(
        plan: SubscriptionRefreshPlan,
        subscriptions: List<ChannelSubscription>,
        now: Long,
    ): SubscriptionRefreshPlan {
        if (missedAt.isEmpty()) return plan
        val lastCheckTimes = subscriptions.associate { it.channelId to it.lastCheckTime }
        val due =
            plan.channelIds.filter { id ->
                val missed = missedAt[id] ?: return@filter true
                now - missed !in 0 until cooldownMs || (lastCheckTimes[id] ?: 0L) > missed
            }
        if (due.size == plan.channelIds.size) return plan
        return plan.copy(channelIds = due, isFullRefresh = false)
    }
}
