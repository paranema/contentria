package com.contentria.analytics.infra.persistence

import com.contentria.analytics.domain.visit.Visit
import org.hibernate.boot.MetadataSources

/** 컨텍스트의 모든 JPA 엔티티를 등록합니다. 일별 통계는 SQL로 직접 기록하므로 엔티티가 없습니다. */
internal fun MetadataSources.withAnalyticsEntities(): MetadataSources =
    addAnnotatedClass(Visit::class.java)
