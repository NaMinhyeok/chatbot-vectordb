package io.github.chatbot.domain.repository

import io.github.chatbot.domain.Embedding
import io.github.chatbot.domain.RerankResult

interface EmbeddingRepository {

    fun createEmbedding(text: String): Embedding
    fun createEmbeddings(texts: List<String>): List<Embedding>
    fun rerank(query: String, documents: List<String>, topN: Int): List<RerankResult>
}
