# 제품·도메인 스펙 (`spec`)

특정 기술 스택, 프레임워크, 데이터베이스에 의존하지 않는 비즈니스 규칙과 동작 계약(What)을 정의합니다. 구현 기술과 모듈 구조는 [engineering/](../engineering/README.md)에서 다룹니다.

## 전체 지도

앞 문서가 뒤 문서의 전제가 되므로 번호 순서대로 읽습니다.

| 순서 | 문서                                             | 다루는 내용                                                               |
| :--- | :----------------------------------------------- | :------------------------------------------------------------------------ |
| 1    | [01-domain-overview.md](01-domain-overview.md)   | 서비스 정의, 도메인 전제, 행위자별 유스케이스, 서브도메인 분류, 공통 용어 |
| 2    | [02-bounded-contexts.md](02-bounded-contexts.md) | 바운디드 컨텍스트 분리 기준, 소유 범위 및 경계 설정 배경                  |
| 3    | [03-context-map.md](03-context-map.md)           | 컨텍스트 간 협력 관계, 동기 조회, 도메인 이벤트, 삭제 전파                |

## 컨텍스트별 스펙

각 바운디드 컨텍스트는 `glossary.md`(표준 어휘·상태 용어), `domain.md`(기본 원칙·불변식·정책 기준), `usecases.md`(주요 흐름·외부 사건 대응·보류 항목) 세 파일로 구성합니다.

| 컨텍스트 | 디렉터리                                                  | 다루는 영역                                      |
| :------- | :-------------------------------------------------------- | :----------------------------------------------- |
| 회원     | [contexts/member/](contexts/member/README.md)             | 계정, 자격증명, 권한, 계정 상태, 공개 프로필     |
| 출판     | [contexts/publishing/](contexts/publishing/README.md)     | 블로그, 카테고리 트리, 게시글, 슬러그 이력       |
| 상호작용 | [contexts/interaction/](contexts/interaction/README.md)   | 블로그 구독, 게시글 좋아요, 댓글·답글            |
| 미디어   | [contexts/media/](contexts/media/README.md)               | 본문 이미지, 첨부 영상, 업로드·변환·정리         |
| 분석     | [contexts/analytics/](contexts/analytics/README.md)       | 독자 방문 기록, 일별 통계, 대시보드 지표         |
| 알림     | [contexts/notification/](contexts/notification/README.md) | 인앱 알림 생성, 알림함 조회·읽음 처리            |
| 커피챗   | [contexts/coffeechat/](contexts/coffeechat/README.md)     | 블로그 커피챗 설정, 1:1 세션 상태 전이 및 메시지 |

## 작성 원칙

- 코드 모듈명, 프레임워크, 데이터베이스 테이블·인덱스 등 구현 세부는 적지 않습니다.
- 새로운 도메인 용어나 상태가 생기면 해당 컨텍스트의 `glossary.md`에 먼저 정의합니다.
- 컨텍스트 경계나 협력 관계가 바뀌면 [02-bounded-contexts.md](02-bounded-contexts.md)와 [03-context-map.md](03-context-map.md)를 함께 갱신합니다.
