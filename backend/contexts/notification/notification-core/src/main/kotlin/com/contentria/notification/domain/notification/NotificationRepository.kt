package com.contentria.notification.domain.notification

import org.springframework.data.repository.Repository
import java.time.Instant
import java.util.UUID

/**
 * 계층형 아키텍처 규칙에 따라 도메인 계층에 두는 Spring Data 마커 리포지토리입니다
 * (docs/architecture/02-context-architecture.md, 리포지토리). 여기에 선언한 메서드만 노출되며,
 * 알림 일괄 생성·전체 읽음·만료 삭제는 infra/persistence의 배치 쿼리로 처리합니다.
 */
interface NotificationRepository : Repository<Notification, UUID> {
    fun findById(id: UUID): Notification?
    fun countByRecipientIdAndReadAtIsNull(recipientId: UUID): Long

    /** [Notification]에 정의된 동명의 네임드 쿼리를 실행합니다. */
    fun findPageFor(recipientId: UUID, beforeAt: Instant, beforeId: UUID): List<Notification>
}
