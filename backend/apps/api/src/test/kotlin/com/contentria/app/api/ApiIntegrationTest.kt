package com.contentria.app.api

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

/**
 * 모든 API 통합 테스트가 단일 Spring 컨텍스트, 커넥션 풀, Kafka 컨슈머, 아웃박스 릴레이를 공유하기 위한 기반 클래스입니다.
 * 컨텍스트 캐시 키가 달라지지 않도록 하위 클래스는 자체 @DynamicPropertySource, @Import, @MockitoBean을 선언하지 않습니다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(RecordingSenders::class)
abstract class ApiIntegrationTest {

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) = ApiTestEnvironment.register(registry)
    }
}
