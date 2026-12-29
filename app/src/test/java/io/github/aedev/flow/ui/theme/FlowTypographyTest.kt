package io.github.aedev.flow.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.google.common.truth.Truth.assertThat
import org.junit.Test

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class FlowTypographyTest {
    private fun Typography.allRoles(): List<TextStyle> =
        listOf(
            displayLarge,
            displayMedium,
            displaySmall,
            headlineLarge,
            headlineMedium,
            headlineSmall,
            titleLarge,
            titleMedium,
            titleSmall,
            bodyLarge,
            bodyMedium,
            bodySmall,
            labelLarge,
            labelMedium,
            labelSmall,
            displayLargeEmphasized,
            displayMediumEmphasized,
            displaySmallEmphasized,
            headlineLargeEmphasized,
            headlineMediumEmphasized,
            headlineSmallEmphasized,
            titleLargeEmphasized,
            titleMediumEmphasized,
            titleSmallEmphasized,
            bodyLargeEmphasized,
            bodyMediumEmphasized,
            bodySmallEmphasized,
            labelLargeEmphasized,
            labelMediumEmphasized,
            labelSmallEmphasized,
        )

    @Test
    fun `every role and its emphasized form use the chosen family`() {
        val roles = flowTypography(FontFamily.Serif).allRoles()
        assertThat(roles).hasSize(30)
        roles.forEach { assertThat(it.fontFamily).isEqualTo(FontFamily.Serif) }
    }

    @Test
    fun `display and headline small keep Material's metrics`() {
        val material = Typography()
        val flow = flowTypography(FlowFontFamily)
        assertThat(flow.displaySmall).isEqualTo(material.displaySmall.copy(fontFamily = FlowFontFamily))
        assertThat(flow.headlineSmall).isEqualTo(material.headlineSmall.copy(fontFamily = FlowFontFamily))
        assertThat(flow.displaySmall.fontSize).isEqualTo(36.sp)
        assertThat(flow.headlineSmall.fontSize).isEqualTo(24.sp)
    }

    @Test
    fun `the system font scale is SoNara's`() {
        val flow = flowTypography(FlowFontFamily)
        assertThat(flow.displayLarge.fontSize).isEqualTo(34.sp)
        assertThat(flow.displayLarge.fontWeight).isEqualTo(FontWeight.Bold)
        assertThat(flow.titleLarge.fontSize).isEqualTo(18.sp)
        assertThat(flow.bodyMedium.letterSpacing).isEqualTo(0.2.sp)
        assertThat(flow.displayLarge.letterSpacing).isEqualTo((-0.5).sp)
        assertThat(flow.headlineMedium.letterSpacing).isEqualTo((-0.25).sp)
        assertThat(flow.titleLarge.fontWeight).isEqualTo(FontWeight.SemiBold)
        assertThat(flow.titleMedium.fontWeight).isEqualTo(FontWeight.SemiBold)
        assertThat(flow.labelSmall.fontSize).isEqualTo(11.sp)
        assertThat(flow.displayLargeEmphasized.fontWeight).isEqualTo(FontWeight.ExtraBold)
        assertThat(flow.bodyLargeEmphasized.fontWeight).isEqualTo(FontWeight.Medium)
        assertThat(Typography).isEqualTo(flow)
    }
}
