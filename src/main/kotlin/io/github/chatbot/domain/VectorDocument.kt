package io.github.chatbot.domain

data class VectorDocument(
    val id: String,
    val vector: List<Double>,
    val metadata: Map<String, String> = emptyMap()
) {
    init {
        require(id.isNotBlank()) { "ID는 비어있을 수 없습니다" }
        require(vector.isNotEmpty()) { "벡터는 비어있을 수 없습니다" }
    }

    companion object {
        fun from(id: String, embedding: Embedding, metadata: Map<String, String> = emptyMap()): VectorDocument {
            return VectorDocument(id, embedding.vector, metadata)
        }
    }
}
