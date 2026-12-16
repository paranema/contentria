# 프론트엔드 문서

프론트엔드 문서 체계는 백엔드와 동일하게 **어떻게 구현하는가(How)**와 **왜 그렇게 결정했는가(Why)** 두 영역으로 구분합니다. 비즈니스 도메인 규칙의 원본(What)은 [backend/docs/spec/](../../backend/docs/spec/README.md)에서 관리합니다.

## 문서 구성

각 최상위 디렉터리는 하나의 질문에만 답합니다.

| 영역 | 디렉터리 | 다루는 내용 |
| :--- | :--- | :--- |
| How | [engineering/](engineering/README.md) | 모듈 구조, 렌더링·API·인증 구조, 코드 스타일 규약, 주요 클라이언트 기능 설계 |
| Why | [adr/](adr/README.md) | 대안 비교와 트레이드오프를 담은 불변 아키텍처 결정 기록 |

## 디렉터리 구조

```text
frontend/docs/
├── README.md
│
├── engineering/                 # How: 프론트엔드 구조·규약·주요 기능 설계
│   ├── README.md
│   ├── 01-module-structure.md   # 디렉터리 역할, features/* 경계, 화면 조합
│   ├── 02-rendering.md          # 경로별 렌더링 전략(SSR·CSR), 라우팅, 프리페치
│   ├── 03-api-communication.md  # TanStack Query·Server Action·apiServer, 오류 처리
│   ├── 04-authentication.md     # HttpOnly 쿠키 중계, proxy.ts 자동 갱신, 외부 연동
│   ├── code-style.md            # ESLint, Prettier, TypeScript, 테스트 규약
│   ├── markdown.md              # MDXEditor, 서버 마크다운 렌더링·살균, 목차 생성
│   └── media-handling.md        # R2 직접 업로드(이미지·영상) 및 HLS 재생
│
├── adr/                         # Why: 주요 기술·설계 의사결정 기록 (불변)
│   ├── README.md
│   └── template.md
│
└── version/                     # 이전 버전 문서 구조 보관 (비교 참고용)
    └── 01/
```

## 관리 원칙

새 문서를 추가하거나 기존 문서를 갱신할 때 아래 기준을 따릅니다.

| 판단 기준 | 배치 위치 |
| :--- | :--- |
| 모듈 경계, 렌더링, 통신, 인증, 코드 규약, 클라이언트 처리 설계인가? | `engineering/` |
| 대안을 비교해 내린 주요 프론트엔드 기술·설계 결정 이력인가? | `adr/` (`NNNN-kebab-case.md`) |
| 기술과 무관한 도메인 불변식이나 컨텍스트 경계 결정인가? | [backend/docs/spec/](../../backend/docs/spec/README.md) |

- **불변 ADR**: `adr/` 문서는 채택 후 본문을 수정하지 않습니다. 결정을 바꿀 때는 기존 ADR 상태만 `Superseded by NNNN`으로 갱신하고 새 ADR을 추가합니다.
- **코드 주석 분리**: 구현 코드 주석에는 일반 문서 경로를 적지 않고, 핵심 의사결정 지점에만 불변 ADR 번호(`ADR-0001`)를 표기합니다.
- **문서 간 참조 동기화**: 문서 경로를 이동하거나 파일명을 바꿀 때는 다른 문서의 상대 링크를 함께 수정합니다.
