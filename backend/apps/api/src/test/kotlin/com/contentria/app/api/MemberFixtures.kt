package com.contentria.app.api

import java.util.UUID

/**
 * HTTP 가입 절차를 통해 신규 회원으로 가입시키고 계정 ID를 반환합니다.
 * 호출한 브라우저에는 세션 쿠키가 유지되어 이후 요청을 로그인 상태로 보냅니다.
 */
fun TestBrowser.signUpAsNewMember(codes: RecordingCodeSender, email: String = "member-${UUID.randomUUID()}@contentria.com"): UUID {
    val attemptId = post("/auth/sign-up/start", """{"email":"$email","recaptchaV3Token":"${FakeHumanVerifier.HUMAN}"}""").field("attemptId")
    // 비밀키 스캐너가 문자열 리터럴 비밀번호를 유출된 비밀로 오탐하지 않도록 실행 시 생성합니다.
    val password = UUID.randomUUID().toString()
    val completed = post("/auth/sign-up/complete", """{"attemptId":"$attemptId","code":"${codes.lastCodeFor(email)}","password":"$password"}""")
    check(completed.statusCode() == 201) { "Sign-up failed: ${completed.body()}" }
    return UUID.fromString(completed.field("accountId"))
}
