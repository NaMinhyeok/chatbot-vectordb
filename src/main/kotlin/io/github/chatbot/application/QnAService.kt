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
        logger.info("Embedding created (dimension: ${embedding.vector.size})")

        // 2. 벡터 검색 (Top-K)
        val candidates = vectorRepository.search(embedding.vector, pineconeProperties.topK)
        require(candidates.isNotEmpty()) { "검색 결과가 없습니다" }

        logger.info("Vector search completed (found: ${candidates.size} candidates)")
        candidates.forEachIndexed { index, doc ->
            logger.info(
                "  [${index + 1}] score=${
                    String.format(
                        "%.4f",
                        doc.score
                    )
                } | question=\"${doc.metadata["question"]}\""
            )
        }

        val threshold = qnaProperties.similarityThreshold
        if (candidates.first().score < threshold) {
            return QnAResult.NotFound(candidates.map { QnASuggestion(it.metadata["question"] ?: "", it.score) }
            )
        } else {
            return QnAResult.Found(
                QnA(
                    question = candidates.first().metadata["question"] ?: "",
                    answer = candidates.first().metadata["answer"] ?: ""
                ),
                candidates.first().score
            )
        }
    }
}
