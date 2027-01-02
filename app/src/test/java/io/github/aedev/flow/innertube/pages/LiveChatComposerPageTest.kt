package io.github.aedev.flow.innertube.pages

import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Test

class LiveChatComposerPageTest {
    private fun composer(actionPanel: String) = Json.parseToJsonElement(actionPanel).jsonObject.toLiveChatComposer()

    @Test
    fun `an open chat gives the send params, the limit and the heart token`() {
        val result =
            composer(
                """
                {"liveChatMessageInputRenderer": {
                  "inputField": {"liveChatTextInputFieldRenderer": {"maxCharacterLimit": 150}},
                  "sendButton": {"buttonRenderer": {"serviceEndpoint": {"sendLiveChatMessageEndpoint":
                    {"params": "PARAMS", "clientIdPrefix": "CID"}}}},
                  "pickerButtons": [{"reactionControlPanelOverlayViewModel": {"reactionControlPanel":
                    {"reactionControlPanelViewModel": {"expandedButtons": [
                      {"reactionControlPanelButtonViewModel": {"emojiId": "😄", "onTap": {"innertubeCommand":
                        {"feedbackEndpoint": {"feedbackToken": "SMILE"}}}}},
                      {"reactionControlPanelButtonViewModel": {"emojiId": "❤", "onTap": {"innertubeCommand":
                        {"feedbackEndpoint": {"feedbackToken": "HEART"}}}}}
                    ]}}}}]
                }}
                """,
            )

        assertThat(result).isEqualTo(LiveChatComposer("PARAMS", "CID", 150, restriction = null, heartToken = "HEART"))
    }

    @Test
    fun `a restricted chat gives the reason and nothing to send with`() {
        val result =
            composer(
                """
                {"liveChatRestrictedParticipationRenderer":
                  {"message": {"runs": [{"text": "Subscribers-only "}, {"text": "mode"}]}}}
                """,
            )

        assertThat(result?.restriction).isEqualTo("Subscribers-only mode")
        assertThat(result?.sendParams).isNull()
    }

    @Test
    fun `a panel of neither kind says nothing`() {
        assertThat(composer("""{"liveChatMessageRenderer": {}}""")).isNull()
    }
}
