package com.contentria.curation.domain

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class JobClassifierTest {

    @Test
    fun `비엔지니어링 직군은 부서명이나 괄호에 AI나 Engineering이 포함돼도 제외한다`() {
        val nonEngineeringTitles = listOf(
            "Coupang Talent Network",
            "[쿠팡] Rocket Mobile 상담 지원 (계약직/재택병행/전환가능)",
            "[쿠팡] 로켓프레시 QA 담당자 (육아휴직 대체 계약직)",
            "[쿠팡풀필먼트서비스] 물류센터 선임 재고관리자 (이천 2센터 / ICQA)",
            "[Coupang Pay] 핀테크 사업개발 담당자 (Fintech Business Development 1)",
            "[Ddnayo] 숙박 플랫폼 운영 담당자 (Seller Support)",
            "[쿠팡] CS 프로세스 및 시스템 기획 (경력 5년 이상)",
            "[쿠팡] 물류부동산 개발 및 투자 전문가 채용",
            "[쿠팡로지스틱스서비스] 서브허브 물류 자동화 설비보전 엔지니어 모집",
            "[쿠팡풀필먼트서비스] Architecture Engineer (건축 엔지니어)",
            "[쿠팡풀필먼트서비스] HVAC (냉난방공조) 설계 엔지니어",
            "사무 보조 담당자 (1년 계약직, e-Commerce Engineering)",
            "[쿠팡] 구매담당자 (Cloud Procurement)",
            "[쿠팡페이] IT & AI Compliance 담당자",
            "Principal, Program Management (Security PMO)",
            "[AI Frontier Div.] Product Owner (7년 이상)",
            "[AI Frontier Div.] Senior Product Designer (10년 이상)",
            "[AI Research Div.] Data Project Manager (경력무관 / 인턴)",
            "[CNTD Dept.] AI Investment & Strategy Analyst (7년 이상)",
            "[HR Div.] 인재개발(HRD) 기획·운영 담당자 (2년 이상 / 계약직)",
            "Forward Deployed Product Manager, Intern",
            "Deployment Strategist - South Korea",
            "채용관심등록 Expression of Interest: Software Engineer - Korea",
            "[쿠팡] AI Agent Development & Validation PM",
        )

        for (title in nonEngineeringTitles) {
            assertThat(JobClassifier.isEngineeringRole(title))
                .withFailMessage("Expected non-engineering role to be excluded: %s", title)
                .isFalse()
        }
    }

    @Test
    fun `실제 소프트웨어·AI·데이터·인프라 엔지니어링 직군은 정상 통과시킨다`() {
        val engineeringTitles = listOf(
            "Senior Back-end Engineer (Developer Experience)",
            "Software Engineer, Backend - 서비스 코어 (지도)",
            "Software Engineer, Frontend - 로컬 잡스",
            "Staff, Machine Learning Engineer (Search & Discovery)",
            "Applied AI Architect",
            "Forward Deployed Engineer - Seoul",
            "Solutions Architect",
            "Staff Data Scientist, Product Analytics",
            "Senior Data Analyst (Analytics Team) - Coupang Play",
            "Network Engineer - 인프라 (네트워크, Cloud)",
            "Security Engineer - 인프라 (보안, Detection & Response)",
            "[Infra Div.] DevSecOps/공급망 보안 엔지니어 (5~8년)",
            "Test Automation Engineer",
            "[Coupang Pay Tech] Staff Android Engineer",
            "[쿠팡페이] Staff iOS Engineer (Core Payment)",
            "Firmware Engineer - BIST FW Development",
            "Research Scientist - Foundation Models (2년 이상 / 계약직)",
        )

        for (title in engineeringTitles) {
            assertThat(JobClassifier.isEngineeringRole(title))
                .withFailMessage("Expected engineering role to pass: %s", title)
                .isTrue()
        }
    }

    @Test
    fun `그리팅 구조화 경력 정보와 공고 제목 패턴에서 경력 구분과 연차 라벨을 추출한다`() {
        assertThat(JobClassifier.extractCareerInfo("Backend Engineer", "EXPERIENCED", 5, null))
            .isEqualTo(JobClassifier.CareerInfo("경력", "경력 5년↑"))
        assertThat(JobClassifier.extractCareerInfo("Backend Engineer", "EXPERIENCED", 3, 7))
            .isEqualTo(JobClassifier.CareerInfo("경력", "경력 3~7년"))
        assertThat(JobClassifier.extractCareerInfo("Backend Engineer", "NEW_COMER"))
            .isEqualTo(JobClassifier.CareerInfo("신입", "신입"))
        assertThat(JobClassifier.extractCareerInfo("Backend Engineer", "NOT_MATTER"))
            .isEqualTo(JobClassifier.CareerInfo("경력무관", "경력무관"))
        assertThat(JobClassifier.extractCareerInfo("Software Engineer, Backend (인턴)", "EXPERIENCED", 3, null))
            .isEqualTo(JobClassifier.CareerInfo("인턴", "인턴"))
        assertThat(JobClassifier.extractCareerInfo("[Infra Div.] 보안 엔지니어 (5~8년)"))
            .isEqualTo(JobClassifier.CareerInfo("경력", "경력 5~8년"))
        assertThat(JobClassifier.extractCareerInfo("Data Engineer (3년 이상)"))
            .isEqualTo(JobClassifier.CareerInfo("경력", "경력 3년↑"))
        assertThat(JobClassifier.extractCareerInfo("Senior Backend Engineer"))
            .isEqualTo(JobClassifier.CareerInfo("경력", "경력"))
        assertThat(JobClassifier.extractCareerInfo("Software Engineer, New Grad"))
            .isEqualTo(JobClassifier.CareerInfo("신입", "신입"))
    }

    @Test
    fun `임베디드·하드웨어 직군을 단일 관심사로 분리하고 나머지 일반 개발 직군은 기타로 분류한다`() {
        assertThat(JobClassifier.classifyJobFamily("Firmware Engineer - BIST FW Development")).isEqualTo("임베디드")
        assertThat(JobClassifier.classifyJobFamily("Embedded Software Engineer (RTOS)")).isEqualTo("임베디드")
        assertThat(JobClassifier.classifyJobFamily("RTL Design Engineer (NPU)")).isEqualTo("하드웨어")
        assertThat(JobClassifier.classifyJobFamily("ASIC Verification Engineer")).isEqualTo("하드웨어")
        assertThat(JobClassifier.classifyJobFamily("Software Engineer")).isEqualTo("기타")
        assertThat(JobClassifier.classifyJobFamily("Solutions Architect")).isEqualTo("기타")
    }
}
