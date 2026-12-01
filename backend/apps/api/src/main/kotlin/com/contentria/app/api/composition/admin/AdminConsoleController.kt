package com.contentria.app.api.composition.admin

import com.contentria.app.api.composition.dashboard.DashboardRange
import com.contentria.app.api.composition.dashboard.ErrorResponse
import com.contentria.app.api.composition.dashboard.InvalidDashboardRange
import com.contentria.member.api.MemberAdminException
import com.contentria.publishing.api.PublishingAdminException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.util.UUID

/**
 * 플랫폼 관리자(`ROLE_ADMIN`) 전용 조회 및 운영 제어 엔드포인트입니다.
 */
@RestController
@RequestMapping("/admin")
class AdminConsoleController(private val admin: AdminConsole) {

    @GetMapping("/overview")
    fun overview(
        @RequestParam(defaultValue = "2weeks") range: String,
    ): AdminOverviewView = admin.overview(DashboardRange.of(range))

    @GetMapping("/members")
    fun listMembers(
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) status: String?,
        @RequestParam(defaultValue = "false") adminOnly: Boolean,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): AdminMemberListView = admin.listMembers(q, status, adminOnly, page, size)

    @PostMapping("/members/{accountId}/suspend")
    fun suspendMember(
        @AuthenticationPrincipal actorId: UUID,
        @PathVariable accountId: UUID,
    ): AdminMemberView = admin.suspendMember(actorId, accountId)

    @PostMapping("/members/{accountId}/reinstate")
    fun reinstateMember(
        @AuthenticationPrincipal actorId: UUID,
        @PathVariable accountId: UUID,
    ): AdminMemberView = admin.reinstateMember(actorId, accountId)

    @PostMapping("/members/{accountId}/grant-admin")
    fun grantAdmin(
        @AuthenticationPrincipal actorId: UUID,
        @PathVariable accountId: UUID,
    ): AdminMemberView = admin.grantAdmin(actorId, accountId)

    @PostMapping("/members/{accountId}/revoke-admin")
    fun revokeAdmin(
        @AuthenticationPrincipal actorId: UUID,
        @PathVariable accountId: UUID,
    ): AdminMemberView = admin.revokeAdmin(actorId, accountId)

    @GetMapping("/posts")
    fun listPosts(
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) status: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): AdminPostListView = admin.listPosts(q, status, page, size)

    @PostMapping("/posts/{postId}/hide")
    fun hidePost(@PathVariable postId: UUID): AdminPostView = admin.hidePost(postId)

    @PostMapping("/posts/{postId}/republish")
    fun republishPost(@PathVariable postId: UUID): AdminPostView = admin.republishPost(postId)

    @GetMapping("/blogs")
    fun listBlogs(
        @RequestParam(required = false) q: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): AdminBlogListView = admin.listBlogs(q, page, size)
}

@RestControllerAdvice(basePackageClasses = [AdminConsoleController::class])
class AdminConsoleExceptionHandler {

    @ExceptionHandler(InvalidDashboardRange::class)
    fun invalidRange(): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse("INVALID_REQUEST", "조회 기간은 2weeks, 30days, 90days 중 하나여야 합니다."))

    @ExceptionHandler(MemberAdminException::class)
    fun memberAdminError(ex: MemberAdminException): ResponseEntity<ErrorResponse> {
        val status = when (ex) {
            is MemberAdminException.AccountNotFound -> HttpStatus.NOT_FOUND
            is MemberAdminException.SelfModificationForbidden -> HttpStatus.BAD_REQUEST
            is MemberAdminException.SeedAdminProtected -> HttpStatus.FORBIDDEN
            is MemberAdminException.InvalidAccountState -> HttpStatus.CONFLICT
            is MemberAdminException.InvalidFilterOrPage -> HttpStatus.BAD_REQUEST
        }
        return ResponseEntity.status(status).body(ErrorResponse(ex.code, ex.message ?: ex.code))
    }

    @ExceptionHandler(PublishingAdminException::class)
    fun publishingAdminError(ex: PublishingAdminException): ResponseEntity<ErrorResponse> {
        val status = when (ex) {
            is PublishingAdminException.PostNotFound -> HttpStatus.NOT_FOUND
            is PublishingAdminException.InvalidPostState -> HttpStatus.CONFLICT
            is PublishingAdminException.InvalidFilterOrPage -> HttpStatus.BAD_REQUEST
        }
        return ResponseEntity.status(status).body(ErrorResponse(ex.code, ex.message ?: ex.code))
    }
}
