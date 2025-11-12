package io.github.chatbot.infrastructure.embedding

import com.cohere.api.Cohere
import com.cohere.api.core.CohereApiException
import com.cohere.api.resources.v2.V2Client
import com.cohere.api.resources.v2.requests.V2EmbedRequest
import com.cohere.api.types.EmbedByTypeResponse
import com.cohere.api.types.EmbedByTypeResponseEmbeddings
import io.github.chatbot.infrastructure.config.CohereProperties
import io.github.chatbot.support.error.ErrorType
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Duration
import java.util.*

class CohereEmbeddingServiceTest {

    private lateinit var cohereClient: Cohere
    private lateinit var v2Client: V2Client
    private lateinit var cohereProperties: CohereProperties
    private lateinit var service: CohereEmbeddingService

    @BeforeEach
    fun setUp() {
        cohereClient = mockk()
        v2Client = mockk()
        cohereProperties = CohereProperties(
            apiKey = "test-api-key",
            baseUrl = "https://api.cohere.ai/v2",
            model = "embed-v4.0",
            inputType = "search_document",
            timeout = Duration.ofSeconds(30)
        )

        every { cohereClient.v2() } returns v2Client

        service = CohereEmbeddingService(cohereClient, cohereProperties)
    }

    @Test
    fun `단일 텍스트 임베딩 생성 성공`() {
        // Given
        val text = "안녕하세요"
        val mockVector = listOf(0.1, 0.2, 0.3)
        val mockEmbeddings = EmbedByTypeResponseEmbeddings.builder()
            .float_(Optional.of(listOf(mockVector)))
            .build()
        val mockResponse = EmbedByTypeResponse.builder()
            .id("test-id")
            .embeddings(mockEmbeddings)
            .build()

        every { v2Client.embed(any<V2EmbedRequest>()) } returns mockResponse

        // When
        val result = service.createEmbedding(text)

        // Then
        assertThat(result).isNotNull()
        assertThat(result.vector).isEqualTo(mockVector)
        assertThat(result.dimension).isEqualTo(3)

        verify(exactly = 1) { v2Client.embed(any<V2EmbedRequest>()) }
    }

    @Test
    fun `여러 텍스트 임베딩 일괄 생성 성공`() {
        // Given
        val texts = listOf("안녕하세요", "Hello", "Bonjour")
        val mockVectors = listOf(
            listOf(0.1, 0.2, 0.3),
            listOf(0.4, 0.5, 0.6),
            listOf(0.7, 0.8, 0.9)
        )
        val mockEmbeddings = EmbedByTypeResponseEmbeddings.builder()
            .float_(Optional.of(mockVectors))
            .build()
        val mockResponse = EmbedByTypeResponse.builder()
            .id("test-id")
            .embeddings(mockEmbeddings)
            .build()

        every { v2Client.embed(any<V2EmbedRequest>()) } returns mockResponse

        // When
        val results = service.createEmbeddings(texts)

        // Then
        assertThat(results).hasSize(3)
        results.forEachIndexed { index, embedding ->
            assertThat(embedding.vector).isEqualTo(mockVectors[index])
        }

        verify(exactly = 1) { v2Client.embed(any<V2EmbedRequest>()) }
    }

    @Test
    fun `빈 텍스트 리스트는 예외 발생`() {
        // When & Then
        assertThatThrownBy { service.createEmbeddings(emptyList()) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("임베딩할 텍스트가 비어있습니다")
    }

    @Test
    fun `공백 텍스트는 예외 발생`() {
        // When & Then
        assertThatThrownBy { service.createEmbeddings(listOf("  ", "")) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("빈 텍스트는 임베딩할 수 없습니다")
    }

    @Test
    fun `Cohere API가 빈 응답을 반환하면 예외 발생`() {
        // Given
        val mockEmbeddings = EmbedByTypeResponseEmbeddings.builder()
            .float_(Optional.empty())
            .build()
        val mockResponse = EmbedByTypeResponse.builder()
            .id("test-id")
            .embeddings(mockEmbeddings)
            .build()

        every { v2Client.embed(any<V2EmbedRequest>()) } returns mockResponse

        // When & Then
        assertThatThrownBy { service.createEmbedding("test") }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("Cohere API로부터 유효한 응답을 받지 못했습니다")
    }
}
