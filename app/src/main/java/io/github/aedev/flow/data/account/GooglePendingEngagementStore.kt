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
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.googlePendingEngagementDataStore by safePreferencesDataStore(
    name = "google_pending_engagement",
    scope = StoreScope.PROFILE_PRIVATE,
)

@Serializable
data class PendingSubscriptionOperation(
    val channelId: String,
    val channelName: String,
    val channelThumbnail: String,
    val subscribed: Boolean,
    val lastAttemptAt: Long = 0L,
)

@Singleton
class GooglePendingEngagementStore
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val store = context.googlePendingEngagementDataStore
        private val key = stringPreferencesKey("pending_subscriptions")

        suspend fun operations(): List<PendingSubscriptionOperation> =
            store.data
                .first()[key]
                ?.let { raw ->
                    runCatching { Json.decodeFromString(ListSerializer(PendingSubscriptionOperation.serializer()), raw) }
                        .getOrDefault(emptyList())
                }.orEmpty()

        suspend fun put(operation: PendingSubscriptionOperation) {
            update { current ->
                (current.filterNot { it.channelId == operation.channelId } + operation)
                    .sortedBy { it.lastAttemptAt }
            }
        }

        /** Drops every waiting change; they belong to the account that made them and must not reach another. */
        suspend fun clear() {
            store.edit { it.remove(key) }
        }

        suspend fun remove(channelId: String) {
            update { current -> current.filterNot { it.channelId == channelId } }
        }

        private suspend fun update(transform: (List<PendingSubscriptionOperation>) -> List<PendingSubscriptionOperation>) {
            store.edit { preferences ->
                val current =
                    preferences[key]
                        ?.let { raw ->
                            runCatching { Json.decodeFromString(ListSerializer(PendingSubscriptionOperation.serializer()), raw) }
                                .getOrDefault(emptyList())
                        }.orEmpty()
                preferences[key] =
                    Json.encodeToString(
                        ListSerializer(PendingSubscriptionOperation.serializer()),
                        transform(current),
                    )
            }
        }
    }
