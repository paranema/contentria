package com.contentria.member.domain.account

/**
 * 계정에 부여되는 권한 값입니다.
 *
 * 고정된 집합이며 자체 상태를 갖지 않으므로 엔티티가 아닌 값으로 모델링합니다.
 * Spring Security가 기대하는 `ROLE_` 접두사는 프레임워크 규칙이므로 도메인에 저장하지 않고 `apps/api` 보안 어댑터에서 부여합니다.
 */
enum class Role {
    USER,
    ADMIN,
}
