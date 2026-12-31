package io.github.aedev.flow.player

/** Whether Next left a video early enough to count against it; the share matches the music skip. */
internal object VideoEarlySkip {
    private const val MAX_FRACTION = 0.15

    fun counts(
        positionMs: Long,
        durationMs: Long,
        isLive: Boolean,
        failed: Boolean,
    ): Boolean = !isLive && !failed && durationMs > 0L && positionMs < durationMs * MAX_FRACTION
}
