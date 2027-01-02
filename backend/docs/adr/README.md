# 아키텍처 결정 기록 (ADR)

백엔드 시스템의 주요 기술·설계 결정과 그 배경을 시간순으로 기록합니다. 현행 스펙은 [spec/](../spec/README.md), 기술 규칙과 설계는 [engineering/](../engineering/README.md)에 최신 상태로 유지하고, "왜 이 방식을 선택했는가"에 대한 의사결정 이력은 이 디렉터리에 남깁니다.

## 결정 목록

| 번호 | 제목                                                                                       | 상태     | 관련 컨텍스트 |
| :--- | :----------------------------------------------------------------------------------------- | :------- | :------------ |
| 0001 | [미디어 업로드 다층 보안 검증 및 메타데이터 제거](0001-media-upload-security-hardening.md) | Accepted | `media`       |
| 0002 | [리프레시 토큰 동시 갱신 처리 및 유예 구간 보류](0002-refresh-token-concurrent-refresh.md) | Accepted | `member`      |
| 0003 | [게시글 마크다운 본문의 PostgreSQL 저장 유지](0003-post-markdown-storage-in-postgresql.md) | Accepted | `publishing`  |
| 0004 | [GitHub Trending 일간 큐레이션 배치와 LLM 출력 포트 설계](0004-curation-github-trends-batch-and-llm-port.md) | Accepted | `curation`    |
| 0005 | [Hacker News 공식 REST API 수집과 공개 메타 기반 요약 및 순위 변동 사전 저장](0005-curation-hacker-news-api-and-meta-summary.md) | Accepted | `curation`    |
| 0006 | [공공데이터포털 대한민국 정책브리핑 OpenAPI 연동 및 중립 요약 설계](0006-curation-policy-news-data-go-kr-api.md) | Accepted | `curation`    |
| 0007 | [열린국회정보 Open API 기반 발의 법률안 큐레이션 및 중립 요약 설계](0007-curation-assembly-bills-open-api.md) | Accepted | `curation`    |
| 0008 | [테크 기업 엔지니어링 채용 큐레이션 및 지도 뷰 도입](0008-tech-jobs-curation-and-map.md) | Accepted | `curation`    |
| 0009 | [테크 기업 채용 공고 기업 단위 병렬 수집과 트랜잭션 경계 분리](0009-tech-jobs-parallel-collection-and-transaction-boundary.md) | Accepted | `curation`    |
| 0010 | [1Gi 컨테이너 환경의 JVM 힙 상한(MaxRAMPercentage) 50% 설정](0010-jvm-container-heap-sizing.md) | Accepted | `공통`        |

## 관리 원칙

- **불변 기록(Append-only)**: 채택된 ADR의 본문은 수정하지 않습니다. 오타나 깨진 링크처럼 의미가 바뀌지 않는 편집만 허용합니다.
- **결정 번복 시 대체(Supersede)**: 기존 결정을 뒤집거나 새 방식으로 전환할 때는 새 번호의 ADR을 추가하고, 기존 ADR 상단의 `상태`만 `Superseded by [NNNN](NNNN-제목.md)`으로 갱신합니다.
- **파일 명명 규칙**: `NNNN-kebab-case-title.md` 형식을 따릅니다(4자리 연번 + 영문 소문자 케밥 케이스).
- **템플릿**: 새 결정을 기록할 때는 [template.md](template.md)를 복사해 사용합니다.

## 상태 정의

| 상태                 | 의미                                          |
| :------------------- | :-------------------------------------------- |
| `Proposed`           | 검토·논의 중인 제안                           |
| `Accepted`           | 채택되어 현재 시스템에 적용된 결정            |
| `Deprecated`         | 더 이상 유효하지 않으나 대체 결정은 없는 상태 |
| `Superseded by NNNN` | 후속 ADR `NNNN`에 의해 대체된 과거 결정       |
