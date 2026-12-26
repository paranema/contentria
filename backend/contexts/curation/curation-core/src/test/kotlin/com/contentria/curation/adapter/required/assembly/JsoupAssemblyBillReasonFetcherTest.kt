package com.contentria.curation.adapter.required.assembly

import org.assertj.core.api.Assertions.assertThat
import org.jsoup.Jsoup
import org.junit.jupiter.api.Test

class JsoupAssemblyBillReasonFetcherTest {

    private val fetcher = JsoupAssemblyBillReasonFetcher()

    @Test
    fun `https likms 상세 링크는 http로 정규화한다`() {
        val normalized = fetcher.normalizeDetailUrl(
            "https://likms.assembly.go.kr/bill/billDetail.do?billId=PRC_1234&ageFrom=22&ageTo=22"
        )

        assertThat(normalized)
            .isEqualTo("http://likms.assembly.go.kr/bill/billDetail.do?billId=PRC_1234&ageFrom=22&ageTo=22")
    }

    @Test
    fun `의안 상세 페이지의 hidden form 파라미터와 billInfo 엔드포인트를 추출한다`() {
        val html = """
            <html>
              <body>
                <form id="form" method="post">
                  <input type="hidden" name="billId" value="PRC_364B7BE816F5429D93CFA95FD52E91" />
                  <input type="hidden" name="billNo" value="2224418" />
                  <input type="hidden" name="billKindCd" value="BKC_0004" />
                  <input type="hidden" name="tmprAnYn" value="N" />
                </form>
              </body>
            </html>
        """.trimIndent()

        val params = fetcher.extractFormParams(Jsoup.parse(html))
        val billInfoUrl = fetcher.resolveBillInfoUrl(
            "http://likms.assembly.go.kr/bill/bi/billDetailPage.do?billId=PRC_364B7BE816F5429D93CFA95FD52E91"
        )

        assertThat(params).containsEntry("billId", "PRC_364B7BE816F5429D93CFA95FD52E91")
        assertThat(params).containsEntry("billKindCd", "BKC_0004")
        assertThat(billInfoUrl).isEqualTo("http://likms.assembly.go.kr/bill/bi/bill/detail/billInfo.do")
    }

    @Test
    fun `billInfo 프래그먼트의 prntSummary 영역에서 제안이유 텍스트를 정규화해 추출한다`() {
        val fragment = """
            <div id="tab_billInfo_sect">
              <div class="cont_box">
                <pre id="prntSummary">
                  제안이유

                  현행 「가사소송법」에는 개인정보 보호조치에 관한 규정이 없음.
                  이에 가정법원이 직권으로 보호조치를 하도록 하려는 것임.
                </pre>
              </div>
            </div>
        """.trimIndent()

        val snippet = fetcher.extractSummaryText(Jsoup.parse(fragment))

        assertThat(snippet).isEqualTo(
            "제안이유 현행 「가사소송법」에는 개인정보 보호조치에 관한 규정이 없음. 이에 가정법원이 직권으로 보호조치를 하도록 하려는 것임."
        )
    }
}
