package com.contentria.coffeechat.application.required

import com.contentria.coffeechat.domain.setting.BlogCoffeeChatSetting
import org.springframework.data.repository.Repository
import java.util.UUID

interface BlogCoffeeChatSettingRepository : Repository<BlogCoffeeChatSetting, UUID> {
    fun findByBlogId(blogId: UUID): BlogCoffeeChatSetting?
    fun save(setting: BlogCoffeeChatSetting): BlogCoffeeChatSetting
}
