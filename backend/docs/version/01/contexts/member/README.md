# member 컨텍스트 (회원)

회원의 계정, 자격증명(비밀번호·소셜 연동), 권한, 계정 상태 및 공개 프로필을 담당합니다.

| 애그리거트 | 내부 구성 요소       | 공개 범위                                                     |
| ---------- | -------------------- | ------------------------------------------------------------- |
| `Account`  | `Credential`, `Role` | 계정 본인만 조회 가능 (타 컨텍스트에는 계정 활성 상태만 공개) |
| `Profile`  | 없음                 | 전체 공개 (표시 이름, 프로필 사진)                            |

- **내부 아키텍처: 헥사고날.** 서브도메인 분류상으로는 일반(Generic) 도메인이지만 인증·세션 등 보안 규칙이 복잡하고 Google OAuth, 이메일(SMTP), reCAPTCHA 등 외부 연동 지점이 많아 헥사고날 구조를 적용합니다([architecture/02-context-architecture.md](../../architecture/02-context-architecture.md) 참고).
- **모듈 위치**: `backend/contexts/member/` (`member-api`, `member-core`)

## 문서 목록

| 문서                                             | 다루는 내용                                                       |
| ------------------------------------------------ | ----------------------------------------------------------------- |
| [01-domain.md](01-domain.md)                     | 계정·자격증명·프로필 핵심 용어, 기본 원칙 및 정책 기준값          |
| [02-usecases.md](02-usecases.md)                 | 회원가입, 로그인, 소셜 연동, 계정 관리·탈퇴, 프로필 관리 흐름     |
| [03-technical-design.md](03-technical-design.md) | 계층별 배치, 애그리거트 경계, DB 스키마 및 외부 연동 기술 설계    |

- `01-domain.md`와 `02-usecases.md`는 내부 아키텍처와 무관하게 도메인 불변식과 제품 동작 흐름만 정의합니다.
- `03-technical-design.md`는 앞선 규칙을 실제 코드 계층과 DB에 어떻게 배치했는지 기록하며, 내부 아키텍처나 기술 구현이 바뀌면 `03-technical-design.md`만 수정합니다.

## 관련 문서

| 문서                                                                       | 다루는 내용                                                       |
| -------------------------------------------------------------------------- | ----------------------------------------------------------------- |
| [strategic/03-bounded-contexts.md](../../strategic/03-bounded-contexts.md) | 계정(`Account`)과 프로필(`Profile`)을 하나의 컨텍스트로 묶은 배경 |
| [strategic/04-context-map.md](../../strategic/04-context-map.md)           | 회원 컨텍스트가 다른 컨텍스트에 공개하는 인터페이스               |
| [conventions/security.md](../../conventions/security.md)                   | JWT 토큰, 쿠키 보안 속성, 비밀번호 해싱, 공통 인증 응답 규약      |

비밀번호 해싱 알고리즘이나 토큰 만료 시간 같은 기술 보안 규약은 `conventions/security.md`에서 다루며, 이 폴더에서는 회원 컨텍스트 고유의 도메인 규칙만 다룹니다.
