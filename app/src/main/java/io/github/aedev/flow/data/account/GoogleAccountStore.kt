package io.github.aedev.flow.data.account

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.aedev.flow.data.local.KeystoreSecretBox
import io.github.aedev.flow.data.local.safePreferencesDataStore
import io.github.aedev.flow.data.profile.StoreScope
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.googleAccountDataStore by safePreferencesDataStore(name = "google_account", scope = StoreScope.PROFILE_PRIVATE)

private val KEY_SESSION = stringPreferencesKey("session")
private val KEY_PROFILE = stringPreferencesKey("profile")
private val KEY_PROMPT_ANSWERED = booleanPreferencesKey("prompt_answered")

/**
 * What a Google sign-in leaves behind, Metrolist method: the YouTube cookies, the visitor id, the
 * account id YouTube acts on behalf of, the session index, and the brand channel page id when the
 * session acts as one.
 */
@Serializable
data class GoogleSession(
    val cookie: String,
    val dataSyncId: String? = null,
    val visitorData: String? = null,
    val authUser: String? = null,
    val delegatedSessionId: String? = null,
)

/** The account header YouTube returns for a session; shown in settings, never used to authenticate. */
@Serializable
data class GoogleProfile(
    val name: String,
    val email: String? = null,
    val channelHandle: String? = null,
    val thumbnailUrl: String? = null,
)

/**
 * The signed-in Google account, sealed by the Keystore. Per profile and never backed up: a cookie copied to
 * another install would be a signed-in session that the owner never started there.
 */
@Singleton
class GoogleAccountStore
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val store = context.googleAccountDataStore

        suspend fun session(): GoogleSession? = read(KEY_SESSION, GoogleSession.serializer())

        suspend fun profile(): GoogleProfile? = read(KEY_PROFILE, GoogleProfile.serializer())

        /** Whether the first-launch sign-in prompt was answered. Survives [clear]: signing out must not bring the prompt back. */
        suspend fun promptAnswered(): Boolean = store.data.first()[KEY_PROMPT_ANSWERED] == true

        suspend fun markPromptAnswered() {
            store.edit { it[KEY_PROMPT_ANSWERED] = true }
        }

        suspend fun saveSession(session: GoogleSession) {
            val sealed = KeystoreSecretBox.seal(Json.encodeToString(GoogleSession.serializer(), session))
            store.edit { it[KEY_SESSION] = sealed }
        }

        suspend fun saveProfile(profile: GoogleProfile) {
            val sealed = KeystoreSecretBox.seal(Json.encodeToString(GoogleProfile.serializer(), profile))
            store.edit { it[KEY_PROFILE] = sealed }
        }

        suspend fun clear() {
            store.edit {
                it.remove(KEY_SESSION)
                it.remove(KEY_PROFILE)
            }
        }

        /** A value that no longer opens (the Keystore key went with the app's data) reads as signed out. */
        private suspend fun <T> read(
            key: androidx.datastore.preferences.core.Preferences.Key<String>,
            serializer: kotlinx.serialization.KSerializer<T>,
        ): T? =
            store.data
                .first()[key]
                ?.let(KeystoreSecretBox::open)
                ?.takeIf { it.isNotEmpty() }
                ?.let { runCatching { Json.decodeFromString(serializer, it) }.getOrNull() }
    }
