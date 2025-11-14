package io.github.chatbot.benchmark.domain

import java.time.LocalDateTime

data class BenchmarkReport(
    val timestamp: LocalDateTime = LocalDateTime.now(),
    val totalCases: Int,
    val correctCases: Int,

    // 기본 메트릭
    val accuracy: Double,
    val precision: Double,
    val recall: Double,

    // IR 메트릭
    val mrr: Double,                    // Mean Reciprocal Rank

    // 난이도별 정확도
    val easyAccuracy: Double,
    val mediumAccuracy: Double,
    val hardAccuracy: Double,

    // 성능
    val avgLatency: Double,             // ms
    val maxLatency: Long,
    val minLatency: Long,

    // 에러 분석
    val falsePositives: List<String>,   // 잘못 찾은 경우
    val falseNegatives: List<String>,   // 못 찾은 경우

    // 상세 결과
    val detailedResults: List<TestResult>
) {
    fun toMarkdown(): String {
        return """
# 🎯 RAG Benchmark Report

**Date**: $timestamp
**Total Cases**: $totalCases
**Correct**: $correctCases

## 📊 Overall Metrics

| Metric | Value |
|--------|-------|
| Accuracy | ${String.format("%.2f%%", accuracy * 100)} |
| Precision | ${String.format("%.2f%%", precision * 100)} |
| Recall | ${String.format("%.2f%%", recall * 100)} |
| MRR | ${String.format("%.4f", mrr)} |
| Avg Latency | ${String.format("%.0f", avgLatency)}ms |

## 📈 Difficulty Breakdown

| Difficulty | Accuracy |
|------------|----------|
| Easy | ${String.format("%.2f%%", easyAccuracy * 100)} |
| Medium | ${String.format("%.2f%%", mediumAccuracy * 100)} |
| Hard | ${String.format("%.2f%%", hardAccuracy * 100)} |

## ❌ Failed Cases

### False Positives (${falsePositives.size})
${falsePositives.joinToString("\n") { "- $it" }}

### False Negatives (${falseNegatives.size})
${falseNegatives.joinToString("\n") { "- $it" }}

## 📋 Detailed Results

${detailedResults.joinToString("\n") { result ->
    val status = if (result.isCorrect) "✅" else "❌"
    val expected = result.expectedQuestion ?: "NotFound"
    val actual = result.actualQuestion ?: "NotFound"
    "$status [${result.difficulty}] ${result.query}\n   Expected: \"$expected\" | Actual: \"$actual\" | Score: ${String.format("%.4f", result.score)} | ${result.latency}ms"
}}
        """.trimIndent()
    }
}
