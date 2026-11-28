package com.contentria.media.adapter.required.queue

import com.contentria.media.application.required.QueuedObject
import com.contentria.media.application.required.VideoQueue
import com.contentria.media.config.MediaWorkerProperties
import tools.jackson.databind.json.JsonMapper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * Cloudflare Queues REST API를 사용하는 `http_pull` 컨슈머 어댑터입니다 (`docs/operations/cloudflare-video-pipeline.md`).
 * 각 메시지 본문은 버킷의 이벤트 알림이며 객체 키와 동작(action)만 추출합니다.
 * 워커가 단일 스레드에서 폴링하므로 응답 지연으로 스레드가 영구 블로킹되지 않도록 연결 및 요청 타임아웃을 설정합니다.
 */
class CloudflareVideoQueue(private val properties: MediaWorkerProperties.Queue) : VideoQueue {

    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
    private val json = JsonMapper.builder().build()
    private val base = "${properties.baseUrl.toString().trimEnd('/')}/accounts/${properties.accountId}/queues/${properties.queueId}/messages"

    override fun pull(): List<QueuedObject> {
        val body = json.writeValueAsString(
            mapOf("visibility_timeout_ms" to properties.visibilityTimeout.toMillis(), "batch_size" to properties.batchSize),
        )
        val messages = json.readTree(send("$base/pull", body)).path("result").path("messages")
        return messages.mapNotNull { message ->
            val receipt = message.path("lease_id").asString(null) ?: return@mapNotNull null
            val event = message.path("body").let { if (it.isString) json.readTree(it.asString()) else it }
            QueuedObject(receipt, event.path("object").path("key").asString(""), event.path("action").asString(""))
        }
    }

    override fun ack(receipt: String) {
        send("$base/ack", json.writeValueAsString(mapOf("acks" to listOf(mapOf("lease_id" to receipt)))))
    }

    private fun send(url: String, body: String): String {
        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(30))
            .header("Authorization", "Bearer ${properties.apiToken}")
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        // 응답 본문에 요청 정보나 민감한 데이터가 포함될 수 있으므로 상태 코드와 경로만 예외 메시지에 남깁니다.
        check(response.statusCode() in 200..299) { "Cloudflare Queues answered ${response.statusCode()} for ${URI.create(url).path}" }
        return response.body()
    }
}
