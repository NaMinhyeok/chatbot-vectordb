package io.github.chatbot.domain.repository

import io.github.chatbot.domain.VectorDocument

interface VectorRepository {

    fun upsert(documents: List<VectorDocument>)

    fun search(queryVector: List<Double>, topK: Int): List<VectorDocument>

    fun deleteAll()
}
