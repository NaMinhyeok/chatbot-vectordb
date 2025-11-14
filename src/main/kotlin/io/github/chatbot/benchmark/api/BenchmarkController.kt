package io.github.chatbot.benchmark.api

import io.github.chatbot.benchmark.application.BenchmarkService
import io.github.chatbot.support.response.ApiResponse
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/benchmark")
class BenchmarkController(
    private val benchmarkService: BenchmarkService
) {

    @PostMapping("/run")
    fun runBenchmark(): ApiResponse<BenchmarkSummary> {
        val report = benchmarkService.runBenchmark()

        val summary = BenchmarkSummary(
            timestamp = report.timestamp.toString(),
            totalCases = report.totalCases,
            correctCases = report.correctCases,
            accuracy = String.format("%.2f%%", report.accuracy * 100),
            precision = String.format("%.2f%%", report.precision * 100),
            recall = String.format("%.2f%%", report.recall * 100),
            mrr = String.format("%.4f", report.mrr),
            easyAccuracy = String.format("%.2f%%", report.easyAccuracy * 100),
            mediumAccuracy = String.format("%.2f%%", report.mediumAccuracy * 100),
            hardAccuracy = String.format("%.2f%%", report.hardAccuracy * 100),
            avgLatency = String.format("%.0fms", report.avgLatency),
            falsePositiveCount = report.falsePositives.size,
            falseNegativeCount = report.falseNegatives.size,
            reportPath = "benchmark/reports/latest.md"
        )

        return ApiResponse.success(summary)
    }
}

data class BenchmarkSummary(
    val timestamp: String,
    val totalCases: Int,
    val correctCases: Int,
    val accuracy: String,
    val precision: String,
    val recall: String,
    val mrr: String,
    val easyAccuracy: String,
    val mediumAccuracy: String,
    val hardAccuracy: String,
    val avgLatency: String,
    val falsePositiveCount: Int,
    val falseNegativeCount: Int,
    val reportPath: String
)
