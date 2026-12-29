package io.github.aedev.flow.ui.components.library

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryHistoryMaskTest {
    @Test
    fun `mixed artwork remains fully visible inside the shelf`() {
        assertEquals(0 until 180, historyMask(0, 180, 350, rtl = false))
        assertEquals(0 until 101, historyMask(190, 101, 350, rtl = true))
    }

    @Test
    fun `the leading card slides out and the next peeks in`() {
        assertEquals(60 until 180, historyMask(-60, 180, 350, rtl = false))
        assertEquals(0 until 49, historyMask(301, 101, 350, rtl = false))
    }

    @Test
    fun `rtl mirrors the clipped edges`() {
        assertEquals(0 until 120, historyMask(-60, 180, 350, rtl = true))
        assertEquals(52 until 101, historyMask(301, 101, 350, rtl = true))
    }

    @Test
    fun `offscreen cards stay hidden and a narrow viewport clips both sides`() {
        assertEquals(IntRange.EMPTY, historyMask(-181, 180, 350, rtl = true))
        assertEquals(IntRange.EMPTY, historyMask(360, 101, 350, rtl = false))
        assertEquals(10 until 90, historyMask(-10, 180, 80, rtl = false))
    }
}
