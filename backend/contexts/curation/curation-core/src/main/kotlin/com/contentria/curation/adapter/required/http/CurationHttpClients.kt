package com.contentria.curation.adapter.required.http

import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import java.net.http.HttpClient
import java.time.Duration

/**
 * `curation` 컨텍스트의 외부 HTTP 호출에 연결·읽기 타임아웃이 적용된 `RestClient.Builder`를 제공합니다.
 */
internal object CurationHttpClients {

    fun restClientBuilder(
        connectTimeout: Duration = Duration.ofSeconds(10),
        readTimeout: Duration = Duration.ofSeconds(20),
    ): RestClient.Builder {
        val httpClient = HttpClient.newBuilder()
            .connectTimeout(connectTimeout)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build()
        val requestFactory = JdkClientHttpRequestFactory(httpClient).apply {
            setReadTimeout(readTimeout)
        }
        return RestClient.builder().requestFactory(requestFactory)
    }
}
