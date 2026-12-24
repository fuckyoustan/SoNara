package io.github.aedev.flow.ui.components.shared

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import io.github.aedev.flow.R

private const val LOGO_ASPECT = 1f

/** The SoNara mark, tinted with a theme colour so it follows every palette. Size it by width. */
@Composable
fun FlowLogo(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Icon(
        painter = painterResource(R.drawable.ic_sonara_mark_glyph),
        contentDescription = null,
        tint = color,
        modifier = modifier.aspectRatio(LOGO_ASPECT),
    )
}
