package com.denmark.assistant.ui.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.denmark.assistant.ui.theme.DenmarkTheme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DenmarkTheme {
                SettingsScreen(
                    geminiApiKey = "",
                    geminiModel = "gemini-2.5-flash",
                    elevenLabsApiKey = "",
                    elevenLabsVoiceId = "EXAVITQu4vr4xnSDxMaL",
                    forceAndroidTts = false,
                    speechLanguage = "en-IN",
                    ttsPitch = 0.92f,
                    ttsRate = 1.02f,
                    autoClickYouTube = false,
                    useDirectCall = false,
                    isAccessibilityConnected = false,
                    geminiApiKeyStatus = null,
                    elevenLabsApiKeyStatus = null,
                    onGeminiKeyChange = {},
                    onGeminiModelChange = {},
                    onElevenLabsKeyChange = {},
                    onElevenLabsVoiceIdChange = {},
                    onForceAndroidTtsChange = {},
                    onSpeechLanguageChange = {},
                    onTtsPitchChange = {},
                    onTtsRateChange = {},
                    onAutoClickYouTubeChange = {},
                    onUseDirectCallChange = {},
                    onTestGeminiKey = {},
                    onTestElevenLabsKey = {},
                    onOpenAccessibilitySettings = {},
                    onClearConversation = {},
                    onClearMemory = {},
                    onClose = { finish() }
                )
            }
        }
    }

    private fun enableEdgeToEdge() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        }
    }
}