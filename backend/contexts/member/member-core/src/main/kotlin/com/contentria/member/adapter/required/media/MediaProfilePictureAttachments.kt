package com.contentria.member.adapter.required.media

import com.contentria.media.api.PostImageAttachments
import com.contentria.member.application.required.ProfilePictureAttachments
import org.springframework.beans.factory.ObjectProvider
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * 미디어 컨텍스트와 연동해 회원의 프로필 이미지 첨부 상태를 동기화합니다.
 * `media` 컨텍스트가 포함되지 않은 앱에서도 안전하게 기동되도록 [ObjectProvider]를 통해 선택적으로 호출합니다.
 */
@Component
class MediaProfilePictureAttachments(
    private val attachments: ObjectProvider<PostImageAttachments>,
) : ProfilePictureAttachments {

    override fun sync(accountId: UUID, pictureUrl: String?) {
        attachments.ifAvailable?.syncPostImages(accountId, accountId, listOfNotNull(pictureUrl))
    }
}
