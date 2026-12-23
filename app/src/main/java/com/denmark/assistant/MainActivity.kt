package com.denmark.assistant

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.denmark.assistant.model.ApiTestResult
import com.denmark.assistant.model.AssistantState
import com.denmark.assistant.model.DenmarkUiState
import com.denmark.assistant.service.DenmarkAccessibilityService
import com.denmark.assistant.ui.screens.MainScreen
import com.denmark.assistant.ui.screens.SettingsScreen
import com.denmark.assistant.ui.theme.DenmarkTheme
import com.denmark.assistant.viewmodel.DenmarkViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: DenmarkViewModel by viewModel()

    private val requestAudioPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            viewModel.showError("Microphone permission is required for voice input")
        }
    }

    private val requestCallPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // Permission result handled by viewmodel
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DenmarkTheme {
                MainScreenContent()
            }
        }

        observeViewModel()
    }

    private fun enableEdgeToEdge() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        }
    }

    @Composable
    fun MainScreenContent() {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val app = (LocalContext.current.applicationContext as DenmarkApp)
        val securePrefs = app.getSecurePrefs()
        
        if (uiState.showSettings) {
            SettingsScreen(
                geminiApiKey = securePrefs.geminiApiKey,
                geminiModel = securePrefs.geminiModel,
                elevenLabsApiKey = securePrefs.elevenLabsApiKey,
                elevenLabsVoiceId = securePrefs.elevenLabsVoiceId,
                forceAndroidTts = securePrefs.forceAndroidTts,
                speechLanguage = securePrefs.speechLanguage,
                ttsPitch = securePrefs.ttsPitch,
                ttsRate = securePrefs.ttsRate,
                autoClickYouTube = securePrefs.autoClickFirstYouTubeResult,
                useDirectCall = securePrefs.useDirectCallIfPermitted,
                isAccessibilityConnected = uiState.isAccessibilityConnected,
                geminiApiKeyStatus = uiState.geminiApiKeyStatus,
                elevenLabsApiKeyStatus = uiState.elevenLabsApiKeyStatus,
                onGeminiKeyChange = viewModel::updateGeminiKey,
                onGeminiModelChange = viewModel::updateGeminiModel,
                onElevenLabsKeyChange = viewModel::updateElevenLabsKey,
                onElevenLabsVoiceIdChange = viewModel::updateElevenLabsVoiceId,
                onForceAndroidTtsChange = viewModel::updateForceAndroidTts,
                onSpeechLanguageChange = viewModel::updateSpeechLanguage,
                onTtsPitchChange = viewModel::updateTtsPitch,
                onTtsRateChange = viewModel::updateTtsRate,
                onAutoClickYouTubeChange = viewModel::updateAutoClickYouTube,
                onUseDirectCallChange = viewModel::updateUseDirectCall,
                onTestGeminiKey = { testGeminiKey() },
                onTestElevenLabsKey = { testElevenLabsKey() },
                onOpenAccessibilitySettings = { openAccessibilitySettings() },
                onClearConversation = { viewModel.clearConversation() },
                onClearMemory = { viewModel.clearMemory() },
                onClose = { viewModel.closeSettings() }
            )
        } else {
            MainScreen(
                uiState = uiState,
                onSendMessage = viewModel::sendTextMessage,
                onMicClick = { handleMicClick() },
                onSettingsClick = { viewModel.openSettings() },
                onAccessibilitySettingsClick = { openAccessibilitySettings() },
                onQuickAction = { handleQuickAction(it) }
            )
        }
    }

    private fun handleMicClick() {
        val permission = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
        if (permission == PackageManager.PERMISSION_GRANTED) {
            viewModel.toggleListening()
        } else {
            requestAudioPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun handleQuickAction(action: String) {
        when (action) {
            "YouTube" -> viewModel.sendTextMessage("Play something on YouTube")
            "WhatsApp" -> viewModel.sendTextMessage("Send a WhatsApp message")
            "Maps" -> viewModel.sendTextMessage("Navigate to a place")
            "Camera" -> viewModel.sendTextMessage("Open camera")
            "Settings" -> viewModel.openSettings()
            "Call" -> viewModel.sendTextMessage("Make a call")
            else -> viewModel.sendTextMessage(action)
        }
    }

    private fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun testGeminiKey() {
        lifecycleScope.launch {
            val result = viewModel.testGeminiKey()
            // Result is automatically stored in securePrefs and reflected in UI
        }
    }

    private fun testElevenLabsKey() {
        lifecycleScope.launch {
            val result = viewModel.testElevenLabsKey()
            // Result is automatically stored in securePrefs and reflected in UI
        }
    }

    private fun observeViewModel() {
        // Observe any additional state if needed
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Additional observation logic can go here
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Check accessibility service status
        DenmarkAccessibilityService.state?.isConnected?.value = isAccessibilityServiceEnabled()
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val accessibilityManager = getSystemService(Context.ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager
        return accessibilityManager.getEnabledAccessibilityServiceList(android.view.accessibility.AccessibilityServiceInfo.FEEDBACK_GENERIC)
            .any { it.id == "${packageName}/${DenmarkAccessibilityService::class.java.name}" }
    }
}