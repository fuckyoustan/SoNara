package io.github.aedev.flow.ui.components.googlelogin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.aedev.flow.data.account.GoogleAccountManager
import io.github.aedev.flow.data.account.GoogleAccountState
import io.github.aedev.flow.data.account.GoogleChannel
import io.github.aedev.flow.data.account.GoogleLibrarySync
import io.github.aedev.flow.data.account.GoogleLoginCandidate
import io.github.aedev.flow.data.account.GoogleSyncReport
import io.github.aedev.flow.data.account.GoogleTokenCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Google account state and actions shared by the first-launch prompt, the profile settings and the sign-in dialog. */
@HiltViewModel
class GoogleLoginViewModel
    @Inject
    constructor(
        private val manager: GoogleAccountManager,
        private val librarySync: GoogleLibrarySync,
    ) : ViewModel() {
        val state: StateFlow<GoogleAccountState> = manager.state

        val syncing: StateFlow<Boolean> = librarySync.syncing

        private val _report = MutableStateFlow<GoogleSyncReport?>(null)
        val report: StateFlow<GoogleSyncReport?> = _report.asStateFlow()

        private val _promptVisible = MutableStateFlow(false)
        val promptVisible: StateFlow<Boolean> = _promptVisible.asStateFlow()

        private var evaluated = false

        /** Shows the prompt once: only for a signed-out user who has not answered it yet. */
        fun evaluate() {
            if (evaluated) return
            evaluated = true
            viewModelScope.launch {
                if (!manager.promptAnswered() && !manager.state.value.signedIn) _promptVisible.value = true
            }
        }

        fun dismissPrompt() {
            _promptVisible.value = false
            viewModelScope.launch { manager.markPromptAnswered() }
        }

        /** The account's channels with the page-captured credentials; throws when the list cannot be read. */
        suspend fun discoverChannels(candidate: GoogleLoginCandidate): List<GoogleChannel> =
            manager.discoverChannels(candidate).getOrThrow()

        /** Validates and stores the sign-in, Metrolist method; throws when YouTube refuses it. */
        suspend fun completeSignIn(
            candidate: GoogleLoginCandidate,
            channel: GoogleChannel? = null,
        ) {
            manager.signInValidated(candidate, channel).getOrThrow()
            _promptVisible.value = false
            manager.markPromptAnswered()
            runSync()
        }

        /** Reads a pasted token, validates it the same way and stores it; throws when it is refused. */
        suspend fun signInWithToken(tokenText: String) {
            val token = GoogleTokenCodec.parse(tokenText)
            manager.signInWithToken(token).getOrThrow()
            _promptVisible.value = false
            manager.markPromptAnswered()
            runSync()
        }

        /** The stored session as the token text another device can paste. */
        suspend fun tokenText(): String? = manager.tokenText()

        fun consumeReport() {
            _report.value = null
        }

        /** Syncs once per launch for an account that was already signed in. */
        fun ensureSynced() {
            if (synced) return
            synced = true
            viewModelScope.launch { librarySync.syncOncePerLaunch()?.let { _report.value = it } }
        }

        /** Syncs the signed-in account's library right now, from the sync row in the profiles settings. */
        fun syncNow() {
            if (syncing.value) return
            viewModelScope.launch { runSync() }
        }

        private var synced = false

        private suspend fun runSync() {
            synced = true
            _report.value = librarySync.sync()
        }

        fun signOut() {
            viewModelScope.launch { manager.signOut() }
        }
    }
