package io.github.aedev.flow.ui.components.shared

import java.util.Locale

/**
 * Sentence-cases a title that was localized in ALL CAPS ("MUSIC"/"MUSIK"/"MÚSICA")
 * into first-letter-only capitalization ("Music"/"Musik"/"Música").
 *
 * Localization files are uppercased by convention and must not be touched per
 * AGENTS.md, so this transform happens at display time using the user's
 * display locale. Blank strings pass through unchanged.
 */
internal fun String.firstUppercaseOnly(locale: Locale = Locale.getDefault(Locale.Category.DISPLAY)): String {
    if (isBlank()) return this
    return lowercase(locale).replaceFirstChar { it.titlecase(locale) }
}
