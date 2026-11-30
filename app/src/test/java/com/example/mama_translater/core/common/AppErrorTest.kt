package com.example.mama_translater.core.common

import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Test

class AppErrorTest {

    @Test
    fun testToUserMessage_KnownErrors() {
        assertEquals("网络不可用，请检查您的网络连接。", AppError.NetworkUnavailable.toUserMessage())
        assertEquals("语音识别功能目前不可用，请稍后再试。", AppError.SpeechRecognitionUnavailable.toUserMessage())
        assertEquals("翻译服务暂时无法访问，请检查网络或稍后再试。", AppError.TranslationUnavailable.toUserMessage())
        assertEquals("离线翻译模型尚未准备就绪。", AppError.OfflineModelUnavailable.toUserMessage())
        assertEquals("应用缺少必要的权限（如麦克风），请在设置中开启。", AppError.PermissionDenied.toUserMessage())
    }

    @Test
    fun testToUserMessage_UnknownError_Default() {
        val error = AppError.Unknown()
        // Updated implementation default message
        assertEquals("发生了一些意想不到的问题，请重试。", error.toUserMessage())
    }

    @Test
    fun testToUserMessage_UnknownError_Custom() {
        val customMessage = "自定义错误消息"
        val error = AppError.Unknown(userMessage = customMessage)
        assertEquals(customMessage, error.toUserMessage())
    }

    @Test
    fun testToUserMessage_Cancellation() {
        val error = AppError.Unknown(cause = CancellationException("User cancelled"))
        assertEquals("操作已取消", error.toUserMessage())
    }

    @Test
    fun testTechnicalCause_Preserved() {
        val cause = RuntimeException("Boom")
        val error = AppError.Unknown(cause = cause)
        assertEquals(cause, error.technicalCause)
    }
}
