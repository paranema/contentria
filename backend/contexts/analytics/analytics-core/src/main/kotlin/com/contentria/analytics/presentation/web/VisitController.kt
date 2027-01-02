package com.contentria.analytics.presentation.web

import com.contentria.analytics.application.visit.RecordPlatformVisitCommand
import com.contentria.analytics.application.visit.RecordVisitCommand
import com.contentria.analytics.application.visit.VisitRecorder
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.core.Authentication
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.util.UUID

/**
 * 방문 기록 HTTP 엔드포인트입니다.
 * 비로그인 독자에게도 열려 있으며 호스트 필터 체인에서 `POST /analytics/visits` 접근을 허용합니다.
 * 프록시 환경의 전달 헤더 보정은 호스트에서 처리하므로 이 컨트롤러는 요청의 원격 주소만 그대로 사용합니다.
 * 관리자(`ROLE_ADMIN`) 계정의 방문은 플랫폼·블로그 조회수 집계에서 모두 제외합니다.
 */
@RestController
class VisitController(private val recorder: VisitRecorder) {

    @PostMapping("/analytics/visits")
    fun record(
        authentication: Authentication?,
        @AuthenticationPrincipal viewerId: UUID?,
        @RequestBody request: VisitRequest,
        http: HttpServletRequest,
    ): ResponseEntity<Void> {
        if (authentication?.authorities?.any { it.authority == ROLE_ADMIN } == true) {
            return ResponseEntity.noContent().build()
        }
        val pageKey = request.pageKey?.trim()?.takeIf(String::isNotEmpty)
        when {
            pageKey != null -> recorder.recordPlatform(
                RecordPlatformVisitCommand(
                    pageKey = pageKey,
                    ip = http.remoteAddr,
                    userAgent = http.getHeader(HttpHeaders.USER_AGENT),
                    referrer = request.referrer,
                ),
            )
            request.blogId != null -> recorder.record(
                RecordVisitCommand(
                    blogId = request.blogId,
                    postId = request.postId,
                    viewerId = viewerId,
                    ip = http.remoteAddr,
                    userAgent = http.getHeader(HttpHeaders.USER_AGENT),
                    referrer = request.referrer,
                ),
            )
            else -> return ResponseEntity.badRequest().build()
        }
        // 실제 집계 여부와 무관하게 클라이언트에 동일한 응답을 반환합니다.
        return ResponseEntity.noContent().build()
    }

    private companion object {
        const val ROLE_ADMIN = "ROLE_ADMIN"
    }
}

/**
 * [blogId]가 있으면 블로그/게시글 방문을, [pageKey]가 있으면 홈·큐레이션·채용 등 플랫폼 메뉴 방문을 기록합니다.
 * [referrer]는 독자가 유입된 이전 페이지 주소(document.referrer)이며 도메인만 추출하여 보관합니다.
 */
data class VisitRequest(
    val blogId: UUID? = null,
    val postId: UUID? = null,
    val pageKey: String? = null,
    val referrer: String? = null,
)

@RestControllerAdvice(basePackageClasses = [VisitController::class])
class AnalyticsWebExceptionHandler {

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun invalidRequest(): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ErrorResponse("INVALID_REQUEST", "The request is not valid."))
}

data class ErrorResponse(val code: String, val message: String)
