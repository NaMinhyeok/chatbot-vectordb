package io.github.chatbot.api.controller.chatbot

import io.github.chatbot.application.QnAService
import io.github.chatbot.support.response.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1/chatbot/qna")
class QnAController(
    private val qnaService: QnAService
) {

    @GetMapping
    fun getAnswer(
        @RequestParam query: String,
    ): ApiResponse<AnswerResponse> {
        val qna = qnaService.findAnswer(query)
        return ApiResponse.success(AnswerResponse(qna.answer))
    }
}

data class AnswerResponse(
    val answer: String
)