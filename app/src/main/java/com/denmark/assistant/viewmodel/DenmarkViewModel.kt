package com.denmark.assistant.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import androidx.lifecycle.viewModelScope
import com.denmark.assistant.DenmarkApp
import com.denmark.assistant.data.MemoryStore
import com.denmark.assistant.data.SecurePrefs
import com.denmark.assistant.model.ApiTestResult
import com.denmark.assistant.model.AssistantState
import com.denmark.assistant.model.ChatMessage
import com.denmark.assistant.model.DenmarkAction
import com.denmark.assistant.model.DenmarkUiState
import com.denmark.assistant.network.ElevenLabsClient
import com.denmark.assistant.network.GeminiClient
import com.denmark.assistant.service.AccessibilityState
import com.denmark.assistant.service.DenmarkAccessibilityService
import com.denmark.assistant.tools.ActionExecutor
import com.denmark.assistant.tools.AppLauncherHelper
import com.denmark.assistant.tools.CommunicationHelper
import com.denmark.assistant.tools.SystemControlHelper
import com.denmark.assistant.tools.WebSearchHelper
import com.denmark.assistant.tools.YouTubeHelper
import com.denmark.assistant.voice.SpeechToTextManager
import com.denmark.assistant.voice.TtsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MutableStateFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class DenmarkViewModel(application: Application) : AndroidViewModel(application), LifecycleObserver {

    private val app = application as DenmarkApp
    private val securePrefs = app.getSecurePrefs()
    private val memoryStore = MemoryStore(application)
    private val accessibilityState = AccessibilityState()

    // Clients
    private var geminiClient: GeminiClient? = null
    private var elevenLabsClient: ElevenLabsClient? = null
    private var ttsManager: TtsManager? = null
    private var speechManager: SpeechToTextManager? = null
    private var actionExecutor: ActionExecutor? = null

    // Helpers
    private val youtubeHelper = YouTubeHelper(application)
    private val appLauncherHelper = AppLauncherHelper(application)
    private val systemControlHelper = SystemControlHelper(application)
    private val communicationHelper = CommunicationHelper(application, securePrefs.useDirectCallIfPermitted)
    private val webSearchHelper = WebSearchHelper(application)

    // State
    private val _uiState = MutableStateFlow(DenmarkUiState.empty)
    val uiState: StateFlow<DenmarkUiState> = _uiState

    private val speechJob = Job()
    private val speechScope = CoroutineScope(Dispatchers.Main + speechJob)

    init {
        initializeClients()
        loadConversationHistory()
        observeAccessibility()
    }

    private fun initializeClients() {
        val geminiKey = securePrefs.geminiApiKey
        val geminiModel = securePrefs.geminiModel
        if (geminiKey.isNotBlank()) {
            geminiClient = GeminiClient(geminiKey, geminiModel)
        }

        val elevenLabsKey = securePrefs.elevenLabsApiKey
        val elevenLabsVoiceId = securePrefs.elevenLabsVoiceId
        if (elevenLabsKey.isNotBlank()) {
            elevenLabsClient = ElevenLabsClient(elevenLabsKey, elevenLabsVoiceId)
        }

        ttsManager = TtsManager(
            application,
            elevenLabsClient,
            securePrefs.forceAndroidTts,
            securePrefs.ttsPitch,
            securePrefs.ttsRate,
            speechScope
        )

        actionExecutor = ActionExecutor(
            application,
            youtubeHelper,
            appLauncherHelper,
            systemControlHelper,
            communicationHelper,
            webSearchHelper,
            DenmarkAccessibilityService.state?.getService()
        )

        speechManager = SpeechToTextManager(
            application,
            securePrefs.speechLanguage,
            onResult = { text, isFinal ->
                handleSpeechResult(text, isFinal)
            },
            onRmsUpdate = { rms ->
                updateRms(rms)
            },
            onError = { errorCode ->
                handleSpeechError(errorCode)
            },
            onListeningChange = { listening ->
                updateListeningState(listening)
            },
            speechScope
        )
    }

    private fun observeAccessibility() {
        accessibilityState.isConnected
            .distinctUntilChanged()
            .onEach { connected ->
                updateAccessibilityState(connected)
                // Recreate action executor with new service reference
                actionExecutor = ActionExecutor(
                    getApplication(),
                    youtubeHelper,
                    appLauncherHelper,
                    systemControlHelper,
                    communicationHelper,
                    webSearchHelper,
                    DenmarkAccessibilityService.state?.getService()
                )
            }
            .launchIn(viewModelScope)
    }

    private fun loadConversationHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val messages = memoryStore.getMessages()
            updateMessages(messages)
        }
    }

    // ==================== Public API ====================

    fun sendTextMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return

        val userMessage = ChatMessage(text = trimmed, isUser = true)
        addMessage(userMessage)
        processUserInput(trimmed)
    }

    fun toggleListening() {
        val currentState = _uiState.value.assistantState
        when (currentState) {
            AssistantState.IDLE, AssistantState.ERROR -> startListening()
            AssistantState.LISTENING -> stopListening()
            AssistantState.THINKING -> {
                // Can't interrupt thinking, but can stop TTS if speaking
            }
            AssistantState.SPEAKING -> {
                ttsManager?.stop()
                updateState(AssistantState.IDLE)
            }
        }
    }

    fun startListening() {
        val permission = ContextCompat.checkSelfPermission(
            getApplication(),
            android.Manifest.permission.RECORD_AUDIO
        )
        if (permission == PackageManager.PERMISSION_GRANTED) {
            speechManager?.startListening()
        } else {
            showError("Microphone permission required")
        }
    }

    fun stopListening() {
        speechManager?.stopListening()
    }

    fun interruptSpeech() {
        ttsManager?.stop()
        updateState(AssistantState.IDLE)
    }

    fun clearError() {
        _uiState.value.let { state ->
            if (state.errorMessage != null) {
                _uiState.value = state.copy(errorMessage = null)
            }
        }
    }

    fun openSettings() {
        _uiState.value.let { state ->
            _uiState.value = state.copy(showSettings = true)
        }
    }

    fun closeSettings() {
        _uiState.value.let { state ->
            _uiState.value = state.copy(showSettings = false)
        }
    }

    fun updateGeminiKey(key: String) {
        securePrefs.geminiApiKey = key
        if (key.isNotBlank()) {
            geminiClient = GeminiClient(key, securePrefs.geminiModel)
        } else {
            geminiClient = null
        }
    }

    fun updateGeminiModel(model: String) {
        securePrefs.geminiModel = model
        geminiClient?.let {
            geminiClient = GeminiClient(securePrefs.geminiApiKey, model)
        }
    }

    fun updateElevenLabsKey(key: String) {
        securePrefs.elevenLabsApiKey = key
        if (key.isNotBlank()) {
            elevenLabsClient = ElevenLabsClient(key, securePrefs.elevenLabsVoiceId)
            recreateTtsManager()
        } else {
            elevenLabsClient = null
            recreateTtsManager()
        }
    }

    fun updateElevenLabsVoiceId(voiceId: String) {
        securePrefs.elevenLabsVoiceId = voiceId
        elevenLabsClient?.let {
            elevenLabsClient = ElevenLabsClient(securePrefs.elevenLabsApiKey, voiceId)
            recreateTtsManager()
        }
    }

    fun updateForceAndroidTts(force: Boolean) {
        securePrefs.forceAndroidTts = force
        recreateTtsManager()
    }

    fun updateSpeechLanguage(language: String) {
        securePrefs.speechLanguage = language
        // Speech manager will use new language on next start
    }

    fun updateTtsPitch(pitch: Float) {
        securePrefs.ttsPitch = pitch
        ttsManager?.updateSettings(pitch, securePrefs.ttsRate)
    }

    fun updateTtsRate(rate: Float) {
        securePrefs.ttsRate = rate
        ttsManager?.updateSettings(securePrefs.ttsPitch, rate)
    }

    fun updateAutoClickYouTube(enabled: Boolean) {
        securePrefs.autoClickFirstYouTubeResult = enabled
    }

    fun updateUseDirectCall(enabled: Boolean) {
        securePrefs.useDirectCallIfPermitted = enabled
        communicationHelper.updateUseDirectCall(enabled)
    }

    fun testGeminiKey(): ApiTestResult {
        val key = securePrefs.geminiApiKey
        val model = securePrefs.geminiModel
        if (key.isBlank()) return ApiTestResult.Error(0, "No API key set")
        
        return viewModelScope.launch(Dispatchers.IO) {
            val client = GeminiClient(key, model)
            client.testApiKey(key, model)
        }.join()
    }

    fun testElevenLabsKey(): ApiTestResult {
        val key = securePrefs.elevenLabsApiKey
        if (key.isBlank()) return ApiTestResult.Error(0, "No API key set")
        
        return viewModelScope.launch(Dispatchers.IO) {
            val client = ElevenLabsClient(key, securePrefs.elevenLabsVoiceId)
            client.testApiKey(key)
        }.join()
    }

    fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        getApplication().startActivity(intent)
    }

    fun clearConversation() {
        viewModelScope.launch(Dispatchers.IO) {
            memoryStore.clearMessages()
            updateMessages(emptyList())
        }
    }

    fun clearMemory() {
        viewModelScope.launch(Dispatchers.IO) {
            memoryStore.clearLongTermMemory()
        }
    }

    // ==================== Private Helpers ====================

    private fun recreateTtsManager() {
        ttsManager?.shutdown()
        ttsManager = TtsManager(
            getApplication(),
            elevenLabsClient,
            securePrefs.forceAndroidTts,
            securePrefs.ttsPitch,
            securePrefs.ttsRate,
            speechScope
        )
    }

    private fun handleSpeechResult(text: String, isFinal: Boolean) {
        _uiState.value = _uiState.value.copy(partialTranscript = text)
        
        if (isFinal) {
            speechManager?.stopListening()
            val trimmed = text.trim()
            if (trimmed.isNotBlank()) {
                val userMessage = ChatMessage(text = trimmed, isUser = true)
                addMessage(userMessage)
                processUserInput(trimmed)
            }
            _uiState.value = _uiState.value.copy(partialTranscript = "")
        }
    }

    private fun handleSpeechError(errorCode: Int) {
        val message = when (errorCode) {
            android.speech.SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
            android.speech.SpeechRecognizer.ERROR_CLIENT -> "Client error"
            android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permission denied"
            android.speech.SpeechRecognizer.ERROR_NETWORK -> "Network error"
            android.speech.SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
            android.speech.SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected"
            android.speech.SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
            android.speech.SpeechRecognizer.ERROR_SERVER -> "Server error"
            android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout"
            else -> "Speech recognition error: $errorCode"
        }
        showError(message)
    }

    private fun updateRms(rms: Float) {
        _uiState.value = _uiState.value.copy(rmsLevel = rms)
    }

    private fun updateListeningState(listening: Boolean) {
        val newState = if (listening) AssistantState.LISTENING else AssistantState.IDLE
        updateState(newState)
    }

    private fun updateState(state: AssistantState) {
        _uiState.value = _uiState.value.copy(assistantState = state)
    }

    private fun updateAccessibilityState(connected: Boolean) {
        _uiState.value = _uiState.value.copy(isAccessibilityConnected = connected)
    }

    private fun showError(message: String) {
        _uiState.value = _uiState.value.copy(
            errorMessage = message,
            assistantState = AssistantState.ERROR
        )
    }

    private fun addMessage(message: ChatMessage) {
        val currentMessages = _uiState.value.messages
        val updated = currentMessages + message
        updateMessages(updated)
        
        viewModelScope.launch(Dispatchers.IO) {
            memoryStore.saveMessage(message)
        }
    }

    private fun updateMessages(messages: List<ChatMessage>) {
        _uiState.value = _uiState.value.copy(messages = messages)
    }

    private fun updateLastMessageAction(message: ChatMessage, action: DenmarkAction, result: String) {
        val currentMessages = _uiState.value.messages
        if (currentMessages.isNotEmpty()) {
            val lastIndex = currentMessages.lastIndex
            val lastMessage = currentMessages[lastIndex]
            if (lastMessage.id == message.id) {
                val updatedMessage = lastMessage.copy(action = action, actionResult = result)
                val updatedMessages = currentMessages.copyOf()
                updatedMessages[lastIndex] = updatedMessage
                updateMessages(updatedMessages)
            }
        }
    }

    private fun processUserInput(input: String) {
        updateState(AssistantState.THINKING)
        
        viewModelScope.launch(Dispatchers.IO) {
            val gemini = geminiClient
            if (gemini == null) {
                handleGeminiError("Gemini API key not configured")
                return@launch
            }

            val result = gemini.sendMessage(_uiState.value.messages)
            
            withContext(Dispatchers.Main) {
                when (result) {
                    is Result.Success -> {
                        val response = result.value
                        val assistantMessage = ChatMessage(
                            text = response.reply,
                            isUser = false,
                            action = response.action
                        )
                        addMessage(assistantMessage)
                        executeAction(response.action, assistantMessage)
                        speakResponse(response.reply)
                    }
                    is Result.Failure -> {
                        handleGeminiError(result.exception.message ?: "Unknown error")
                    }
                }
            }
        }
    }

    private fun handleGeminiError(error: String) {
        showError("AI Error: $error")
        val fallbackMessage = ChatMessage(
            text = "Sorry, I'm having trouble thinking right now.",
            isUser = false
        )
        addMessage(fallbackMessage)
        speakResponse(fallbackMessage.text)
    }

    private fun executeAction(action: DenmarkAction, message: ChatMessage) {
        when (action) {
            is DenmarkAction.None -> {
                updateState(AssistantState.IDLE)
            }
            else -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val executor = actionExecutor ?: return@launch
                    val result = executor.execute(action)
                    
                    withContext(Dispatchers.Main) {
                        updateLastMessageAction(message, action, result)
                        updateState(AssistantState.IDLE)
                    }
                }
            }
        }
    }

    private fun speakResponse(text: String) {
        updateState(AssistantState.SPEAKING)
        ttsManager?.speak(text) {
            _uiState.value.let { state ->
                if (state.assistantState == AssistantState.SPEAKING) {
                    updateState(AssistantState.IDLE)
                }
            }
        }
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    fun onDestroy() {
        speechJob.cancel()
        ttsManager?.shutdown()
        speechManager?.destroy()
    }
}