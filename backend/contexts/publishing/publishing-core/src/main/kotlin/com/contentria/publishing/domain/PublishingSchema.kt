package com.contentria.publishing.domain

/**
 * 출판 컨텍스트가 소유하는 데이터베이스 스키마입니다 (docs/architecture/04-database-structure.md).
 * 모든 출판 테이블이 이 스키마에 위치하며, 외부 컨텍스트에서는 직접 읽거나 쓰지 않습니다.
 */
object PublishingSchema {
    const val NAME = "publishing"
}
