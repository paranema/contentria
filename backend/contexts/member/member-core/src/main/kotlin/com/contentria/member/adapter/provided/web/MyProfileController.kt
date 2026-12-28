package com.contentria.member.adapter.provided.web

import com.contentria.member.application.provided.ChangeProfilePictureUseCase
import com.contentria.member.application.provided.GetMyProfileQuery
import com.contentria.member.application.provided.MyProfile
import com.contentria.member.application.provided.RenameProfileUseCase
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** 인증 주체(principal)는 호스트 애플리케이션의 액세스 토큰 필터가 설정한 계정 ID입니다. */
@RestController
@RequestMapping("/me/profile")
class MyProfileController(
    private val getMyProfile: GetMyProfileQuery,
    private val renameProfile: RenameProfileUseCase,
    private val changeProfilePicture: ChangeProfilePictureUseCase,
) {

    @GetMapping
    fun get(@AuthenticationPrincipal accountId: UUID): MyProfile = getMyProfile.get(accountId)

    @PatchMapping
    fun rename(@AuthenticationPrincipal accountId: UUID, @Valid @RequestBody request: RenameProfileRequest): MyProfile =
        renameProfile.rename(accountId, request.displayName)

    @PatchMapping("/picture")
    fun changePicture(
        @AuthenticationPrincipal accountId: UUID,
        @Valid @RequestBody request: ChangeProfilePictureRequest,
    ): MyProfile = changeProfilePicture.changePicture(accountId, request.pictureUrl)
}
