package com.contentria.coffeechat.adapter.provided.web

import com.contentria.coffeechat.api.GetMyCoffeeChatsQuery
import com.contentria.coffeechat.application.provided.BlogCoffeeChatSettingView
import com.contentria.coffeechat.application.provided.GetBlogCoffeeChatSettingQuery
import com.contentria.coffeechat.application.provided.UpdateBlogCoffeeChatSettingCommand
import com.contentria.coffeechat.application.provided.UpdateBlogCoffeeChatSettingUseCase
import com.contentria.coffeechat.domain.setting.CoffeeChatAudience
import jakarta.validation.Valid
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** 블로그별 커피챗 공개 설정 조회 및 블로그 소유자 설정 저장을 처리하는 컨트롤러입니다. */
@RestController
class CoffeeChatSettingController(
    private val query: GetBlogCoffeeChatSettingQuery,
    private val myCoffeeChats: GetMyCoffeeChatsQuery,
    private val updateSetting: UpdateBlogCoffeeChatSettingUseCase,
) {

    @GetMapping("/blogs/{blogSlug}/coffee-chat-setting")
    fun get(
        @PathVariable blogSlug: String,
        @AuthenticationPrincipal accountId: UUID?,
    ): BlogCoffeeChatSettingResponse {
        val setting = query.getBySlug(blogSlug)
        val openSessionId = if (accountId != null && accountId != setting.ownerId) {
            myCoffeeChats.findOpenSessionId(accountId, setting.blogId)
        } else {
            null
        }
        return BlogCoffeeChatSettingResponse.of(setting, openSessionId)
    }

    @PutMapping("/me/blogs/{blogSlug}/coffee-chat-setting")
    fun update(
        @AuthenticationPrincipal accountId: UUID,
        @PathVariable blogSlug: String,
        @Valid @RequestBody request: UpdateBlogCoffeeChatSettingRequest,
    ): BlogCoffeeChatSettingResponse {
        val updated = updateSetting.update(
            UpdateBlogCoffeeChatSettingCommand(
                requesterId = accountId,
                blogSlug = blogSlug,
                enabled = request.enabled!!,
                audience = request.audience!!,
                intro = request.intro,
            ),
        )
        return BlogCoffeeChatSettingResponse.of(updated, openSessionId = null)
    }
}

data class UpdateBlogCoffeeChatSettingRequest(
    @field:NotNull val enabled: Boolean?,
    @field:NotNull val audience: CoffeeChatAudience?,
    @field:Size(max = 500) val intro: String? = null,
)

data class BlogCoffeeChatSettingResponse(
    val blogId: UUID,
    val blogSlug: String,
    val ownerId: UUID,
    val enabled: Boolean,
    val audience: CoffeeChatAudience,
    val intro: String?,
    val openSessionId: UUID?,
) {
    companion object {
        fun of(view: BlogCoffeeChatSettingView, openSessionId: UUID?) = BlogCoffeeChatSettingResponse(
            blogId = view.blogId,
            blogSlug = view.blogSlug,
            ownerId = view.ownerId,
            enabled = view.enabled,
            audience = view.audience,
            intro = view.intro,
            openSessionId = openSessionId,
        )
    }
}
