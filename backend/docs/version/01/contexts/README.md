# 바운디드 컨텍스트별 설계 문서

전체 바운디드 컨텍스트 목록과 경계를 나눈 기준은 [strategic/03-bounded-contexts.md](../strategic/03-bounded-contexts.md)에 정의되어 있습니다.
이 디렉터리에는 각 컨텍스트 내부에만 해당하는 도메인 규칙과 구현 구조를 기록합니다.

## 컨텍스트 목록

| 컨텍스트 | 디렉터리                                | 내부 아키텍처 | 포함 문서                                                   |
| -------- | --------------------------------------- | ------------- | ----------------------------------------------------------- |
| 회원     | [member/](member/README.md)             | 헥사고날      | `01-domain.md`, `02-usecases.md`, `03-technical-design.md`  |
| 출판     | [publishing/](publishing/README.md)     | 헥사고날      | `01-domain.md`, `02-usecases.md`, `03-technical-design.md`  |
| 상호작용 | [interaction/](interaction/README.md)   | 레이어드      | `01-domain.md`, `02-usecases.md`, `03-technical-design.md`  |
| 미디어   | [media/](media/README.md)               | 헥사고날      | `01-domain.md`, `02-usecases.md`, `03-technical-design.md`  |
| 분석     | [analytics/](analytics/README.md)       | 레이어드      | `01-domain.md`, `02-usecases.md`, `03-technical-design.md`  |
| 알림     | [notification/](notification/README.md) | 레이어드      | `01-domain.md`, `02-usecases.md`, `03-technical-design.md`  |
| 커피챗   | [coffeechat/](coffeechat/README.md)     | 헥사고날      | `01-domain.md`, `02-usecases.md`, `03-technical-design.md`  |

컨텍스트마다 내부 아키텍처(헥사고날, 레이어드)를 다르게 선정한 기준은 [architecture/02-context-architecture.md](../architecture/02-context-architecture.md)에서 다룹니다.

## 컨텍스트 폴더 구성 규칙

| 파일명                   | 다루는 내용                                                                      | 수정 시점                               |
| ------------------------ | -------------------------------------------------------------------------------- | --------------------------------------- |
| `README.md`              | 컨텍스트의 책임 범위, 주요 애그리거트, 내부 아키텍처, 관련 문서 안내             | 컨텍스트 범위나 아키텍처가 바뀔 때      |
| `01-domain.md`           | 아키텍처·기술과 무관한 도메인 핵심 용어, 불변식, 기본 원칙 및 정책 기준값        | 도메인 모델이나 정책 기준값이 바뀔 때   |
| `02-usecases.md`         | 비즈니스 흐름별 입력·조건·처리 규칙 및 외부 상태 변경 대응                       | 제품 동작 흐름이나 유스케이스가 바뀔 때 |
| `03-technical-design.md` | 도메인·유스케이스를 어느 계층, 포트·어댑터, DB 스키마, 이벤트로 배치했는지 정의  | 계층 배치나 기술 설계가 바뀔 때         |
