package io.github.chatbot.benchmark.domain

data class TestCase(
    val expectedQuestion: String?,  // 기대하는 질문 텍스트 (null이면 NotFound 기대)
    val query: String,              // 테스트 쿼리
    val shouldFind: Boolean,        // 답변을 찾아야 하는가?
    val difficulty: Difficulty,
    val category: String            // "service_overview", "features", etc.
)

enum class Difficulty {
    EASY,      // 정확한 매칭 또는 도메인명만 생략
    MEDIUM,    // 구어체, 간단한 의역
    HARD,      // 심한 의역, 문맥 기반
    VERY_HARD  // 거의 다른 표현
}
