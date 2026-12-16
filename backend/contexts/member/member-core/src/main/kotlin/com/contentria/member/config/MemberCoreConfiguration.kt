package com.contentria.member.config

import com.contentria.member.application.service.AdminSeedPolicy
import com.contentria.member.application.service.AdminSignupNotifyPolicy
import com.contentria.member.application.service.HumanCheckPolicy
import com.contentria.member.application.service.MailRateLimitPolicy
import com.contentria.member.application.service.SessionPolicy
import com.contentria.member.domain.profile.DisplayNameGenerator
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

/**
 * 호스트 애플리케이션 모듈에 `member` 컨텍스트의 엔티티, 리포지토리, 유스케이스, 아웃바운드 어댑터를 등록합니다.
 * 인바운드 채널은 각 애플리케이션이 필요한 채널만 로드할 수 있도록 별도 설정 클래스([MemberWebConfiguration])로 분리되어 있습니다.
 *
 * [java.time.Clock] 빈은 호스트 애플리케이션이 제공합니다.
 */
@Configuration(proxyBeanMethods = false)
@EntityScan("com.contentria.member")
@EnableJpaRepositories("com.contentria.member.application.required")
@ComponentScan("com.contentria.member.application", "com.contentria.member.adapter.required")
@EnableConfigurationProperties(MemberProperties::class)
class MemberCoreConfiguration {

    @Bean
    fun memberSessionPolicy(properties: MemberProperties) =
        SessionPolicy(properties.refreshTokenTtl, properties.refreshTokenGraceWindow)

    @Bean
    fun memberDisplayNameGenerator() = DisplayNameGenerator()

    @Bean
    fun memberHumanCheckPolicy(properties: MemberProperties): HumanCheckPolicy = with(properties.recaptcha) {
        check(!required || (v3SecretKey.isNotBlank() && v2SecretKey.isNotBlank())) {
            "contentria.member.recaptcha needs both secret keys unless its mode is off"
        }
        HumanCheckPolicy(required, minimumScore)
    }

    @Bean
    fun memberAdminSeedPolicy(properties: MemberProperties) = AdminSeedPolicy(properties.admin.seedEmails)

    @Bean
    fun memberAdminSignupNotifyPolicy(properties: MemberProperties) =
        AdminSignupNotifyPolicy(properties.admin.signupNotifyRecipient)

    @Bean
    fun memberMailRateLimitPolicy(properties: MemberProperties): MailRateLimitPolicy = with(properties.mail.rateLimit) {
        MailRateLimitPolicy(
            enabled = enabled,
            cooldown = cooldown,
            maxPerRecipientPerHour = maxPerRecipientPerHour,
            maxPerIpPerMinute = maxPerIpPerMinute,
            maxPerIpPerHour = maxPerIpPerHour,
        )
    }
}
