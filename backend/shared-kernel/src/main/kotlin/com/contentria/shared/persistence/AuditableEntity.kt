package com.contentria.shared.persistence

import jakarta.persistence.Column
import jakarta.persistence.MappedSuperclass
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import java.time.Instant

/**
 * 변경 이력 추적이 필요한 애그리거트에 생성 및 수정 시각을 제공합니다.
 *
 * 모든 엔티티가 기본으로 상속하는 클래스가 아니며, 행의 변경 시점을 추적해야 하는 명확한 요구사항이 있는 애그리거트만 선택적으로 상속합니다.
 *
 * 도메인 계층은 `jakarta.persistence`만 참조할 수 있고 `org.springframework`에는 의존할 수 없으므로,
 * Spring Data의 `@CreatedDate` / `@LastModifiedDate` 대신 표준 JPA 생명주기 콜백으로 타임스탬프를 갱신합니다.
 * 이에 따라 애플리케이션 모듈에 별도의 `@EnableJpaAuditing` 설정도 필요하지 않습니다.
 */
@MappedSuperclass
abstract class AuditableEntity {

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()
        protected set

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
        protected set

    @PrePersist
    protected fun onPersist() {
        val now = Instant.now()
        createdAt = now
        updatedAt = now
    }

    @PreUpdate
    protected fun onUpdate() {
        updatedAt = Instant.now()
    }
}
