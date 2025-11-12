package io.github.chatbot.application

import io.github.chatbot.domain.QnA
import io.github.chatbot.domain.repository.EmbeddingRepository
import io.github.chatbot.domain.repository.VectorRepository
import io.github.chatbot.infrastructure.config.PineconeProperties
import org.springframework.stereotype.Service

@Service
class QnAService(
    private val embeddingRepository: EmbeddingRepository,
    private val vectorRepository: VectorRepository,
    private val pineconeProperties: PineconeProperties
) {

    fun findAnswer(question: String): QnA {
        val embedding = embeddingRepository.createEmbedding(question)

        val results = vectorRepository.search(embedding.vector, pineconeProperties.topK)

        require(results.isNotEmpty()) { "관련된 답변을 찾을 수 없습니다" }

        val mostSimilar = results.first()
        return QnA.from(mostSimilar)
    }
}
