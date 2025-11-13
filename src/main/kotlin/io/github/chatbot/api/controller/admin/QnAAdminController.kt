package io.github.chatbot.api.controller.admin

import io.github.chatbot.application.QnARegistrationService
import io.github.chatbot.domain.QnA
import io.github.chatbot.support.response.ApiResponse
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/admin/qna")
class QnAAdminController(
    private val qnaRegistrationService: QnARegistrationService
) {

    @PostMapping("/v1")
    fun registerQnA(
        @RequestBody request: QnARequest
    ): ApiResponse<QnARegistrationResponse> {
        val documentId = qnaRegistrationService.register(QnA(request.question, request.answer))
        return ApiResponse.success(QnARegistrationResponse(documentId))
    }
}

data class QnARequest(
    val question: String,
    val answer: String
)

data class QnARegistrationResponse(
    val documentId: String
)
