package com.contentria.media.application.service

import com.contentria.media.application.provided.GenerateAiThumbnailCommand
import com.contentria.media.application.provided.MediaUseCaseException
import com.contentria.media.application.required.MediaRepository
import com.contentria.media.application.required.ObjectStorage
import com.contentria.media.application.required.ThumbnailGenerationLogRepository
import com.contentria.media.application.required.ThumbnailGenerator
import com.contentria.media.domain.image.Media
import com.contentria.media.domain.image.ThumbnailGenerationLog
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.TransactionStatus
import org.springframework.transaction.support.SimpleTransactionStatus
import org.springframework.transaction.support.TransactionTemplate
import java.net.URI
import java.nio.file.Path
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

class AiThumbnailServiceTest {

    private val pngBytes = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        0x00, 0x00, 0x00, 0x0D,
    )
    private val fixedInstant = Instant.parse("2026-12-28T09:00:00Z")
    private val clock = Clock.fixed(fixedInstant, ZoneOffset.UTC)
    private val noopTx = TransactionTemplate(object : PlatformTransactionManager {
        override fun getTransaction(definition: TransactionDefinition?): TransactionStatus = SimpleTransactionStatus()
        override fun commit(status: TransactionStatus) {}
        override fun rollback(status: TransactionStatus) {}
    })

    @Test
    fun `AI 썸네일을 생성해 R2에 저장하고 일일 한도를 초과하면 거부한다`() {
        val savedMedia = linkedMapOf<UUID, Media>()
        val savedLogs = mutableListOf<ThumbnailGenerationLog>()
        val storedObjects = linkedMapOf<String, ByteArray>()

        val mediaRepo = object : MediaRepository {
            override fun save(media: Media): Media = media.also { savedMedia[it.id] = it }
            override fun findById(id: UUID): Media? = savedMedia[id]
            override fun delete(media: Media) { savedMedia.remove(media.id) }
            override fun findByIdIn(ids: Collection<UUID>): List<Media> = ids.mapNotNull(savedMedia::get)
            override fun sumSizePreparedSince(uploaderId: UUID, since: Instant): Long = 0L
            override fun findAttachedTo(postId: UUID): List<Media> = emptyList()
            override fun findAttachedToAny(postIds: Collection<UUID>): List<Media> = emptyList()
            override fun findExpiredUploadIds(createdBefore: Instant): List<UUID> = emptyList()
            override fun findUnusedIds(unattachedBefore: Instant): List<UUID> = emptyList()
            override fun findLockedById(id: UUID): Media? = savedMedia[id]
        }
        val logRepo = object : ThumbnailGenerationLogRepository {
            override fun save(log: ThumbnailGenerationLog): ThumbnailGenerationLog = log.also { savedLogs += it }
            override fun countSince(accountId: UUID, since: Instant): Long =
                savedLogs.count { it.accountId == accountId && !it.createdAt.isBefore(since) }.toLong()
        }
        val storage = object : ObjectStorage {
            override fun uploadUrl(key: String, contentType: String, sizeBytes: Long, validFor: Duration): URI = URI.create("https://r2.test/$key")
            override fun read(key: String): ByteArray? = storedObjects[key]
            override fun write(key: String, bytes: ByteArray, contentType: String) { storedObjects[key] = bytes }
            override fun delete(key: String) { storedObjects.remove(key) }
            override fun download(key: String, target: Path) {}
            override fun upload(key: String, source: Path, contentType: String) {}
            override fun deletePrefix(prefix: String) {}
        }
        val generator = object : ThumbnailGenerator {
            override val isEnabled: Boolean = true
            override fun generatePng(title: String, summary: String?): ByteArray = pngBytes
        }

        val service = AiThumbnailService(
            media = mediaRepo,
            logs = logRepo,
            storage = storage,
            generator = generator,
            addresses = ImageAddresses("https://images.contentria.com"),
            policy = AiThumbnailPolicy(dailyLimit = 2),
            transactions = noopTx,
            clock = clock,
        )

        val accountId = UUID.randomUUID()
        assertThat(service.quota(accountId).remainingToday).isEqualTo(2)

        val first = service.generate(GenerateAiThumbnailCommand(accountId, "Next.js 캐시 정리하기", "요약 내용"))
        assertThat(first.imageUrl).startsWith("https://images.contentria.com/images/")
        assertThat(first.imageUrl).endsWith(".png")
        assertThat(first.remainingToday).isEqualTo(1)
        assertThat(savedMedia[first.mediaId]?.isReady()).isTrue()
        assertThat(storedObjects).hasSize(1)

        val second = service.generate(GenerateAiThumbnailCommand(accountId, "React 렌더링 최적화", null))
        assertThat(second.remainingToday).isEqualTo(0)

        assertThatThrownBy {
            service.generate(GenerateAiThumbnailCommand(accountId, "세 번째 요청은 막혀야 함", null))
        }.isInstanceOf(MediaUseCaseException.AiThumbnailDailyLimitReached::class.java)

        assertThatThrownBy {
            service.generate(GenerateAiThumbnailCommand(UUID.randomUUID(), "짧음", null))
        }.isInstanceOf(MediaUseCaseException.AiThumbnailTitleTooShort::class.java)
    }
}
