package io.github.aedev.flow.innertube.pages

import io.github.aedev.flow.data.model.Channel
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.innertube.pages.renderer.FeedItem
import io.github.aedev.flow.innertube.pages.renderer.FeedItemOwner
import io.github.aedev.flow.innertube.pages.renderer.toFeedItem
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** A page of the signed-in account's own lists: its recommendations, watch history or subscriptions. */
data class AccountFeedPage(
    val videos: List<Video> = emptyList(),
    val channels: List<Channel> = emptyList(),
    val continuation: String? = null,
)

private const val MAX_DEPTH = 40

/**
 * Walks the whole response instead of one fixed path: the site moves these lists between
 * `richGridRenderer`, `sectionListRenderer` and `itemSectionRenderer` more often than it changes the
 * renderers inside, and the renderers are what the existing feed parsers already understand.
 */
internal fun JsonElement.toAccountFeedPage(): AccountFeedPage {
    throwIfRefused()
    val items = mutableListOf<FeedItem>()
    var continuation: String? = null
    val owner = FeedItemOwner()

    fun walk(
        node: JsonElement?,
        depth: Int,
    ) {
        if (depth > MAX_DEPTH) return
        when (node) {
            is JsonArray -> {
                node.forEach { walk(it, depth + 1) }
            }

            is JsonObject -> {
                node["continuationItemRenderer"].objectOrNull()?.let { renderer ->
                    renderer["continuationEndpoint"]
                        .objectOrNull()
                        ?.get("continuationCommand")
                        .objectOrNull()
                        ?.get("token")
                        .stringOrNull()
                        ?.let { continuation = it }
                }
                val item = node.toFeedItem(owner)
                if (item != null) {
                    items += item
                } else {
                    node.values.forEach { walk(it, depth + 1) }
                }
            }

            else -> {
                Unit
            }
        }
    }
    walk(this, 0)
    return AccountFeedPage(
        videos = items.filterIsInstance<FeedItem.VideoItem>().map { it.video }.distinctBy { it.id },
        channels = items.filterIsInstance<FeedItem.RelatedChannelItem>().map { it.channel }.distinctBy { it.id },
        continuation = continuation,
    )
}
