package com.timeshtamp.core.domain

sealed class ProcessingError {
    data object NoSource : ProcessingError()
    data object NotFound : ProcessingError()
    data object DecodeFailed : ProcessingError()
    data object StorageFailed : ProcessingError()
    data class CompressionFailed(val maxKb: Int) : ProcessingError()
    data class Unknown(val cause: Throwable?) : ProcessingError()
}

fun ProcessingError.userMessage(): String = when (this) {
    ProcessingError.NoSource -> "Нет источника изображения"
    ProcessingError.NotFound -> "Фото не найдено"
    ProcessingError.DecodeFailed -> "Не удалось прочитать изображение"
    ProcessingError.StorageFailed -> "Ошибка сохранения файла"
    is ProcessingError.CompressionFailed -> "Не удалось уложиться в $maxKb КБ"
    is ProcessingError.Unknown -> cause?.message ?: "Неизвестная ошибка"
}

class ProcessingException(val error: ProcessingError) : Exception(error.userMessage()) {
    override val message: String get() = error.userMessage()
}

fun Throwable.toProcessingError(): ProcessingError = when (this) {
    is ProcessingException -> error
    is IllegalArgumentException -> when (message) {
        "No image source", "Unable to decode image" -> ProcessingError.DecodeFailed
        "Photo not found" -> ProcessingError.NotFound
        else -> ProcessingError.Unknown(this)
    }
    else -> ProcessingError.Unknown(this)
}
