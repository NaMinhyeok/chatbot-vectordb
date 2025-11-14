package io.github.chatbot.benchmark.domain

data class TestResult(
    val query: String,
    val expectedQuestion: String?,   // 기대했던 질문
    val actualQuestion: String?,     // 실제로 찾은 질문
    val isCorrect: Boolean,
    val score: Double,
    val difficulty: Difficulty,
    val latency: Long,               // ms
    val rank: Int? = null            // 정답이 몇 등인지 (MRR 계산용)
)
