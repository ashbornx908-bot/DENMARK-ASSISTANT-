package com.denmark.assistant.data

import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import com.denmark.assistant.model.ApiTestResult

class SecurePrefs(private val prefs: SharedPreferences) {

    private val editor = prefs.edit()

    // Gemini
    var geminiApiKey: String
        get() = prefs.getString("gemini_api_key", "").trim()
        set(value) {
            editor.putString("gemini_api_key", sanitize(value)).apply()
        }

    var geminiModel: String
        get() = prefs.getString("gemini_model", "gemini-2.5-flash")
        set(value) {
            editor.putString("gemini_model", value.trim()).apply()
        }

    var geminiApiKeyStatus: ApiTestResult?
        get() {
            val code = prefs.getInt("gemini_api_key_status_code", -1)
            val message = prefs.getString("gemini_api_key_status_msg", "")
            return when {
                code == 200 -> ApiTestResult.Success(message)
                code > 0 -> ApiTestResult.Error(code, message)
                else -> null
            }
        }
        set(result) {
            editor.putInt("gemini_api_key_status_code", result?.let { code -> code } ?: -1)
            editor.putString("gemini_api_key_status_msg", result?.message ?: "")
            editor.apply()
        }

    // ElevenLabs
    var elevenLabsApiKey: String
        get() = prefs.getString("elevenlabs_api_key", "").trim()
        set(value) {
            editor.putString("elevenlabs_api_key", sanitize(value)).apply()
        }

    var elevenLabsVoiceId: String
        get() = prefs.getString("elevenlabs_voice_id", "EXAVITQu4vr4xnSDxMaL")
        set(value) {
            editor.putString("elevenlabs_voice_id", value.trim()).apply()
        }

    var forceAndroidTts: Boolean
        get() = prefs.getBoolean("force_android_tts", false)
        set(value) {
            editor.putBoolean("force_android_tts", value).apply()
        }

    var elevenLabsApiKeyStatus: ApiTestResult?
        get() {
            val code = prefs.getInt("elevenlabs_api_key_status_code", -1)
            val message = prefs.getString("elevenlabs_api_key_status_msg", "")
            return when {
                code == 200 -> ApiTestResult.Success(message)
                code > 0 -> ApiTestResult.Error(code, message)
                else -> null
            }
        }
        set(result) {
            editor.putInt("elevenlabs_api_key_status_code", result?.let { code -> code } ?: -1)
            editor.putString("elevenlabs_api_key_status_msg", result?.message ?: "")
            editor.apply()
        }

    // Speech & Language
    var speechLanguage: String
        get() = prefs.getString("speech_language", "en-IN")
        set(value) {
            editor.putString("speech_language", value.trim()).apply()
        }

    var ttsPitch: Float
        get() = prefs.getFloat("tts_pitch", 0.92f)
        set(value) {
            editor.putFloat("tts_pitch", value.coerceIn(0.7f, 1.3f)).apply()
        }

    var ttsRate: Float
        get() = prefs.getFloat("tts_rate", 1.02f)
        set(value) {
            editor.putFloat("tts_rate", value.coerceIn(0.7f, 1.4f)).apply()
        }

    // Automation
    var autoClickFirstYouTubeResult: Boolean
        get() = prefs.getBoolean("auto_click_youtube", false)
        set(value) {
            editor.putBoolean("auto_click_youtube", value).apply()
        }

    var useDirectCallIfPermitted: Boolean
        get() = prefs.getBoolean("use_direct_call", false)
        set(value) {
            editor.putBoolean("use_direct_call", value).apply()
        }

    private fun sanitize(input: String): String {
        return input.trim().replace("\n", "").replace("\r", "")
    }
}