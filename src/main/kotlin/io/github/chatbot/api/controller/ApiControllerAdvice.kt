package io.github.chatbot.api.controller

import io.github.chatbot.infrastructure.support.error.CohereException
import io.github.chatbot.infrastructure.support.error.ExternalPineconeException
import io.github.chatbot.support.error.CoreException
import io.github.chatbot.support.error.ErrorType
import io.github.chatbot.support.response.ApiResponse
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.boot.logging.LogLevel
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ApiControllerAdvice {
    private val log: Logger = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(CoreException::class)
    fun handleCoreException(e: CoreException): ResponseEntity<ApiResponse<Any>> {
        when (e.errorType.logLevel) {
            LogLevel.ERROR -> log.error("CoreException : {}", e.message, e)
            LogLevel.WARN -> log.warn("CoreException : {}", e.message, e)
            else -> log.info("CoreException : {}", e.message, e)
        }
        return ResponseEntity(ApiResponse.error(e.errorType, e.data), e.errorType.status)
    }

    @ExceptionHandler(Exception::class)
    fun handleException(e: Exception): ResponseEntity<ApiResponse<Any>> {
        log.error("Exception : {}", e.message, e)
        return ResponseEntity(ApiResponse.error(ErrorType.DEFAULT_ERROR), ErrorType.DEFAULT_ERROR.status)
    }

    @ExceptionHandler(CohereException::class)
    fun cohereException(e: CohereException): ResponseEntity<ApiResponse<Any>> {
        when (e.errorType.logLevel) {
            LogLevel.ERROR -> log.error("CohereException statusCode is {} : {}", e.statusCode, e.message, e)
            LogLevel.WARN -> log.warn("CohereException statusCode is {} : {}", e.statusCode, e.message, e)
            else -> log.info("CohereException statusCode is {} : {}", e.statusCode, e.message, e)
        }

        return ResponseEntity(ApiResponse.error(e.errorType, e.data), e.errorType.status)
    }

    @ExceptionHandler(ExternalPineconeException::class)
    fun pineconeException(e: ExternalPineconeException): ResponseEntity<ApiResponse<Any>> {
        when (e.errorType.logLevel) {
            LogLevel.ERROR -> log.error("PineconeException : {}", e.message, e)
            LogLevel.WARN -> log.warn("PineconeException : {}", e.message, e)
            else -> log.info("PineconeException : {}", e.message, e)
        }

        return ResponseEntity(ApiResponse.error(e.errorType, e.data), e.errorType.status)
    }
}
