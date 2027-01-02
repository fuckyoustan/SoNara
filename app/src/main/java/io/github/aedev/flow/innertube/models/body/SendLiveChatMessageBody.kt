package io.github.aedev.flow.innertube.models.body

import io.github.aedev.flow.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class SendLiveChatMessageBody(
    val context: Context,
    val params: String,
    val clientMessageId: String,
    val richMessage: RichMessage,
) {
    @Serializable
    data class RichMessage(
        val textSegments: List<TextSegment>,
    )

    @Serializable
    data class TextSegment(
        val text: String,
    )
}
