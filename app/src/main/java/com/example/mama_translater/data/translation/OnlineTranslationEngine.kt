package com.example.mama_translater.data.translation

import com.example.mama_translater.core.common.AppError
import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.core.model.TranslationResult
import com.example.mama_translater.domain.translation.TranslationEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.*
import org.json.JSONArray
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

class OnlineTranslationEngine(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) : TranslationEngine {

    override suspend fun translate(
        text: String,
        sourceLanguage: Language,
        targetLanguage: Language
    ): AppResult<TranslationResult> = withContext(Dispatchers.IO) {
        try {
            val sl = sourceLanguage.code.split("-")[0]
            val tl = targetLanguage.code.split("-")[0]
            val encodedText = URLEncoder.encode(text, "UTF-8")
            
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=$sl&tl=$tl&dt=t&q=$encodedText"
            
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0")
                .build()

            val responseBody = suspendCancellableCoroutine<String?> { continuation ->
                val call = client.newCall(request)
                
                continuation.invokeOnCancellation {
                    call.cancel()
                }

                call.enqueue(object : Callback {
                    override fun onResponse(call: Call, response: Response) {
                        val body = response.body?.string()
                        if (continuation.isActive) {
                            if (response.isSuccessful) continuation.resume(body)
                            else continuation.resume(null)
                        }
                        response.close()
                    }

                    override fun onFailure(call: Call, e: IOException) {
                        if (continuation.isActive) {
                            continuation.resume(null)
                        }
                    }
                })
            } ?: return@withContext AppResult.Error(AppError.TranslationUnavailable)
            
            val jsonArray = JSONArray(responseBody)
            val translatedText = StringBuilder()
            val resultParts = jsonArray.getJSONArray(0)
            for (i in 0 until resultParts.length()) {
                translatedText.append(resultParts.getJSONArray(i).getString(0))
            }

            AppResult.Success(
                TranslationResult(
                    sourceText = text,
                    translatedText = translatedText.toString(),
                    sourceLanguage = sourceLanguage,
                    targetLanguage = targetLanguage
                )
            )
        } catch (e: Exception) {
            // 重要：如果是协程取消，必须重新抛出，不能封装成 Error 返回给 UI
            if (e is CancellationException) throw e
            AppResult.Error(AppError.Unknown("翻译失败，请检查网络", e))
        }
    }
}
