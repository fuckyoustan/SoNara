package io.github.aedev.flow.ui.components.shared

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class TitleCapTest {

    @Test
    fun musicCapsBecomesMusic() {
        assertEquals("Music", "MUSIC".firstUppercaseOnly(Locale.ENGLISH))
    }

    @Test
    fun indonesianMusikStaysLocalized() {
        assertEquals("Musik", "MUSIK".firstUppercaseOnly(Locale("in")))
    }

    @Test
    fun accentedCapsBecomesFirstLetterOnly() {
        assertEquals("Música", "MÚSICA".firstUppercaseOnly(Locale("es")))
    }

    @Test
    fun alreadySentenceCasedUnchanged() {
        assertEquals("Music", "Music".firstUppercaseOnly(Locale.ENGLISH))
    }

    @Test
    fun lowercaseBecomesCapitalized() {
        assertEquals("Music", "music".firstUppercaseOnly(Locale.ENGLISH))
    }

    @Test
    fun blankPassesThrough() {
        assertEquals("", "".firstUppercaseOnly(Locale.ENGLISH))
        assertEquals("   ", "   ".firstUppercaseOnly(Locale.ENGLISH))
    }

    @Test
    fun singleCharBecomesUpperCase() {
        assertEquals("A", "A".firstUppercaseOnly(Locale.ENGLISH))
        assertEquals("M", "M".firstUppercaseOnly(Locale.ENGLISH))
    }
}
