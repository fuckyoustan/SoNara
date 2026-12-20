/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/Flow-Tube/Flow).
 */

package io.github.aedev.flow.ui.components.music.section

import io.github.aedev.flow.data.recommendation.MusicSection

/** A shelf of the signed-in YouTube Music home, with the key it keeps in the lazy list. */
internal data class ServerShelf(
    val key: String,
    val section: MusicSection,
)

/** The server shelves in server order, split where SoNara's own shelves are inserted. */
internal data class ServerShelves(
    val head: List<ServerShelf>,
    val tail: List<ServerShelf>,
)

/** The fixed order of the music home, so the page reads the same on every launch. */
internal object MusicHomeLayout {
    const val SERVER_HEAD_SHELVES = 2

    val leadingSections: List<HomeSectionType> = listOf(HomeSectionType.QUICK_PICKS)

    val trailingSections: List<HomeSectionType> =
        listOf(
            HomeSectionType.DAILY_DISCOVER,
            HomeSectionType.FROM_COMMUNITY,
            HomeSectionType.RECOMMENDED,
            HomeSectionType.SIMILAR_TO,
            HomeSectionType.MIXED_FOR_YOU,
            HomeSectionType.FAVORITE_ARTIST_ALBUMS,
            HomeSectionType.TOP_ALBUMS,
            HomeSectionType.NEW_RELEASES,
            HomeSectionType.LIVE_PERFORMANCES,
            HomeSectionType.MUSIC_VIDEOS_FOR_YOU,
            HomeSectionType.MUSIC_VIDEOS,
            HomeSectionType.GENRES,
            HomeSectionType.POPULAR_ARTISTS,
            HomeSectionType.CHARTS,
            HomeSectionType.MOODS_AND_GENRES,
        )

    /** Keys are made over the whole list so a head and a tail shelf with one title never collide. */
    fun serverShelves(sections: List<MusicSection>): ServerShelves {
        val kept = sections.filterNot { it.title.isDuplicateOfADedicatedShelf() }
        val keys = uniqueItemKeys(kept.map { "dynamic:${it.title}" })
        val shelves = kept.mapIndexed { index, section -> ServerShelf(keys[index], section) }
        return ServerShelves(
            head = shelves.take(SERVER_HEAD_SHELVES),
            tail = shelves.drop(SERVER_HEAD_SHELVES),
        )
    }
}
