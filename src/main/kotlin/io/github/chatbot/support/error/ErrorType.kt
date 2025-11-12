package io.github.chatbot.support.error

import org.springframework.boot.logging.LogLevel
import org.springframework.http.HttpStatus

enum class ErrorType(val status: HttpStatus, val code: ErrorCode, val message: String, val logLevel: LogLevel) {
    DEFAULT_ERROR(
        HttpStatus.INTERNAL_SERVER_ERROR,
        ErrorCode.E500,
        "An unexpected error has occurred.",
        LogLevel.ERROR
    ),
    COHERE_API_ERROR(
        HttpStatus.SERVICE_UNAVAILABLE,
        ErrorCode.E5031,
        "Cohere API로부터 유효한 응답을 받지 못했습니다.",
        LogLevel.ERROR
    ),
    PINECONE_API_ERROR(
        HttpStatus.SERVICE_UNAVAILABLE,
        ErrorCode.E5032,
        "Pinecone API 호출에 실패했습니다.",
        LogLevel.ERROR
    ),
}
