package io.github.aedev.flow.ui.components.home

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "en-w360dp-h800dp")
class HomePreviewControlsTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private var muteToggles = 0
    private var captionToggles = 0
    private var seeks = 0
    private var opens = 0
    private var lastSeekMs = -1L

    private fun show(
        width: Dp,
        height: Dp,
        direction: LayoutDirection = LayoutDirection.Ltr,
        fontScale: Float = 1f,
        buffering: Boolean = false,
    ) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides direction,
                LocalDensity provides Density(density.density, fontScale),
            ) {
                MaterialTheme {
                    Box(Modifier.width(width).height(height).testTag("preview")) {
                        val state =
                            remember {
                                HomePreviewControlsState(
                                    muted = true,
                                    hasCaptions = true,
                                    captionsOn = false,
                                    buffering = buffering,
                                    playing = false,
                                    durationMs = 60_000L,
                                    storyboard = emptyList(),
                                )
                            }
                        HomePreviewControls(
                            state = state,
                            readPositionMs = { 10_000L },
                            onToggleMute = { muteToggles++ },
                            onToggleCaptions = { captionToggles++ },
                            onSeekTo = {
                                seeks++
                                lastSeekMs = it
                            },
                            onOpen = { opens++ },
                        )
                    }
                }
            }
        }
    }

    private fun tapControl(label: Int) {
        val description = context.getString(label)
        val target = hasContentDescription(description) or hasText(description)
        if (rule.onAllNodes(target).fetchSemanticsNodes().isEmpty()) {
            rule.onNodeWithContentDescription(context.getString(R.string.more_options)).performTouchInput { click() }
            rule.mainClock.advanceTimeBy(300L)
        }
        rule.onNode(target).performTouchInput { click() }
    }

    @Test
    fun smallestThumbnailCanToggleCaptionsWithoutSeeking() {
        show(132.dp, 82.5.dp)
        tapControl(R.string.home_preview_captions_on)
        assertThat(captionToggles).isEqualTo(1)
        assertThat(seeks).isEqualTo(0)
        assertThat(opens).isEqualTo(0)
    }

    @Test
    fun narrowRtlThumbnailCanToggleMuteWithoutSeeking() {
        show(148.dp, 92.5.dp, LayoutDirection.Rtl)
        tapControl(R.string.home_preview_unmute)
        assertThat(muteToggles).isEqualTo(1)
        assertThat(seeks).isEqualTo(0)
        assertThat(opens).isEqualTo(0)
    }

    @Test
    fun narrowRtlThumbnailCanToggleCaptionsWithoutSeeking() {
        show(148.dp, 92.5.dp, LayoutDirection.Rtl)
        tapControl(R.string.home_preview_captions_on)
        assertThat(captionToggles).isEqualTo(1)
        assertThat(seeks).isEqualTo(0)
        assertThat(opens).isEqualTo(0)
    }

    @Test
    fun compactMenuKeepsCaptionsAvailableAfterIdleWithLargeText() {
        show(132.dp, 82.5.dp, fontScale = 2f, buffering = true)
        rule.mainClock.advanceTimeBy(HomePreviewControlsPolicy.AUTO_HIDE_MS + 100L)
        tapControl(R.string.home_preview_captions_on)
        assertThat(captionToggles).isEqualTo(1)
        assertThat(seeks).isEqualTo(0)
        assertThat(opens).isEqualTo(0)
    }

    @Test
    fun compactLtrSeekUsesOnlyTheTrackOutsideTheMenuStrip() {
        show(132.dp, 82.5.dp)
        seekAtTrackFraction(LayoutDirection.Ltr, 0.25f)
    }

    @Test
    fun compactRtlSeekUsesPhysicalProgressOutsideTheMenuStrip() {
        show(132.dp, 82.5.dp, LayoutDirection.Rtl)
        seekAtTrackFraction(LayoutDirection.Rtl, 0.75f)
    }

    private fun seekAtTrackFraction(
        direction: LayoutDirection,
        fraction: Float,
    ) {
        rule.onNodeWithTag("preview").performTouchInput {
            val strip = 48.dp.toPx()
            val trackX = (width - strip) * fraction
            click(Offset(if (direction == LayoutDirection.Rtl) strip + trackX else trackX, height - strip / 2f))
        }
        assertThat(seeks).isEqualTo(1)
        assertThat(lastSeekMs).isWithin(1_000L).of((60_000L * fraction).toLong())
        assertThat(muteToggles).isEqualTo(0)
        assertThat(captionToggles).isEqualTo(0)
        assertThat(opens).isEqualTo(0)
    }
}
