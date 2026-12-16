package com.contentria.member.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.net.URI
import java.time.Duration

@ConfigurationProperties("contentria.member")
data class MemberProperties(
    val accessToken: AccessToken,
    val refreshTokenTtl: Duration = Duration.ofDays(7),
    val refreshTokenGraceWindow: Duration = Duration.ofSeconds(10),
    val cookie: Cookie = Cookie(),
    val mail: Mail = Mail(),
    val social: Social = Social(),
    val password: Password = Password(),
    val recaptcha: Recaptcha = Recaptcha(),
    val admin: Admin = Admin(),
) {
    /** [secret]은 최소 256비트 이상의 Base64 인코딩된 비밀키입니다. */
    data class AccessToken(val secret: String, val ttl: Duration = Duration.ofMinutes(15))

    /** `Secure` 속성은 요청이 아니라 설정값에서만 결정합니다. */
    data class Cookie(val secure: Boolean = true)

    data class Mail(
        val mode: String = "smtp",
        val from: String = "no-reply@contentria.com",
        val codeValidityNotice: String = "코드는 10분 동안 유효합니다.",
        val rateLimit: RateLimit = RateLimit(),
    ) {
        data class RateLimit(
            val enabled: Boolean = true,
            val cooldown: Duration = Duration.ofSeconds(60),
            val maxPerRecipientPerHour: Int = 5,
            val maxPerIpPerMinute: Int = 5,
            val maxPerIpPerHour: Int = 20,
        )
    }

    /**
     * 사람 확인 설정입니다.
     * 모든 배포 환경에서는 [mode]를 `google`로 사용하며, 프론트엔드 사이트 키가 없는 로컬 개발 환경에서만 `off`를 허용합니다.
     * [mode]가 `google`일 때는 두 비밀키를 반드시 설정해야 합니다.
     */
    data class Recaptcha(
        val mode: String = "google",
        val v3SecretKey: String = "",
        val v2SecretKey: String = "",
        val minimumScore: Double = 0.5,
        val verifyUrl: URI = URI.create("https://www.google.com/recaptcha/api/siteverify"),
    ) {
        val required: Boolean get() = mode != "off"
    }

    /** 비밀번호 설정 또는 재설정 링크의 `#token=` 프래그먼트를 읽는 프론트엔드 페이지 URL입니다. */
    data class Password(val linkUrl: String = "http://localhost:3000/password")

    /**
     * 소셜 로그인 또는 연동 완료 후 브라우저가 이동할 프론트엔드 URL 설정입니다.
     * 오픈 리다이렉트 취약점을 방지하기 위해 요청값은 사용하지 않고 설정된 URL로만 이동합니다.
     */
    data class Social(
        val loginSuccessUrl: String = "http://localhost:3000/login/callback",
        val loginFailureUrl: String = "http://localhost:3000/login",
        val linkResultUrl: String = "http://localhost:3000/dashboard/settings",
        val allowedMobileRedirectPrefixes: List<String> = listOf("contentria://", "exp://"),
    )

    /**
     * 기동 및 로그인 시 자동으로 `ADMIN` 역할을 부여하고 콘솔 내 해제·정지로부터 보호할 시드 관리자 이메일 목록과
     * 신규 소셜 가입 시 운영 알림을 받을 선택적 수신 이메일 설정입니다.
     */
    data class Admin(
        val emails: List<String> = emptyList(),
        val signupNotifyEmail: String = "",
    ) {
        val seedEmails: Set<String>
            get() = emails.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()

        val signupNotifyRecipient: String?
            get() = signupNotifyEmail.trim().takeIf { it.isNotEmpty() }
    }
}
