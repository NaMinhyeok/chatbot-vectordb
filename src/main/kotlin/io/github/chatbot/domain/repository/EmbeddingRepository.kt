package io.github.chatbot.domain.repository

import io.github.chatbot.domain.Embedding

interface EmbeddingRepository {

    fun createEmbedding(text: String): Embedding
    fun createEmbeddings(texts: List<String>): List<Embedding>
}
