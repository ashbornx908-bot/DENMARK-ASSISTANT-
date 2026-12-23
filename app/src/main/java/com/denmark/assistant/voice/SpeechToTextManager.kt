package com.denmark.assistant.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SpeechToTextManager(
    private val context: Context,
    private val language: String,
    private val onResult: (String, Boolean) -> Unit,
    private val onRmsUpdate: (Float) -> Unit,
    private val onError: (Int) -> Unit,
    private val onListeningChange: (Boolean) -> Unit,
    private val scope: CoroutineScope
) : LifecycleObserver, RecognitionListener {

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    val partialText: MutableStateFlow<String> = MutableStateFlow("")
    val rmsLevel: MutableStateFlow<Float> = MutableStateFlow(0f)

    init {
        initializeRecognizer()
    }

    private fun initializeRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer?.setRecognitionListener(this)
        }
    }

    fun startListening() {
        if (isListening) return
        
        val recognizer = speechRecognizer ?: return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        
        isListening = true
        onListeningChange(true)
        recognizer.startListening(intent)
    }

    fun stopListening() {
        if (!isListening) return
        speechRecognizer?.stopListening()
        isListening = false
        onListeningChange(false)
    }

    fun destroy() {
        stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    override fun onReadyForSpeech(params: Bundle?) {}

    override fun onBeginningOfSpeech() {}

    override fun onRmsChanged(rmsdB: Float) {
        val normalized = (rmsdB + 60f) / 60f // Convert dB to 0-1 range
        rmsLevel.value = normalized.coerceIn(0f, 1f)
        onRmsUpdate(rmsLevel.value)
    }

    override fun onBufferReceived(buffer: ByteArray?) {}

    override fun onEndOfSpeech() {}

    override fun onError(error: Int) {
        isListening = false
        onListeningChange(false)
        onError(error)
    }

    override fun onResults(results: Bundle?) {
        isListening = false
        onListeningChange(false)
        
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        matches?.firstOrNull()?.let { text ->
            onResult(text, true)
        }
    }

    override fun onPartialResults(partialResults: Bundle?) {
        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        matches?.firstOrNull()?.let { text ->
            partialText.value = text
            onResult(text, false)
        }
    }

    override fun onEvent(eventType: Int, params: Bundle?) {}

    @OnLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    fun onDestroy() {
        destroy()
    }
}