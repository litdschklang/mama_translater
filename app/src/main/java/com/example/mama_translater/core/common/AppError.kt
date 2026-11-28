package com.example.mama_translater.core.common

sealed class AppError {
    object NetworkUnavailable : AppError()
    object SpeechRecognitionUnavailable : AppError()
    object TranslationUnavailable : AppError()
    object OfflineModelUnavailable : AppError()
    object PermissionDenied : AppError()
    data class Unknown(val message: String? = null) : AppError()

    fun toUserMessage(): String {
        return when (this) {
            NetworkUnavailable -> "网络不可用，请检查网络连接。"
            SpeechRecognitionUnavailable -> "语音识别不可用。"
            TranslationUnavailable -> "翻译服务当前不可用。"
            OfflineModelUnavailable -> "离线模型尚未下载或不可用。"
            PermissionDenied -> "缺少必要权限。"
            is Unknown -> message ?: "发生未知错误。"
        }
    }
}
