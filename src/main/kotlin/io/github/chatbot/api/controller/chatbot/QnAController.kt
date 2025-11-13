package io.github.chatbot.api.controller.chatbot

import io.github.chatbot.application.QnAService
import io.github.chatbot.domain.QnAResult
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
        val response = when (val result = qnaService.findAnswer(request.question)) {
            is QnAResult.Found -> {
                AnswerResponse(
                    answer = result.qna.answer,
                    suggestions = null
                )
            }
            is QnAResult.NotFound -> {
                AnswerResponse(
                    answer = null,
                    suggestions = result.suggestions.map { suggestion ->
                        SuggestedQuestion(
                            question = suggestion.question,
                            score = suggestion.score
                        )
                    }
                )
            }
        }

        return ApiResponse.success(response)
    }
}

data class QuestionRequest(
    val question: String
)

data class AnswerResponse(
    val answer: String?,
    val suggestions: List<SuggestedQuestion>? = null
)

data class SuggestedQuestion(
    val question: String,
    val score: Double
)