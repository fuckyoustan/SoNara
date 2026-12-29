package io.github.aedev.flow.ui.screens.home

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.R
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.ui.components.layout.navigation.LocalMediaNavigator
import io.github.aedev.flow.ui.components.layout.navigation.MediaNavigator
import io.github.aedev.flow.ui.components.shared.LocalDateDisplaySettings
import io.github.aedev.flow.ui.components.shared.card.LocalVideoCardThumbnailOverlay
import io.github.aedev.flow.ui.components.shared.card.VideoCardSheetState
import io.github.aedev.flow.ui.components.shared.card.rememberVideoCardState
import io.github.aedev.flow.ui.theme.FlowPalettes
import io.github.aedev.flow.ui.theme.ThemeMode
import io.github.aedev.flow.ui.theme.ThemeVariant
import io.github.aedev.flow.ui.theme.contrastRatio
import io.github.aedev.flow.ui.theme.toColorScheme
import io.github.aedev.flow.utils.DateDisplayMode
import io.github.aedev.flow.utils.DateDisplaySettings
import io.github.aedev.flow.utils.formatPremiereDate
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
    private var commentOpens = 0

    private fun show(
        item: Video = video,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        dark: Boolean = false,
        width: Dp = 320.dp,
        saved: Boolean = false,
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
                LocalDateDisplaySettings provides DateDisplaySettings(globalMode = DateDisplayMode.EXACT),
                LocalDensity provides Density(LocalDensity.current.density, fontScale),
                LocalLayoutDirection provides direction,
                LocalVideoCardThumbnailOverlay provides { Box(Modifier.fillMaxSize().testTag("thumbnail")) },
            ) {
                MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                    HomeVideoCardContent(
                        state = rememberVideoCardState(item).copy(thumbnailUrl = null, sheets = sheets),
                        liked = liked,
                        saved = saved,
                        onLikedChange = { liked = it },
                        onComments = { commentOpens++ },
                        onSave = { saves++ },
                        onClick = { plays++ },
                        reason = null,
                        cardWidth = width,
                        modifier = Modifier.width(width),
                    )
                }
            }
        }
    }

    @Test
    fun actionsAndAvatarDoNotStartPlayback() {
        show()
        rule.onNodeWithText("12:04").assertIsDisplayed()
        val like = rule.onNodeWithContentDescription(context.getString(R.string.like))
        like.assertIsOff().performClick()
        like.assertIsOn().performClick()
        like.assertIsOff()
        rule.onNodeWithContentDescription(context.getString(R.string.comments)).performClick()
        assertThat(commentOpens).isEqualTo(1)
        rule.onNodeWithContentDescription(context.getString(R.string.save)).performClick()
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
        val like = rule.onNodeWithContentDescription(context.getString(R.string.like)).fetchSemanticsNode().touchBoundsInRoot
        val save = rule.onNodeWithContentDescription(context.getString(R.string.save)).fetchSemanticsNode().touchBoundsInRoot
        val menu = rule.onNodeWithContentDescription(context.getString(R.string.more_options)).fetchSemanticsNode().touchBoundsInRoot
        val minimum = with(rule.density) { 48.dp.toPx() }
        listOf(avatar, like, save, menu).forEach {
            assertThat(it.width).isAtLeast(minimum)
            assertThat(it.height).isAtLeast(minimum)
        }
        assertThat(like.top).isAtLeast(avatar.bottom)
        assertThat(like.left).isGreaterThan(save.right)
        assertThat(menu.bottom).isAtMost(like.top)
        assertThat(menu.right).isAtMost(avatar.left)
    }

    @Test
    fun pinnedColumnsKeepAllThreeActionsReachable() {
        show(width = 156.dp)
        val like = rule.onNodeWithContentDescription(context.getString(R.string.like))
        val save = rule.onNodeWithContentDescription(context.getString(R.string.save))
        val more = rule.onNodeWithContentDescription(context.getString(R.string.more_options))
        val minimum = with(rule.density) { 48.dp.toPx() }
        val bounds = listOf(like, save, more).map { it.assertIsDisplayed().fetchSemanticsNode().boundsInRoot }
        bounds.forEach {
            assertThat(it.width).isAtLeast(minimum)
            assertThat(it.height).isAtLeast(minimum)
        }
        assertThat(bounds[0].right).isLessThan(bounds[1].left)
        assertThat(bounds[2].bottom).isAtMost(bounds[0].top)
        like.performClick().assertIsOn()
        save.performClick()
        more.performClick()
        assertThat(saves).isEqualTo(1)
        assertThat(sheets.showQuickActions).isTrue()
        assertThat(plays).isEqualTo(0)
    }

    @Test
    fun compactChannelAndMenuShareOneLine() {
        show(width = 156.dp)
        val channel = rule.onNodeWithText(video.channelName, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val avatar = rule.onNodeWithContentDescription(video.channelName).fetchSemanticsNode().boundsInRoot
        val menu = rule.onNodeWithContentDescription(context.getString(R.string.more_options)).fetchSemanticsNode().boundsInRoot
        assertThat(channel.center.y).isWithin(1f).of(menu.center.y)
        assertThat(channel.center.y).isWithin(1f).of(avatar.center.y)
        assertThat(channel.right).isAtMost(menu.left)
    }

    @Test
    fun compactCommentTargetDoesNotOverlapLikeOrSave() {
        show(width = 148.dp)
        val bounds =
            listOf(R.string.like, R.string.comments, R.string.save).map {
                rule
                    .onNodeWithContentDescription(context.getString(it))
                    .assertIsDisplayed()
                    .fetchSemanticsNode()
                    .boundsInRoot
            }
        val minimum = with(rule.density) { 48.dp.toPx() }
        val cardWidth = with(rule.density) { 148.dp.toPx() }
        bounds.forEach {
            assertThat(it.width).isAtLeast(minimum)
            assertThat(it.left).isAtLeast(0f)
            assertThat(it.right).isAtMost(cardWidth)
        }
        assertThat(bounds[0].right).isAtMost(bounds[1].left)
        assertThat(bounds[1].right).isAtMost(bounds[2].left)
    }

    @Test
    fun compactRtlChannelRemainsBesideMenuWithLargeText() {
        show(width = 156.dp, fontScale = 2f, direction = LayoutDirection.Rtl, dark = true)
        val channel = rule.onNodeWithText(video.channelName, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val menu = rule.onNodeWithContentDescription(context.getString(R.string.more_options)).fetchSemanticsNode().boundsInRoot
        assertThat(channel.center.y).isWithin(1f).of(menu.center.y)
        assertThat(channel.left).isAtLeast(menu.right)
    }

    @Test
    fun compactThumbnailUsesTheApprovedTallerCrop() {
        show(width = 156.dp)
        val thumbnail = rule.onNodeWithTag("thumbnail", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertThat(thumbnail.width / thumbnail.height).isWithin(0.02f).of(1.6f)
    }

    @Test
    fun savedVideoOpensItsSheetWithoutOptimisticallyClearingState() {
        show(width = 156.dp, saved = true)
        val save = rule.onNodeWithContentDescription(context.getString(R.string.save))
        save.assertIsOn().performClick().assertIsOn()
        assertThat(saves).isEqualTo(1)
        assertThat(plays).isEqualTo(0)
    }

    @Test
    fun fallbackAccentIsReadableOnLightAndDarkContainers() {
        rule.setContent {
            val palette = FlowPalettes.forMode(ThemeMode.DARK)
            for (variant in listOf(ThemeVariant.LIGHT, ThemeVariant.DARK)) {
                MaterialTheme(colorScheme = palette.colorsFor(variant).toColorScheme(variant)) {
                    val tint = rememberHomeCardTint()
                    assertThat(contrastRatio(tint.accent, tint.container)).isAtLeast(4.5f)
                }
            }
        }
    }

    @Test
    fun liveCountSitsUnderTheChannelWithoutAnEmptyDate() {
        show(video.copy(isLive = true, duration = 0))
        rule.onNodeWithText(context.getString(R.string.status_live)).assertIsDisplayed()
        val channel = rule.onNodeWithText(video.channelName, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val count = rule.onNodeWithText("42", useUnmergedTree = true)
        count.assertIsDisplayed()
        assertThat(count.fetchSemanticsNode().boundsInRoot.top).isAtLeast(channel.bottom)
    }

    @Test
    fun premiereKeepsTheChannelAndScheduleWithoutAViewCount() {
        show(video.copy(isUpcoming = true, viewCount = 0))
        rule.onNodeWithText(context.getString(R.string.status_upcoming)).assertIsDisplayed()
        rule.onNodeWithText(video.channelName, useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.premiere_soon), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun longChannelCannotPushThePremiereTimeOffTheCard() {
        val release = System.currentTimeMillis() + 86_400_000L
        val item = video.copy(channelName = "Long channel name ".repeat(12).trim(), isUpcoming = true, timestamp = release)
        show(item)
        val channel = rule.onNodeWithText(item.channelName, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val schedule = context.getString(R.string.premiere_date_prefix, formatPremiereDate(release))
        val date = rule.onNodeWithText(schedule, useUnmergedTree = true).assertIsDisplayed()
        assertThat(date.fetchSemanticsNode().boundsInRoot.top).isAtLeast(channel.bottom)
    }
}
