package io.github.aedev.flow.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryPreviewsTest {
    @Test
    fun `history is the default and explicit preview preferences survive upgrades`() {
        assertEquals(LibraryPreviews.HISTORY, LibraryPreviews.fromStored(null))
        assertEquals(LibraryPreviews.ALL, LibraryPreviews.fromStored(true))
        assertEquals(LibraryPreviews.NONE, LibraryPreviews.fromStored(false))
    }

    @Test
    fun `all three choices round trip through the existing preference`() {
        LibraryPreviews.entries.forEach { assertEquals(it, LibraryPreviews.fromStored(it.stored)) }
    }
}
