package com.contentria.app.worker

import com.contentria.media.adapter.required.transcode.ProcessResult
import com.contentria.media.adapter.required.transcode.ProcessRunner
import com.contentria.media.application.required.QueuedObject
import com.contentria.media.application.required.VideoQueue
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.util.UUID

/**
 * 실제 PostgreSQL, S3 API, ffmpeg와 [FakeVideoQueue]로 워커를 검증하기 위한 기반 클래스입니다.
 * 테스트가 직접 폴링할 수 있도록 스케줄 주기를 길게 두며, 하위 클래스는 별도의 @DynamicPropertySource를 두지 않습니다.
 */
@SpringBootTest(
    properties = [
        "contentria.media.worker.poll-interval=1h",
        "contentria.media.worker.queue.account-id=test-account",
        "contentria.media.worker.queue.queue-id=test-queue",
        // 초과 길이 영상을 빠르게 만들어 검증할 수 있도록 최대 길이를 짧게 설정합니다.
        "contentria.media.worker.transcode.max-duration=3s",
    ],
)
@Import(WorkerIntegrationTest.Doubles::class)
abstract class WorkerIntegrationTest {

    @TestConfiguration(proxyBeanMethods = false)
    class Doubles {

        @Bean
        @Primary
        fun fakeVideoQueue() = FakeVideoQueue()

        /** ffmpeg 컨테이너 내부에서 동일한 경로로 ffmpeg와 ffprobe를 실행합니다. */
        @Bean
        @Primary
        fun containerProcessRunner() = ProcessRunner { command, _ ->
            val result = WorkerTestEnvironment.ffmpeg.execInContainer(*command.toTypedArray())
            ProcessResult(result.exitCode, result.stdout, result.stderr)
        }
    }

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            WorkerTestEnvironment.register(registry)
            // 가짜 큐를 사용하므로 외부로 전송되지 않는 임의 토큰을 등록합니다.
            registry.add("contentria.media.worker.queue.api-token") { UUID.randomUUID().toString() }
        }
    }
}

/** 테스트가 넣은 알림을 반환하고 워커가 확인(ack)한 항목을 기록하는 가짜 큐입니다. */
class FakeVideoQueue : VideoQueue {

    private val waiting = mutableListOf<QueuedObject>()
    val acked = mutableListOf<String>()
    var failPulls = false

    @Synchronized
    fun send(key: String, action: String = "PutObject"): String =
        UUID.randomUUID().toString().also { waiting += QueuedObject(it, key, action) }

    @Synchronized
    override fun pull(): List<QueuedObject> {
        check(!failPulls) { "queue unavailable" }
        return waiting.toList().also { waiting.clear() }
    }

    @Synchronized
    override fun ack(receipt: String) {
        acked += receipt
    }
}
