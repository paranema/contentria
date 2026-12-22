# 0004. GitHub Trending 일간 큐레이션 배치와 LLM 출력 포트 설계

- **상태**: Accepted
- **관련 컨텍스트**: `curation`

## 맥락

Contentria를 블로그 플랫폼에서 개발자 IT 큐레이션 포털로 확장하는 첫 단계로, 매일 GitHub Trending 상위 25개 저장소를 수집해 한국어로 2~3줄 요약하고 최근 30일 데이터를 제공하는 기능이 필요했습니다.

이 기능은 다음 세 가지 설계 선택지를 동시에 수반합니다.

- GitHub은 공식 Trending API를 제공하지 않습니다.
- 외부 네트워크 I/O(트렌딩 페이지 1회 + README 최대 25회 + LLM 요약 최대 25회)가 수십 초간 이어지는 일간 배치 작업입니다.
- 향후 OpenAI 외 Gemini, Claude 등 다른 LLM 공급자나 Spring AI로 전환할 가능성이 있습니다.

## 검토한 대안

수집 방식, 스케줄 실행 위치, LLM 연동 방식별로 대안을 검토했습니다.

| 영역 | 대안 | 장점 | 단점 | 채택 여부 |
| :--- | :--- | :--- | :--- | :--- |
| 수집 방식 | GitHub Search API (`created:>날짜`) | 공식 JSON API라 마크업 변경 영향 없음 | 기존 저장소가 새 릴리스 등으로 급상승한 실제 트렌딩을 놓침 | 미채택 |
| 수집 방식 | **Jsoup HTML 파싱 + 공식 README API** | 실제 GitHub Trending 순위와 일간 Star 증가량 확보. 1일 1회 호출로 부하 미미 | 페이지 마크업 변경 시 파서 수정 필요 | **채택** |
| 실행 위치 | `apps:api` 내부 `@Scheduled` | K8s 매니페스트 추가 없이 즉시 적용 가능 | 다중 Pod 확장 시 중복 실행 위험. 외부 I/O 장애가 API Pod에 전파 | 미채택 |
| 실행 위치 | **`apps:batch` + K8s `CronJob`** | API Pod와 리소스·장애 격리. 기존 배치 파이프라인과 일관성 유지 | CronJob 매니페스트 및 DB 권한 설정 필요 | **채택** |
| LLM 연동 | Spring AI 도입 | 멀티 공급자 추상화 및 RAG·Tool Calling 확장 유리 | 단순 요약 1건에는 의존성·버전 호환(Spring Boot 4.2) 부담이 큼 | 미채택 |
| LLM 연동 | **출력 포트(`RepoSummarizer`) + Spring `RestClient`** | 외부 의존성 0개. `baseUrl`·`apiKey`·`model` 설정만으로 OpenAI 호환 모델 전환 가능 | 복합 AI 기능 확장 시 추후 어댑터 교체 필요 | **채택** |

## 결정

1. **독립 바운디드 컨텍스트 `curation` 신설**: 향후 Hacker News, 기술 블로그 RSS 등으로 확장할 수 있도록 `curation` 컨텍스트와 전용 PostgreSQL `curation` 스키마를 둡니다.
2. **헥사고날 출력 포트 격리**: `GithubTrendingFetcher`, `GithubReadmeFetcher`, `RepoSummarizer`를 `application/required` 포트로 분리하고, Jsoup·GitHub API·OpenAI `RestClient` 구현은 `adapter/required`에 격리합니다.
3. **일간 배치 실행과 비용·용량 통제**:
   - `apps:batch`의 `curationGithubTrends` Spring Batch 잡을 K8s `CronJob`으로 매일 오전 7시(KST) 1회 실행합니다.
   - `github_repo_summary` 테이블에 저장소별 요약을 7일간 캐싱해 연속 등재 저장소의 LLM 중복 호출을 막고, README는 앞부분 3,500자로 제한합니다.
   - `github_trending_entry`는 30일이 지난 날짜의 스냅샷을 배치 실행 시 자동 삭제합니다.
   - `OPENAI_API_KEY`가 비어 있거나 개별 요약 호출이 실패하면 `summary_ko = null`로 저장해 전체 배치가 중단되지 않도록 처리합니다.

## 결과

- **긍정적 결과**: API 서버와 무관하게 일간 수집이 격리 실행되며, 일간 25건 기준 경량 모델(`gpt-4.1-nano`)과 7일 캐시 조합으로 월간 토큰 비용을 \$1 미만으로 억제할 수 있습니다. 추후 다른 LLM 공급자나 Spring AI로 전환할 때도 `RepoSummarizer` 어댑터만 교체하면 됩니다.
- **감수하는 한계**: GitHub Trending HTML 구조가 변경되면 `JsoupGithubTrendingFetcher` 파서를 수정해야 합니다. 파싱 결과가 0건일 때는 기존 데이터를 덮어쓰지 않고 경고 로그를 남겨 장애를 감지합니다.
