package io.github.chatbot.infrastructure.vector

import io.github.chatbot.domain.VectorDocument
import io.github.chatbot.domain.repository.VectorRepository
import io.github.chatbot.infrastructure.config.PineconeProperties
import io.github.chatbot.infrastructure.support.error.ExternalPineconeException
import io.github.chatbot.support.error.ErrorType
import io.pinecone.clients.Index
import io.pinecone.clients.Pinecone
import io.pinecone.exceptions.PineconeException
import io.pinecone.unsigned_indices_model.VectorWithUnsignedIndices
import org.springframework.stereotype.Service

@Service
class PineconeVectorService(
    private val pineconeClient: Pinecone,
    private val pineconeProperties: PineconeProperties
) : VectorRepository {

    private val index: Index = pineconeClient.getIndexConnection(pineconeProperties.indexHost)

    override fun upsert(documents: List<VectorDocument>) {
        require(documents.isNotEmpty()) { "문서 리스트가 비어있습니다" }

        try {
            val vectors = documents.map { doc ->
                VectorWithUnsignedIndices(
                    doc.id,
                    doc.vector.map { it.toFloat() },
                )
            }

            index.upsert(vectors, pineconeProperties.indexName)
        } catch (e: Exception) {
            throw ExternalPineconeException(ErrorType.PINECONE_API_ERROR, e.message, e)
        }
    }

    override fun search(queryVector: List<Double>, topK: Int): List<VectorDocument> {
        require(queryVector.isNotEmpty()) { "쿼리 벡터가 비어있습니다" }
        require(topK > 0) { "topK는 0보다 커야 합니다" }

        try {
            val results = index.query(
                topK,
                queryVector.map { it.toFloat() },
                null,
                null,
                null,
                pineconeProperties.indexName,
                null,
                false,
                false
            )

            return results.matchesList.map { match ->
                VectorDocument(
                    id = match.id,
                    vector = match.valuesList.map { it.toDouble() },
                    metadata = mapOf()
                )
            }
        } catch (e: PineconeException) {
            throw ExternalPineconeException(ErrorType.PINECONE_API_ERROR, e.message, e)
        }
    }
}
