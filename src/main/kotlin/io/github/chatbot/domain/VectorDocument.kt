package io.github.chatbot.domain

data class VectorDocument(
    val id: String,
    val vector: List<Double>,
    val metadata: Map<String, String> = emptyMap(),
    val score: Double = 0.0
) {
    init {
        require(id.isNotBlank()) { "ID는 비어있을 수 없습니다" }
        require(vector.isNotEmpty()) { "벡터는 비어있을 수 없습니다" }
    }

    fun withScore(newScore: Double): VectorDocument {
        return copy(score = newScore)
    }

    companion object {
        fun from(id: String, embedding: Embedding, metadata: Map<String, String> = emptyMap()): VectorDocument {
            return VectorDocument(id, embedding.vector, metadata, 0.0)
        }
    }
}
