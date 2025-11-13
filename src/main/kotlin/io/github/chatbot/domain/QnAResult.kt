package io.github.chatbot.domain

sealed class QnAResult {
    data class Found(val qna: QnA) : QnAResult()
    data class NotFound(val suggestions: List<QnASuggestion>) : QnAResult()
}

data class QnASuggestion(
    val question: String,
    val score: Double
)
