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
        "대한민국",
        "한국",
    )

    private val NON_ENGINEERING_EXCLUSIONS = listOf(
        "account executive",
        "sales",
        "recruiter",
        "recruiting",
        "talent acquisition",
        "people partner",
        "human resources",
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
        "business development",
        "operations manager",
        "office manager",
        "executive assistant",
        "procurement",
        "compliance",
        "program management",
        "program manager",
        "pmo",
        "영업",
        "마케팅",
        "인사",
        "채용담당",
        "법무",
        "재무",
        "회계",
        "세무",
        "홍보",
        "총무",
        "비서",
        "고객상담",
        "구매",
        "리스크 운영",
        "컴플라이언스",
        "준법",
    )

    private val ENGINEERING_KEYWORDS = listOf(
        "engineer",
        "developer",
        "software",
        "backend",
        "back-end",
        "frontend",
        "front-end",
        "fullstack",
        "full-stack",
        "swe",
        "sre",
        "devops",
        "devsecops",
        "infrastructure",
        "platform",
        "cloud",
        "data ",
        "machine learning",
        "deep learning",
        "ai ",
        " ai",
        "llm",
        "ml ",
        " ml",
        "research scientist",
        "applied scientist",
        "ios",
        "android",
        "mobile",
        "security",
        "qa",
        "quality assurance",
        "sdet",
        "test automation",
        "embedded",
        "firmware",
        "compiler",
        "kernel",
        "gpu",
        "cuda",
        "silicon",
        "hardware",
        "rtl",
        "asic",
        "fpga",
        "network",
        "database",
        "dba",
        "architect",
        "solutions architect",
        "forward deployed",
        "개발",
        "엔지니어",
        "백엔드",
        "프론트엔드",
        "풀스택",
        "서버",
        "데이터",
        "인프라",
        "클라우드",
        "보안",
        "모바일",
        "안드로이드",
        "플랫폼",
        "머신러닝",
        "인공지능",
        "시스템",
        "아키텍트",
        "테크리드",
        "프로그래머",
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
        val combined = "$title $department".lowercase()

        // 명확한 엔지니어링 키워드가 제목에 있으면 우선 허용 (예: "Sales Engineer"는 제외하지 않도록 주의)
        val hasTitleEng = ENGINEERING_KEYWORDS.any { titleLower.contains(it) }
        val isExcludedTitle = NON_ENGINEERING_EXCLUSIONS.any { titleLower.contains(it) }
        if (isExcludedTitle && !titleLower.contains("engineer") && !titleLower.contains("개발")) {
            return false
        }
        if (hasTitleEng) return true

        val isExcludedDept = NON_ENGINEERING_EXCLUSIONS.any { department.lowercase().contains(it) }
        if (isExcludedDept) return false

        return ENGINEERING_KEYWORDS.any { combined.contains(it) }
    }

    private val AI_ML_REGEX = Regex("\\b(ai|ml|llm|nlp|npu|cuda|pytorch)\\b", RegexOption.IGNORE_CASE)
    private val INFRA_REGEX = Regex("\\b(sre|devops|devsecops)\\b", RegexOption.IGNORE_CASE)
    private val MOBILE_REGEX = Regex("\\b(ios|android|flutter)\\b", RegexOption.IGNORE_CASE)
    private val QA_REGEX = Regex("\\b(qa|sdet)\\b", RegexOption.IGNORE_CASE)
    private val BACKEND_REGEX = Regex("\\b(backend|back-end|dba)\\b", RegexOption.IGNORE_CASE)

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
            AI_ML_REGEX.containsMatchIn(text) || containsAny(text, "machine learning", "deep learning", "research scientist", "applied scientist", "머신러닝", "인공지능", "딥러닝", "모델링", "compiler") ->
                "AI·ML"
            containsAny(text, "data engineer", "data scientist", "analytics", "data platform", "데이터", "분석") ->
                "데이터"
            containsAny(text, "frontend", "front-end", "web engineer", "react", "next.js", "ui engineer", "프론트엔드") ->
                "프론트엔드"
            MOBILE_REGEX.containsMatchIn(text) || containsAny(text, "mobile", "react native", "모바일", "안드로이드") ->
                "모바일"
            INFRA_REGEX.containsMatchIn(text) || containsAny(text, "infra", "cloud", "kubernetes", "network", "site reliability", "platform engineer", "인프라", "클라우드", "데브옵스", "시스템 엔지니어") ->
                "인프라·DevOps"
            containsAny(text, "security", "secops", "appsec", "infosec", "보안") ->
                "보안"
            QA_REGEX.containsMatchIn(text) || containsAny(text, "quality assurance", "test engineer", "테스트") ->
                "QA"
            BACKEND_REGEX.containsMatchIn(text) || containsAny(text, "server", "distributed", "database", "백엔드", "서버") ->
                "백엔드"
            else -> "엔지니어링"
        }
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
