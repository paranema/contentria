# 커피챗 용어집

`coffeechat` 컨텍스트에서 사용하는 도메인 어휘와 상태 용어를 정의합니다.

## 도메인 개념 및 상태

| 용어 | 의미 |
| :--- | :--- |
| 호스트 (`Host`) | 커피챗 창구가 열린 블로그의 소유자이자 상담·대화를 제공하는 회원 |
| 게스트 (`Guest`) | 블로그 또는 게시글을 통해 커피챗을 신청하는 독자 회원 |
| 커피챗 설정 (`BlogCoffeeChatSetting`) | 개별 블로그 단위의 커피챗 허용 여부(`enabled`), 신청 자격(`audience`), 소개 문구(`intro`) |
| 커피챗 세션 (`CoffeeChatSession`) | 호스트와 게스트 사이의 단일 1:1 상담 단위 (`PENDING`, `ACTIVE`, `COMPLETED`, `DECLINED`, `CANCELED`, `EXPIRED`) |
