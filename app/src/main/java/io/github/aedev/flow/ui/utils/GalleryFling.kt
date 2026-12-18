/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/Flow-Tube/Flow).
 */

package io.github.aedev.flow.ui.utils

import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

// Per second; spline decay at this speed travels about 400dp, a few shelf items.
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

/** Caps fling speed so a hard swipe moves a shelf a few items instead of to its end. */
@Composable
fun rememberGalleryFlingBehavior(delegate: FlingBehavior): TargetedFlingBehavior {
    val maxVelocity = with(LocalDensity.current) { GalleryMaxFlingVelocity.toPx() }
    return remember(delegate, maxVelocity) { RestrainedFlingBehavior(delegate, maxVelocity) }
}

/** A lazy row's fling: snaps the first fully reached item to the start edge, at a capped speed. */
@Composable
fun rememberShelfFlingBehavior(state: LazyListState): FlingBehavior =
    rememberGalleryFlingBehavior(rememberSnapFlingBehavior(state, SnapPosition.Start))
