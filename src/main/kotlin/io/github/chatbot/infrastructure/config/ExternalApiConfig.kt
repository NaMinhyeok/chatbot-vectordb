package io.github.chatbot.infrastructure.config

import com.cohere.api.Cohere
import io.pinecone.clients.Pinecone
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class ExternalApiConfig {

    @Bean
    fun cohereClient(cohereProperties: CohereProperties): Cohere {
        return Cohere.builder()
            .token(cohereProperties.apiKey)
            .build()
    }

    @Bean
    fun pineconeClient(pineconeProperties: PineconeProperties): Pinecone {
        return Pinecone.Builder(pineconeProperties.apiKey).build()
    }
}
