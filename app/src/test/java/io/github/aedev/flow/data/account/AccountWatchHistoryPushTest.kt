package io.github.aedev.flow.data.account

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AccountWatchHistoryPushTest {
    @Test
    fun onlyYouTubeVideoIdsWithAnAccountAreReported() {
        assertThat(shouldReport("dQw4w9WgXcQ", signedIn = true)).isTrue()
        assertThat(shouldReport("dQw4w9WgXcQ", signedIn = false)).isFalse()
        assertThat(shouldReport("local:123", signedIn = true)).isFalse()
        assertThat(shouldReport("", signedIn = true)).isFalse()
    }

    @Test
    fun positionStaysInsideTheVideo() {
        assertThat(watchtimeSeconds(90_000, 60_000)).isEqualTo(60.0)
        assertThat(watchtimeSeconds(-5, 60_000)).isEqualTo(0.0)
        assertThat(watchtimeSeconds(12_500, 0)).isEqualTo(12.5)
    }
}
