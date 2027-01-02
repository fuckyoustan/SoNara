package io.github.aedev.flow.innertube.pages

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

/** What the signed-in account may do in a live chat, from the chat's `actionPanel`. */
data class LiveChatComposer(
    val sendParams: String?,
    val clientIdPrefix: String,
    val maxLength: Int,
    /** Why the account can't write here, in YouTube's words; null when it can. */
    val restriction: String?,
    val heartToken: String?,
)

private const val DEFAULT_MAX_LENGTH = 200
private const val HEART = "❤"

fun JsonObject.toLiveChatComposer(): LiveChatComposer? {
    this["liveChatMessageInputRenderer"]?.let { input ->
        val send = input.findKey("sendLiveChatMessageEndpoint")
        val heart =
            (input.findKey("expandedButtons") as? JsonArray)
                ?.mapNotNull { it.findKey("reactionControlPanelButtonViewModel") }
                ?.firstOrNull { it.findKey("emojiId").text()?.startsWith(HEART) == true }
        return LiveChatComposer(
            sendParams = send?.findKey("params").text(),
            clientIdPrefix = send?.findKey("clientIdPrefix").text().orEmpty(),
            maxLength = (input.findKey("maxCharacterLimit") as? JsonPrimitive)?.intOrNull ?: DEFAULT_MAX_LENGTH,
            restriction = null,
            heartToken = heart?.findKey("feedbackToken").text(),
        )
    }
    val restricted = this["liveChatRestrictedParticipationRenderer"] ?: return null
    val reason =
        (restricted.findKey("runs") as? JsonArray)
            ?.joinToString("") { it.findKey("text").text().orEmpty() }
            .orEmpty()
    return LiveChatComposer(null, "", DEFAULT_MAX_LENGTH, restriction = reason, heartToken = null)
}

private fun JsonElement?.text(): String? = (this as? JsonPrimitive)?.contentOrNull

private fun JsonElement.findKey(key: String): JsonElement? =
    when (this) {
        is JsonObject -> this[key] ?: values.firstNotNullOfOrNull { it.findKey(key) }
        is JsonArray -> firstNotNullOfOrNull { it.findKey(key) }
        else -> null
    }
