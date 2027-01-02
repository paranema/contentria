package com.contentria.notification.infra.push

import com.contentria.notification.config.NotificationProperties
import org.slf4j.LoggerFactory
import org.springframework.http.MediaType
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import java.net.http.HttpClient
import java.time.Duration

data class ExpoPushMessage(
    val to: String,
    val title: String,
    val body: String,
    val sound: String = "default",
    val data: Map<String, String> = emptyMap(),
)

/**
 * Expo Push API(`https://exp.host/--/api/v2/push/send`)로 푸시 알림을 100건 단위로 배치 발송합니다.
 * 발송 실패 시 예외를 전파하지 않고 로그만 기록하며, `DeviceNotRegistered` 응답을 받은 만료 토큰 목록을 반환합니다.
 */
@Component
class ExpoPushClient(
    private val properties: NotificationProperties,
) {

    private val log = LoggerFactory.getLogger(javaClass)
    private val restClient: RestClient = RestClient.builder()
        .requestFactory(
            JdkClientHttpRequestFactory(
                HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5))
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build(),
            ).apply {
                setReadTimeout(Duration.ofSeconds(15))
            },
        )
        .build()

    fun send(messages: List<ExpoPushMessage>): Set<String> {
        if (!properties.push.enabled || messages.isEmpty()) return emptySet()

        val staleTokens = linkedSetOf<String>()
        for (chunk in messages.chunked(MAX_BATCH_SIZE)) {
            runCatching {
                val response = restClient.post()
                    .uri(properties.push.expoApiUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(chunk)
                    .retrieve()
                    .body(ExpoPushResponse::class.java)

                val tickets = response?.data.orEmpty()
                tickets.forEachIndexed { index, ticket ->
                    if (ticket.status == "error" && ticket.details?.error == "DeviceNotRegistered") {
                        chunk.getOrNull(index)?.let { staleTokens.add(it.to) }
                    }
                }
            }.onFailure { e ->
                log.warn("Expo push delivery failed for {} messages: {}", chunk.size, e.message)
            }
        }
        return staleTokens
    }

    private data class ExpoPushResponse(val data: List<ExpoPushTicket>? = null)

    private data class ExpoPushTicket(
        val status: String? = null,
        val details: ExpoPushTicketDetails? = null,
    )

    private data class ExpoPushTicketDetails(val error: String? = null)

    private companion object {
        const val MAX_BATCH_SIZE = 100
    }
}
