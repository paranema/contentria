package com.contentria.media.adapter.required.image

import com.contentria.media.application.required.ThumbnailGenerator
import com.contentria.media.config.MediaProperties
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tools.jackson.databind.ObjectMapper
import java.net.http.HttpClient
import java.time.Duration
import java.util.Base64
import java.util.concurrent.ThreadLocalRandom

/**
 * OpenAI Images API(`/v1/images/generations`)를 호출해 글 주제에 어울리는
 * 텍스트 없는 에디토리얼 일러스트·사진풍 대표 썸네일 PNG를 생성하는 어댑터입니다.
 */
@Component
class OpenAiThumbnailGenerator(
    private val properties: MediaProperties,
    private val objectMapper: ObjectMapper,
) : ThumbnailGenerator {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client: RestClient by lazy {
        restClientBuilder(
            connectTimeout = Duration.ofSeconds(10),
            readTimeout = Duration.ofSeconds(60),
        )
            .baseUrl(properties.thumbnailAi.baseUrl.trimEnd('/'))
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer ${properties.thumbnailAi.apiKey}")
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build()
    }

    private val downloadClient: RestClient = restClientBuilder(
        connectTimeout = Duration.ofSeconds(10),
        readTimeout = Duration.ofSeconds(30),
    ).build()

    private fun restClientBuilder(connectTimeout: Duration, readTimeout: Duration): RestClient.Builder {
        val httpClient = HttpClient.newBuilder()
            .connectTimeout(connectTimeout)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build()
        val requestFactory = JdkClientHttpRequestFactory(httpClient).apply {
            setReadTimeout(readTimeout)
        }
        return RestClient.builder().requestFactory(requestFactory)
    }

    override val isEnabled: Boolean
        get() = properties.thumbnailAi.apiKey.isNotBlank()

    override fun generatePng(title: String, summary: String?): ByteArray? {
        if (!isEnabled) return null

        val requestBody = buildRequestBody(title, summary)

        return try {
            val responseBody = client.post()
                .uri("/images/generations")
                .body(requestBody)
                .retrieve()
                .body(ByteArray::class.java)
                ?.toString(Charsets.UTF_8)
                ?: return null
            extractPngBytes(responseBody)
        } catch (ex: Exception) {
            log.warn("Failed to generate AI thumbnail for title '{}': {}", title.take(60), ex.message)
            null
        }
    }

    internal fun buildRequestBody(title: String, summary: String?): Map<String, Any> {
        val model = properties.thumbnailAi.model.trim()
        val prompt = buildPrompt(title, summary)
        if (model.startsWith("dall-e", ignoreCase = true)) {
            val body = linkedMapOf<String, Any>(
                "model" to model,
                "prompt" to prompt,
                "size" to if (model.equals("dall-e-2", ignoreCase = true)) "1024x1024" else DALLE3_IMAGE_SIZE,
            )
            if (model.equals("dall-e-3", ignoreCase = true)) {
                val quality = properties.thumbnailAi.quality.trim().lowercase()
                body["quality"] = if (quality == "hd" || quality == "high") "hd" else "standard"
            }
            return body
        }
        return mapOf(
            "model" to model,
            "prompt" to prompt,
            "size" to GPT_IMAGE_SIZE,
            "quality" to properties.thumbnailAi.quality.trim(),
            "output_format" to "png",
        )
    }

    internal fun extractPngBytes(responseBody: String): ByteArray? {
        return try {
            val root = objectMapper.readTree(responseBody)
            val first = root.path("data").path(0)
            val b64 = first.path("b64_json").asText("").trim()
            if (b64.isNotEmpty()) {
                return Base64.getDecoder().decode(b64)
            }
            val url = first.path("url").asText("").trim()
            if (url.isNotEmpty()) {
                return downloadClient.get().uri(url).retrieve().body(ByteArray::class.java)
            }
            null
        } catch (ex: Exception) {
            log.warn("Failed to parse OpenAI image generation response: {}", ex.message)
            null
        }
    }

    internal fun buildPrompt(
        title: String,
        summary: String?,
        styleIndex: Int = ThreadLocalRandom.current().nextInt(VISUAL_DIRECTIONS.size),
    ): String = buildString {
        val visualDirection = VISUAL_DIRECTIONS[Math.floorMod(styleIndex, VISUAL_DIRECTIONS.size)]
        appendLine("Create a clean, modern, high-taste 16:9 landscape editorial blog cover image inspired by the following article topic.")
        appendLine("Article title: ${title.take(120)}")
        if (!summary.isNullOrBlank()) {
            appendLine("Article context: ${summary.take(260)}")
        }
        appendLine("Visual direction: $visualDirection.")
        appendLine("Scene guidance: Match the environment, subject, lighting, and color palette directly to the article topic so the image feels distinctive. Avoid generic clichés like a wooden desk, laptop, coffee mug, or beige room unless the article is explicitly about workspace setups.")
        append("Strict constraints: ZERO text, ZERO letters, ZERO numbers, ZERO logos, ZERO watermarks anywhere in the image.")
    }

    companion object {
        private const val GPT_IMAGE_SIZE = "1536x1024"
        private const val DALLE3_IMAGE_SIZE = "1792x1024"

        internal val VISUAL_DIRECTIONS = listOf(
            "bold flat-vector editorial illustration with crisp geometric forms, rich contrasting color palette tailored to the topic, and clean negative space",
            "vivid outdoor or on-location documentary photography in bright natural daylight, dynamic wide-angle composition, crisp subject focus",
            "clean tactile 3D isometric or studio object render with balanced studio lighting, refined material textures, and a fresh topic-appropriate backdrop",
            "modern magazine cover art blending expressive editorial brushwork or risograph texture with a strong central visual metaphor and lively accent colors",
            "crisp architectural or industrial scene photography with strong leading lines, clear lighting contrast, and an authentic real-world environment matching the subject",
            "sleek minimalist graphic art with stylized silhouettes, layered translucent shapes, and a distinctive topic-driven color scheme",
        )
    }
}
