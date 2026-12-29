package io.github.aedev.flow.ui.components.shared

import androidx.compose.ui.geometry.Rect
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CarouselCaptionTest {
    @Test
    fun `a fully visible mask keeps the caption full width`() {
        val layout = carouselCaptionLayout(Rect(0f, 0f, 100f, 20f), itemWidth = 100)

        assertThat(layout.left).isEqualTo(0)
        assertThat(layout.width).isEqualTo(100)
        assertThat(layout.alpha).isWithin(1e-5f).of(1f)
    }

    @Test
    fun `a sliding mask shifts the caption and fades it as it shrinks`() {
        val layout = carouselCaptionLayout(Rect(40f, 0f, 100f, 20f), itemWidth = 100)

        assertThat(layout.left).isEqualTo(40)
        assertThat(layout.width).isEqualTo(60)
        assertThat(layout.alpha).isWithin(1e-5f).of(0.2f)
    }

    @Test
    fun `a mostly hidden mask keeps half width and a transparent caption`() {
        val layout = carouselCaptionLayout(Rect(10f, 0f, 20f, 20f), itemWidth = 100)

        assertThat(layout.left).isEqualTo(10)
        assertThat(layout.width).isEqualTo(50)
        assertThat(layout.alpha).isWithin(1e-5f).of(0f)
    }

    @Test
    fun `a mask outside the item clamps to the item`() {
        val layout = carouselCaptionLayout(Rect(-20f, 0f, 200f, 20f), itemWidth = 100)

        assertThat(layout.left).isEqualTo(0)
        assertThat(layout.width).isEqualTo(100)
        assertThat(layout.alpha).isWithin(1e-5f).of(1f)
    }

    @Test
    fun `mask edges round inward`() {
        val layout = carouselCaptionLayout(Rect(10.2f, 0f, 59.8f, 20f), itemWidth = 100)

        assertThat(layout.left).isEqualTo(11)
        assertThat(layout.width).isEqualTo(50)
        assertThat(layout.alpha).isWithin(1e-5f).of(0f)
    }

    @Test
    fun `a zero width item has no caption alpha`() {
        val layout = carouselCaptionLayout(Rect(0f, 0f, 0f, 0f), itemWidth = 0)

        assertThat(layout.left).isEqualTo(0)
        assertThat(layout.width).isEqualTo(0)
        assertThat(layout.alpha).isWithin(1e-5f).of(0f)
    }
}
