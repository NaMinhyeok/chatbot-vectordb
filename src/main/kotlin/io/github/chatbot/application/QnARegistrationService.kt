package io.github.chatbot.application

import io.github.chatbot.domain.QnA
import io.github.chatbot.domain.VectorDocument
import io.github.chatbot.domain.repository.EmbeddingRepository
import io.github.chatbot.domain.repository.VectorRepository
import org.springframework.stereotype.Service
import java.util.*

@Service
class QnARegistrationService(
    private val embeddingRepository: EmbeddingRepository,
    private val vectorRepository: VectorRepository
) {

    fun register(qna: QnA): String {
        val combinedText = "${qna.question}\n${qna.answer}"
        val embedding = embeddingRepository.createEmbedding(combinedText)

        val documentId = "qna-${UUID.randomUUID()}"
        val vectorDocument = VectorDocument(
            id = documentId,
            vector = embedding.vector,
            metadata = mapOf(
                "question" to qna.question,
                "answer" to qna.answer
            )
        )

        vectorRepository.upsert(listOf(vectorDocument))

        return documentId
    }

}
