package com.contentria.curation.adapter.required.dart

import com.contentria.curation.adapter.required.http.CurationHttpClients
import com.contentria.curation.application.required.CompanyFinancialsFetcher
import com.contentria.curation.application.required.FetchedCompanyFinancials
import com.contentria.curation.config.CurationProperties
import com.contentria.curation.domain.JobCompany
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import tools.jackson.databind.ObjectMapper
import java.io.ByteArrayInputStream
import java.time.Clock
import java.time.Duration
import java.time.Year
import java.time.ZoneId
import java.util.zip.ZipInputStream
import javax.xml.stream.XMLInputFactory
import javax.xml.stream.XMLStreamConstants

/**
 * 금융감독원 전자공시시스템 Open DART API를 통해 국내 외감·상장 테크 기업의
 * 최근 결산 재무 실적(매출액·전년 매출·영업이익·당기순이익)과 상장사 임직원·1인 평균 급여를 조회합니다.
 * `OPEN_DART_API_KEY`가 비어 있으면 호출을 건너뛰고 빈 맵을 반환합니다.
 */
@Component
class OpenDartCompanyFinancialsFetcher(
    private val properties: CurationProperties,
    private val objectMapper: ObjectMapper,
    private val clock: Clock,
) : CompanyFinancialsFetcher {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client: RestClient = CurationHttpClients.restClientBuilder(
        connectTimeout = Duration.ofSeconds(10),
        readTimeout = Duration.ofSeconds(30),
    )
        .baseUrl(properties.dart.baseUrl)
        .build()

    override fun fetchAll(companies: List<JobCompany>): Map<String, FetchedCompanyFinancials> {
        val apiKey = properties.dart.apiKey.trim()
        if (apiKey.isBlank()) {
            log.info("OPEN_DART_API_KEY is blank; skipping DART company financials sync.")
            return emptyMap()
        }
        val targets = companies.filter { !it.dartCorpName.isNullOrBlank() }
        if (targets.isEmpty()) return emptyMap()

        val targetNames = targets.mapNotNull { it.dartCorpName?.let(::normalizeCorpName)?.takeIf(String::isNotEmpty) }.toSet()
        val targetCodes = targets.mapNotNull { it.dartCorpCode?.trim()?.takeIf(String::isNotEmpty) }.toSet()
        val corpIndex = fetchCorpCodeIndex(apiKey, targetNames, targetCodes)
        if (corpIndex.isEmpty()) return emptyMap()

        val currentYear = Year.now(clock.withZone(SEOUL)).value
        val candidateYears = listOf(currentYear - 1, currentYear - 2)
        val results = mutableMapOf<String, FetchedCompanyFinancials>()

        for (company in targets) {
            val entry = resolveCorpEntry(company, corpIndex) ?: continue
            val financial = fetchLatestFinancials(apiKey, entry, candidateYears) ?: continue
            results[company.slug] = financial
        }
        return results
    }

    private fun resolveCorpEntry(
        company: JobCompany,
        corpIndex: Map<String, DartCorpEntry>,
    ): DartCorpEntry? {
        val existingCode = company.dartCorpCode?.trim()?.takeIf(String::isNotEmpty)
        if (existingCode != null) {
            val byCode = corpIndex.values.firstOrNull { it.corpCode == existingCode }
            if (byCode != null) return byCode
        }
        val normalized = normalizeCorpName(company.dartCorpName.orEmpty())
        if (normalized.isEmpty()) return null
        return corpIndex[normalized]
    }

    private fun fetchCorpCodeIndex(
        apiKey: String,
        targetNames: Set<String>,
        targetCodes: Set<String>,
    ): Map<String, DartCorpEntry> {
        return try {
            val zipBytes = client.get()
                .uri { it.path("/corpCode.xml").queryParam("crtfc_key", apiKey).build() }
                .retrieve()
                .body(ByteArray::class.java)
                ?: return emptyMap()

            parseCorpCodeZip(zipBytes, targetNames, targetCodes)
        } catch (ex: Exception) {
            log.warn("Failed to download DART corpCode.xml: {}", ex.message)
            emptyMap()
        }
    }

    private fun fetchLatestFinancials(
        apiKey: String,
        entry: DartCorpEntry,
        candidateYears: List<Int>,
    ): FetchedCompanyFinancials? {
        for (year in candidateYears) {
            val accounts = fetchFinancialAccounts(apiKey, entry.corpCode, year) ?: continue
            val emp = if (entry.stockCode.isNotBlank()) {
                fetchEmployeeStatus(apiKey, entry.corpCode, year)
            } else {
                null
            }
            return FetchedCompanyFinancials(
                corpCode = entry.corpCode,
                fiscalYear = year,
                revenueKrw = accounts.revenueKrw,
                prevRevenueKrw = accounts.prevRevenueKrw,
                operatingProfitKrw = accounts.operatingProfitKrw,
                netIncomeKrw = accounts.netIncomeKrw,
                employeeCount = emp?.employeeCount,
                avgSalaryKrw = emp?.avgSalaryKrw,
            )
        }

        // 사업보고서 미제출 비상장 외감법인은 최신 DART 감사보고서 공시 링크를 조회합니다.
        val startYear = candidateYears.minOrNull() ?: (Year.now(clock.withZone(SEOUL)).value - 2)
        val audit = fetchLatestAuditReport(apiKey, entry.corpCode, startYear) ?: return null
        return FetchedCompanyFinancials(
            corpCode = entry.corpCode,
            auditRceptNo = audit.rceptNo,
            auditReportName = audit.reportName,
        )
    }

    private fun fetchLatestAuditReport(apiKey: String, corpCode: String, startYear: Int): ParsedAuditReport? {
        return try {
            val body = client.get()
                .uri {
                    it.path("/list.json")
                        .queryParam("crtfc_key", apiKey)
                        .queryParam("corp_code", corpCode)
                        .queryParam("bgn_de", "${startYear}0101")
                        .queryParam("pblntf_ty", EXTERNAL_AUDIT_TYPE)
                        .queryParam("page_count", 20)
                        .build()
                }
                .retrieve()
                .body(String::class.java)
                ?: return null
            parseAuditReportListJson(body)
        } catch (ex: Exception) {
            log.debug("DART list.json failed for corp={}: {}", corpCode, ex.message)
            null
        }
    }

    private fun fetchFinancialAccounts(apiKey: String, corpCode: String, year: Int): ParsedAccounts? {
        return try {
            val body = client.get()
                .uri {
                    it.path("/fnlttSinglAcnt.json")
                        .queryParam("crtfc_key", apiKey)
                        .queryParam("corp_code", corpCode)
                        .queryParam("bsns_year", year)
                        .queryParam("reprt_code", ANNUAL_REPORT_CODE)
                        .build()
                }
                .retrieve()
                .body(String::class.java)
                ?: return null
            parseFinancialAccountsJson(body)
        } catch (ex: Exception) {
            log.debug("DART fnlttSinglAcnt failed for corp={} year={}: {}", corpCode, year, ex.message)
            null
        }
    }

    private fun fetchEmployeeStatus(apiKey: String, corpCode: String, year: Int): ParsedEmployees? {
        return try {
            val body = client.get()
                .uri {
                    it.path("/empSttus.json")
                        .queryParam("crtfc_key", apiKey)
                        .queryParam("corp_code", corpCode)
                        .queryParam("bsns_year", year)
                        .queryParam("reprt_code", ANNUAL_REPORT_CODE)
                        .build()
                }
                .retrieve()
                .body(String::class.java)
                ?: return null
            parseEmployeeStatusJson(body)
        } catch (ex: Exception) {
            log.debug("DART empSttus failed for corp={} year={}: {}", corpCode, year, ex.message)
            null
        }
    }

    /**
     * DART corpCode.xml ZIP은 11만 건 이상(수십 MB)이므로 DOM 대신 StAX 스트리밍으로 파싱해
     * 힙 메모리를 일정하게 유지하고 대상 기업 항목만 추려냅니다.
     */
    internal fun parseCorpCodeZip(
        zipBytes: ByteArray,
        targetNames: Set<String>? = null,
        targetCodes: Set<String> = emptySet(),
    ): Map<String, DartCorpEntry> {
        val factory = XMLInputFactory.newInstance().apply {
            setProperty(XMLInputFactory.SUPPORT_DTD, false)
            setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false)
        }
        val map = mutableMapOf<String, DartCorpEntry>()

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name.endsWith(".xml", ignoreCase = true)) {
                    val reader = factory.createXMLStreamReader(zis, Charsets.UTF_8.name())
                    try {
                        var corpCode = ""
                        var corpName = ""
                        var stockCode = ""
                        var currentTag = ""

                        while (reader.hasNext()) {
                            when (reader.next()) {
                                XMLStreamConstants.START_ELEMENT -> {
                                    currentTag = reader.localName
                                    if (currentTag == "list") {
                                        corpCode = ""
                                        corpName = ""
                                        stockCode = ""
                                    }
                                }
                                XMLStreamConstants.CHARACTERS, XMLStreamConstants.CDATA -> {
                                    val text = reader.text
                                    when (currentTag) {
                                        "corp_code" -> corpCode += text
                                        "corp_name" -> corpName += text
                                        "stock_code" -> stockCode += text
                                    }
                                }
                                XMLStreamConstants.END_ELEMENT -> {
                                    val ended = reader.localName
                                    currentTag = ""
                                    if (ended == "list") {
                                        val code = corpCode.trim()
                                        val name = corpName.trim()
                                        val stock = stockCode.trim()
                                        if (code.isNotEmpty() && name.isNotEmpty()) {
                                            val key = normalizeCorpName(name)
                                            val matchesTarget = targetNames == null ||
                                                key in targetNames ||
                                                code in targetCodes
                                            if (matchesTarget) {
                                                val candidate = DartCorpEntry(
                                                    corpCode = code,
                                                    corpName = name,
                                                    stockCode = stock,
                                                )
                                                val existing = map[key]
                                                // 동명 법인이 있을 때는 상장 법인(stock_code 보유)을 우선합니다.
                                                if (existing == null || (existing.stockCode.isBlank() && candidate.stockCode.isNotBlank())) {
                                                    map[key] = candidate
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } finally {
                        reader.close()
                    }
                    break
                }
                entry = zis.nextEntry
            }
        }
        return map
    }

    internal fun parseFinancialAccountsJson(json: String): ParsedAccounts? {
        val root = objectMapper.readTree(json)
        if (root.path("status").asText("") != "000") return null
        val list = root.path("list")
        if (!list.isArray || list.size() == 0) return null

        val rows = list.toList()
        val hasCfs = rows.any { it.path("fs_div").asText("") == "CFS" }
        val preferred = if (hasCfs) {
            rows.filter { it.path("fs_div").asText("") == "CFS" }
        } else {
            rows.filter { it.path("fs_div").asText("") == "OFS" }.ifEmpty { rows }
        }

        var revenue: Long? = null
        var prevRevenue: Long? = null
        var operatingProfit: Long? = null
        var netIncome: Long? = null

        for (row in preferred) {
            val accountName = row.path("account_nm").asText("").replace(" ", "")
            val current = parseKrwAmount(row.path("thstrm_amount").asText(""))
            val previous = parseKrwAmount(row.path("frmtrm_amount").asText(""))

            when {
                revenue == null && accountName in REVENUE_ACCOUNTS -> {
                    revenue = current
                    prevRevenue = previous
                }
                operatingProfit == null && accountName in OPERATING_PROFIT_ACCOUNTS -> {
                    operatingProfit = current
                }
                netIncome == null && accountName in NET_INCOME_ACCOUNTS -> {
                    netIncome = current
                }
            }
        }

        if (revenue == null && operatingProfit == null && netIncome == null) return null
        return ParsedAccounts(
            revenueKrw = revenue,
            prevRevenueKrw = prevRevenue,
            operatingProfitKrw = operatingProfit,
            netIncomeKrw = netIncome,
        )
    }

    internal fun parseEmployeeStatusJson(json: String): ParsedEmployees? {
        val root = objectMapper.readTree(json)
        if (root.path("status").asText("") != "000") return null
        val list = root.path("list")
        if (!list.isArray || list.size() == 0) return null

        var totalEmployees = 0
        var weightedSalarySum = 0.0
        var weightedHeadcount = 0

        for (row in list) {
            val headcount = parseKrwAmount(row.path("sm").asText(""))?.toInt() ?: 0
            if (headcount <= 0) continue
            totalEmployees += headcount

            val avgSalary = parseKrwAmount(row.path("jan_salary_am").asText(""))
            if (avgSalary != null && avgSalary > 0) {
                weightedSalarySum += avgSalary.toDouble() * headcount
                weightedHeadcount += headcount
            }
        }

        if (totalEmployees <= 0) return null
        val weightedAvg = if (weightedHeadcount > 0) (weightedSalarySum / weightedHeadcount).toLong() else null
        return ParsedEmployees(employeeCount = totalEmployees, avgSalaryKrw = weightedAvg)
    }

    internal fun parseAuditReportListJson(json: String): ParsedAuditReport? {
        val root = objectMapper.readTree(json)
        if (root.path("status").asText("") != "000") return null
        val list = root.path("list")
        if (!list.isArray || list.size() == 0) return null

        val reports = list.mapNotNull { row ->
            val rceptNo = row.path("rcept_no").asText("").trim()
            val reportName = row.path("report_nm").asText("").trim()
            if (rceptNo.isEmpty() || !reportName.contains("감사보고서")) return@mapNotNull null
            ParsedAuditReport(rceptNo = rceptNo, reportName = reportName.take(128))
        }
        if (reports.isEmpty()) return null
        // 연결감사보고서가 있으면 우선 선택하고, 없으면 가장 최근 감사보고서를 선택합니다.
        return reports.firstOrNull { it.reportName.contains("연결감사보고서") } ?: reports.first()
    }

    internal data class ParsedAuditReport(
        val rceptNo: String,
        val reportName: String,
    )

    internal data class DartCorpEntry(
        val corpCode: String,
        val corpName: String,
        val stockCode: String,
    )

    internal data class ParsedAccounts(
        val revenueKrw: Long?,
        val prevRevenueKrw: Long?,
        val operatingProfitKrw: Long?,
        val netIncomeKrw: Long?,
    )

    internal data class ParsedEmployees(
        val employeeCount: Int,
        val avgSalaryKrw: Long?,
    )

    companion object {
        private const val ANNUAL_REPORT_CODE = "11011"
        private const val EXTERNAL_AUDIT_TYPE = "F"
        private val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")

        private val REVENUE_ACCOUNTS = setOf("매출액", "영업수익", "수익(매출액)")
        private val OPERATING_PROFIT_ACCOUNTS = setOf("영업이익", "영업이익(손실)")
        private val NET_INCOME_ACCOUNTS = setOf("당기순이익", "당기순이익(손실)", "당기순손익")

        internal fun normalizeCorpName(raw: String): String = raw
            .replace("주식회사", "")
            .replace("(주)", "")
            .replace("㈜", "")
            .replace(" ", "")
            .trim()
            .lowercase()

        internal fun parseKrwAmount(raw: String): Long? {
            val cleaned = raw.trim().replace(",", "")
            if (cleaned.isEmpty() || cleaned == "-") return null
            return cleaned.toLongOrNull()
        }
    }
}
