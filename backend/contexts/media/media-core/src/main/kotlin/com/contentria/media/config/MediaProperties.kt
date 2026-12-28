package com.contentria.media.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.net.URI
import java.time.Duration

@ConfigurationProperties("contentria.media")
data class MediaProperties(
    /** 미디어 공개 URL의 기본 도메인입니다 (예: `https://images.contentria.com`). */
    val publicBaseUrl: String,
    val uploadUrlTtl: Duration = Duration.ofMinutes(10),
    val storage: Storage,
    val thumbnailAi: ThumbnailAi = ThumbnailAi(),
) {
    /** S3 호환 스토리지 버킷 설정이며, Cloudflare R2의 리전 기본값은 `"auto"`입니다. */
    data class Storage(
        val endpoint: URI,
        val bucket: String,
        val accessKeyId: String,
        val secretAccessKey: String,
        val region: String = "auto",
        val pathStyle: Boolean = true,
    )

    /** OpenAI Images API 기반 AI 썸네일 자동 생성 설정입니다. */
    data class ThumbnailAi(
        val baseUrl: String = "https://api.openai.com/v1",
        val apiKey: String = "",
        val model: String = "gpt-image-2.6-flare",
        val quality: String = "medium",
        val dailyLimit: Int = 3,
    )
}
