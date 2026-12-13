package io.github.aedev.flow.ui.components.googlelogin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.aedev.flow.data.account.GoogleAccountManager
import io.github.aedev.flow.data.account.GoogleAccountState
import io.github.aedev.flow.data.account.GoogleSession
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
    ) : ViewModel() {
        val state: StateFlow<GoogleAccountState> = manager.state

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
            viewModelScope.launch {
                manager.signIn(session)
                manager.markPromptAnswered()
            }
        }

        fun signOut() {
            viewModelScope.launch { manager.signOut() }
        }
    }
