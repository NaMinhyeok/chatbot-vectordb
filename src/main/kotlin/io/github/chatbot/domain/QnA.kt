package io.github.chatbot.domain

data class QnA(
    val question: String,
    val answer: String
) {
    init {
        require(question.isNotBlank()) { "질문은 비어있을 수 없습니다" }
        require(answer.isNotBlank()) { "답변은 비어있을 수 없습니다" }
    }

    companion object {
        fun from(vectorDocument: VectorDocument): QnA {
            val question = vectorDocument.metadata["question"] ?: ""
            val answer = vectorDocument.metadata["answer"] ?: ""
            return QnA(question, answer)
        }
    }
}
