package com.contentria.curation.adapter.required.llm

import com.contentria.curation.config.CurationProperties
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper

class OpenAiChatClientTest {

    private val objectMapper = JsonMapper.builder().build()

    @Test
    fun `API 키가 비어 있으면 비활성 상태이며 호출 없이 null을 반환한다`() {
        val client = OpenAiChatClient(CurationProperties(), objectMapper)

        assertFalse(client.isEnabled())
        assertNull(client.completeJson("system", "user"))
    }

    @Test
    fun `API 키가 설정되어 있으면 활성 상태이다`() {
        val properties = CurationProperties(
            llm = CurationProperties.Llm(apiKey = "test-key"),
        )
        val client = OpenAiChatClient(properties, objectMapper)

        assertTrue(client.isEnabled())
    }

    @Test
    fun `Chat Completions 응답에서 choices 첫 항목의 JSON content를 파싱한다`() {
        val client = OpenAiChatClient(CurationProperties(), objectMapper)
        val responseBody = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\"summaryKo\":\"요약입니다.\",\"tags\":[\"Spring\",\"Kotlin\"]}"
                  }
                }
              ]
            }
        """.trimIndent()

        val payload = client.parseContentNode(responseBody)

        assertNotNull(payload)
        assertEquals("요약입니다.", payload!!.path("summaryKo").asText())
        assertEquals(2, payload.path("tags").size())
    }

    @Test
    fun `content가 비어 있거나 JSON 형식이 아니면 null을 반환한다`() {
        val client = OpenAiChatClient(CurationProperties(), objectMapper)

        assertNull(client.parseContentNode("""{"choices":[{"message":{"content":""}}]}"""))
        assertNull(client.parseContentNode("""{"choices":[{"message":{"content":"not-json"}}]}"""))
        assertNull(client.parseContentNode("not-json"))
    }
}
