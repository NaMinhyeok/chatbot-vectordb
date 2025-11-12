package io.github.chatbot.domain

data class Embedding(
    val vector: List<Double>
) {
    init {
        require(vector.isNotEmpty()) { "임베딩 벡터는 비어있을 수 없습니다" }
    }

    val dimension: Int
        get() = vector.size

    companion object {
        fun from(vector: List<Double>): Embedding {
            return Embedding(vector)
        }
    }
}
