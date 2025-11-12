package io.github.chatbot.infrastructure.support.error

import io.github.chatbot.support.error.CoreException
import io.github.chatbot.support.error.ErrorType

class CohereException(
    errorType: ErrorType,
    data: Any,
    val statusCode: Int
) : CoreException(
    errorType,
    data,
)