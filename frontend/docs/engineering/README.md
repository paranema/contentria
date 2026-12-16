# 프론트엔드 엔지니어링 (`engineering`)

프론트엔드의 모듈 경계, 렌더링·통신·인증 구조, 코드 스타일 규약, 복잡한 클라이언트 처리 파이프라인(How)을 정의합니다.

## 시스템 구조

앞 문서가 뒤 문서의 전제가 되므로 번호 순서대로 읽습니다. 모듈 경계와 import 방향은 ESLint(`eslint-plugin-boundaries`)로 빌드·린트 시점에 자동 검증합니다.

| 순서 | 문서 | 다루는 내용 |
| :--- | :--- | :--- |
| 1 | [01-module-structure.md](01-module-structure.md) | 디렉터리 역할, 기능 모듈(`features/*`) 경계 규칙, 다중 기능의 화면 조합 방식 |
| 2 | [02-rendering.md](02-rendering.md) | 경로별 렌더링 방식(SSR·CSR), 라우팅 매핑, 공통 데이터 프리페치 |
| 3 | [03-api-communication.md](03-api-communication.md) | TanStack Query·Server Action·`apiServer` 호출 구조, 오류 직렬화, 런타임 설정 주입 |
| 4 | [04-authentication.md](04-authentication.md) | `HttpOnly` 세션 쿠키 중계, `proxy.ts` 토큰 자동 갱신, 외부 인증 연동 |

## 공통 규약

코드 작성 스타일, 린트, TypeScript, 단위 테스트 기준입니다.

| 문서 | 다루는 내용 |
| :--- | :--- |
| [code-style.md](code-style.md) | ESLint, Prettier, TypeScript, 테스트 도구 설정과 코딩 규약 |

## 주요 기능 설계

클라이언트 고유 로직이 복잡한 기능 영역의 현행 처리 파이프라인입니다.

| 문서 | 다루는 내용 |
| :--- | :--- |
| [markdown.md](markdown.md) | MDXEditor 구성, 서버 마크다운 렌더링·살균 파이프라인, 목차(TOC) 생성 |
| [media-handling.md](media-handling.md) | 이미지·영상 브라우저 직접 업로드(R2 Presigned URL) 및 HLS 적응형 재생 |
