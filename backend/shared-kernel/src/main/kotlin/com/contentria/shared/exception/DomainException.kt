package com.contentria.shared.exception

/**
 * 컨텍스트 내부 비즈니스 규칙 위반을 나타내는 최상위 도메인 예외입니다.
 *
 * 인바운드 어댑터는 이 예외를 각 진입점의 프로토콜(`apps/api`의 HTTP 상태 코드, `apps/batch`의 종료 코드 등)로 변환하며,
 * 도메인 계층은 실패가 외부에 어떻게 전달되는지 알지 못합니다.
 */
abstract class DomainException(message: String) : RuntimeException(message)
