package io.github.aedev.flow.ui.components.music.section

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.data.recommendation.MusicSection
import org.junit.Test

class MusicHomeLayoutPolicyTest {
    private fun sections(vararg titles: String) = titles.map { MusicSection(title = it, tracks = emptyList()) }

    private fun titles(shelves: List<ServerShelf>) = shelves.map { it.section.title }

    @Test
    fun orderCoversEverySectionOnce() {
        val all = MusicHomeLayout.leadingSections + MusicHomeLayout.trailingSections + HomeSectionType.DYNAMIC_HOME
        assertThat(all).containsExactlyElementsIn(HomeSectionType.entries)
        assertThat(all).containsNoDuplicates()
    }

    @Test
    fun orderIsStable() {
        assertThat(MusicHomeLayout.leadingSections).isEqualTo(MusicHomeLayout.leadingSections.toList())
        assertThat(MusicHomeLayout.leadingSections).containsExactly(HomeSectionType.QUICK_PICKS)
    }

    @Test
    fun serverShelvesKeepServerOrderAndSplitAtTwo() {
        val result = MusicHomeLayout.serverShelves(sections("A", "B", "C", "D"))
        assertThat(titles(result.head)).containsExactly("A", "B").inOrder()
        assertThat(titles(result.tail)).containsExactly("C", "D").inOrder()
    }

    @Test
    fun serverShelvesDropDedicatedDuplicates() {
        val result = MusicHomeLayout.serverShelves(sections("Quick picks", "A", "Listen again", "B", "C"))
        assertThat(titles(result.head)).containsExactly("A", "B").inOrder()
        assertThat(titles(result.tail)).containsExactly("C")
    }

    @Test
    fun serverShelvesWithFewerThanTwoLeaveTailEmpty() {
        val one = MusicHomeLayout.serverShelves(sections("A"))
        assertThat(titles(one.head)).containsExactly("A")
        assertThat(one.tail).isEmpty()
        val none = MusicHomeLayout.serverShelves(emptyList())
        assertThat(none.head).isEmpty()
        assertThat(none.tail).isEmpty()
    }

    @Test
    fun serverShelfKeysAreUniqueAcrossHeadAndTail() {
        val result = MusicHomeLayout.serverShelves(sections("A", "A", "A"))
        val keys = (result.head + result.tail).map { it.key }
        assertThat(keys).hasSize(3)
        assertThat(keys).containsNoDuplicates()
    }

    @Test
    fun allDuplicatesYieldNothing() {
        val result = MusicHomeLayout.serverShelves(sections("Quick picks", "Recommended"))
        assertThat(result.head).isEmpty()
        assertThat(result.tail).isEmpty()
    }
}
