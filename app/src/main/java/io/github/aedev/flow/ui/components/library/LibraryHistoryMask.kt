package io.github.aedev.flow.ui.components.library

internal fun historyMask(
    offset: Int,
    width: Int,
    viewportWidth: Int,
    rtl: Boolean,
): IntRange {
    val start = (-offset).coerceIn(0, width)
    val end = (viewportWidth - offset).coerceIn(start, width)
    return if (rtl) width - end until width - start else start until end
}
