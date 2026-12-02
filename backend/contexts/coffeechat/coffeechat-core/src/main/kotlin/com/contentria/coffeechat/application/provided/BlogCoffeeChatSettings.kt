package com.contentria.coffeechat.application.provided

import com.contentria.coffeechat.domain.setting.CoffeeChatAudience
import java.util.UUID

interface GetBlogCoffeeChatSettingQuery {
    fun getBySlug(blogSlug: String): BlogCoffeeChatSettingView
}

interface UpdateBlogCoffeeChatSettingUseCase {
    fun update(command: UpdateBlogCoffeeChatSettingCommand): BlogCoffeeChatSettingView
}

data class UpdateBlogCoffeeChatSettingCommand(
    val requesterId: UUID,
    val blogSlug: String,
    val enabled: Boolean,
    val audience: CoffeeChatAudience,
    val intro: String?,
)

data class BlogCoffeeChatSettingView(
    val blogId: UUID,
    val blogSlug: String,
    val ownerId: UUID,
    val enabled: Boolean,
    val audience: CoffeeChatAudience,
    val intro: String?,
)
