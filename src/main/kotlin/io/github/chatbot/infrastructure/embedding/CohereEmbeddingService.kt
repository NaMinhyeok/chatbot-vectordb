package io.github.chatbot.infrastructure.embedding

import com.cohere.api.Cohere
import com.cohere.api.resources.v2.requests.V2EmbedRequest
import com.cohere.api.types.EmbedInputType
import io.github.chatbot.domain.Embedding
import io.github.chatbot.domain.repository.EmbeddingRepository
import io.github.chatbot.infrastructure.config.CohereProperties
import org.springframework.stereotype.Service

@Service
class CohereEmbeddingService(
    private val cohereClient: Cohere,
    private val cohereProperties: CohereProperties
) : EmbeddingRepository {

    override fun createEmbedding(text: String): Embedding {
        val vectors = requestEmbeddingVectors(listOf(text))
        return Embedding.from(vectors.first())
    }

    override fun createEmbeddings(texts: List<String>): List<Embedding> {
        require(texts.isNotEmpty()) { "임베딩할 텍스트가 비어있습니다" }
        require(texts.all { it.isNotBlank() }) { "빈 텍스트는 임베딩할 수 없습니다" }

        val vectors = requestEmbeddingVectors(texts)
        return vectors.map { Embedding.from(it) }
    }

    private fun requestEmbeddingVectors(texts: List<String>): List<List<Double>> {
        return cohereClient.v2().embed(
            V2EmbedRequest.builder()
                .model(cohereProperties.model)
                .inputType(EmbedInputType.SEARCH_DOCUMENT)
                .texts(texts)
                .build()
        ).let {
            it.embeddings.float.orElseThrow {
                IllegalStateException("Cohere API로부터 임베딩을 받지 못했습니다")
            }
        }
    }
}
