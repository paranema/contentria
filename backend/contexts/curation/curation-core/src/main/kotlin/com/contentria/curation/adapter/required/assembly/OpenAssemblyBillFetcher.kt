package com.contentria.curation.adapter.required.assembly

import com.contentria.curation.adapter.required.http.CurationHttpClients
import com.contentria.curation.application.required.AssemblyBillFetcher
import com.contentria.curation.application.required.FetchedAssemblyBill
import com.contentria.curation.config.CurationProperties
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tools.jackson.databind.ObjectMapper
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.time.LocalDate

/**
 * 열린국회정보 Open API(`nzmimeepazxkubdpn`: 국회의원 발의법률안)에서 최신 발의 법률안을 JSON으로 수집합니다.
 * `ASSEMBLY_OPEN_API_KEY`가 비어 있으면 호출을 건너뛰고 빈 목록을 반환합니다.
 */
@Component
class OpenAssemblyBillFetcher(
    private val properties: CurationProperties,
    private val objectMapper: ObjectMapper,
) : AssemblyBillFetcher {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client: RestClient = CurationHttpClients.restClientBuilder(
        connectTimeout = Duration.ofSeconds(10),
        readTimeout = Duration.ofSeconds(20),
    )
        .defaultHeader(HttpHeaders.USER_AGENT, USER_AGENT)
        .build()

    override fun fetchRecentBills(limit: Int): List<FetchedAssemblyBill> {
        val rawKey = properties.assembly.apiKey.trim()
        if (rawKey.isBlank()) {
            log.info("ASSEMBLY_OPEN_API_KEY is blank; skipping assembly bill collection.")
            return emptyList()
        }

        val encodedKey = URLEncoder.encode(rawKey, StandardCharsets.UTF_8)
        val baseUrl = properties.assembly.baseUrl.trimEnd('/')
        val pageSize = (limit + 10).coerceAtLeast(30)
        val requestUri = URI.create(
            "$baseUrl/$SERVICE_CODE?KEY=$encodedKey&Type=json&pIndex=1&pSize=$pageSize&AGE=${properties.assembly.age}"
        )

        val responseBody = client.get()
            .uri(requestUri)
            .retrieve()
            .body(String::class.java)
            ?: return emptyList()

        return parseJson(responseBody, limit)
    }

    internal fun parseJson(rawJson: String, limit: Int): List<FetchedAssemblyBill> {
        val root = objectMapper.readTree(rawJson)
        val serviceArray = root.path(SERVICE_CODE)
        if (!serviceArray.isArray || serviceArray.size() < 2) {
            val errorCode = root.path("RESULT").path("CODE").asText("")
            val errorMsg = root.path("RESULT").path("MESSAGE").asText("")
            if (errorCode.isNotBlank()) {
                log.warn("Open Assembly API returned error {} ({})", errorCode, errorMsg)
            }
            return emptyList()
        }

        val resultCode = serviceArray.path(0).path("head").path(1).path("RESULT").path("CODE").asText("")
        if (resultCode.isNotBlank() && resultCode != "INFO-000") {
            val resultMsg = serviceArray.path(0).path("head").path(1).path("RESULT").path("MESSAGE").asText("")
            log.warn("Open Assembly API returned non-success code={} ({})", resultCode, resultMsg)
            return emptyList()
        }

        val rows = serviceArray.path(1).path("row")
        if (!rows.isArray) return emptyList()

        val itemsById = linkedMapOf<String, FetchedAssemblyBill>()
        for (row in rows) {
            val billId = row.path("BILL_ID").asText("").trim()
            val billNo = row.path("BILL_NO").asText("").trim()
            val billName = row.path("BILL_NAME").asText("").trim()
            if (billId.isBlank() || billName.isBlank()) continue

            val proposer = row.path("PROPOSER").asText("").trim().ifBlank { DEFAULT_PROPOSER }
            val committee = row.path("COMMITTEE").asText("").trim().ifBlank { DEFAULT_COMMITTEE }
            val proposeDate = parseDate(row.path("PROPOSE_DT").asText("").trim())
            val procResult = row.path("PROC_RESULT").asText("").trim().ifBlank { DEFAULT_PROC_RESULT }
            val rawLink = row.path("DETAIL_LINK").asText("").trim()
            val detailUrl = rawLink.takeIf { it.startsWith("http://") || it.startsWith("https://") }
                ?: "$FALLBACK_DETAIL_URL$billId"

            itemsById[billId] = FetchedAssemblyBill(
                billId = billId,
                billNo = billNo.ifBlank { billId },
                billName = billName,
                proposer = proposer,
                committee = committee,
                proposeDate = proposeDate,
                procResult = procResult,
                detailUrl = detailUrl,
            )
        }

        return itemsById.values
            .sortedWith(
                compareByDescending<FetchedAssemblyBill> { it.proposeDate ?: LocalDate.MIN }
                    .thenByDescending { it.billNo }
            )
            .take(limit)
    }

    private fun parseDate(raw: String): LocalDate? =
        try {
            raw.takeIf(String::isNotBlank)?.let(LocalDate::parse)
        } catch (_: Exception) {
            null
        }

    companion object {
        private const val SERVICE_CODE = "nzmimeepazxkubdpn"
        private const val USER_AGENT = "ContentriaCurationBot/1.0 (+https://www.contentria.com)"
        private const val DEFAULT_PROPOSER = "국회의원"
        private const val DEFAULT_COMMITTEE = "소관위 배정 중"
        private const val DEFAULT_PROC_RESULT = "계류"
        private const val FALLBACK_DETAIL_URL = "https://likms.assembly.go.kr/bill/billDetail.do?billId="
    }
}
