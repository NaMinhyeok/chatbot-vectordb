package io.github.chatbot.web

import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.GetMapping

@Controller
class ChatbotViewController {

    @GetMapping("/")
    fun chatbot(): String {
        return "chatbot"
    }
}
