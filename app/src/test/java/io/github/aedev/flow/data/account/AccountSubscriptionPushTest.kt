package io.github.aedev.flow.data.account

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class AccountSubscriptionPushTest {
    @Test
    fun onlyChannelIdsWithAnAccountArePushed() {
        assertThat(shouldPush("UCabc", signedIn = true)).isTrue()
        assertThat(shouldPush("UCabc", signedIn = false)).isFalse()
        assertThat(shouldPush("MPREb_x", signedIn = true)).isFalse()
        assertThat(shouldPush("", signedIn = true)).isFalse()
    }

    @Test
    fun aFailureIsRetriedOnceThenGivenUp() =
        runTest {
            var calls = 0
            val sent =
                sendWithRetry(0) {
                    calls++
                    false
                }
            assertThat(sent).isFalse()
            assertThat(calls).isEqualTo(2)
        }

    @Test
    fun aSuccessOnTheSecondTryCounts() =
        runTest {
            var calls = 0
            assertThat(sendWithRetry(0) { ++calls == 2 }).isTrue()
        }

    @Test
    fun aThrowCountsAsAFailureAndIsRetried() =
        runTest {
            var calls = 0
            assertThat(sendWithRetry(0) { if (++calls == 1) error("offline") else true }).isTrue()
        }

    @Test
    fun aFirstSuccessSendsOnce() =
        runTest {
            var calls = 0
            val sent =
                sendWithRetry(0) {
                    calls++
                    true
                }
            assertThat(sent).isTrue()
            assertThat(calls).isEqualTo(1)
        }

    @Test
    fun theNewestWishForAChannelReplacesTheOlderOne() {
        val queue =
            emptyList<PendingSubscriptionOperation>()
                .withOperation(PendingSubscriptionOperation("UCa", subscribed = true, lastAttemptAt = 1))
                .withOperation(PendingSubscriptionOperation("UCb", subscribed = true, lastAttemptAt = 2))
                .withOperation(PendingSubscriptionOperation("UCa", subscribed = false, lastAttemptAt = 3))
        assertThat(queue.map { it.channelId }).containsExactly("UCb", "UCa").inOrder()
        assertThat(queue.last().subscribed).isFalse()
    }
}
