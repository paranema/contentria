package com.contentria.member.adapter.required.mail

import com.contentria.member.api.MemberMailMessage
import com.contentria.member.application.required.AccountNotice
import com.contentria.member.application.required.CodePurpose
import com.contentria.member.application.required.PasswordLinkPurpose
import com.contentria.member.domain.account.AuthProvider
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.web.util.HtmlUtils

/**
 * 회원 컨텍스트에서 발송하는 트랜잭션 이메일(인증 코드, 비밀번호 링크, 계정 보안 알림)의
 * 텍스트·HTML 본문을 생성합니다. 외부 메일 발송 플랫폼의 전용 템플릿 기능에 종속되지 않도록
 * 애플리케이션 내부에서 단일 카드 레이아웃으로 관리합니다.
 */
internal object MemberMailTemplates {

    internal data class RenderedMail(
        val subject: String,
        val plainText: String,
        val html: String,
    )

    internal fun JavaMailSender.sendRenderedMail(from: String, to: String, mail: RenderedMail) {
        val mimeMessage = createMimeMessage()
        MimeMessageHelper(mimeMessage, true, Charsets.UTF_8.name()).apply {
            setFrom(from)
            setTo(to)
            setSubject(mail.subject)
            setText(mail.plainText, mail.html)
        }
        send(mimeMessage)
    }

    fun verificationCode(
        email: String,
        code: String,
        purpose: CodePurpose,
        validityNotice: String,
    ): RenderedMail {
        val (subject, heading, description) = when (purpose) {
            CodePurpose.SIGN_UP -> Triple(
                "[Contentria] 회원가입 인증 코드",
                "이메일 주소를 인증해 주세요",
                "Contentria 회원가입을 진행하려면 열려 있는 화면에 아래 6자리 인증 코드를 입력해 주세요.",
            )
            CodePurpose.LOGIN -> Triple(
                "[Contentria] 로그인 인증 코드",
                "로그인 인증 코드를 입력해 주세요",
                "요청하신 일회용 로그인 인증 코드입니다. 열려 있는 로그인 화면에 아래 6자리 숫자를 입력해 주세요.",
            )
            CodePurpose.EMAIL_CHANGE_CURRENT -> Triple(
                "[Contentria] 이메일 변경 확인 코드",
                "현재 이메일 주소를 확인해 주세요",
                "계정 이메일 주소 변경을 위해 현재 이메일 확인이 필요합니다. 아래 인증 코드를 입력해 주세요.",
            )
            CodePurpose.EMAIL_CHANGE_NEW -> Triple(
                "[Contentria] 새 이메일 주소 확인 코드",
                "새 이메일 주소를 인증해 주세요",
                "계정에 연결할 새 이메일 주소 확인을 위해 아래 인증 코드를 입력해 주세요.",
            )
            CodePurpose.WITHDRAWAL -> Triple(
                "[Contentria] 회원 탈퇴 확인 코드",
                "회원 탈퇴 요청을 확인해 주세요",
                "계정 탈퇴 절차를 진행하기 위한 확인 코드입니다. 본인이 직접 요청한 경우에만 아래 코드를 입력해 주세요.",
            )
        }

        val securityNotice = "본인이 직접 요청하지 않았다면 이 메일을 무시하시고, 인증 코드를 타인에게 절대 알려주지 마세요."
        val escapedEmail = esc(email)
        val escapedCode = esc(code)
        val escapedValidity = esc(validityNotice)

        val plainText = buildString {
            appendLine(heading)
            appendLine()
            appendLine("대상 이메일: $email")
            appendLine(description)
            appendLine()
            appendLine("인증 코드: $code")
            appendLine()
            appendLine(validityNotice)
            append(securityNotice)
        }

        val bodyHtml = """
            <p style="margin: 0 0 12px 0; font-size: 15px; color: #374151; line-height: 1.65;">
              ${esc(description)}
            </p>
            <p style="margin: 0 0 24px 0; font-size: 14px; color: #6b7280; line-height: 1.6;">
              요청 이메일: <strong style="color: #111827; font-weight: 600;">$escapedEmail</strong>
            </p>
            <table width="100%" cellpadding="0" cellspacing="0" role="presentation" style="margin: 0 0 24px 0;">
              <tr>
                <td align="center" style="background-color: #f8fafc; border: 1px solid #e2e8f0; border-radius: 10px; padding: 22px 24px;">
                  <span style="font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, 'Liberation Mono', monospace; font-size: 32px; font-weight: 700; color: #111827; letter-spacing: 8px; line-height: 1.2;">
                    $escapedCode
                  </span>
                </td>
              </tr>
            </table>
        """.trimIndent()

        val footerHtml = """
            <p style="margin: 0 0 6px 0; font-size: 13px; color: #6b7280; line-height: 1.6;">$escapedValidity</p>
            <p style="margin: 0; font-size: 13px; color: #6b7280; line-height: 1.6;">${esc(securityNotice)}</p>
        """.trimIndent()

        return RenderedMail(
            subject = subject,
            plainText = plainText,
            html = wrapCardLayout(
                title = subject,
                preheader = "인증 코드 [$code] — $validityNotice",
                heading = heading,
                bodyHtml = bodyHtml,
                noticeHtml = footerHtml,
            ),
        )
    }

    fun passwordLink(
        linkUrl: String,
        token: String,
        purpose: PasswordLinkPurpose,
    ): RenderedMail {
        val fullLink = "$linkUrl#token=$token"
        val (subject, heading, description, buttonLabel) = when (purpose) {
            PasswordLinkPurpose.SETUP -> PasswordLinkCopy(
                subject = "[Contentria] 비밀번호 설정 안내",
                heading = "비밀번호를 설정해 주세요",
                description = "계정에 사용할 비밀번호를 설정하려면 아래 버튼을 눌러 진행해 주세요.",
                buttonLabel = "비밀번호 설정하기",
            )
            PasswordLinkPurpose.RESET -> PasswordLinkCopy(
                subject = "[Contentria] 비밀번호 재설정 안내",
                heading = "새 비밀번호를 설정해 주세요",
                description = "비밀번호 재설정이 요청되었습니다. 아래 버튼을 눌러 새 비밀번호를 입력해 주세요.",
                buttonLabel = "새 비밀번호 설정하기",
            )
        }

        val validityNotice = "이 링크는 30분 동안 한 번만 사용할 수 있습니다."
        val securityNotice = "본인이 직접 요청하지 않았다면 이 메일을 무시해 주세요. 기존 비밀번호는 안전하게 유지됩니다."
        val escapedLink = esc(fullLink)

        val plainText = buildString {
            appendLine(heading)
            appendLine()
            appendLine(description)
            appendLine()
            appendLine(fullLink)
            appendLine()
            appendLine(validityNotice)
            append(securityNotice)
        }

        val bodyHtml = """
            <p style="margin: 0 0 24px 0; font-size: 15px; color: #374151; line-height: 1.65;">
              ${esc(description)}
            </p>
            <table cellpadding="0" cellspacing="0" role="presentation" style="margin: 0 0 24px 0;">
              <tr>
                <td align="center" style="background-color: #4f46e5; border-radius: 8px;">
                  <a href="$escapedLink" target="_blank" style="display: inline-block; padding: 13px 24px; font-size: 15px; font-weight: 600; color: #ffffff; text-decoration: none; line-height: 1.4;">
                    ${esc(buttonLabel)}
                  </a>
                </td>
              </tr>
            </table>
            <p style="margin: 0 0 6px 0; font-size: 12px; color: #6b7280; line-height: 1.5;">
              버튼이 동작하지 않으면 아래 주소를 브라우저 주소창에 복사해 이동해 주세요.
            </p>
            <p style="margin: 0 0 8px 0; font-size: 12px; color: #4f46e5; word-break: break-all; line-height: 1.5;">
              $escapedLink
            </p>
        """.trimIndent()

        val footerHtml = """
            <p style="margin: 0 0 6px 0; font-size: 13px; color: #6b7280; line-height: 1.6;">${esc(validityNotice)}</p>
            <p style="margin: 0; font-size: 13px; color: #6b7280; line-height: 1.6;">${esc(securityNotice)}</p>
        """.trimIndent()

        return RenderedMail(
            subject = subject,
            plainText = plainText,
            html = wrapCardLayout(
                title = subject,
                preheader = "$description ($validityNotice)",
                heading = heading,
                bodyHtml = bodyHtml,
                noticeHtml = footerHtml,
            ),
        )
    }

    fun accountNotice(notice: AccountNotice): RenderedMail {
        val (subject, heading, description) = when (notice) {
            is AccountNotice.SocialProviderLinked -> {
                val providerName = providerLabel(notice.provider)
                val detail = if (notice.automatic) {
                    "동일한 이메일 주소를 사용하는 $providerName 계정으로 로그인하여 계정이 자동으로 연결되었습니다."
                } else {
                    "계정 설정 화면에서 $providerName 계정이 새로 연결되었습니다."
                }
                Triple(
                    "[Contentria] $providerName 계정이 연결되었습니다",
                    "$providerName 계정이 연결되었습니다",
                    detail,
                )
            }
            is AccountNotice.SocialProviderUnlinked -> {
                val providerName = providerLabel(notice.provider)
                Triple(
                    "[Contentria] $providerName 계정 연결이 해제되었습니다",
                    "$providerName 계정 연결이 해제되었습니다",
                    "이제 해당 $providerName 계정으로는 로그인할 수 없습니다.",
                )
            }
            AccountNotice.PasswordChanged -> Triple(
                "[Contentria] 비밀번호가 변경되었습니다",
                "비밀번호가 변경되었습니다",
                "계정의 비밀번호가 변경되었으며, 보안을 위해 다른 기기의 로그인 세션이 모두 종료되었습니다.",
            )
            AccountNotice.EmailChanged -> Triple(
                "[Contentria] 계정 이메일이 변경되었습니다",
                "계정 이메일이 변경되었습니다",
                "이 이메일 주소는 더 이상 계정에 연결되어 있지 않으며, 다른 기기의 로그인 세션이 모두 종료되었습니다.",
            )
            is AccountNotice.SocialSignUpOccurred -> return socialSignUpAdminNotice(notice)
        }

        val securityNotice = "본인이 직접 수행한 작업이 아니라면 즉시 비밀번호를 재설정하고 연결된 로그인 수단을 확인해 주세요."

        val plainText = buildString {
            appendLine(heading)
            appendLine()
            appendLine(description)
            appendLine()
            append(securityNotice)
        }

        val bodyHtml = """
            <p style="margin: 0 0 8px 0; font-size: 15px; color: #374151; line-height: 1.65;">
              ${esc(description)}
            </p>
        """.trimIndent()

        val footerHtml = """
            <p style="margin: 0; font-size: 13px; color: #6b7280; line-height: 1.6;">${esc(securityNotice)}</p>
        """.trimIndent()

        return RenderedMail(
            subject = subject,
            plainText = plainText,
            html = wrapCardLayout(
                title = subject,
                preheader = description,
                heading = heading,
                bodyHtml = bodyHtml,
                noticeHtml = footerHtml,
            ),
        )
    }

    private fun socialSignUpAdminNotice(notice: AccountNotice.SocialSignUpOccurred): RenderedMail {
        val providerName = providerLabel(notice.provider)
        val fullNameLabel = notice.providerFullName?.takeIf { it.isNotBlank() } ?: "(미제공)"
        val subject = "[Contentria] 새 $providerName 회원 가입 알림"
        val heading = "새로운 $providerName 회원이 가입했습니다"
        val footerNotice = "운영자 알림 전용 메일이며, 공급자 실명은 데이터베이스에 저장되지 않습니다."

        val plainText = buildString {
            appendLine(heading)
            appendLine()
            appendLine("공급자 이름: $fullNameLabel")
            appendLine("가입 이메일: ${notice.memberEmail}")
            appendLine("표시 이름: ${notice.displayName}")
            appendLine()
            append(footerNotice)
        }

        val bodyHtml = """
            <table width="100%" cellpadding="0" cellspacing="0" role="presentation" style="margin: 0 0 12px 0; background-color: #f8fafc; border: 1px solid #e2e8f0; border-radius: 10px;">
              <tr>
                <td style="padding: 16px 20px; font-size: 14px; color: #334155; line-height: 1.8;">
                  <div><strong style="color: #111827;">공급자 이름:</strong> ${esc(fullNameLabel)}</div>
                  <div><strong style="color: #111827;">가입 이메일:</strong> ${esc(notice.memberEmail)}</div>
                  <div><strong style="color: #111827;">표시 이름:</strong> ${esc(notice.displayName)}</div>
                </td>
              </tr>
            </table>
        """.trimIndent()

        val footerHtml = """
            <p style="margin: 0; font-size: 13px; color: #6b7280; line-height: 1.6;">${esc(footerNotice)}</p>
        """.trimIndent()

        return RenderedMail(
            subject = subject,
            plainText = plainText,
            html = wrapCardLayout(
                title = subject,
                preheader = "$fullNameLabel (${notice.memberEmail}) 님이 새로 가입했습니다.",
                heading = heading,
                bodyHtml = bodyHtml,
                noticeHtml = footerHtml,
            ),
        )
    }

    fun transactional(mail: MemberMailMessage): RenderedMail {
        val plainText = buildString {
            appendLine(mail.heading)
            appendLine()
            mail.paragraphs.forEach {
                appendLine(it)
                appendLine()
            }
            if (!mail.quoteBox.isNullOrBlank()) {
                appendLine("--- 메시지 요약 ---")
                appendLine(mail.quoteBox)
                appendLine("-------------------")
                appendLine()
            }
            if (!mail.actionLabel.isNullOrBlank() && !mail.actionUrl.isNullOrBlank()) {
                appendLine("${mail.actionLabel}: ${mail.actionUrl}")
                appendLine()
            }
            append(mail.footerNotice)
        }

        val paragraphsHtml = mail.paragraphs.joinToString("\n") {
            """<p style="margin: 0 0 12px 0; font-size: 15px; color: #374151; line-height: 1.65;">${esc(it)}</p>"""
        }

        val quoteHtml = if (!mail.quoteBox.isNullOrBlank()) {
            """
            <table width="100%" cellpadding="0" cellspacing="0" role="presentation" style="margin: 16px 0 20px 0;">
              <tr>
                <td style="background-color: #f8fafc; border-left: 3px solid #4f46e5; border-radius: 6px; padding: 14px 18px; font-size: 14px; color: #334155; line-height: 1.6; white-space: pre-wrap;">${esc(mail.quoteBox!!)}</td>
              </tr>
            </table>
            """.trimIndent()
        } else {
            ""
        }

        val actionHtml = if (!mail.actionLabel.isNullOrBlank() && !mail.actionUrl.isNullOrBlank()) {
            """
            <table cellpadding="0" cellspacing="0" role="presentation" style="margin: 20px 0 8px 0;">
              <tr>
                <td align="center" style="border-radius: 8px; background-color: #4f46e5;">
                  <a href="${esc(mail.actionUrl!!)}" target="_blank" rel="noopener noreferrer" style="display: inline-block; padding: 12px 24px; font-size: 14px; font-weight: 600; color: #ffffff; text-decoration: none;">
                    ${esc(mail.actionLabel!!)}
                  </a>
                </td>
              </tr>
            </table>
            """.trimIndent()
        } else {
            ""
        }

        val footerHtml = """
            <p style="margin: 0; font-size: 13px; color: #6b7280; line-height: 1.6;">${esc(mail.footerNotice)}</p>
        """.trimIndent()

        return RenderedMail(
            subject = mail.subject,
            plainText = plainText,
            html = wrapCardLayout(
                title = mail.subject,
                preheader = mail.preheader,
                heading = mail.heading,
                bodyHtml = listOf(paragraphsHtml, quoteHtml, actionHtml).filter { it.isNotBlank() }.joinToString("\n"),
                noticeHtml = footerHtml,
            ),
        )
    }

    private fun wrapCardLayout(
        title: String,
        preheader: String,
        heading: String,
        bodyHtml: String,
        noticeHtml: String,
    ): String = """
        <!DOCTYPE html>
        <html lang="ko">
        <head>
          <meta charset="UTF-8">
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <title>${esc(title)}</title>
        </head>
        <body style="margin: 0; padding: 0; width: 100%; background-color: #f8fafc; font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, 'Apple SD Gothic Neo', 'Malgun Gothic', 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; color: #111827; -webkit-font-smoothing: antialiased;">
          <div style="display: none; max-height: 0; overflow: hidden; opacity: 0; mso-hide: all;">
            ${esc(preheader)}
          </div>
          <table width="100%" cellpadding="0" cellspacing="0" role="presentation" style="margin: 0; padding: 36px 16px; width: 100%; background-color: #f8fafc;">
            <tr>
              <td align="center">
                <table width="100%" cellpadding="0" cellspacing="0" role="presentation" style="max-width: 540px; width: 100%; margin: 0 auto; background-color: #ffffff; border: 1px solid #e2e8f0; border-radius: 12px;">
                  <tr>
                    <td style="padding: 32px 36px 20px 36px;">
                      <span style="display: inline-block; font-size: 18px; font-weight: 700; color: #4f46e5; letter-spacing: -0.02em;">
                        Contentria
                      </span>
                    </td>
                  </tr>
                  <tr>
                    <td style="padding: 0 36px 24px 36px;">
                      <h1 style="margin: 0 0 16px 0; font-size: 22px; font-weight: 700; color: #111827; letter-spacing: -0.02em; line-height: 1.35;">
                        ${esc(heading)}
                      </h1>
                      $bodyHtml
                      <div style="border-top: 1px solid #e5e7eb; margin: 24px 0 20px 0;"></div>
                      $noticeHtml
                    </td>
                  </tr>
                </table>
                <table width="100%" cellpadding="0" cellspacing="0" role="presentation" style="max-width: 540px; width: 100%; margin: 0 auto;">
                  <tr>
                    <td style="padding: 16px 8px 0 8px; text-align: center; font-size: 12px; color: #9ca3af; line-height: 1.5;">
                      본 메일은 발신 전용입니다. 문의 사항은 <a href="mailto:help@contentria.com" style="color: #6b7280; text-decoration: underline;">help@contentria.com</a>으로 연락해 주세요.
                    </td>
                  </tr>
                </table>
              </td>
            </tr>
          </table>
        </body>
        </html>
    """.trimIndent()

    private fun providerLabel(provider: AuthProvider): String = when (provider) {
        AuthProvider.GOOGLE -> "Google"
        AuthProvider.EMAIL -> "이메일"
    }

    private fun esc(value: String): String = HtmlUtils.htmlEscape(value)

    private data class PasswordLinkCopy(
        val subject: String,
        val heading: String,
        val description: String,
        val buttonLabel: String,
    )
}
