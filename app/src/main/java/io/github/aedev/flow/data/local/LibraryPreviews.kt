package io.github.aedev.flow.data.local

enum class LibraryPreviews(
    val stored: Boolean?,
) {
    HISTORY(null),
    ALL(true),
    NONE(false),
    ;

    companion object {
        fun fromStored(value: Boolean?): LibraryPreviews = entries.first { it.stored == value }
    }
}
