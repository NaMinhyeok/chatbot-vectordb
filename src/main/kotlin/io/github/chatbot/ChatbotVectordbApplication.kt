package io.github.chatbot

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class ChatbotVectordbApplication

fun main(args: Array<String>) {
    runApplication<ChatbotVectordbApplication>(*args)
}
