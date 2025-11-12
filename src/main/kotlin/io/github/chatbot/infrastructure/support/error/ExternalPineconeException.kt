package io.github.chatbot.infrastructure.support.error

import io.github.chatbot.support.error.CoreException
import io.github.chatbot.support.error.ErrorType

class ExternalPineconeException(
    errorType: ErrorType,
    data: Any? = null,
    cause: Throwable? = null
) : CoreException(errorType, data)