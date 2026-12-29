package io.github.aedev.flow.ui.components.shared

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ArtistShapeChoiceTest {
    @Test
    fun `blank seeds keep the default shape`() {
        assertThat(artistShapeChoice(null)).isNull()
        assertThat(artistShapeChoice("")).isNull()
        assertThat(artistShapeChoice("   ")).isNull()
    }

    @Test
    fun `the same seed always chooses the same polygon and rotation`() {
        val first = artistShapeChoice("UC1234567890")
        val second = artistShapeChoice("UC1234567890")

        assertThat(first).isNotNull()
        assertThat(first).isEqualTo(second)
        val choice = first!!
        assertThat(choice.polygonIndex).isAtLeast(0)
        assertThat(choice.polygonIndex).isLessThan(9)
        assertThat(choice.rotationStep).isAtLeast(0)
        assertThat(choice.rotationStep).isLessThan(8)
    }

    @Test
    fun `varied artist seeds cover more than one shape and rotation`() {
        val choices =
            listOf(
                "UC_alpha",
                "UC_beta",
                "UC_gamma",
                "UC_delta",
                "UC_epsilon",
                "UC_zeta",
                "UC_eta",
                "UC_theta",
                "UC_iota",
                "UC_kappa",
                "UC_lambda",
                "UC_mu",
            ).mapNotNull(::artistShapeChoice)

        assertThat(choices).hasSize(12)
        assertThat(choices.map { it.polygonIndex }.distinct().size).isGreaterThan(1)
        assertThat(choices.map { it.rotationStep }.distinct().size).isGreaterThan(1)
    }

    @Test
    fun `a seed always yields a shape even when its hash is the signed minimum`() {
        assertThat(artistShapeChoice("polygenelubricants")).isNotNull()
    }
}
