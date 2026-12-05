# Contentria Mobile

React Native + Expo 기반 Contentria 모바일 앱입니다.

## 개요

- 프레임워크: Expo SDK 58 + Expo Router (파일 기반 라우팅)
- 서버 상태 관리: TanStack Query (`@tanstack/react-query`)
- 본문 렌더링: 게시글 상세 화면은 웹뷰(`react-native-webview`)로 마크다운, 코드 하이라이팅, 동영상 스트리밍을 웹과 동일하게 렌더링합니다.
- 아키텍처: `frontend/`와 동일한 기능 기반 아키텍처(Feature-Based Architecture)를 따릅니다.

### 디렉터리 구조

```text
mobile/
├── app.json
├── .env.example
└── src/
    ├── app/                          # 화면 진입점 및 라우팅 (Expo Router)
    │   ├── _layout.tsx               # Root Stack + QueryProvider
    │   ├── (tabs)/                   # 하단 탭 네비게이션
    │   │   ├── _layout.tsx
    │   │   ├── index.tsx             # 홈 피드
    │   │   ├── subscriptions.tsx     # 구독 중인 블로그 목록
    │   │   ├── coffeechats.tsx       # 커피챗 목록 및 상태 필터
    │   │   ├── notifications.tsx     # 알림함 및 읽음 처리
    │   │   └── profile.tsx           # 내 정보 및 로그아웃
    │   ├── auth/
    │   │   ├── login.tsx             # 이메일 로그인
    │   │   └── signup.tsx            # 이메일 인증 회원가입
    │   ├── coffeechats/
    │   │   └── [sessionId].tsx       # 커피챗 1:1 대화 및 수락/거절/종료
    │   └── blogs/
    │       └── [blogSlug]/
    │           ├── index.tsx         # 블로그 홈 (구독 + 커피챗 신청 + 카테고리 필터 + 글 목록)
    │           └── [postSlug].tsx    # 게시글 상세 (WebView + 좋아요/댓글 액션 바)
    ├── features/                     # 백엔드 컨텍스트와 1:1 대응하는 기능 모듈
    │   ├── member/                   # 인증 세션(AuthProvider), 로그인/가입, 프로필
    │   ├── publishing/               # 게시글, 블로그, 카테고리, 발행 글 제목 조회
    │   ├── interaction/              # 좋아요/댓글/구독 및 댓글 모달
    │   ├── notification/             # 알림 목록, 미읽음 수, 읽음 처리
    │   ├── coffeechat/               # 커피챗 설정, 신청, 상태 관리, 1:1 메시지
    │   └── media/                    # 썸네일 및 동영상 미리보기
    └── shared/                       # 도메인 무관 공용 모듈 (api, tokenStore, config, theme, ui)
```

의존성 방향은 `app/ -> features/ -> shared/` 단방향을 유지하며, `features/` 간 직접 import 없이 화면(`app/`)에서 조합합니다.

## 개발

```bash
cd mobile
npm install
npx expo start
```

- 휴대폰에 **Expo Go** 앱을 설치하고 터미널에 표시되는 QR 코드를 스캔하면 바로 실행됩니다.
- 별도 `.env` 없이 실행하면 기본값으로 `https://www.contentria.com`에 연결됩니다. 로컬 백엔드/프론트엔드에 연결하려면 `.env.example`을 `.env`로 복사해 주소를 변경하세요.

### 검증

```bash
npx tsc --noEmit
npm run lint
```

## 단계별 로드맵

- **Phase 1 (완료)**: 읽기 전용 MVP (하단 탭, 홈 피드, 블로그 홈, 게시글 상세 WebView)
- **Phase 2 (완료)**: 이메일 로그인/회원가입(Bearer 토큰 + SecureStore), 좋아요/댓글/구독, 구독 목록, 내 정보
- **Phase 3 (진행 중)**: 알림함·커피챗(완료), Google 소셜 로그인(완료), Expo 푸시 알림
- **Phase 4**: 딥링크, 앱 아이콘·스플래시, EAS Build 스토어 배포
