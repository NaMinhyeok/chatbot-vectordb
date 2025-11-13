package io.github.chatbot.api.controller.chatbot

import io.github.chatbot.application.QnAService
import io.github.chatbot.support.response.ApiResponse
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/chatbot/qna")
class QnAController(
    private val qnaService: QnAService
) {

    @PostMapping("/v1")
    fun getAnswer(
        @RequestBody request: QuestionRequest
    ): ApiResponse<AnswerResponse> {
        val qna = qnaService.findAnswer(request.question)
        return ApiResponse.success(AnswerResponse(qna.answer))
    }
}

data class QuestionRequest(
    val question: String
)

data class AnswerResponse(
    val answer: String
)