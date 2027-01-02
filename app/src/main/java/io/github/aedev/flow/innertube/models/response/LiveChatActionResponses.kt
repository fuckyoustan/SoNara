package io.github.aedev.flow.innertube.models.response

import kotlinx.serialization.Serializable

/** `live_chat/send_message` echoes an accepted message back as a chat item. */
@Serializable
data class SendLiveChatMessageResponse(
    val actions: List<GetLiveChatResponse.Action> = emptyList(),
)

@Serializable
data class FeedbackResponse(
    val feedbackResponses: List<Result> = emptyList(),
) {
    @Serializable
    data class Result(
        val isProcessed: Boolean = false,
    )
}
