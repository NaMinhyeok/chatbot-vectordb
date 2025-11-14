package io.github.chatbot.infrastructure.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties(prefix = "cohere")
data class CohereProperties(
    val apiKey: String,
    val baseUrl: String = "https://api.cohere.ai/v2",
    val model: String = "embed-v4.0",
    val dimension: Int = 1024,
    val inputType: String = "search_query",
    val rerankModel: String = "rerank-multilingual-v3.0",
    val timeout: Duration = Duration.ofSeconds(30)
)
