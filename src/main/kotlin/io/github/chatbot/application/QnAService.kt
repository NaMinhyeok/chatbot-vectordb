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
        logger.info("Original question: \"$question\"")

        val queryForEmbedding = injectContextIfNeeded(question)
        val embedding = embeddingRepository.createEmbedding(queryForEmbedding)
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

        // 3. Rerank (옵션)
        val finalResults = if (qnaProperties.useRerank && candidates.size > 1) {
            logger.info("Applying Cohere Rerank...")
            val documents = candidates.map { it.metadata["answer"] ?: "" }
            val rerankResults = embeddingRepository.rerank(question, documents, qnaProperties.rerankTopN)

            logger.info("Rerank completed (top-${qnaProperties.rerankTopN}):")
            rerankResults.forEachIndexed { index, rerank ->
                val original = candidates[rerank.index]
                logger.info(
                    "  [${index + 1}] relevance=${
                        String.format(
                            "%.4f",
                            rerank.relevanceScore
                        )
                    } (original_rank=${rerank.index + 1}) | question=\"${original.metadata["question"]}\""
                )
            }

            // Rerank 결과로 재정렬
            rerankResults.map { rerank ->
                candidates[rerank.index].withScore(rerank.relevanceScore)
            }
        } else {
            logger.info("Rerank disabled or only 1 candidate")
            candidates
        }

        // 4. 임계값 체크
        val bestMatch = finalResults.first()
        val threshold = qnaProperties.similarityThreshold

        return if (bestMatch.score >= threshold) {
            logger.info("✅ Answer found! (score=${String.format("%.4f", bestMatch.score)} >= threshold=$threshold)")
            logger.info("  Selected: \"${bestMatch.metadata["question"]}\"")
            logger.info("=".repeat(80))
            QnAResult.Found(QnA.from(bestMatch))
        } else {
            logger.warn(
                "⚠️ Low confidence (best_score=${
                    String.format(
                        "%.4f",
                        bestMatch.score
                    )
                } < threshold=$threshold)"
            )
            logger.info("  Returning suggestions instead")
            val suggestions = finalResults.map { doc ->
                QnASuggestion(
                    question = doc.metadata["question"] ?: "",
                    score = doc.score
                )
            }
            logger.info("=".repeat(80))
            QnAResult.NotFound(suggestions)
        }
    }

    private fun injectContextIfNeeded(question: String): String {
        return if (qnaProperties.autoInjectContext && !containsAnyDomainKeyword(question)) {
            "${qnaProperties.domainContext} $question".also {
                logger.info("Context injected: \"$it\"")
            }
        } else {
            question.also {
                logger.info("No context injection (domain keyword found or disabled)")
            }
        }
    }

    private fun containsAnyDomainKeyword(text: String): Boolean {
        return qnaProperties.domainKeywords.any { keyword ->
            text.contains(keyword, ignoreCase = true)
        }
    }
}
