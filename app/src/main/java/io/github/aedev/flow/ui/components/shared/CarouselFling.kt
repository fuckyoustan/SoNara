package io.github.aedev.flow.ui.components.shared

import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

private val GalleryMaxFlingVelocity = 1500.dp

private class RestrainedFlingBehavior(
    private val delegate: FlingBehavior,
    private val maxVelocity: Float,
) : TargetedFlingBehavior {
    override suspend fun ScrollScope.performFling(
        initialVelocity: Float,
        onRemainingDistanceUpdated: (Float) -> Unit,
    ): Float {
        val velocity = initialVelocity.coerceIn(-maxVelocity, maxVelocity)
        return if (delegate is TargetedFlingBehavior) {
            with(delegate) { performFling(velocity, onRemainingDistanceUpdated) }
        } else {
            with(delegate) { performFling(velocity) }
        }
    }
}

/**
 * A carousel fling bounded at 1500.dp/s, so a hard swipe advances a few cards instead of races
 * to the end of a long shelf.
 */
@Composable
internal fun rememberGalleryFlingBehavior(
    delegate: FlingBehavior = ScrollableDefaults.flingBehavior(),
): TargetedFlingBehavior {
    val maxVelocity = with(LocalDensity.current) { GalleryMaxFlingVelocity.toPx() }
    return remember(delegate, maxVelocity) {
        RestrainedFlingBehavior(delegate, maxVelocity)
    }
}
