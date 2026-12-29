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

    @Test
    fun `프롬프트는 스타일 인덱스에 따라 다양한 시각 방향을 적용하고 책상 클리셰를 피하도록 안내한다`() {
        val generator = generatorFor("gpt-image-2.6-flare", "medium")
        val promptA = generator.buildPrompt("드론과 자율주행차 제어 루프", "임베디드 실시간 제어", styleIndex = 0)
        val promptB = generator.buildPrompt("드론과 자율주행차 제어 루프", "임베디드 실시간 제어", styleIndex = 1)

        assertThat(promptA).isNotEqualTo(promptB)
        assertThat(promptA).contains(OpenAiThumbnailGenerator.VISUAL_DIRECTIONS[0])
        assertThat(promptB).contains(OpenAiThumbnailGenerator.VISUAL_DIRECTIONS[1])
        assertThat(promptA).contains("Avoid generic clichés like a wooden desk")
        assertThat(promptA).contains("ZERO text")
    }
}
