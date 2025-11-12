package io.github.chatbot.infrastructure.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties(prefix = "pinecone")
data class PineconeProperties(
    val apiKey: String,
    val indexHost: String,
    val indexName: String = "chatbot-qa",
    val dimension: Int = 1024,
    val topK: Int = 3,
    val timeout: Duration = Duration.ofSeconds(30)
)
