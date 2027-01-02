package com.contentria.curation.domain

/**
 * 채용 공고의 한국 근무 여부 판별, 엔지니어링 직군 필터링, 세부 직군 분류 및 기술 스택 추출을 수행합니다.
 * 외부 LLM 호출 없이 규칙·사전 기반으로 처리해 비용과 지연 없이 안정적으로 분류합니다.
 */
object JobClassifier {

    private val KOREA_LOCATION_KEYWORDS = listOf(
        "seoul",
        "korea",
        "pangyo",
        "bundang",
        "seongnam",
        "서울",
        "판교",
        "성남",
        "분당",
        "강남",
        "송파",
        "서초",
        "성수",
        "용산",
        "여의도",
        "잠실",
        "역삼",
        "삼성",
        "선릉",
        "광화문",
        "을지로",
        "구로",
        "가산",
        "대한민국",
        "한국",
    )

    private val NON_ENGINEERING_EXCLUSIONS = listOf(
        "account executive",
        "sales",
        "recruiter",
        "recruiting",
        "talent acquisition",
        "talent network",
        "talent pool",
        "referral",
        "expression of interest",
        "people partner",
        "human resources",
        "hrd",
        "hr technology",
        "legal",
        "counsel",
        "attorney",
        "finance",
        "accounting",
        "tax ",
        "marketing",
        "brand ",
        "communications",
        "public policy",
        "customer success",
        "seller support",
        "business development",
        "pricing operations",
        "operations manager",
        "office manager",
        "executive assistant",
        "procurement",
        "compliance",
        "audit",
        "investment",
        "strategist",
        "assurance analyst",
        "governance",
        "product manager",
        "product owner",
        "product designer",
        "project manager",
        "program management",
        "program manager",
        "pmo",
        "po lead",
        "hvac",
        "icqa",
        "영업",
        "마케팅",
        "인사",
        "인재개발",
        "인재풀",
        "커피챗",
        "채용담당",
        "채용관심등록",
        "법무",
        "재무",
        "회계",
        "세무",
        "홍보",
        "총무",
        "비서",
        "사무 보조",
        "사무보조",
        "고객상담",
        "상담 지원",
        "구매",
        "리스크",
        "컴플라이언스",
        "준법",
        "사업개발",
        "부동산",
        "기획",
        "운영 담당자",
        "운영담당자",
        "운영 디렉터",
        "로켓프레시",
        "물류센터",
        "재고관리",
        "설비",
        "건축",
        "냉난방",
    )

    private val NON_ENGINEERING_TITLE_REGEX = Regex(
        "\\b(pm|po|hr|cs)\\b",
        RegexOption.IGNORE_CASE,
    )

    /**
     * 부서명·괄호 속 범용 단어(AI, Cloud, Platform, Network, Mobile, 개발 등)로 인한 오탐을 막기 위해
     * 실제 소프트웨어·데이터·인프라 엔지니어링 직무를 직접 가리키는 키워드만 허용합니다.
     */
    private val ENGINEERING_TITLE_KEYWORDS = listOf(
        "engineer",
        "developer",
        "programmer",
        "architect",
        "scientist",
        "researcher",
        "data analyst",
        "sre",
        "devops",
        "devsecops",
        "sdet",
        "swe",
        "backend",
        "back-end",
        "frontend",
        "front-end",
        "fullstack",
        "full-stack",
        "dba",
        "개발자",
        "웹 개발",
        "웹개발",
        "서버 개발",
        "앱 개발",
        "엔지니어",
        "아키텍트",
        "프로그래머",
        "테크리드",
        "백엔드",
        "프론트엔드",
        "풀스택",
        "데브옵스",
        "전문연구요원",
    )

    private val TECH_RULES: List<Pair<String, Regex>> = listOf(
        "Python" to Regex("\\bpython\\b", RegexOption.IGNORE_CASE),
        "Java" to Regex("\\bjava\\b", RegexOption.IGNORE_CASE),
        "Kotlin" to Regex("\\bkotlin\\b", RegexOption.IGNORE_CASE),
        "Go" to Regex("\\b(golang|go developer|go engineer)\\b", RegexOption.IGNORE_CASE),
        "Rust" to Regex("\\brust\\b", RegexOption.IGNORE_CASE),
        "C++" to Regex("c\\+\\+", RegexOption.IGNORE_CASE),
        "TypeScript" to Regex("\\btypescript\\b", RegexOption.IGNORE_CASE),
        "JavaScript" to Regex("\\bjavascript\\b", RegexOption.IGNORE_CASE),
        "React" to Regex("\\breact(\\.js|js)?\\b", RegexOption.IGNORE_CASE),
        "Next.js" to Regex("next\\.js|nextjs", RegexOption.IGNORE_CASE),
        "Node.js" to Regex("node\\.js|nodejs", RegexOption.IGNORE_CASE),
        "Spring" to Regex("\\bspring(\\s*boot)?\\b", RegexOption.IGNORE_CASE),
        "Kubernetes" to Regex("\\b(kubernetes|k8s)\\b", RegexOption.IGNORE_CASE),
        "AWS" to Regex("\\baws\\b", RegexOption.IGNORE_CASE),
        "GCP" to Regex("\\bgcp\\b", RegexOption.IGNORE_CASE),
        "Terraform" to Regex("\\bterraform\\b", RegexOption.IGNORE_CASE),
        "PyTorch" to Regex("\\bpytorch\\b", RegexOption.IGNORE_CASE),
        "LLM" to Regex("\\b(llm|genai|generative ai|agentic)\\b", RegexOption.IGNORE_CASE),
        "CUDA" to Regex("\\bcuda\\b", RegexOption.IGNORE_CASE),
        "iOS" to Regex("\\b(ios|swift)\\b", RegexOption.IGNORE_CASE),
        "Android" to Regex("\\bandroid\\b", RegexOption.IGNORE_CASE),
        "Spark" to Regex("\\bspark\\b", RegexOption.IGNORE_CASE),
        "Kafka" to Regex("\\bkafka\\b", RegexOption.IGNORE_CASE),
        "SQL" to Regex("\\b(sql|postgresql|mysql|mongodb|clickhouse)\\b", RegexOption.IGNORE_CASE),
        "Linux" to Regex("\\blinux\\b", RegexOption.IGNORE_CASE),
        "Unreal" to Regex("\\bunreal\\b", RegexOption.IGNORE_CASE),
        "Unity" to Regex("\\bunity\\b", RegexOption.IGNORE_CASE),
    )

    fun isKoreaLocation(locationRaw: String?): Boolean {
        if (locationRaw.isNullOrBlank()) return false
        val lower = locationRaw.lowercase()
        return KOREA_LOCATION_KEYWORDS.any { lower.contains(it) }
    }

    fun isEngineeringRole(title: String, department: String = ""): Boolean {
        val titleLower = title.lowercase()
        val deptLower = department.lowercase()

        // 제목에 비엔지니어링 제외 키워드가 있으면 부서명·괄호에 Engineering/AI가 있어도 제외합니다.
        if (NON_ENGINEERING_EXCLUSIONS.any { titleLower.contains(it) }) {
            return false
        }
        if (NON_ENGINEERING_TITLE_REGEX.containsMatchIn(titleLower)) {
            return false
        }

        // 부서 자체가 영업·인사·법무 등 비개발 조직인 경우 제외합니다.
        if (NON_ENGINEERING_EXCLUSIONS.any { deptLower.contains(it) }) {
            return false
        }

        return ENGINEERING_TITLE_KEYWORDS.any { titleLower.contains(it) }
    }

    private val AI_ML_REGEX = Regex("\\b(ai|ml|llm|nlp|npu|cuda|pytorch)\\b", RegexOption.IGNORE_CASE)
    private val INFRA_REGEX = Regex("\\b(sre|devops|devsecops)\\b", RegexOption.IGNORE_CASE)
    private val MOBILE_REGEX = Regex("\\b(ios|android|flutter)\\b", RegexOption.IGNORE_CASE)
    private val QA_REGEX = Regex("\\b(qa|sdet)\\b", RegexOption.IGNORE_CASE)
    private val BACKEND_REGEX = Regex("\\b(backend|back-end|dba)\\b", RegexOption.IGNORE_CASE)
    private val EMBEDDED_REGEX = Regex("\\b(firmware|embedded|rtos|bsp|robotics)\\b", RegexOption.IGNORE_CASE)
    private val HARDWARE_REGEX = Regex("\\b(hardware|fpga|rtl|asic|soc|silicon|pcb|vlsi)\\b", RegexOption.IGNORE_CASE)

    fun classifyJobFamily(title: String, department: String = ""): String {
        val titleLower = title.lowercase()
        val text = "$title $department".lowercase()
        return when {
            // 제목에 명시된 핵심 역할 키워드를 우선 분류합니다 (예: "Backend Engineer (Kubernetes)" -> 백엔드).
            BACKEND_REGEX.containsMatchIn(titleLower) || containsAny(titleLower, "백엔드", "서버 개발", "서버 엔지니어") ->
                "백엔드"
            containsAny(titleLower, "frontend", "front-end", "프론트엔드", "웹 개발", "웹개발", "ui engineer") ->
                "프론트엔드"
            MOBILE_REGEX.containsMatchIn(titleLower) || containsAny(titleLower, "mobile", "react native", "모바일", "안드로이드") ->
                "모바일"
            EMBEDDED_REGEX.containsMatchIn(titleLower) || containsAny(titleLower, "펌웨어", "임베디드", "로보틱스", "자율주행", "device driver") ->
                "임베디드"
            HARDWARE_REGEX.containsMatchIn(titleLower) || containsAny(titleLower, "하드웨어", "반도체", "회로") ->
                "하드웨어"
            AI_ML_REGEX.containsMatchIn(text) || containsAny(text, "machine learning", "deep learning", "research scientist", "applied scientist", "머신러닝", "인공지능", "딥러닝", "모델링", "compiler") ->
                "AI"
            containsAny(text, "data engineer", "data scientist", "analytics", "data platform", "데이터", "분석") ->
                "데이터"
            containsAny(text, "frontend", "front-end", "web engineer", "react", "next.js", "ui engineer", "프론트엔드") ->
                "프론트엔드"
            MOBILE_REGEX.containsMatchIn(text) || containsAny(text, "mobile", "react native", "모바일", "안드로이드") ->
                "모바일"
            EMBEDDED_REGEX.containsMatchIn(text) || containsAny(text, "펌웨어", "임베디드", "로보틱스", "자율주행", "device driver") ->
                "임베디드"
            HARDWARE_REGEX.containsMatchIn(text) || containsAny(text, "하드웨어", "반도체", "회로") ->
                "하드웨어"
            INFRA_REGEX.containsMatchIn(text) || containsAny(text, "infra", "cloud", "kubernetes", "network", "site reliability", "platform engineer", "인프라", "클라우드", "데브옵스", "시스템 엔지니어") ->
                "인프라"
            containsAny(text, "security", "secops", "appsec", "infosec", "보안") ->
                "보안"
            QA_REGEX.containsMatchIn(text) || containsAny(text, "quality assurance", "test engineer", "테스트") ->
                "QA"
            BACKEND_REGEX.containsMatchIn(text) || containsAny(text, "server", "distributed", "database", "백엔드", "서버") ->
                "백엔드"
            else -> "기타"
        }
    }

    data class CareerInfo(
        val level: String,
        val label: String,
    )

    private val INTERN_REGEX = Regex("\\bintern(ship)?\\b", RegexOption.IGNORE_CASE)
    private val NEW_GRAD_REGEX = Regex("\\b(new\\s*grad|entry[\\s-]?level)\\b", RegexOption.IGNORE_CASE)
    private val EXPERIENCED_TITLE_REGEX = Regex("\\b(senior|sr\\.?|staff|principal|lead|director|manager)\\b", RegexOption.IGNORE_CASE)
    private val YEARS_RANGE_REGEX = Regex("(\\d{1,2})\\s*[~-]\\s*(\\d{1,2})\\s*년")
    private val YEARS_MIN_KO_REGEX = Regex("(\\d{1,2})\\s*년\\s*(이상|↑|\\+)")
    private val YEARS_MAX_KO_REGEX = Regex("(\\d{1,2})\\s*년\\s*이하")
    private val YEARS_MIN_EN_REGEX = Regex("(\\d{1,2})\\s*\\+\\s*years?", RegexOption.IGNORE_CASE)

    /**
     * 그리팅 구조화 경력 필드(`careerType`, `careerFrom`, `careerTo`)와 공고 제목 패턴을 조합해
     * 정규화된 경력 구분(`신입`, `경력`, `경력무관`, `인턴`)과 표시용 라벨(`경력 5년↑`, `경력 5~8년` 등)을 추출합니다.
     */
    fun extractCareerInfo(
        title: String,
        careerType: String? = null,
        careerFrom: Int? = null,
        careerTo: Int? = null,
    ): CareerInfo {
        val titleLower = title.lowercase()

        // 인턴은 제목에 명시된 경우 최우선 분류합니다.
        if (titleLower.contains("인턴") || INTERN_REGEX.containsMatchIn(titleLower)) {
            return CareerInfo(level = "인턴", label = "인턴")
        }

        // 그리팅 등 ATS에서 구조화된 경력 필드를 제공하는 경우 우선 활용합니다.
        when (careerType?.uppercase()?.trim()) {
            "NEW_COMER" -> return CareerInfo(level = "신입", label = "신입")
            "NOT_MATTER" -> return CareerInfo(level = "경력무관", label = "경력무관")
            "EXPERIENCED" -> {
                val label = when {
                    careerFrom != null && careerTo != null && careerTo > careerFrom ->
                        "경력 ${careerFrom}~${careerTo}년"
                    careerFrom != null && careerFrom > 0 ->
                        "경력 ${careerFrom}년↑"
                    else -> "경력"
                }
                return CareerInfo(level = "경력", label = label)
            }
        }

        if (titleLower.contains("경력무관") || titleLower.contains("경력 무관")) {
            return CareerInfo(level = "경력무관", label = "경력무관")
        }
        if (titleLower.contains("신입") || NEW_GRAD_REGEX.containsMatchIn(titleLower)) {
            return CareerInfo(level = "신입", label = "신입")
        }

        YEARS_RANGE_REGEX.find(title)?.let { m ->
            val from = m.groupValues[1].toIntOrNull()
            val to = m.groupValues[2].toIntOrNull()
            if (from != null && to != null && to > from) {
                return CareerInfo(level = "경력", label = "경력 ${from}~${to}년")
            }
        }
        YEARS_MIN_KO_REGEX.find(title)?.let { m ->
            val from = m.groupValues[1].toIntOrNull()
            if (from != null && from > 0) {
                return CareerInfo(level = "경력", label = "경력 ${from}년↑")
            }
        }
        YEARS_MAX_KO_REGEX.find(title)?.let { m ->
            val to = m.groupValues[1].toIntOrNull()
            if (to != null && to > 0) {
                return CareerInfo(level = "경력", label = "경력 ${to}년↓")
            }
        }
        YEARS_MIN_EN_REGEX.find(title)?.let { m ->
            val from = m.groupValues[1].toIntOrNull()
            if (from != null && from > 0) {
                return CareerInfo(level = "경력", label = "경력 ${from}년↑")
            }
        }

        if (titleLower.contains("경력") || titleLower.contains("시니어") || EXPERIENCED_TITLE_REGEX.containsMatchIn(titleLower)) {
            return CareerInfo(level = "경력", label = "경력")
        }

        return CareerInfo(level = "", label = "")
    }

    fun extractTechTags(title: String, department: String = "", snippet: String = ""): List<String> {
        val text = "$title $department $snippet"
        return TECH_RULES
            .filter { (_, regex) -> regex.containsMatchIn(text) }
            .map { (tag, _) -> tag }
            .take(4)
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean =
        keywords.any { text.contains(it) }
}
