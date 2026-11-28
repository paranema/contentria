package com.contentria.media.domain.video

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
 * 게시글에 첨부되는 영상 애그리거트입니다 (`docs/contexts/media/01-rules.md`, 영상).
 * API 서버의 업로드 준비·첨부, 워커의 트랜스코딩, 배치의 정리에 이르기까지 모든 배포 단위의 상태 전이는 이 엔티티의 메서드를 통해 이루어집니다 (`strategic/03-bounded-contexts.md`, 미디어는 여러 배포 단위에 걸친 하나의 컨텍스트다).
 *
 * 이미지와 마찬가지로 첨부된 게시글 ID 집합을 내부에 보유하며, 이미지와 달리 어떤 상태에서든 게시글에 먼저 첨부할 수 있고 독자에게는 변환 완료 이후부터 재생 주소가 제공됩니다.
 */
@Entity
@NamedQuery(name = "Video.findAttachedTo", query = "select v from Video v where ?1 member of v.postIds")
// 목록이나 상세 화면 구성을 위해 여러 게시글에 첨부된 영상을 한 번에 조회합니다.
@NamedQuery(name = "Video.findAttachedToAny", query = "select distinct v from Video v join v.postIds p where p in ?1")
// 오래된 항목부터 최대 500건씩 조회하여 정리합니다 (01-rules 흐름 V5). 파일과 레코드를 지우는 동안 비관적 잠금으로 동시 첨부를 대기시킵니다.
@NamedQuery(
    name = "Video.findStuckIds",
    query = "select v.id from Video v where v.status = com.contentria.media.domain.video.VideoStatus.PROCESSING " +
        "and v.transcodingStartedAt < ?1 order by v.transcodingStartedAt limit 500",
)
@NamedQuery(
    name = "Video.findUnusedIds",
    query = "select v.id from Video v where v.unattachedSince < ?1 order by v.unattachedSince limit 500",
)
@NamedQuery(name = "Video.findLockedById", query = "select v from Video v where v.id = ?1", lockMode = LockModeType.PESSIMISTIC_WRITE)
@Table(
    name = "videos",
    schema = MediaSchema.NAME,
    uniqueConstraints = [UniqueConstraint(name = "uq_videos_raw_key", columnNames = ["raw_key"])],
)
class Video private constructor(
    id: UUID,
    uploaderId: UUID,
    format: VideoFormat,
    sizeBytes: Long,
    fileName: String,
    preparedAt: Instant,
) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @Column(name = "uploader_id", nullable = false, updatable = false)
    val uploaderId: UUID = uploaderId

    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false, updatable = false, length = 10)
    val format: VideoFormat = format

    @Column(name = "size_bytes", nullable = false, updatable = false)
    val sizeBytes: Long = sizeBytes

    @Column(name = "file_name", nullable = false, updatable = false, length = FILE_NAME_MAX_LENGTH)
    val fileName: String = fileName

    /** 브라우저가 원본 파일을 업로드하는 버킷 경로이며, 영상별 전용 폴더에 두어 일괄 정리를 단순화합니다. */
    @Column(name = "raw_key", nullable = false, updatable = false, length = 100)
    val rawKey: String = "$RAW_PREFIX/$id/original.${format.extension}"

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    var status: VideoStatus = VideoStatus.PENDING
        protected set

    /** 현재 트랜스코딩이 시작된 시각이며, [STUCK_AFTER]를 초과해 멈춰 있으면 정리 잡이 실패 처리합니다. */
    @Column(name = "transcoding_started_at")
    var transcodingStartedAt: Instant? = null
        protected set

    @Column(name = "master_key", length = 150)
    var masterKey: String? = null
        protected set

    @Column(name = "poster_key", length = 150)
    var posterKey: String? = null
        protected set

    @Column(name = "duration_ms")
    var durationMs: Long? = null
        protected set

    @Column(name = "width")
    var width: Int? = null
        protected set

    @Column(name = "height")
    var height: Int? = null
        protected set

    /** 운영 및 로그 확인용 실패 사유이며, 독자에게는 실패 상태만 노출됩니다. */
    @Column(name = "failure_reason", length = 500)
    var failureReason: String? = null
        protected set

    /** 어떤 게시글에도 연결되지 않은 상태가 시작된 시각입니다. 영상은 변환 완료 전에도 첨부할 수 있으므로 준비 시점부터 기록됩니다. */
    @Column(name = "unattached_since")
    var unattachedSince: Instant? = preparedAt
        protected set

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "video_attachments", schema = MediaSchema.NAME, joinColumns = [JoinColumn(name = "video_id")])
    @Column(name = "post_id", nullable = false)
    private val postIds: MutableSet<UUID> = mutableSetOf()

    val attachedPostIds: Set<UUID> get() = postIds.toSet()

    /** 트랜스코더가 생성하는 모든 HLS 세그먼트·플레이리스트·포스터가 저장되는 키 프리픽스입니다. */
    val outputPrefix: String get() = "$HLS_PREFIX/$id/"

    fun isUploadedBy(accountId: UUID): Boolean = uploaderId == accountId

    /**
     * 트랜스코딩 시작 상태로 전환합니다 (`흐름 V2의 2, 5번`).
     * 이미 완료되었거나 실패한 최종 상태라면 중복 알림을 무시하고 `false`를 반환하며,
     * 워커 비정상 종료 후 큐가 재전송한 변환 중(`PROCESSING`) 영상은 시작 시각을 갱신해 처음부터 다시 변환합니다.
     */
    fun startTranscoding(at: Instant): Boolean {
        if (status.isFinal) return false
        status = VideoStatus.PROCESSING
        transcodingStartedAt = at
        return true
    }

    /** 트랜스코딩 결과를 기록하고 완료 상태로 전환합니다 (`흐름 V2의 5번`). */
    fun complete(result: TranscodedVideo) {
        if (status != VideoStatus.PROCESSING) throw VideoException.NotTranscoding()
        status = VideoStatus.COMPLETED
        masterKey = result.masterKey
        posterKey = result.posterKey
        durationMs = result.durationMs
        width = result.width
        height = result.height
    }

    /** 영상을 실패 상태로 전환하고 사유를 기록하며, 이미 최종 상태인 영상은 변경하지 않습니다 (`흐름 V2의 3번`, `흐름 V5의 1번`). */
    fun fail(reason: String) {
        if (status.isFinal) return
        status = VideoStatus.FAILED
        failureReason = reason.take(FAILURE_REASON_MAX_LENGTH)
    }

    /** 변환 시작 후 [STUCK_AFTER]가 지나도록 완료되지 않은 정체 상태인지 판별합니다 (`흐름 V5의 1번`). */
    fun isStuck(now: Instant): Boolean =
        status == VideoStatus.PROCESSING && transcodingStartedAt?.let { it < now.minus(STUCK_AFTER) } == true

    /** 상태와 무관하게 업로더 본인의 게시글([postId])에만 연결하고 연결 성공 여부를 반환합니다 (`흐름 V3`). */
    fun attachTo(postId: UUID, postOwnerId: UUID): Boolean {
        if (!isUploadedBy(postOwnerId)) return false
        postIds += postId
        unattachedSince = null
        return true
    }

    fun detachFrom(postId: UUID, at: Instant) {
        if (postIds.remove(postId) && postIds.isEmpty()) unattachedSince = at
    }

    /** 상태와 무관하게 일주일 동안 어떤 게시글에도 사용되지 않아 정리 대상이 되었는지 판별합니다 (`흐름 V5의 2번`). */
    fun isExpired(now: Instant): Boolean = unattachedSince?.let { it < now.minus(UNUSED_EXPIRY) } ?: false

    override fun equals(other: Any?): Boolean =
        this === other || (other is Video && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {

        const val MAX_SIZE_BYTES = 500L * 1024 * 1024
        const val FILE_NAME_MAX_LENGTH = 255
        const val FAILURE_REASON_MAX_LENGTH = 500

        /** 버킷 이벤트 알림은 이 프리픽스에만 설정되어 있으므로, 변환 산출물 업로드가 새 원본 알림으로 재유입되지 않습니다. */
        const val RAW_PREFIX = "raw"
        const val HLS_PREFIX = "hls"

        /** 변환 정체 판정 시간과 미사용 영상 정리 유예 기간입니다 (`01-rules`, 영상의 처음 정하는 값). */
        val STUCK_AFTER: Duration = Duration.ofHours(2)
        val UNUSED_EXPIRY: Duration = Duration.ofDays(7)

        /** 영상 형식·크기·파일 이름을 검증하고 업로드 대기 상태의 엔티티를 생성합니다 (`흐름 V1의 1, 2번`). */
        fun prepare(uploaderId: UUID, contentType: String, sizeBytes: Long, fileName: String, at: Instant): Video {
            val format = VideoFormat.of(contentType) ?: throw VideoException.UnsupportedFormat()
            if (sizeBytes !in 1..MAX_SIZE_BYTES) throw VideoException.InvalidSize()
            val name = fileName.trim()
            if (name.length !in 1..FILE_NAME_MAX_LENGTH) throw VideoException.InvalidFileName()
            return Video(Ids.newId(), uploaderId, format, sizeBytes, name, at)
        }
    }
}

/** 트랜스코더가 생성한 영상 변환 결과이며, 모든 객체 키는 [Video.outputPrefix] 하위에 위치합니다. */
data class TranscodedVideo(
    val masterKey: String,
    val posterKey: String?,
    val durationMs: Long,
    val width: Int,
    val height: Int,
)
