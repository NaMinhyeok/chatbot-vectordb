package io.github.chatbot.benchmark.application

import io.github.chatbot.application.QnAService
import io.github.chatbot.benchmark.domain.BenchmarkReport
import io.github.chatbot.benchmark.domain.Difficulty
import io.github.chatbot.benchmark.domain.TestCase
import io.github.chatbot.benchmark.domain.TestResult
import io.github.chatbot.domain.QnAResult
import io.github.chatbot.infrastructure.config.QnAProperties
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.yaml.snakeyaml.Yaml
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Service
class BenchmarkService(
    private val qnaService: QnAService,
    private val qnaProperties: QnAProperties
) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val yaml = Yaml()

    fun runBenchmark(yamlFilePath: String = "benchmark/datasets/golden_queries.yml"): BenchmarkReport {
        logger.info("Starting benchmark with dataset: $yamlFilePath")

        // 1. YAML 파일 로드
        val testCases = loadTestCases(yamlFilePath)
        logger.info("Loaded ${testCases.size} test cases")

        // 2. 테스트 실행
        val results = testCases.mapIndexed { index, testCase ->
            logger.info("[${index + 1}/${testCases.size}] Testing: ${testCase.query}")

            // Rate limit 준수: Cohere Trial key는 분당 10회 제한 (7초마다 1개 실행)
            if (index > 0 && qnaProperties.useRerank) {
                Thread.sleep(7000)
                logger.debug("⏱️ Rate limit delay (7s)")
            }

            runSingleTest(testCase)
        }

        // 3. 리포트 생성
        val report = generateReport(results)

        // 4. 리포트 저장
        saveReport(report)

        logger.info("Benchmark completed: ${report.correctCases}/${report.totalCases} correct (${String.format("%.2f%%", report.accuracy * 100)})")

        return report
    }

    private fun loadTestCases(yamlFilePath: String): List<TestCase> {
        val file = File(yamlFilePath)
        val data = yaml.load<Map<String, Any>>(file.inputStream())

        val testCases = mutableListOf<TestCase>()

        // Positive cases
        @Suppress("UNCHECKED_CAST")
        val positiveRaw = data["test_cases"] as? List<Map<String, Any>> ?: emptyList()
        positiveRaw.forEach { item ->
            testCases.add(
                TestCase(
                    expectedQuestion = item["expected_question"] as? String,
                    query = item["query"] as String,
                    shouldFind = item["should_find"] as Boolean,
                    difficulty = Difficulty.valueOf(item["difficulty"] as String),
                    category = item["category"] as String
                )
            )
        }

        // Negative cases
        @Suppress("UNCHECKED_CAST")
        val negativeRaw = data["negative_cases"] as? List<Map<String, Any>> ?: emptyList()
        negativeRaw.forEach { item ->
            testCases.add(
                TestCase(
                    expectedQuestion = null,
                    query = item["query"] as String,
                    shouldFind = item["should_find"] as Boolean,
                    difficulty = Difficulty.EASY,  // Negative cases는 EASY로 분류
                    category = item["category"] as String
                )
            )
        }

        return testCases
    }

    private fun runSingleTest(testCase: TestCase): TestResult {
        val startTime = System.currentTimeMillis()

        val result = try {
            qnaService.findAnswer(testCase.query)
        } catch (e: Exception) {
            val errorDetail = when (e) {
                is io.github.chatbot.support.error.CoreException ->
                    "ErrorType: ${e.errorType}, Data: ${e.data}, Message: ${e.message}"
                else -> e.message ?: "Unknown error"
            }
            logger.error("Error testing query: ${testCase.query} - $errorDetail", e)
            return TestResult(
                query = testCase.query,
                expectedQuestion = testCase.expectedQuestion,
                actualQuestion = null,
                isCorrect = false,
                score = 0.0,
                difficulty = testCase.difficulty,
                latency = System.currentTimeMillis() - startTime
            )
        }

        val latency = System.currentTimeMillis() - startTime

        val (actualQuestion, score, isCorrect) = when (result) {
            is QnAResult.Found -> {
                val actual = result.qna.question
                val correct = if (testCase.shouldFind) {
                    actual == testCase.expectedQuestion
                } else {
                    false  // 찾으면 안되는데 찾음 (False Positive)
                }
                Triple(actual, result.score, correct)
            }
            is QnAResult.NotFound -> {
                val correct = !testCase.shouldFind  // 못 찾아야 정답
                val bestScore = result.suggestions.firstOrNull()?.score ?: 0.0
                Triple(null, bestScore, correct)
            }
        }

        val status = if (isCorrect) "✅" else "❌"
        logger.info("  $status ${testCase.difficulty} | Score: ${String.format("%.4f", score)} | ${latency}ms")

        return TestResult(
            query = testCase.query,
            expectedQuestion = testCase.expectedQuestion,
            actualQuestion = actualQuestion,
            isCorrect = isCorrect,
            score = score,
            difficulty = testCase.difficulty,
            latency = latency,
            rank = null  // TODO: 순위 계산 필요 시 구현
        )
    }

    private fun generateReport(results: List<TestResult>): BenchmarkReport {
        val total = results.size
        val correct = results.count { it.isCorrect }

        // True Positives, False Positives, False Negatives 계산
        val truePositives = results.count { it.isCorrect && it.actualQuestion != null }
        val falsePositives = results.filter { !it.isCorrect && it.actualQuestion != null }
        val falseNegatives = results.filter { !it.isCorrect && it.actualQuestion == null && it.expectedQuestion != null }

        val precision = if (truePositives + falsePositives.size > 0) {
            truePositives.toDouble() / (truePositives + falsePositives.size)
        } else 1.0

        val recall = if (truePositives + falseNegatives.size > 0) {
            truePositives.toDouble() / (truePositives + falseNegatives.size)
        } else 1.0

        // MRR 계산 (현재는 rank가 없으므로 0.0)
        val mrr = 0.0  // TODO: rank 구현 시 계산

        // 난이도별 정확도
        fun accuracyByDifficulty(difficulty: Difficulty): Double {
            val filtered = results.filter { it.difficulty == difficulty }
            return if (filtered.isEmpty()) 0.0
            else filtered.count { it.isCorrect }.toDouble() / filtered.size
        }

        val easyAccuracy = accuracyByDifficulty(Difficulty.EASY)
        val mediumAccuracy = accuracyByDifficulty(Difficulty.MEDIUM)
        val hardAccuracy = accuracyByDifficulty(Difficulty.HARD)

        // 레이턴시 통계
        val latencies = results.map { it.latency }
        val avgLatency = latencies.average()
        val maxLatency = latencies.maxOrNull() ?: 0L
        val minLatency = latencies.minOrNull() ?: 0L

        return BenchmarkReport(
            timestamp = LocalDateTime.now(),
            totalCases = total,
            correctCases = correct,
            accuracy = correct.toDouble() / total,
            precision = precision,
            recall = recall,
            mrr = mrr,
            easyAccuracy = easyAccuracy,
            mediumAccuracy = mediumAccuracy,
            hardAccuracy = hardAccuracy,
            avgLatency = avgLatency,
            maxLatency = maxLatency,
            minLatency = minLatency,
            falsePositives = falsePositives.map { it.query },
            falseNegatives = falseNegatives.map { it.query },
            detailedResults = results
        )
    }

    private fun saveReport(report: BenchmarkReport) {
        val reportsDir = File("benchmark/reports")
        if (!reportsDir.exists()) {
            reportsDir.mkdirs()
        }

        val timestamp = report.timestamp.format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"))
        val reportFile = File(reportsDir, "$timestamp.md")
        reportFile.writeText(report.toMarkdown())

        // latest.md 심볼릭 링크 (또는 복사)
        val latestFile = File(reportsDir, "latest.md")
        latestFile.writeText(report.toMarkdown())

        logger.info("Report saved: ${reportFile.absolutePath}")
    }
}
