package com.denmark.assistant.network

import android.content.Context
import com.denmark.assistant.model.ApiTestResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream

class ElevenLabsClient(private val apiKey: String, private val voiceId: String) {

    private val mediaType = "application/json".toMediaType()
    private val baseUrl = "https://api.elevenlabs.io/v1"

    suspend fun synthesizeSpeech(text: String, context: Context): Result<File> = withContext(Dispatchers.IO) {
        try {
            val sanitizedKey = apiKey.trim().replace("\n", "").replace("\r", "")
            val sanitizedVoiceId = voiceId.trim().replace("\n", "").replace("\r", "")
            val url = "$baseUrl/text-to-speech/$sanitizedVoiceId"

            val requestBody = buildRequestBody(text)
            val request = Request.Builder()
                .url(url)
                .addHeader("Content-Type", "application/json")
                .addHeader("xi-api-key", sanitizedKey)
                .post(requestBody)
                .build()

            HttpClientProvider.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string() ?: ""
                    return@withContext Result.failure(Exception("HTTP ${response.code()}: $errorBody"))
                }

                val inputStream = response.body?.byteStream()
                    ?: return@withContext Result.failure(Exception("Empty response body"))

                val tempFile = File(context.cacheDir, "denmark_tts_${System.currentTimeMillis()}.mp3")
                FileOutputStream(tempFile).use { output ->
                    inputStream.copyTo(output)
                }
                Result.success(tempFile)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildRequestBody(text: String): okhttp3.RequestBody {
        val json = """
            {
                "text": ${com.google.gson.Gson().toJson(text)},
                "model_id": "eleven_multilingual_v2",
                "voice_settings": {
                    "stability": 0.5,
                    "similarity_boost": 0.75,
                    "style": 0.0,
                    "use_speaker_boost": true
                }
            }
        """.trimIndent()
        return json.toRequestBody(mediaType)
    }

    suspend fun testApiKey(apiKey: String): ApiTestResult = withContext(Dispatchers.IO) {
        val sanitizedKey = apiKey.trim().replace("\n", "").replace("\r", "")
        val url = "$baseUrl/user"

        val request = Request.Builder()
            .url(url)
            .addHeader("xi-api-key", sanitizedKey)
            .get()
            .build()

        try {
            HttpClientProvider.client.newCall(request).execute().use { response ->
                when (response.code) {
                    in 200..299 -> ApiTestResult.Success("API Key Valid")
                    401, 403 -> ApiTestResult.Error(response.code, "Invalid or unauthorized API key")
                    402 -> ApiTestResult.Error(402, "Payment required - check subscription")
                    429 -> ApiTestResult.Error(429, "Rate limit exceeded")
                    else -> ApiTestResult.Error(response.code, "HTTP ${response.code}")
                }
            }
        } catch (e: java.io.IOException) {
            ApiTestResult.NetworkError("Network error: ${e.message}")
        } catch (e: Exception) {
            ApiTestResult.Error(0, "Error: ${e.message}")
        }
    }
}