package com.contentria.app.api

import java.net.CookieManager
import java.net.HttpCookie
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.concurrent.atomic.AtomicInteger

/** 단일 브라우저 탭처럼 요청 간 쿠키와 클라이언트 IP를 유지하고 리다이렉트를 자동으로 따라가지 않는 HTTP 클라이언트입니다. */
class TestBrowser(
    private val port: Int,
    private val clientIp: String = nextClientIp(),
) {

    private val cookies = CookieManager()
    private val client = HttpClient.newBuilder().cookieHandler(cookies).followRedirects(HttpClient.Redirect.NEVER).build()

    fun get(path: String) = send(request(path).GET())
    fun getAbsolute(url: String) = send(HttpRequest.newBuilder(URI.create(url)).GET())
    fun post(path: String, json: String) = send(request(path).POST(HttpRequest.BodyPublishers.ofString(json)))
    fun patch(path: String, json: String) = send(request(path).method("PATCH", HttpRequest.BodyPublishers.ofString(json)))
    fun delete(path: String) = send(request(path).DELETE())
    fun send(method: String, path: String, json: String) = send(request(path).method(method, HttpRequest.BodyPublishers.ofString(json)))
    fun post(path: String, json: String, headers: Map<String, String>) =
        send(
            request(path, includeDefaultClientIp = headers.keys.none { it.equals("X-Forwarded-For", ignoreCase = true) })
                .apply { headers.forEach { (name, value) -> header(name, value) } }
                .POST(HttpRequest.BodyPublishers.ofString(json)),
        )
    fun postWithCookie(path: String, cookie: String) =
        send(request(path).header("Cookie", cookie).POST(HttpRequest.BodyPublishers.noBody()))

    fun cookie(name: String): String? = cookies.cookieStore.cookies.firstOrNull { it.name == name }?.value

    /** 브라우저 쿠키 변조 상황을 재현하기 위해 저장된 쿠키 값을 교체합니다. */
    fun rewriteCookie(name: String, transform: (String) -> String) {
        val uri = URI.create("http://localhost:$port/")
        val existing = cookies.cookieStore.cookies.single { it.name == name }
        cookies.cookieStore.remove(uri, existing)
        // 버전 1 쿠키는 서버가 읽지 않는 RFC 2965 따옴표 형식으로 전송되므로 버전 0으로 지정합니다.
        cookies.cookieStore.add(uri, HttpCookie(name, transform(existing.value)).apply { path = "/"; version = 0 })
    }

    private fun request(path: String, includeDefaultClientIp: Boolean = true): HttpRequest.Builder =
        HttpRequest.newBuilder(URI.create("http://localhost:$port/api$path"))
            .header("Content-Type", "application/json")
            .apply { if (includeDefaultClientIp) header("X-Forwarded-For", clientIp) }

    private fun send(builder: HttpRequest.Builder): HttpResponse<String> =
        client.send(builder.build(), HttpResponse.BodyHandlers.ofString())

    companion object {
        private val sequence = AtomicInteger(1)

        /** RFC 2544 벤치마크 대역(`198.18.0.0/15`)에서 브라우저 인스턴스마다 고유한 외부 클라이언트 IP를 할당합니다. */
        private fun nextClientIp(): String {
            val n = sequence.getAndIncrement()
            val third = (n / 250) % 256
            val fourth = (n % 250) + 1
            return "198.18.$third.$fourth"
        }
    }
}

fun HttpResponse<String>.location(): String = headers().firstValue("Location").orElseThrow()

fun HttpResponse<String>.field(name: String): String =
    Regex("\"$name\"\\s*:\\s*\"([^\"]*)\"").find(body())?.groupValues?.get(1)
        ?: error("No $name in ${body()}")
