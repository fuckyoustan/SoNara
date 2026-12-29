package io.github.aedev.flow.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SonaraShapesTest {
    private val density = Density(1f)
    private val box = Size(100f, 100f)

    private fun corner(shape: Shape): Float = (shape as RoundedCornerShape).topStart.toPx(box, density)

    @Test
    fun `corner sizes never decrease from extra small to extra large`() {
        val sizes =
            listOf(sonaraShapes.extraSmall, sonaraShapes.small, sonaraShapes.medium, sonaraShapes.large, sonaraShapes.extraLarge)
                .map(::corner)
        assertThat(sizes).isInOrder()
    }

    @Test
    fun `the scale uses the SoNara corner tokens`() {
        assertThat(corner(sonaraShapes.medium)).isEqualTo(SonaraCorners.Medium.value)
        assertThat(corner(sonaraShapes.extraLarge)).isEqualTo(SonaraCorners.ExtraLarge.value)
    }
}
