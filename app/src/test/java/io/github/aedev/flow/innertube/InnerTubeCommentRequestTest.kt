package io.github.aedev.flow.innertube

import com.google.common.truth.Truth.assertThat
import io.github.aedev.flow.innertube.models.YouTubeClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Test

class InnerTubeCommentRequestTest {
    @Test
    fun `comment creation uses the main YouTube API and WEB client context`() =
        runBlocking {
            var request: HttpRequestData? = null
            val innerTube = InnerTube()
            val field = InnerTube::class.java.getDeclaredField("httpClient").apply { isAccessible = true }
            (field.get(innerTube) as HttpClient).close()
            innerTube.useLoginForBrowse = true
            innerTube.cookie = "SAPISID=test-sapisid; SID=test-sid"
            field.set(
                innerTube,
                HttpClient(
                    MockEngine { captured ->
                        request = captured
                        respondOk("{}")
                    },
                ) {
                    install(ContentNegotiation) {
                        json(
                            Json {
                                encodeDefaults = true
                                explicitNulls = false
                            },
                        )
                    }
                },
            )

            try {
                innerTube.createComment(YouTubeClient.WEB, "create-params", "hello")

                val endpoint = "https://www.youtube.com/youtubei/v1/comment/create_comment?prettyPrint=false"
                assertThat(request?.url.toString()).isEqualTo(endpoint)
                assertThat(request?.headers?.get("X-YouTube-Client-Name")).isEqualTo(YouTubeClient.WEB.clientId)
                assertThat(request?.headers?.get("X-Origin")).isEqualTo("https://www.youtube.com")
                assertThat(request?.headers?.get("cookie")).contains("SAPISID=test-sapisid")
                assertThat(request?.headers?.get("Authorization")).startsWith("SAPISIDHASH ")
            } finally {
                (field.get(innerTube) as HttpClient).close()
            }
        }
}
