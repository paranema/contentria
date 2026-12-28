package com.contentria.media.adapter.required.image

import com.contentria.media.config.MediaProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.ObjectMapper
import java.net.URI

class OpenAiThumbnailGeneratorTest {

    private fun generatorFor(model: String, quality: String) = OpenAiThumbnailGenerator(
        properties = MediaProperties(
            publicBaseUrl = "https://images.contentria.com",
            storage = MediaProperties.Storage(
                endpoint = URI.create("https://r2.example.com"),
                bucket = "bucket",
                accessKeyId = "key",
                secretAccessKey = "secret",
            ),
            thumbnailAi = MediaProperties.ThumbnailAi(
                apiKey = "sk-test",
                model = model,
                quality = quality,
            ),
        ),
        objectMapper = ObjectMapper(),
    )

    @Test
    fun `dall-e-3 모델은 1792x1024와 standard 품질을 사용하고 response_format을 보내지 않는다`() {
        val body = generatorFor("dall-e-3", "medium").buildRequestBody("Next.js 캐시 정리", "요약")

        assertThat(body["model"]).isEqualTo("dall-e-3")
        assertThat(body["size"]).isEqualTo("1792x1024")
        assertThat(body["quality"]).isEqualTo("standard")
        assertThat(body).doesNotContainKey("response_format")
        assertThat(body).doesNotContainKey("output_format")
    }

    @Test
    fun `gpt-image 계열 모델은 1536x1024와 output_format png 파라미터를 사용한다`() {
        val body = generatorFor("gpt-image-1", "low").buildRequestBody("Next.js 캐시 정리", null)

        assertThat(body["model"]).isEqualTo("gpt-image-1")
        assertThat(body["size"]).isEqualTo("1536x1024")
        assertThat(body["quality"]).isEqualTo("low")
        assertThat(body["output_format"]).isEqualTo("png")
        assertThat(body).doesNotContainKey("response_format")
    }
}
