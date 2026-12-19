package io.github.aedev.flow.data.account

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.aedev.flow.data.local.safePreferencesDataStore
import io.github.aedev.flow.data.profile.StoreScope
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.googlePendingEngagementDataStore by safePreferencesDataStore(
    name = "google_pending_engagement",
    scope = StoreScope.PROFILE_LIBRARY,
)

private val PendingJson = Json { ignoreUnknownKeys = true }

/** A subscribe or unsubscribe that reached the app's own list but not the signed-in YouTube account. */
@Serializable
data class PendingSubscriptionOperation(
    val channelId: String,
    val subscribed: Boolean,
    val lastAttemptAt: Long = 0L,
)

/** The newest wish for a channel replaces any older one, so an unsubscribe never replays after a later subscribe. */
internal fun List<PendingSubscriptionOperation>.withOperation(operation: PendingSubscriptionOperation): List<PendingSubscriptionOperation> =
    (filterNot { it.channelId == operation.channelId } + operation).sortedBy { it.lastAttemptAt }

/** Pending subscription changes waiting for the next sync to replay them. */
@Singleton
class GooglePendingEngagementStore
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val store = context.googlePendingEngagementDataStore
        private val key = stringPreferencesKey("pending_subscriptions")
        private val serializer = ListSerializer(PendingSubscriptionOperation.serializer())

        suspend fun operations(): List<PendingSubscriptionOperation> = decode(store.data.first()[key])

        suspend fun put(operation: PendingSubscriptionOperation) = update { it.withOperation(operation) }

        suspend fun remove(channelId: String) = update { current -> current.filterNot { it.channelId == channelId } }

        private fun decode(raw: String?): List<PendingSubscriptionOperation> =
            raw?.let { runCatching { PendingJson.decodeFromString(serializer, it) }.getOrNull() }.orEmpty()

        private suspend fun update(transform: (List<PendingSubscriptionOperation>) -> List<PendingSubscriptionOperation>) {
            store.edit { preferences ->
                preferences[key] = PendingJson.encodeToString(serializer, transform(decode(preferences[key])))
            }
        }
    }
