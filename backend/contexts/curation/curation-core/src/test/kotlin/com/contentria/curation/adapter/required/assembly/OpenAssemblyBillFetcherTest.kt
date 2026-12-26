package com.contentria.curation.adapter.required.assembly

import com.contentria.curation.config.CurationProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.ObjectMapper
import java.time.LocalDate

class OpenAssemblyBillFetcherTest {

    private val fetcher = OpenAssemblyBillFetcher(CurationProperties(), ObjectMapper())

    @Test
    fun `열린국회정보 발의법률안 JSON 응답을 파싱하고 제안일 최신순으로 정렬한다`() {
        val json = """
            {
              "nzmimeepazxkubdpn": [
                {
                  "head": [
                    { "list_total_count": 2 },
                    { "RESULT": { "CODE": "INFO-000", "MESSAGE": "정상 처리되었습니다." } }
                  ]
                },
                {
                  "row": [
                    {
                      "BILL_ID": "PRC_OLD_1",
                      "BILL_NO": "2200100",
                      "BILL_NAME": "개인정보 보호법 일부개정법률안",
                      "PROPOSER": "김OO의원 등 10인",
                      "COMMITTEE": "정무위원회",
                      "PROPOSE_DT": "2026-12-22",
                      "PROC_RESULT": "",
                      "DETAIL_LINK": "https://likms.assembly.go.kr/bill/billDetail.do?billId=PRC_OLD_1"
                    },
                    {
                      "BILL_ID": "PRC_NEW_2",
                      "BILL_NO": "2200105",
                      "BILL_NAME": "인공지능 기본법 일부개정법률안",
                      "PROPOSER": "이OO의원 등 15인",
                      "COMMITTEE": "과학기술정보방송통신위원회",
                      "PROPOSE_DT": "2026-12-24",
                      "PROC_RESULT": "위원회심사",
                      "DETAIL_LINK": "https://likms.assembly.go.kr/bill/billDetail.do?billId=PRC_NEW_2"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val items = fetcher.parseJson(json, limit = 20)

        assertThat(items).hasSize(2)
        assertThat(items[0].billId).isEqualTo("PRC_NEW_2")
        assertThat(items[0].proposeDate).isEqualTo(LocalDate.of(2026, 12, 24))
        assertThat(items[0].procResult).isEqualTo("위원회심사")
        assertThat(items[1].billId).isEqualTo("PRC_OLD_1")
        assertThat(items[1].procResult).isEqualTo("계류")
    }
}
