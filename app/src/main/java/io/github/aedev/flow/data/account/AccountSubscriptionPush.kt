package io.github.aedev.flow.data.account

import android.content.Context
import android.util.Log
import io.github.aedev.flow.innertube.YouTube
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Sends a subscribe or unsubscribe made in the app to the signed-in YouTube account, so the channel does not
 * have to be subscribed to twice. Fire and forget: the app's own list has already changed. A push that still
 * fails after one retry is kept in [GooglePendingEngagementStore] and replayed by the next library sync.
 */
object AccountSubscriptionPush {
    private const val TAG = "AccountSubscriptionPush"
    private const val RETRY_DELAY_MS = 2_000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun push(
        context: Context,
        channelId: String,
        subscribe: Boolean,
    ) {
        if (!shouldPush(channelId, signedIn = YouTube.cookie != null)) return
        val pending = GooglePendingEngagementStore(context.applicationContext)
        scope.launch {
            val sent = sendWithRetry(delayMs = RETRY_DELAY_MS) { YouTube.subscribeChannel(channelId, subscribe).reachedAccount() }
            if (sent) {
                runCatching { pending.remove(channelId) }
            } else {
                Log.w(TAG, "Could not ${if (subscribe) "subscribe to" else "unsubscribe from"} $channelId on YouTube, queued for sync")
                runCatching { pending.put(PendingSubscriptionOperation(channelId, subscribe, System.currentTimeMillis())) }
            }
        }
    }
}

internal fun Result<HttpResponse>.reachedAccount(): Boolean = getOrNull()?.status?.isSuccess() == true

/** Only real channel ids go to YouTube, and only with an account signed in. */
internal fun shouldPush(
    channelId: String,
    signedIn: Boolean,
): Boolean = signedIn && channelId.startsWith("UC")

/** Tries [send] once more after [delayMs] when it reports failure or throws; returns whether it got through. */
internal suspend fun sendWithRetry(
    delayMs: Long,
    send: suspend () -> Boolean,
): Boolean {
    repeat(2) { attempt ->
        if (runCatching { send() }.getOrDefault(false)) return true
        if (attempt == 0) delay(delayMs)
    }
    return false
}
