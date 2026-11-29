package com.contentria.media.domain.image

import com.contentria.media.domain.MediaSchema
import com.contentria.shared.id.Ids
import com.contentria.shared.persistence.AuditableEntity
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.LockModeType
import jakarta.persistence.NamedQuery
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * 게시글 본문에 삽입하는 이미지 애그리거트입니다 (`docs/contexts/media/01-rules.md`).
 * 업로드 준비 시점에 저장 주소가 확정되어 이후 절대 바뀌지 않으므로, 게시글을 저장할 때 파일을 이동하지 않습니다.
 *
 * 연결된 게시글 목록을 애그리거트 내부에 보유하므로 첨부 가능 여부와 삭제 가능 여부를 이미지 스스로 판단하며 (`02-implementation`, 애그리거트 경계),
 * 게시글은 오직 식별자(ID)로만 참조합니다.
 */
@Entity
// 검증 거부·업로더 직접 삭제·배치 정리로 삭제된 이미지는 레거시 정책과 동일하게 일일 업로드 용량 합산에서 제외됩니다.
@NamedQuery(
    name = "Media.sumSizePreparedSince",
    query = "select coalesce(sum(m.sizeBytes), 0) from Media m where m.uploaderId = ?1 and m.createdAt >= ?2",
)
// 오래된 항목부터 최대 500건씩 조회하여 정리합니다 (01-rules 흐름 6). 파일과 레코드를 지우는 동안 비관적 잠금으로 동시 첨부를 대기시킵니다.
@NamedQuery(
    name = "Media.findExpiredUploadIds",
    query = "select m.id from Media m where m.status = com.contentria.media.domain.image.MediaStatus.UPLOADING " +
        "and m.createdAt < ?1 order by m.createdAt limit 500",
)
@NamedQuery(
    name = "Media.findUnusedIds",
    query = "select m.id from Media m where m.unattachedSince < ?1 order by m.unattachedSince limit 500",
)
@NamedQuery(
    name = "Media.findLockedById",
    query = "select m from Media m where m.id = ?1",
    lockMode = LockModeType.PESSIMISTIC_WRITE,
)
// 게시글 본문에서 빠진 이미지의 연결을 해제하기 위해 해당 게시글에 연결된 이미지 목록을 조회합니다.
@NamedQuery(
    name = "Media.findAttachedTo",
    query = "select m from Media m where ?1 member of m.postIds",
)
// 목록 화면 썸네일 구성을 위해 여러 게시글에 연결된 이미지를 한 번에 조회합니다.
@NamedQuery(
    name = "Media.findAttachedToAny",
    query = "select distinct m from Media m join m.postIds p where p in ?1",
)
@Table(
    name = "media",
    schema = MediaSchema.NAME,
    uniqueConstraints = [UniqueConstraint(name = "uq_media_stored_key", columnNames = ["stored_key"])],
)
class Media private constructor(
    id: UUID,
    uploaderId: UUID,
    format: ImageFormat,
    sizeBytes: Long,
    fileName: String,
) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "uploader_id", nullable = false, updatable = false)
    val uploaderId: UUID = uploaderId

    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false, updatable = false, length = 10)
    val format: ImageFormat = format

    @Column(name = "size_bytes", nullable = false, updatable = false)
    val sizeBytes: Long = sizeBytes

    /** 업로더가 지정한 원본 파일 이름이며 화면 표시 용도로만 보관하고 스토리지 키 생성에는 사용하지 않습니다. */
    @Column(name = "file_name", nullable = false, updatable = false, length = FILE_NAME_MAX_LENGTH)
    val fileName: String = fileName

    /** 버킷 내 객체 저장 경로이며 생성 시 영구히 고정됩니다 (`01-rules` 전제 3). */
    @Column(name = "stored_key", nullable = false, updatable = false, length = 100)
    val storedKey: String = "$KEY_PREFIX/$id.${format.extension}"

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    var status: MediaStatus = MediaStatus.UPLOADING
        protected set

    /** 완료된 이미지가 어떤 게시글에도 연결되지 않은 상태가 시작된 시각입니다. 업로드 중이거나 게시글에 연결되어 있으면 `null`입니다. */
    @Column(name = "unattached_since")
    var unattachedSince: Instant? = null
        protected set

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "media_attachments", schema = MediaSchema.NAME, joinColumns = [JoinColumn(name = "media_id")])
    @Column(name = "post_id", nullable = false)
    private val postIds: MutableSet<UUID> = mutableSetOf()

    val attachedPostIds: Set<UUID> get() = postIds.toSet()

    fun isUploadedBy(accountId: UUID): Boolean = uploaderId == accountId

    fun isReady(): Boolean = status == MediaStatus.READY

    /** 업로드를 완료 상태로 전환합니다 (`흐름 2의 2, 6번`). 이미 완료된 경우 아무 변경 없이 `false`를 반환합니다. */
    fun complete(at: Instant): Boolean {
        if (status == MediaStatus.READY) return false
        status = MediaStatus.READY
        unattachedSince = at
        return true
    }

    /**
     * 업로드가 완료된 이미지를 업로더 본인의 게시글([postId])에 연결하고 성공 여부를 반환합니다 (`흐름 3의 2~4번`).
     */
    fun attachTo(postId: UUID, postOwnerId: UUID): Boolean {
        if (status != MediaStatus.READY || !isUploadedBy(postOwnerId)) return false
        postIds += postId
        unattachedSince = null
        return true
    }

    /** 게시글과의 연결을 해제하며, 마지막 게시글 연결이 풀리면 그 시점부터 미사용 정리 기준 시각을 기록합니다 (`흐름 3의 연결 풀기`, `흐름 4`). */
    fun detachFrom(postId: UUID, at: Instant) {
        if (postIds.remove(postId) && postIds.isEmpty()) unattachedSince = at
    }

    /** 하루 동안 완료되지 않은 업로드이거나 일주일 동안 어떤 게시글에도 쓰이지 않은 이미지인지 판별합니다 (`흐름 6`). */
    fun isExpired(now: Instant): Boolean = when (status) {
        MediaStatus.UPLOADING -> createdAt < now.minus(UPLOAD_EXPIRY)
        MediaStatus.READY -> unattachedSince?.let { it < now.minus(UNUSED_EXPIRY) } ?: false
    }

    /** 게시글에 연결되어 있지 않아 삭제 가능한 상태인지 검증합니다 (`흐름 5의 2번`). */
    fun requireDeletable() {
        if (postIds.isNotEmpty()) throw MediaException.Attached()
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is Media && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {

        const val MAX_SIZE_BYTES = 10L * 1024 * 1024
        const val FILE_NAME_MAX_LENGTH = 255

        /** 미완료 업로드 및 미사용 이미지의 정리 유예 기간입니다 (`01-rules`, 처음 정하는 값). */
        val UPLOAD_EXPIRY: Duration = Duration.ofHours(24)
        val UNUSED_EXPIRY: Duration = Duration.ofDays(7)

        /** 모든 이미지 객체 키의 공통 프리픽스이며, 버킷 내 다른 종류의 객체는 별도 프리픽스를 사용합니다. */
        const val KEY_PREFIX = "images"

        /** 이미지 형식·크기·파일 이름을 검증하고 업로드 준비 상태의 엔티티를 생성합니다 (`흐름 1의 1, 2번`). 일일 총량 한도는 유스케이스에서 검증합니다. */
        fun prepare(uploaderId: UUID, contentType: String, sizeBytes: Long, fileName: String): Media {
            val format = ImageFormat.of(contentType) ?: throw MediaException.UnsupportedFormat()
            if (sizeBytes !in 1..MAX_SIZE_BYTES) throw MediaException.InvalidSize()
            val name = fileName.trim()
            if (name.length !in 1..FILE_NAME_MAX_LENGTH) throw MediaException.InvalidFileName()
            return Media(Ids.newId(), uploaderId, format, sizeBytes, name)
        }
    }
}
