package io.github.aedev.flow.ui.screens.home

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.R
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.ui.components.layout.navigation.LocalMediaNavigator
import io.github.aedev.flow.ui.components.layout.navigation.MediaNavigator
import io.github.aedev.flow.ui.components.shared.card.VideoCardSheetState
import io.github.aedev.flow.ui.components.shared.card.rememberVideoCardState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "en-w360dp-h800dp")
class HomeVideoCardTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val video =
        Video(
            id = "video",
            title = "A video title",
            channelId = "channel-id",
            channelName = "Channel",
            thumbnailUrl = "",
            duration = 724,
            viewCount = 42,
            uploadDate = "",
            timestamp = 0L,
        )
    private val sheets = VideoCardSheetState()
    private var openedChannel: String? = null
    private var plays = 0
    private var saves = 0

    private fun show(
        item: Video = video,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        dark: Boolean = false,
    ) {
        rule.setContent {
            val parent = LocalMediaNavigator.current
            val navigator =
                remember(parent) {
                    object : MediaNavigator by parent {
                        override fun openChannel(channelId: String) {
                            openedChannel = channelId
                        }
                    }
                }
            var liked by remember { mutableStateOf(false) }
            CompositionLocalProvider(
                LocalMediaNavigator provides navigator,
                LocalDensity provides Density(LocalDensity.current.density, fontScale),
                LocalLayoutDirection provides direction,
            ) {
                MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                    HomeVideoCardContent(
                        state = rememberVideoCardState(item).copy(thumbnailUrl = null, sheets = sheets),
                        liked = liked,
                        onLikedChange = { liked = it },
                        onSave = { saves++ },
                        onClick = { plays++ },
                        reason = null,
                        modifier = Modifier.width(320.dp),
                    )
                }
            }
        }
    }

    @Test
    fun actionsAndAvatarDoNotStartPlayback() {
        show()
        rule.onNodeWithText("12:04").assertIsDisplayed()
        val like = rule.onNodeWithText(context.getString(R.string.like))
        like.assertIsOff().performClick()
        like.assertIsOn().performClick()
        like.assertIsOff()
        rule.onNodeWithText(context.getString(R.string.save)).performClick()
        assertThat(saves).isEqualTo(1)
        assertThat(sheets.showQuickActions).isFalse()
        rule.onNodeWithContentDescription(context.getString(R.string.more_options)).performClick()
        assertThat(sheets.showQuickActions).isTrue()
        assertThat(saves).isEqualTo(1)
        rule.onNodeWithContentDescription(video.channelName).performClick()
        assertThat(openedChannel).isEqualTo(video.channelId)
        assertThat(plays).isEqualTo(0)
        rule.onNodeWithText(video.title).performClick()
        assertThat(plays).isEqualTo(1)
    }

    @Test
    fun largeRtlTextKeepsSeparateTouchTargetsBelowTheByline() {
        show(fontScale = 2f, direction = LayoutDirection.Rtl, dark = true)
        val avatar = rule.onNodeWithContentDescription(video.channelName).fetchSemanticsNode().touchBoundsInRoot
        val like = rule.onNodeWithText(context.getString(R.string.like)).fetchSemanticsNode().touchBoundsInRoot
        val save = rule.onNodeWithText(context.getString(R.string.save)).fetchSemanticsNode().touchBoundsInRoot
        val menu = rule.onNodeWithContentDescription(context.getString(R.string.more_options)).fetchSemanticsNode().touchBoundsInRoot
        val minimum = with(rule.density) { 48.dp.toPx() }
        listOf(avatar, like, save, menu).forEach {
            assertThat(it.width).isAtLeast(minimum)
            assertThat(it.height).isAtLeast(minimum)
        }
        assertThat(like.top).isAtLeast(avatar.bottom)
        assertThat(like.left).isGreaterThan(save.right)
        assertThat(save.left).isGreaterThan(menu.right)
    }

    @Test
    fun liveCountSharesOneLineWithTheChannelWithoutAnEmptyDate() {
        show(video.copy(isLive = true, duration = 0))
        rule.onNodeWithText(context.getString(R.string.status_live)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.video_metadata_short_template, video.channelName, "42")).assertIsDisplayed()
    }

    @Test
    fun premiereKeepsTheChannelAndScheduleWithoutAViewCount() {
        show(video.copy(isUpcoming = true, viewCount = 0))
        rule.onNodeWithText(context.getString(R.string.status_upcoming)).assertIsDisplayed()
        val schedule = context.getString(R.string.premiere_soon)
        rule.onNodeWithText(context.getString(R.string.video_metadata_short_template, video.channelName, schedule)).assertIsDisplayed()
    }
}
