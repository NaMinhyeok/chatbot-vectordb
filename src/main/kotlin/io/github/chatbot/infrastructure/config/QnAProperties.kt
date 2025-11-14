package io.github.chatbot.infrastructure.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "qna")
data class QnAProperties(
    val similarityThreshold: Double = 0.75,
    val useRerank: Boolean = true,
    val rerankTopN: Int = 3,
    val domainContext: String = "Perso.ai",
    val autoInjectContext: Boolean = true,
    val domainKeywords: List<String>
)
