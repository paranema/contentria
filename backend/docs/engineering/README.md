# 백엔드 엔지니어링 (`engineering`)

[spec/](../spec/README.md)에 정의된 도메인 경계와 유스케이스를 실제 코드 모듈, 계층, 데이터베이스, 메시징, 보안·로깅 규약으로 구현하는 규칙(How)을 정의합니다.

## 시스템 구조

번호 순서대로 백엔드 전반에 적용되는 구조 규칙을 다룹니다. 정적 분석으로 검증 가능한 규칙은 Gradle 모듈 의존성과 ArchUnit 테스트(`platform/architecture-rules`)로 빌드 시점에 강제합니다.

| 순서 | 문서 | 다루는 내용 |
| :--- | :--- | :--- |
| 1 | [01-module-structure.md](01-module-structure.md) | Gradle 모듈 구성(`-api`, `-core`, `apps/*`), 의존 방향, 조립 방식 |
| 2 | [02-context-architecture.md](02-context-architecture.md) | 컨텍스트 내부 아키텍처(헥사고날·레이어드) 선정 기준, 계층 규칙, ArchUnit |
| 3 | [03-context-integration.md](03-context-integration.md) | 컨텍스트 간 동기 조회, Kafka Outbox·Inbox 이벤트 파이프라인, 트랜잭션 경계 |
| 4 | [04-database-structure.md](04-database-structure.md) | PostgreSQL 스키마·계정(Role) 격리, Flyway 마이그레이션, Outbox·Inbox 테이블 |

## 공통 기술 규약

모든 컨텍스트가 공통으로 따르는 보안과 로깅 기준입니다.

| 문서 | 다루는 내용 |
| :--- | :--- |
| [security.md](security.md) | JWT 액세스 토큰, 리프레시 토큰 회전(RTR), HttpOnly 쿠키, 세션 생명주기 |
| [logging.md](logging.md) | SLF4J 로거 설정, 로그 레벨 선택 기준, 계층별 로깅 원칙 |

## 컨텍스트별 기술 설계

각 컨텍스트의 포트·어댑터 구성, 스프링 설정, 데이터베이스 테이블·인덱스·제약 조건을 기록합니다.

| 컨텍스트 | 기술 설계 문서 | 내부 아키텍처 |
| :--- | :--- | :--- |
| 회원 | [contexts/member.md](contexts/member.md) | 헥사고날 |
| 출판 | [contexts/publishing.md](contexts/publishing.md) | 헥사고날 |
| 상호작용 | [contexts/interaction.md](contexts/interaction.md) | 레이어드 |
| 미디어 | [contexts/media.md](contexts/media.md) | 헥사고날 |
| 분석 | [contexts/analytics.md](contexts/analytics.md) | 레이어드 |
| 알림 | [contexts/notification.md](contexts/notification.md) | 레이어드 |
| 커피챗 | [contexts/coffeechat.md](contexts/coffeechat.md) | 헥사고날 |
