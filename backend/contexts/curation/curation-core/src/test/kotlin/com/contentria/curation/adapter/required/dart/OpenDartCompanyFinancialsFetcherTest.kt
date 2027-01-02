package com.contentria.curation.adapter.required.dart

import com.contentria.curation.config.CurationProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.ObjectMapper
import java.io.ByteArrayOutputStream
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class OpenDartCompanyFinancialsFetcherTest {

    private val fetcher = OpenDartCompanyFinancialsFetcher(
        properties = CurationProperties(),
        objectMapper = ObjectMapper(),
        clock = Clock.fixed(Instant.parse("2027-01-02T00:00:00Z"), ZoneOffset.UTC),
    )

    @Test
    fun `연결재무제표(CFS)를 우선으로 매출액·전년 매출·영업이익·당기순이익을 파싱한다`() {
        val json = """
            {
              "status": "000",
              "list": [
                {"fs_div": "OFS", "account_nm": "매출액", "thstrm_amount": "500,000,000,000", "frmtrm_amount": "400,000,000,000"},
                {"fs_div": "CFS", "account_nm": "매출액", "thstrm_amount": "1,240,000,000,000", "frmtrm_amount": "1,000,000,000,000"},
                {"fs_div": "CFS", "account_nm": "영업이익(손실)", "thstrm_amount": "102,800,000,000", "frmtrm_amount": "-8,000,000,000"},
                {"fs_div": "CFS", "account_nm": "당기순이익(손실)", "thstrm_amount": "-15,500,000,000", "frmtrm_amount": "-30,000,000,000"}
              ]
            }
        """.trimIndent()

        val parsed = fetcher.parseFinancialAccountsJson(json)!!
        assertThat(parsed.revenueKrw).isEqualTo(1_240_000_000_000L)
        assertThat(parsed.prevRevenueKrw).isEqualTo(1_000_000_000_000L)
        assertThat(parsed.operatingProfitKrw).isEqualTo(102_800_000_000L)
        assertThat(parsed.netIncomeKrw).isEqualTo(-15_500_000_000L)
    }

    @Test
    fun `상장사 임직원 현황에서 전체 인원 수와 인원 가중 1인 평균 급여를 계산한다`() {
        val json = """
            {
              "status": "000",
              "list": [
                {"sexdstn": "남", "sm": "800", "jan_salary_am": "120,000,000"},
                {"sexdstn": "여", "sm": "200", "jan_salary_am": "100,000,000"}
              ]
            }
        """.trimIndent()

        val parsed = fetcher.parseEmployeeStatusJson(json)!!
        assertThat(parsed.employeeCount).isEqualTo(1_000)
        assertThat(parsed.avgSalaryKrw).isEqualTo(116_000_000L)
    }

    @Test
    fun `corpCode ZIP에서 법인명을 정규화해 매핑하고 동명 법인은 상장사를 우선한다`() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <result>
              <list>
                <corp_code>00000001</corp_code>
                <corp_name>(주)카카오페이</corp_name>
                <stock_code> </stock_code>
              </list>
              <list>
                <corp_code>01458829</corp_code>
                <corp_name>주식회사 카카오페이</corp_name>
                <stock_code>377300</stock_code>
              </list>
              <list>
                <corp_code>01112233</corp_code>
                <corp_name>주식회사 무신사</corp_name>
                <stock_code> </stock_code>
              </list>
            </result>
        """.trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("CORPCODE.xml"))
            zos.write(xml.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val index = fetcher.parseCorpCodeZip(baos.toByteArray())
        assertThat(index["카카오페이"]?.corpCode).isEqualTo("01458829")
        assertThat(index["카카오페이"]?.stockCode).isEqualTo("377300")
        assertThat(index["무신사"]?.corpCode).isEqualTo("01112233")
    }

    @Test
    fun `비상장 외감법인의 공시 목록에서 연결감사보고서를 우선해 최신 감사보고서를 추출한다`() {
        val json = """
            {
              "status": "000",
              "list": [
                {"rcept_no": "20260410000111", "report_nm": "감사보고서 (2025.12)"},
                {"rcept_no": "20260410000222", "report_nm": "연결감사보고서 (2025.12)"}
              ]
            }
        """.trimIndent()

        val parsed = fetcher.parseAuditReportListJson(json)!!
        assertThat(parsed.rceptNo).isEqualTo("20260410000222")
        assertThat(parsed.reportName).isEqualTo("연결감사보고서 (2025.12)")
    }
}
