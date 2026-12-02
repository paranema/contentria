package com.contentria.coffeechat.domain.session

import com.contentria.coffeechat.domain.CoffeeChatDomainException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.util.UUID

class CoffeeChatSessionTest {

    private val blogId = UUID.randomUUID()
    private val hostId = UUID.randomUUID()
    private val guestId = UUID.randomUUID()
    private val t0 = Instant.parse("2026-12-02T06:00:00Z")

    @Test
    @DisplayName("호스트 수락 후에는 호스트와 게스트 어느 한쪽이든 단독으로 세션을 완료 처리할 수 있다")
    fun `either participant can complete an active session`() {
        val byHost = CoffeeChatSession.request(blogId, hostId, guestId, null, "커리어 전환 관련해 질문드리고 싶습니다.", t0)
        assertThat(byHost.hasUnreadFor(hostId)).isTrue()
        assertThat(byHost.hasUnreadFor(guestId)).isFalse()

        val t1 = t0.plusSeconds(60)
        byHost.accept(hostId, t1)
        assertThat(byHost.status).isEqualTo(CoffeeChatStatus.ACTIVE)
        assertThat(byHost.hasUnreadFor(guestId)).isTrue()

        val t2 = t1.plusSeconds(120)
        byHost.complete(hostId, t2)
        assertThat(byHost.status).isEqualTo(CoffeeChatStatus.COMPLETED)
        assertThat(byHost.closedBy).isEqualTo(hostId)

        val byGuest = CoffeeChatSession.request(blogId, hostId, guestId, null, "아키텍처 글 잘 읽었습니다. 상담 요청드립니다.", t0)
        byGuest.accept(hostId, t1)
        byGuest.complete(guestId, t2)
        assertThat(byGuest.status).isEqualTo(CoffeeChatStatus.COMPLETED)
        assertThat(byGuest.closedBy).isEqualTo(guestId)
    }

    @Test
    @DisplayName("7일 만료 시각이 지난 대기 신청은 수락할 수 없으며 EXPIRED로 전환된다")
    fun `cannot accept after 7 day expiration`() {
        val session = CoffeeChatSession.request(blogId, hostId, guestId, null, "안녕하세요, 글 읽고 궁금한 점이 있어 신청합니다.", t0)

        assertThatThrownBy {
            session.accept(hostId, t0.plus(Duration.ofDays(7)))
        }.isInstanceOf(CoffeeChatDomainException.InvalidSessionState::class.java)

        assertThat(session.status).isEqualTo(CoffeeChatStatus.EXPIRED)
    }

    @Test
    @DisplayName("본인 블로그 신청과 길이 제한 위반 신청서는 거부한다")
    fun `validates self application and message length`() {
        assertThatThrownBy {
            CoffeeChatSession.request(blogId, hostId, hostId, null, "스스로에게 신청하는 테스트 메시지입니다.", t0)
        }.isInstanceOf(CoffeeChatDomainException.SelfApplicationNotAllowed::class.java)

        assertThatThrownBy {
            CoffeeChatSession.request(blogId, hostId, guestId, null, "짧음", t0)
        }.isInstanceOf(CoffeeChatDomainException.InvalidApplicationMessage::class.java)
    }
}
