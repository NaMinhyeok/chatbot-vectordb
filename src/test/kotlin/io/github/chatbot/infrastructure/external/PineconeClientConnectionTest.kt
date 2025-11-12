package io.github.chatbot.infrastructure.external

import io.pinecone.clients.Pinecone
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.TestConstructor

@SpringBootTest
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@Disabled("실제 API 호출이 필요하므로 수동으로만 실행")
class PineconeClientConnectionTest(
    private val pineconeClient: Pinecone
) {

    @Test
    fun `Pinecone 인덱스 목록 조회 테스트`() {
        // When
        val indexes = pineconeClient.listIndexes()

        // Then
        println("=== Pinecone 인덱스 목록 ===")
        assertThat(indexes).isNotNull()
        assertThat(indexes.indexes).isNotNull()

        if (indexes.indexes?.isEmpty() == true) {
            println("인덱스가 없습니다")
        } else {
            indexes.indexes?.forEach { index ->
                assertThat(index.name).isNotNull()
                assertThat(index.host).isNotNull()

                println("Index name: ${index.name}")
                println("Dimension: ${index.dimension}")
                println("Metric: ${index.metric}")
                println("Host: ${index.host}")
                println("Status: ${index.status}")
                println()
            }
        }
    }

    @Test
    fun `Pinecone 연결 테스트`() {
        // When
        val indexes = pineconeClient.listIndexes()

        // Then
        assertThat(indexes).isNotNull()
        assertThat(indexes.indexes).isNotNull()

        println("✅ Pinecone 연결 성공")
        println("인덱스 개수: ${indexes.indexes?.size ?: 0}")
    }
}
