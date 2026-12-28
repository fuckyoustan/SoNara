package io.github.aedev.flow.data.account

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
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

private const val MAX_SEEN_HISTORY = 5_000

@Singleton
class GooglePendingEngagementStore
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val store = context.googlePendingEngagementDataStore
        private val key = stringPreferencesKey("pending_subscriptions")
        private val seenKey = stringSetPreferencesKey("seen_history")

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
            store.edit {
                it.remove(key)
                it.remove(seenKey)
            }
        }

        /** With [subscribed], only a waiting change of that kind goes: a newer opposite one stays. */
        suspend fun remove(
            channelId: String,
            subscribed: Boolean? = null,
        ) {
            update { current ->
                current.filterNot { it.channelId == channelId && (subscribed == null || it.subscribed == subscribed) }
            }
        }

        /** Account history ids already pulled, so what the viewer deleted here is not brought back. */
        suspend fun seenHistory(): Set<String> = store.data.first()[seenKey].orEmpty()

        suspend fun addSeenHistory(ids: Collection<String>) {
            store.edit { preferences ->
                val all = preferences[seenKey].orEmpty() + ids
                preferences[seenKey] = if (all.size > MAX_SEEN_HISTORY) ids.toSet() else all
            }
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
