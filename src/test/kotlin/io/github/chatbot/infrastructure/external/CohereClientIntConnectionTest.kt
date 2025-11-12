package io.github.chatbot.infrastructure.external

import com.cohere.api.Cohere
import com.cohere.api.resources.v2.requests.V2EmbedRequest
import com.cohere.api.types.EmbedInputType
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.TestConstructor

@SpringBootTest
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@Disabled("실제 API 호출이 필요하므로 수동으로만 실행")
class CohereClientIntConnectionTest(
    private val cohereClient: Cohere
) {

    @Test
    fun `Cohere 임베딩 생성 테스트`() {
        // Given
        val texts = listOf("안녕하세요", "Hello, World!")

        // When
        val response = cohereClient.v2().embed(
            V2EmbedRequest.builder()
                .model("embed-v4.0")
                .inputType(EmbedInputType.SEARCH_DOCUMENT)
                .texts(texts)
                .build()
        )

        // Then
        println("=== Cohere 임베딩 생성 테스트 ===")
        println("Response ID: ${response.id}")

        assertThat(response).isNotNull()
        assertThat(response.id).isNotNull()
        assertThat(response.embeddings).isNotNull()

        val embeddings = response.embeddings.float.orElse(null)
        assertThat(embeddings)
            .isNotNull()
            .hasSize(texts.size)

        embeddings.forEachIndexed { index, embedding ->
            assertThat(embedding).isNotEmpty()
            println("Text ${index + 1} '${texts[index]}': 차원 ${embedding.size}")
        }
        println()
    }

    @Test
    fun `단일 텍스트 임베딩 생성 테스트`() {
        // Given
        val text = "챗봇 벡터 데이터베이스 테스트"

        // When
        val response = cohereClient.v2().embed(
            V2EmbedRequest.builder()
                .model("embed-v4.0")
                .inputType(EmbedInputType.SEARCH_DOCUMENT)
                .texts(listOf(text))
                .build()
        )

        // Then
        println("=== 단일 텍스트 임베딩 테스트 ===")
        println("Input: $text")

        assertThat(response).isNotNull()

        val embeddings = response.embeddings.float.orElse(null)
        assertThat(embeddings)
            .isNotNull()
            .hasSize(1)

        val embedding = embeddings.first()
        assertThat(embedding).isNotEmpty()
        println("Embedding 차원: ${embedding.size}")
        println("First 5 values: ${embedding.take(5)}")
        println()
    }
}
