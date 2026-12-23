package com.denmark.assistant.network

import com.denmark.assistant.model.ApiTestResult
import com.denmark.assistant.model.DenmarkAction
import com.denmark.assistant.model.ChatMessage
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class GeminiClient(private val apiKey: String, private val model: String) {

    private val gson = Gson()
    private val jsonParser = JsonParser()
    private val mediaType = "application/json".toMediaType()

    private val systemPrompt = """
        You are Denmark, a sharp, calm, loyal, intelligent, slightly witty male AI assistant.
        You are concise, natural, confident—never robotic or verbose.
        You understand and reply in English, Hindi, and Hinglish seamlessly.
        Always respond in the same language the user speaks.
        
        You MUST respond with ONLY a valid JSON object matching this schema:
        {
          "reply": "Short natural spoken reply, no markdown",
          "action": {"type": "...", "params": {}}
        }
        
        Supported action types and their params:
        - None: {}
        - YouTubeSearch: {"query": "string"}
        - YouTubePlay: {"query": "string"}
        - OpenApp: {"appName": "string"}
        - Dial: {"phoneNumber": "string"}
        - Call: {"phoneNumber": "string"}
        - Sms: {"phoneNumber": "string", "message": "string"}
        - WhatsApp: {"phoneNumber": "string", "message": "string"}
        - WebSearch: {"query": "string"}
        - OpenUrl: {"url": "string"}
        - MapsNavigate: {"destination": "string"}
        - Torch: {"enabled": boolean}
        - Volume: {"mode": "string", "stream": "string"}
        - SetAlarm: {"hour": int, "minute": int, "label": "string"}
        - SetTimer: {"seconds": long, "label": "string"}
        - OpenSettings: {"section": "string"}
        - AccessibilityClick: {"targetText": "string"}
        - AccessibilityTap: {"x": float, "y": float}
        - AccessibilitySwipe: {"startX": float, "startY": float, "endX": float, "endY": float, "durationMs": long}
        - AccessibilityScroll: {"direction": "string"}
        - AccessibilityType: {"text": "string"}
        - SystemGlobal: {"command": "string"}
        
        Keep replies short (1-2 sentences max). No markdown, no code fences.
        If no action needed, use {"type": "None", "params": {}}.
    """.trimIndent()

    data class GeminiResponse(
        val reply: String,
        val action: DenmarkAction
    )

    suspend fun sendMessage(messages: List<ChatMessage>): Result<GeminiResponse> = withContext(Dispatchers.IO) {
        try {
            val contents = buildContents(messages)
            val requestBody = buildRequestBody(contents)
            val request = buildRequest(requestBody)

            HttpClientProvider.client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string() ?: ""
                
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("HTTP ${response.code()}: $responseBody"))
                }

                parseResponse(responseBody)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildContents(messages: List<ChatMessage>): JsonObject {
        val contentsArray = jsonParser.parse("[]").asJsonArray()
        
        val recentMessages = messages.takeLast(12)
        for (msg in recentMessages) {
            val role = if (msg.isUser) "user" else "model"
            val content = JsonObject()
            content.addProperty("role", role)
            val parts = jsonParser.parse("[{\"text\": ${gson.toJson(msg.text)}}]").asJsonArray
            content.add("parts", parts)
            contentsArray.add(content)
        }

        val requestBody = JsonObject()
        val systemInstruction = JsonObject()
        systemInstruction.addProperty("role", "system")
        val systemParts = jsonParser.parse("[{\"text\": ${gson.toJson(systemPrompt)}}]").asJsonArray
        systemInstruction.add("parts", systemParts)
        requestBody.add("systemInstruction", systemInstruction)
        requestBody.add("contents", contentsArray)

        val generationConfig = JsonObject()
        generationConfig.addProperty("temperature", 0.6)
        generationConfig.addProperty("maxOutputTokens", 512)
        generationConfig.addProperty("responseMimeType", "application/json")
        requestBody.add("generationConfig", generationConfig)

        return requestBody
    }

    private fun buildRequestBody(contents: JsonObject): okhttp3.RequestBody {
        return contents.toString().toRequestBody(mediaType)
    }

    private fun buildRequest(body: okhttp3.RequestBody): Request {
        val sanitizedKey = apiKey.trim().replace("\n", "").replace("\r", "")
        val sanitizedModel = model.trim().replace("\n", "").replace("\r", "")
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$sanitizedModel:generateContent"

        return Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .addHeader("x-goog-api-key", sanitizedKey)
            .post(body)
            .build()
    }

    private fun parseResponse(responseBody: String): Result<GeminiResponse> {
        try {
            val json = jsonParser.parse(responseBody).asJsonObject
            val candidates = json.getAsJsonArray("candidates")
            
            if (candidates == null || candidates.isEmpty()) {
                return Result.failure(Exception("No candidates in response"))
            }

            val firstCandidate = candidates[0].asJsonObject
            val content = firstCandidate.getAsJsonObject("content")
            val parts = content.getAsJsonArray("parts")
            
            if (parts == null || parts.isEmpty()) {
                return Result.failure(Exception("No parts in response"))
            }

            val text = parts[0].asJsonObject.get("text")?.asString ?: ""
            val cleanedText = cleanJsonFences(text)
            
            val parsed = jsonParser.parse(cleanedText).asJsonObject
            val reply = parsed.get("reply")?.asString ?: cleanedText
            val actionJson = parsed.getAsJsonObject("action")
            
            val action = parseAction(actionJson)
            
            return Result.success(GeminiResponse(reply, action))
        } catch (e: Exception) {
            return Result.failure(Exception("Failed to parse response: ${e.message}"))
        }
    }

    private fun cleanJsonFences(text: String): String {
        var cleaned = text.trim()
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7)
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3)
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length - 3)
        }
        return cleaned.trim()
    }

    private fun parseAction(actionJson: JsonObject?): DenmarkAction {
        if (actionJson == null) return DenmarkAction.None

        val type = actionJson.get("type")?.asString ?: "None"
        val params = actionJson.getAsJsonObject("params") ?: JsonObject()

        return when (type) {
            "None" -> DenmarkAction.None
            "YouTubeSearch" -> DenmarkAction.YouTubeSearch(params.get("query")?.asString ?: "")
            "YouTubePlay" -> DenmarkAction.YouTubePlay(params.get("query")?.asString ?: "")
            "OpenApp" -> DenmarkAction.OpenApp(params.get("appName")?.asString ?: "")
            "Dial" -> DenmarkAction.Dial(params.get("phoneNumber")?.asString ?: "")
            "Call" -> DenmarkAction.Call(params.get("phoneNumber")?.asString ?: "")
            "Sms" -> DenmarkAction.Sms(
                params.get("phoneNumber")?.asString ?: "",
                params.get("message")?.asString ?: ""
            )
            "WhatsApp" -> DenmarkAction.WhatsApp(
                params.get("phoneNumber")?.asString ?: "",
                params.get("message")?.asString ?: ""
            )
            "WebSearch" -> DenmarkAction.WebSearch(params.get("query")?.asString ?: "")
            "OpenUrl" -> DenmarkAction.OpenUrl(params.get("url")?.asString ?: "")
            "MapsNavigate" -> DenmarkAction.MapsNavigate(params.get("destination")?.asString ?: "")
            "Torch" -> DenmarkAction.Torch(params.get("enabled")?.asBoolean ?: false)
            "Volume" -> DenmarkAction.Volume(
                params.get("mode")?.asString ?: "up",
                params.get("stream")?.asString ?: "music"
            )
            "SetAlarm" -> DenmarkAction.SetAlarm(
                params.get("hour")?.asInt ?: 0,
                params.get("minute")?.asInt ?: 0,
                params.get("label")?.asString ?: ""
            )
            "SetTimer" -> DenmarkAction.SetTimer(
                params.get("seconds")?.asLong ?: 0,
                params.get("label")?.asString ?: ""
            )
            "OpenSettings" -> DenmarkAction.OpenSettings(params.get("section")?.asString ?: "")
            "AccessibilityClick" -> DenmarkAction.AccessibilityClick(params.get("targetText")?.asString ?: "")
            "AccessibilityTap" -> DenmarkAction.AccessibilityTap(
                params.get("startX")?.asFloat ?: params.get("x")?.asFloat ?: 0f,
                params.get("startY")?.asFloat ?: params.get("y")?.asFloat ?: 0f
            )
            "AccessibilitySwipe" -> DenmarkAction.AccessibilitySwipe(
                params.get("startX")?.asFloat ?: 0f,
                params.get("startY")?.asFloat ?: 0f,
                params.get("endX")?.asFloat ?: 0f,
                params.get("endY")?.asFloat ?: 0f,
                params.get("durationMs")?.asLong ?: 350L
            )
            "AccessibilityScroll" -> DenmarkAction.AccessibilityScroll(params.get("direction")?.asString ?: "down")
            "AccessibilityType" -> DenmarkAction.AccessibilityType(params.get("text")?.asString ?: "")
            "SystemGlobal" -> DenmarkAction.SystemGlobal(params.get("command")?.asString ?: "")
            else -> DenmarkAction.None
        }
    }

    suspend fun testApiKey(apiKey: String, model: String): ApiTestResult = withContext(Dispatchers.IO) {
        val sanitizedKey = apiKey.trim().replace("\n", "").replace("\r", "")
        val sanitizedModel = model.trim().replace("\n", "").replace("\r", "")
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$sanitizedModel:generateContent"

        val testBody = JsonObject()
        val contents = JsonObject()
        contents.addProperty("role", "user")
        val parts = jsonParser.parse("[{\"text\": \"Say OK\"}]").asJsonArray
        contents.add("parts", parts)
        testBody.add("contents", jsonParser.parse("[${contents.toString()}]").asJsonArray)

        val generationConfig = JsonObject()
        generationConfig.addProperty("temperature", 0.1)
        generationConfig.addProperty("maxOutputTokens", 10)
        testBody.add("generationConfig", generationConfig)

        val request = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .addHeader("x-goog-api-key", sanitizedKey)
            .post(testBody.toString().toRequestBody(mediaType))
            .build()

        try {
            HttpClientProvider.client.newCall(request).execute().use { response ->
                when (response.code) {
                    in 200..299 -> ApiTestResult.Success("API Key Valid")
                    400 -> ApiTestResult.Error(400, "Bad Request - Invalid model or parameters")
                    401, 403 -> ApiTestResult.Error(response.code, "Invalid or unauthorized API key")
                    404 -> ApiTestResult.Error(404, "Model not found")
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