package io.github.aedev.flow.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** SoNara's corner radii, one step rounder than Material's defaults at the small and medium ends. */
object SonaraCorners {
    val ExtraSmall = 6.dp
    val Small = 10.dp
    val Medium = 14.dp
    val Large = 18.dp
    val ExtraLarge = 28.dp
}

val sonaraShapes: Shapes =
    Shapes(
        extraSmall = RoundedCornerShape(SonaraCorners.ExtraSmall),
        small = RoundedCornerShape(SonaraCorners.Small),
        medium = RoundedCornerShape(SonaraCorners.Medium),
        large = RoundedCornerShape(SonaraCorners.Large),
        extraLarge = RoundedCornerShape(SonaraCorners.ExtraLarge),
    )
