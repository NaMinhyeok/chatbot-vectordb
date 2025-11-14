package io.github.chatbot.infrastructure.embedding

import com.cohere.api.Cohere
import com.cohere.api.core.CohereApiException
import com.cohere.api.resources.v2.requests.V2EmbedRequest
import com.cohere.api.resources.v2.requests.V2RerankRequest
import com.cohere.api.types.EmbedInputType
import io.github.chatbot.domain.Embedding
import io.github.chatbot.domain.RerankResult
import io.github.chatbot.domain.repository.EmbeddingRepository
import io.github.chatbot.infrastructure.config.CohereProperties
import io.github.chatbot.infrastructure.support.error.CohereException
import io.github.chatbot.support.error.CoreException
import io.github.chatbot.support.error.ErrorType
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

    override fun rerank(query: String, documents: List<String>, topN: Int): List<RerankResult> {
        require(query.isNotBlank()) { "쿼리가 비어있습니다" }
        require(documents.isNotEmpty()) { "문서 리스트가 비어있습니다" }
        require(topN > 0) { "topN은 0보다 커야 합니다" }

        // 빈 문자열 검증
        require(documents.all { it.isNotBlank() }) { "문서에 빈 문자열이 포함되어 있습니다" }

        try {
            val response = cohereClient.v2().rerank(
                V2RerankRequest.builder()
                    .model(cohereProperties.rerankModel)
                    .query(query)
                    .documents(documents)
                    .topN(topN)
                    .build()
            )

            return response.results.map { result ->
                RerankResult(
                    index = result.index,
                    relevanceScore = result.relevanceScore.toDouble()
                )
            }
        } catch (e: CoreException) {
            throw e
        } catch (e: CohereApiException) {
            val errorMessage = "Cohere Rerank API 오류 (status: ${e.statusCode()}, body: ${e.body()})"
            throw CohereException(ErrorType.COHERE_API_ERROR, errorMessage, e.statusCode())
        } catch (e: Exception) {
            throw CohereException(ErrorType.COHERE_API_ERROR, "Rerank 실패: ${e.message}", 500)
        }
    }

    private fun requestEmbeddingVectors(texts: List<String>): List<List<Double>> {
        try {
            return cohereClient.v2().embed(
                V2EmbedRequest.builder()
                    .model(cohereProperties.model)
                    .inputType(EmbedInputType.SEARCH_QUERY)
                    .texts(texts)
                    .outputDimension(cohereProperties.dimension)
                    .build()
            ).let {
                it.embeddings.float.orElseThrow {
                    IllegalStateException("Cohere API로부터 유효한 응답을 받지 못했습니다.")
                }
            }

        } catch (e: CoreException) {
            throw e
        } catch (e: CohereApiException) {
            throw CohereException(ErrorType.COHERE_API_ERROR, e.body(), e.statusCode())
        }
    }
}
