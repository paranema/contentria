package com.contentria.member.application.required

import java.util.UUID

/**
 * 프로필 이미지로 사용 중인 미디어 파일의 첨부 상태를 동기화하는 아웃바운드 포트입니다.
 * 미사용 이미지 정리 배치(7일 경과 삭제)가 활성 프로필 이미지를 지우지 않도록 보호하고,
 * 이전 프로필 이미지는 연결을 해제해 정리 대상에 포함시킵니다.
 */
fun interface ProfilePictureAttachments {
    fun sync(accountId: UUID, pictureUrl: String?)
}
