package io.github.aedev.flow.ui.components.googlelogin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.aedev.flow.data.account.GoogleAccountManager
import io.github.aedev.flow.data.account.GoogleAccountState
import io.github.aedev.flow.data.account.GoogleLibrarySync
import io.github.aedev.flow.data.account.GoogleSession
import io.github.aedev.flow.data.account.GoogleSyncReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Google account state and actions shared by the first-launch prompt and the profile settings. */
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

        fun signIn(session: GoogleSession) {
            _promptVisible.value = false
            // Set before signing in, or the prompt's own first sync starts a second one beside this.
            synced = true
            viewModelScope.launch {
                manager.signIn(session)
                manager.markPromptAnswered()
                runSync()
            }
        }

        /** Pulls the account's playlists, liked songs and Watch later into the app. */
        fun syncNow() {
            viewModelScope.launch { runSync() }
        }

        fun consumeReport() {
            _report.value = null
        }

        /** Syncs once per launch for an account that was already signed in. */
        fun ensureSynced() {
            if (!synced) viewModelScope.launch { runSync() }
        }

        private var synced = false

        private suspend fun runSync() {
            synced = true
            _report.value = librarySync.sync()
        }

        /** A quick pull of the account's latest watch history; the screens read it from the local history. */
        suspend fun refreshHistory() {
            librarySync.refreshHistory()
        }

        /** Moves to another saved account, then pulls that account's library. */
        fun switchTo(id: String) {
            viewModelScope.launch {
                manager.switchTo(id)
                runSync()
            }
        }

        /** Empties the WebView's sign-in so the login page offers a fresh account; [onReady] opens it. */
        fun prepareAddAccount(onReady: () -> Unit) {
            viewModelScope.launch {
                manager.prepareAddAccount()
                onReady()
            }
        }

        fun signOut() {
            viewModelScope.launch { manager.signOut() }
        }
    }
