package io.github.aedev.flow.platform.memory

import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import io.github.aedev.flow.player.EnhancedMusicPlayerManager
import io.github.aedev.flow.player.EnhancedPlayerManager
import io.github.aedev.flow.utils.cipher.CipherDeobfuscator
import io.github.aedev.flow.utils.potoken.PoTokenGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** When the background WebViews may go: only while the app is hidden and nothing is playing. */
internal object WebViewIdlePolicy {
    const val IDLE_DELAY_MS = 120_000L

    fun mayRelease(
        appVisible: Boolean,
        playing: Boolean,
    ): Boolean = !appVisible && !playing
}

/**
 * The BotGuard and cipher-fallback WebViews each keep a renderer process alive for as long as they exist.
 * Once the app has been hidden for [WebViewIdlePolicy.IDLE_DELAY_MS] with nothing playing they are destroyed;
 * the next video that needs one builds it again, which costs one attestation or one script load.
 */
object WebViewIdleRelease : DefaultLifecycleObserver {
    private const val TAG = "WebViewIdleRelease"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pending: Job? = null

    fun install() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    override fun onStart(owner: LifecycleOwner) {
        pending?.cancel()
        pending = null
    }

    override fun onStop(owner: LifecycleOwner) {
        pending?.cancel()
        pending =
            scope.launch {
                while (true) {
                    delay(WebViewIdlePolicy.IDLE_DELAY_MS)
                    if (WebViewIdlePolicy.mayRelease(appVisible = false, playing = isAnythingPlaying())) break
                }
                runCatching {
                    PoTokenGenerator.release()
                    CipherDeobfuscator.releaseWebView()
                    Log.d(TAG, "Released idle WebViews")
                }.onFailure { Log.w(TAG, "Could not release idle WebViews: ${it.message}") }
            }
    }

    private fun isAnythingPlaying(): Boolean =
        EnhancedPlayerManager.getInstance().isPlaying() || EnhancedMusicPlayerManager.playerState.value.isPlaying
}
