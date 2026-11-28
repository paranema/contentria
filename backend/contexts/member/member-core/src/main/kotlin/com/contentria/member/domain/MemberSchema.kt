package com.contentria.member.domain

/**
 * `member` 컨텍스트가 소유하는 데이터베이스 스키마 이름입니다 (`docs/architecture/04-database-structure.md`).
 * 모든 회원 테이블은 이 스키마에 속하며, 외부 컨텍스트는 직접 읽거나 쓰지 않습니다.
 */
object MemberSchema {
    const val NAME = "member"
}
