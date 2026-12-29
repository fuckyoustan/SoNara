package io.github.aedev.flow.ui.components.layout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Lets a screen with its own bottom sheet take the navigation bar out of the way: the bar is drawn after the
 * page, so it would otherwise sit on top of the sheet's last row, such as the comment box.
 */
object BottomBarOverride {
    var hidden by mutableStateOf(false)
}
