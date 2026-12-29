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
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.googleAccountDataStore by safePreferencesDataStore(name = "google_account", scope = StoreScope.PROFILE_PRIVATE)

private val KEY_SESSION = stringPreferencesKey("session")
private val KEY_PROFILE = stringPreferencesKey("profile")
private val KEY_ACCOUNTS = stringPreferencesKey("accounts")
private val KEY_ACTIVE = stringPreferencesKey("active_account")
private val KEY_PROMPT_ANSWERED = booleanPreferencesKey("prompt_answered")

/** What a Google sign-in leaves behind: the YouTube cookies and the account id YouTube acts on behalf of. */
@Serializable
data class GoogleSession(
    val cookie: String,
    val dataSyncId: String? = null,
)

/** The account header YouTube returns for a session; shown in settings, never used to authenticate. */
@Serializable
data class GoogleProfile(
    val name: String,
    val email: String? = null,
    val channelHandle: String? = null,
    val thumbnailUrl: String? = null,
)

/** One Google account kept on this device; [id] is stable across sign-ins of the same account. */
@Serializable
data class SavedGoogleAccount(
    val id: String,
    val session: GoogleSession,
    val profile: GoogleProfile? = null,
)

/**
 * The Google accounts signed in on this profile, one of them active, sealed by the Keystore. Per profile and never
 * backed up: a cookie copied to another install would be a signed-in session that the owner never started there.
 */
@Singleton
class GoogleAccountStore
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val store = context.googleAccountDataStore

        /** The saved accounts; a session saved before several accounts were kept becomes the only one. */
        suspend fun accounts(): List<SavedGoogleAccount> {
            read(KEY_ACCOUNTS, ListSerializer(SavedGoogleAccount.serializer()))?.let { return it }
            val legacy = read(KEY_SESSION, GoogleSession.serializer()) ?: return emptyList()
            val account = SavedGoogleAccount(accountId(legacy), legacy, read(KEY_PROFILE, GoogleProfile.serializer()))
            save(listOf(account), account.id)
            return listOf(account)
        }

        suspend fun activeId(): String? = store.data.first()[KEY_ACTIVE]

        suspend fun save(
            accounts: List<SavedGoogleAccount>,
            activeId: String?,
        ) {
            val sealed = KeystoreSecretBox.seal(Json.encodeToString(ListSerializer(SavedGoogleAccount.serializer()), accounts))
            store.edit {
                it[KEY_ACCOUNTS] = sealed
                if (activeId != null) it[KEY_ACTIVE] = activeId else it.remove(KEY_ACTIVE)
                it.remove(KEY_SESSION)
                it.remove(KEY_PROFILE)
            }
        }

        /** Whether the first-launch sign-in prompt was answered. Survives [clear]: signing out must not bring the prompt back. */
        suspend fun promptAnswered(): Boolean = store.data.first()[KEY_PROMPT_ANSWERED] == true

        suspend fun markPromptAnswered() {
            store.edit { it[KEY_PROMPT_ANSWERED] = true }
        }

        suspend fun clear() {
            store.edit {
                it.remove(KEY_ACCOUNTS)
                it.remove(KEY_ACTIVE)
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

private val SAPISID = Regex("(?:^|; )(?:__Secure-3PAPISID|SAPISID)=([^;]+)")

/** The data sync id names the account; the SAPISID cookie stands in when the page gave none. */
internal fun accountId(session: GoogleSession): String =
    session.dataSyncId ?: SAPISID.find(session.cookie)?.groupValues?.get(1) ?: session.cookie.hashCode().toString()
