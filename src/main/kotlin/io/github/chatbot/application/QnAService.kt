package io.github.chatbot.application

import io.github.chatbot.domain.QnA
import io.github.chatbot.domain.QnAResult
import io.github.chatbot.domain.QnASuggestion
import io.github.chatbot.domain.repository.EmbeddingRepository
import io.github.chatbot.domain.repository.VectorRepository
import io.github.chatbot.infrastructure.config.PineconeProperties
import io.github.chatbot.infrastructure.config.QnAProperties
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class QnAService(
    private val embeddingRepository: EmbeddingRepository,
    private val vectorRepository: VectorRepository,
    private val pineconeProperties: PineconeProperties,
    private val qnaProperties: QnAProperties
) {

    private val logger = LoggerFactory.getLogger(javaClass)

    fun findAnswer(question: String): QnAResult {
        val embedding = embeddingRepository.createEmbedding(question)
        val results = vectorRepository.search(embedding.vector, pineconeProperties.topK)

        require(results.isNotEmpty()) { "검색 결과가 없습니다" }

        results.forEachIndexed { index, result ->
            logger.info(
                """
                Search Result #${index + 1}:
                  Question: "$question"
                  Match: "${result.metadata["question"]}"
                  Score: ${result.score}
                """.trimIndent()
            )
        }

        val bestMatch = results.first()
        val threshold = qnaProperties.similarityThreshold

        return if (bestMatch.score >= threshold) {
            logger.info("Answer found (score: ${bestMatch.score} >= threshold: $threshold)")
            QnAResult.Found(QnA.from(bestMatch))
        } else {
            logger.info("No confident answer (best score: ${bestMatch.score} < threshold: $threshold)")
            val suggestions = results.map { result ->
                QnASuggestion(
                    question = result.metadata["question"] ?: "",
                    score = result.score
                )
            }
            QnAResult.NotFound(suggestions)
        }
    }
}
