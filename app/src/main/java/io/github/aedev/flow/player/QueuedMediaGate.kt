package io.github.aedev.flow.player

/**
 * Whether the item in the video player still belongs to the selected video. Switching videos only
 * stops the player, so the old item stays queued (the media notification needs it) until the new
 * streams arrive, and preparing it again would play the old video under the new one's name.
 */
internal class QueuedMediaGate {
    private var stale = false
    private var awaitingReady = false

    val mayPrepare: Boolean get() = !stale

    /** The player's position and duration are the selected video's only once its item is ready. */
    val mayReportProgress: Boolean get() = !stale && !awaitingReady

    fun onVideoReplaced() {
        stale = true
        awaitingReady = false
    }

    fun onItemSet() {
        if (!stale) return
        stale = false
        awaitingReady = true
    }

    fun onReady() {
        awaitingReady = false
    }
}
