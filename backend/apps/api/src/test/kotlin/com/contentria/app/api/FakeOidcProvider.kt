package com.contentria.app.api

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.time.Instant
import java.util.Date
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * 실제 RS256 ID 토큰에 서명해 Google의 토큰·키 엔드포인트를 대신하는 가짜 OIDC 공급자입니다.
 * 동의 화면 대신 테스트가 `/authorize` 리다이렉트를 읽고 [issueCode]로 인가 코드를 발급해 콜백을 호출합니다.
 */
class FakeOidcProvider {

    /** 공급자가 반환할 사용자 클레임 정보이며, [emailVerified]가 null이면 해당 클레임을 생략합니다. */
    data class Identity(
        val subject: String,
        val email: String?,
        val emailVerified: Boolean?,
        val picture: String? = null,
        val name: String? = null,
    )

    private class Grant(val identity: Identity, val nonce: String, val forged: Boolean)

    private val key = RSAKeyGenerator(2048).keyID("test-key").generate()

    /** 동일한 키 ID를 가지되 공개 키 세트에 없는 위조 서명용 개인 키입니다. */
    private val forgeryKey = RSAKeyGenerator(2048).keyID("test-key").generate()
    private val server = HttpServer.create(InetSocketAddress("localhost", 0), 0)
    private val grants = ConcurrentHashMap<String, Grant>()

    /** 클라이언트가 전송한 토큰 요청의 폼 필드를 검증할 수 있도록 순서대로 기록합니다. */
    val tokenRequests: MutableList<Map<String, String>> = CopyOnWriteArrayList()

    fun start() {
        server.createContext("/token") { exchange ->
            val form = parseForm(exchange.requestBody.readAllBytes().decodeToString())
            tokenRequests += form
            val grant = form["code"]?.let(grants::remove)
            if (grant == null) {
                respond(exchange, 400, """{"error":"invalid_grant"}""")
            } else {
                respond(exchange, 200, """{"access_token":"${UUID.randomUUID()}","token_type":"Bearer","expires_in":300,"scope":"openid email profile","id_token":"${idToken(grant)}"}""")
            }
        }
        server.createContext("/jwks") { exchange -> respond(exchange, 200, JWKSet(key.toPublicJWK()).toString()) }
        server.start()
    }

    fun url(path: String): String = "http://localhost:${server.address.port}$path"

    /**
     * 인가 코드를 발급합니다. [forged]가 참이면 공개 키 세트에 없는 키로 ID 토큰에 서명합니다.
     */
    fun issueCode(identity: Identity, nonce: String, forged: Boolean = false): String =
        UUID.randomUUID().toString().also { grants[it] = Grant(identity, nonce, forged) }

    private fun idToken(grant: Grant): String {
        val now = Instant.now()
        val claims = JWTClaimsSet.Builder()
            .issuer(ISSUER)
            .subject(grant.identity.subject)
            .audience(CLIENT_ID)
            .issueTime(Date.from(now))
            .expirationTime(Date.from(now.plusSeconds(300)))
            .claim("nonce", grant.nonce)
            .apply {
                grant.identity.email?.let { claim("email", it) }
                grant.identity.emailVerified?.let { claim("email_verified", it) }
                grant.identity.picture?.let { claim("picture", it) }
                grant.identity.name?.let { claim("name", it) }
            }
            .build()
        return SignedJWT(JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.keyID).build(), claims)
            .apply { sign(RSASSASigner(if (grant.forged) forgeryKey else key)) }
            .serialize()
    }

    private fun respond(exchange: HttpExchange, status: Int, json: String) {
        val body = json.toByteArray()
        exchange.responseHeaders.add("Content-Type", "application/json")
        exchange.sendResponseHeaders(status, body.size.toLong())
        exchange.responseBody.use { it.write(body) }
    }

    private fun parseForm(body: String): Map<String, String> =
        body.split('&').filter { it.contains('=') }.associate {
            URLDecoder.decode(it.substringBefore('='), Charsets.UTF_8) to URLDecoder.decode(it.substringAfter('='), Charsets.UTF_8)
        }

    companion object {
        const val CLIENT_ID = "contentria-test-client"

        /** Spring Boot의 Google OIDC 기본 설정이 기대하는 발급자(issuer) 값입니다. */
        const val ISSUER = "https://accounts.google.com"
    }
}
