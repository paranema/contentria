package com.contentria.notification.infra.client

import com.contentria.member.api.GetMemberProfilesQuery
import com.contentria.member.api.MemberMailMessage
import com.contentria.member.api.SendMemberMailUseCase
import com.contentria.notification.config.NotificationProperties
import com.contentria.publishing.api.GetBlogReferencesQuery
import com.contentria.publishing.api.GetPostOverviewsQuery
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * 커피챗 신청·수락 안내 이메일을 구성해 회원 컨텍스트 발송 포트에 전달하는 번역 클라이언트입니다.
 * 회원 이메일 원문은 조회하지 않으며 공개 프로필과 블로그·게시글 제목만 조합합니다.
 */
@Component
class CoffeeChatMailClient(
    private val profiles: GetMemberProfilesQuery,
    private val blogs: GetBlogReferencesQuery,
    private val posts: GetPostOverviewsQuery,
    private val memberMail: SendMemberMailUseCase,
    private val properties: NotificationProperties,
) {

    private val log = LoggerFactory.getLogger(javaClass)

    fun sendRequestedMail(
        sessionId: UUID,
        blogId: UUID,
        hostId: UUID,
        guestId: UUID,
        originPostId: UUID?,
        applicationMessage: String,
    ) {
        runCatching {
            val guestName = profiles.getProfiles(setOf(guestId))[guestId]?.displayName ?: "독자"
            val blog = blogs.getBlogs(setOf(blogId))[blogId]
            val blogLabel = blog?.title?.takeIf { it.isNotBlank() } ?: blog?.slug?.let { "@$it" } ?: "내 블로그"
            val postTitle = originPostId?.let { posts.getTitles(setOf(it))[it]?.title }
            val link = "${properties.coffeeChatUrl.trimEnd('/')}?session=$sessionId"

            val paragraphs = buildList {
                add("${guestName}님이 '${blogLabel}' 블로그로 커피챗을 신청했습니다.")
                if (!postTitle.isNullOrBlank()) {
                    add("읽은 게시글: $postTitle")
                }
                add("신청 내용을 확인하고 수락 또는 거절을 선택해 주세요. 7일 이내에 응답하지 않으면 신청이 자동으로 만료됩니다.")
            }

            memberMail.sendIfActive(
                recipientAccountId = hostId,
                mail = MemberMailMessage(
                    category = "COFFEE_CHAT_REQUESTED",
                    subject = "[Contentria] ${guestName}님의 커피챗 신청이 도착했습니다",
                    preheader = "${guestName}님이 커피챗 대화를 요청했습니다.",
                    heading = "새 커피챗 신청이 도착했습니다",
                    paragraphs = paragraphs,
                    quoteBox = applicationMessage,
                    actionLabel = "커피챗 신청 확인하기",
                    actionUrl = link,
                    footerNotice = "커피챗 수신을 원하지 않으시면 블로그 설정에서 커피챗 받기를 비활성화할 수 있습니다.",
                ),
            )
        }.onFailure { ex ->
            log.warn("Failed to send coffee chat requested email for sessionId={}", sessionId, ex)
        }
    }

    fun sendAcceptedMail(
        sessionId: UUID,
        blogId: UUID,
        hostId: UUID,
        guestId: UUID,
    ) {
        runCatching {
            val hostName = profiles.getProfiles(setOf(hostId))[hostId]?.displayName ?: "블로거"
            val blog = blogs.getBlogs(setOf(blogId))[blogId]
            val blogLabel = blog?.title?.takeIf { it.isNotBlank() } ?: blog?.slug?.let { "@$it" } ?: "블로그"
            val link = "${properties.coffeeChatUrl.trimEnd('/')}?session=$sessionId"

            memberMail.sendIfActive(
                recipientAccountId = guestId,
                mail = MemberMailMessage(
                    category = "COFFEE_CHAT_ACCEPTED",
                    subject = "[Contentria] ${hostName}님이 커피챗 신청을 수락했습니다",
                    preheader = "커피챗 대화방이 열렸습니다. 지금 대화를 시작해보세요.",
                    heading = "커피챗 신청이 수락되었습니다",
                    paragraphs = listOf(
                        "'${blogLabel}' 운영자 ${hostName}님이 커피챗 신청을 수락했습니다.",
                        "1:1 대화방이 열렸으니 편한 시간에 첫 인사와 궁금한 내용을 이어가 보세요.",
                    ),
                    actionLabel = "커피챗 대화방 열기",
                    actionUrl = link,
                    footerNotice = "대화가 마무리되면 대화창 상단의 상담 마무리 버튼으로 세션을 종료할 수 있습니다.",
                ),
            )
        }.onFailure { ex ->
            log.warn("Failed to send coffee chat accepted email for sessionId={}", sessionId, ex)
        }
    }
}
