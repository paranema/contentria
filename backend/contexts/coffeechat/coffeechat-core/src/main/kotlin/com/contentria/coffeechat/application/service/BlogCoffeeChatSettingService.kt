package com.contentria.coffeechat.application.service

import com.contentria.coffeechat.application.provided.BlogCoffeeChatSettingView
import com.contentria.coffeechat.application.provided.CoffeeChatUseCaseException
import com.contentria.coffeechat.application.provided.GetBlogCoffeeChatSettingQuery
import com.contentria.coffeechat.application.provided.UpdateBlogCoffeeChatSettingCommand
import com.contentria.coffeechat.application.provided.UpdateBlogCoffeeChatSettingUseCase
import com.contentria.coffeechat.application.required.BlogCoffeeChatSettingRepository
import com.contentria.coffeechat.application.required.CoffeeChatAccountPort
import com.contentria.coffeechat.application.required.CoffeeChatBlogPort
import com.contentria.coffeechat.domain.setting.BlogCoffeeChatSetting
import com.contentria.coffeechat.domain.setting.CoffeeChatAudience
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionOperations
import java.time.Clock

/** 블로그별 커피챗 허용 여부, 신청 자격, 안내 문구를 조회하고 변경합니다. */
@Service
class BlogCoffeeChatSettingService(
    private val settings: BlogCoffeeChatSettingRepository,
    private val accounts: CoffeeChatAccountPort,
    private val blogs: CoffeeChatBlogPort,
    private val transactions: TransactionOperations,
    private val clock: Clock,
) : GetBlogCoffeeChatSettingQuery, UpdateBlogCoffeeChatSettingUseCase {

    override fun getBySlug(blogSlug: String): BlogCoffeeChatSettingView {
        val blog = blogs.findBlogBySlug(blogSlug) ?: throw CoffeeChatUseCaseException.BlogNotFound()
        val existing = settings.findByBlogId(blog.blogId)
        return BlogCoffeeChatSettingView(
            blogId = blog.blogId,
            blogSlug = blog.slug,
            ownerId = blog.ownerId,
            enabled = existing?.enabled ?: false,
            audience = existing?.audience ?: CoffeeChatAudience.ANYONE,
            intro = existing?.intro,
        )
    }

    override fun update(command: UpdateBlogCoffeeChatSettingCommand): BlogCoffeeChatSettingView {
        if (!accounts.isActive(command.requesterId)) throw CoffeeChatUseCaseException.AccountNotActive()
        val blog = blogs.findBlogBySlug(command.blogSlug) ?: throw CoffeeChatUseCaseException.BlogNotFound()
        if (blog.ownerId != command.requesterId) throw CoffeeChatUseCaseException.NotBlogOwner()

        val saved = transactions.execute {
            val now = clock.instant()
            val existing = settings.findByBlogId(blog.blogId)
            if (existing != null) {
                existing.update(
                    ownerId = blog.ownerId,
                    enabled = command.enabled,
                    audience = command.audience,
                    rawIntro = command.intro,
                    at = now,
                )
                existing
            } else {
                settings.save(
                    BlogCoffeeChatSetting.create(
                        blogId = blog.blogId,
                        ownerId = blog.ownerId,
                        enabled = command.enabled,
                        audience = command.audience,
                        rawIntro = command.intro,
                        at = now,
                    ),
                )
            }
        }!!

        return BlogCoffeeChatSettingView(
            blogId = blog.blogId,
            blogSlug = blog.slug,
            ownerId = blog.ownerId,
            enabled = saved.enabled,
            audience = saved.audience,
            intro = saved.intro,
        )
    }
}
