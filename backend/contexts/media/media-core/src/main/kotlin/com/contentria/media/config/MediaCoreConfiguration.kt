package com.contentria.media.config

import com.contentria.media.application.service.AiThumbnailPolicy
import com.contentria.media.application.service.ImageAddresses
import com.contentria.media.application.service.UploadPolicy
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.data.jpa.repository.config.EnableJpaRepositories
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.S3Configuration
import software.amazon.awssdk.services.s3.presigner.S3Presigner

/**
 * 미디어 컨텍스트를 호스팅하는 애플리케이션 모듈에 엔티티, 유스케이스, 아웃바운드 어댑터를 연결합니다.
 * 호스트 애플리케이션은 [java.time.Clock] 빈과 `contentria.media` 설정을 제공해야 합니다.
 */
@Configuration(proxyBeanMethods = false)
@EntityScan("com.contentria.media")
@EnableJpaRepositories("com.contentria.media.application.required")
// 큐와 트랜스코더는 워커 전용 설정과 ffmpeg 바이너리가 필요하므로 스캔에서 제외합니다 (MediaQueueConfiguration 참조).
@ComponentScan(
    "com.contentria.media.application",
    "com.contentria.media.adapter.required.storage",
    "com.contentria.media.adapter.required.image",
)
@EnableConfigurationProperties(MediaProperties::class)
class MediaCoreConfiguration {

    @Bean
    fun mediaImageAddresses(properties: MediaProperties) = ImageAddresses(properties.publicBaseUrl)

    @Bean
    fun mediaUploadPolicy(properties: MediaProperties) = UploadPolicy(properties.uploadUrlTtl)

    @Bean
    fun mediaAiThumbnailPolicy(properties: MediaProperties) =
        AiThumbnailPolicy(properties.thumbnailAi.dailyLimit.coerceAtLeast(1))

    @Bean(destroyMethod = "close")
    fun mediaS3Client(properties: MediaProperties): S3Client = with(properties.storage) {
        S3Client.builder()
            .endpointOverride(endpoint)
            .region(Region.of(region))
            .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKeyId, secretAccessKey)))
            .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(pathStyle).build())
            .build()
    }

    @Bean(destroyMethod = "close")
    fun mediaS3Presigner(properties: MediaProperties): S3Presigner = with(properties.storage) {
        S3Presigner.builder()
            .endpointOverride(endpoint)
            .region(Region.of(region))
            .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKeyId, secretAccessKey)))
            .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(pathStyle).build())
            .build()
    }
}
