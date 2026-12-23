package com.contentria.curation.adapter.required.policy

import com.contentria.curation.config.CurationProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DataGoKrPolicyNewsFetcherTest {

    private val fetcher = DataGoKrPolicyNewsFetcher(CurationProperties())

    @Test
    fun `공공데이터포털 정책뉴스 XML 응답을 파싱하고 삭제 항목은 제외한다`() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <response>
              <header>
                <resultCode>00</resultCode>
                <resultMsg>NORMAL SERVICE.</resultMsg>
              </header>
              <body>
                <NewsItem>
                  <NewsItemId>1001</NewsItemId>
                  <ContentsStatus>I</ContentsStatus>
                  <ApproveDate>12/23/2026 06:30:00</ApproveDate>
                  <Title><![CDATA[청년 주거지원 확대 방안 발표]]></Title>
                  <SubTitle1>월세 지원 대상 확대</SubTitle1>
                  <DataContents><![CDATA[<p>국토교통부는 내년부터 <b>청년 월세 지원</b>을 확대합니다.</p>]]></DataContents>
                  <MinisterCode>국토교통부</MinisterCode>
                  <OriginalUrl>https://www.korea.kr/news/policyNewsView.do?newsId=1001</OriginalUrl>
                </NewsItem>
                <NewsItem>
                  <NewsItemId>1002</NewsItemId>
                  <ContentsStatus>D</ContentsStatus>
                  <ApproveDate>12/23/2026 07:00:00</ApproveDate>
                  <Title>삭제된 기사</Title>
                  <MinisterCode>행정안전부</MinisterCode>
                </NewsItem>
              </body>
            </response>
        """.trimIndent()

        val items = fetcher.parseXml(xml, limit = 20)

        assertThat(items).hasSize(1)
        val first = items[0]
        assertThat(first.newsId).isEqualTo("1001")
        assertThat(first.title).isEqualTo("청년 주거지원 확대 방안 발표")
        assertThat(first.ministry).isEqualTo("국토교통부")
        assertThat(first.articleUrl).isEqualTo("https://www.korea.kr/news/policyNewsView.do?newsId=1001")
        assertThat(first.contentSnippet).contains("월세 지원 대상 확대", "청년 월세 지원")
        assertThat(first.publishedAt).isNotNull()
    }
}
