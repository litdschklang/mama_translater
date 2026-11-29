package com.example.mama_translater.core.common

import kotlinx.coroutines.CancellationException

/**
 * Represents app-level errors with user-friendly messages.
 * @property technicalCause The underlying exception for debugging purposes.
 */
sealed class AppError(val technicalCause: Throwable? = null) {
    data object NetworkUnavailable : AppError()
    data object SpeechRecognitionUnavailable : AppError()
    data object TranslationUnavailable : AppError()
    data object OfflineModelUnavailable : AppError()
    data object PermissionDenied : AppError()
    
    /**
     * Represents an unexpected error.
     * @property userMessage A localized Chinese message for the user.
     * @property cause The underlying exception.
     */
    data class Unknown(
        val userMessage: String? = null,
        val cause: Throwable? = null
    ) : AppError(cause)

    /**
     * Converts the error to a user-friendly Chinese message.
     */
    fun toUserMessage(): String {
        // If the cause is a cancellation, we shouldn't show an error.
        // In case it reaches here, we show a neutral message.
        if (technicalCause is CancellationException || technicalCause?.cause is CancellationException) {
            return "操作已取消"
        }

        return when (this) {
            NetworkUnavailable -> "网络不可用，请检查您的网络连接。"
            SpeechRecognitionUnavailable -> "语音识别功能目前不可用，请稍后再试。"
            TranslationUnavailable -> "翻译服务暂时无法访问，请检查网络或稍后再试。"
            OfflineModelUnavailable -> "离线翻译模型尚未准备就绪。"
            PermissionDenied -> "应用缺少必要的权限（如麦克风），请在设置中开启。"
            is Unknown -> {
                val msg = userMessage ?: technicalCause?.localizedMessage
                // Filter technical coroutine cancellation messages
                if (msg == null || msg.contains("Coroutine", ignoreCase = true) || msg.contains("cancelled", ignoreCase = true)) {
                    "发生了一些意想不到的问题，请重试。"
                } else {
                    msg
                }
            }
        }
    }
}
