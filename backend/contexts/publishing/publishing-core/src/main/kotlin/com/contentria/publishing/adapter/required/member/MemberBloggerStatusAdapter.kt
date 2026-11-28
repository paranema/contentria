package com.contentria.publishing.adapter.required.member

import com.contentria.member.api.GetAccountStatusQuery
import com.contentria.publishing.application.required.BloggerStatusPort
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * 회원 컨텍스트와의 연동을 담당하는 변환 계층으로, 출판 컨텍스트에서 회원을 참조하는 유일한 지점입니다
 * (docs/architecture/03-context-integration.md, 예시: 출판이 계정 상태를 확인한다).
 *
 * 향후 회원 컨텍스트가 별도 서비스로 분리되면 이 클래스만 변경합니다.
 * 응답이 없을 때는 정지된 계정의 글 작성을 되돌릴 수 없으므로 작성 불가로 처리합니다.
 */
@Component
class MemberBloggerStatusAdapter(private val accountStatus: GetAccountStatusQuery) : BloggerStatusPort {

    override fun canPublish(bloggerId: UUID): Boolean = accountStatus.get(bloggerId)?.isActive == true
}
