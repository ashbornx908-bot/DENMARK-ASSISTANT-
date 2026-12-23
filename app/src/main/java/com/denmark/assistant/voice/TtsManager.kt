package com.denmark.assistant.voice

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.denmark.assistant.network.ElevenLabsClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference

class TtsManager(
    private val context: Context,
    private var elevenLabsClient: ElevenLabsClient?,
    private var forceAndroidTts: Boolean,
    private var pitch: Float,
    private var rate: Float,
    private val scope: CoroutineScope
) {

    private var androidTts: TextToSpeech? = null
    private val mediaPlayerRef = AtomicReference<MediaPlayer?>(null)
    private val currentJob = AtomicReference<Job?>(null)
    private var isInitialized = false
    private var initializationListener: ((Boolean) -> Unit)? = null

    init {
        initializeAndroidTts()
    }

    private fun initializeAndroidTts() {
        androidTts = TextToSpeech(context, { status ->
            if (status == TextToSpeech.SUCCESS) {
                val langResult = androidTts?.setLanguage(Locale.getDefault()) ?: TextToSpeech.LANG_MISSING_DATA
                isInitialized = langResult >= TextToSpeech.LANG_AVAILABLE
                if (isInitialized) {
                    androidTts?.setPitch(pitch)
                    androidTts?.setSpeechRate(rate)
                    androidTts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onDone(utteranceId: String?) {
                            scope.launch(Dispatchers.Main) {
                                onPlaybackComplete()
                            }
                        }
                        override fun onError(utteranceId: String?) {
                            scope.launch(Dispatchers.Main) {
                                onPlaybackComplete()
                            }
                        }
                        override fun onStart(utteranceId: String?) {}
                    })
                }
            } else {
                isInitialized = false
            }
            initializationListener?.let { it(isInitialized) }
            initializationListener = null
        })
    }

    fun speak(text: String, onComplete: () -> Unit) {
        stop()
        
        val job = scope.launch(Dispatchers.IO) {
            val client = elevenLabsClient
            if (!forceAndroidTts && client != null) {
                val result = client.synthesizeSpeech(text, context)
                withContext(Dispatchers.Main) {
                    when (result) {
                        is Result.Success -> playAudioFile(result.value, onComplete)
                        is Result.Failure -> {
                            fallbackToAndroidTts(text, onComplete)
                        }
                    }
                }
            } else {
                withContext(Dispatchers.Main) {
                    fallbackToAndroidTts(text, onComplete)
                }
            }
        }
        currentJob.set(job)
    }

    private fun fallbackToAndroidTts(text: String, onComplete: () -> Unit) {
        if (isInitialized && androidTts != null) {
            val utteranceId = "denmark_${System.currentTimeMillis()}"
            androidTts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            // Store completion callback
            pendingCompletion = onComplete
        } else {
            onComplete()
        }
    }

    private var pendingCompletion: (() -> Unit)? = null

    private fun onPlaybackComplete() {
        pendingCompletion?.invoke()
        pendingCompletion = null
    }

    private fun playAudioFile(file: java.io.File, onComplete: () -> Unit) {
        val mediaPlayer = MediaPlayer().apply {
            setOnCompletionListener {
                it.release()
                mediaPlayerRef.set(null)
                onComplete()
            }
            setOnErrorListener { _, _, _ ->
                it.release()
                mediaPlayerRef.set(null)
                onComplete()
                true
            }
            setDataSource(file.absolutePath)
            prepareAsync()
            setOnPreparedListener { it.start() }
        }
        mediaPlayerRef.set(mediaPlayer)
    }

    fun stop() {
        currentJob.getAndSet(null)?.cancel()
        
        mediaPlayerRef.getAndSet(null)?.apply {
            if (isPlaying) stop()
            release()
        }
        
        androidTts?.stop()
        androidTts?.shutdown()
        // Re-initialize for next use
        initializeAndroidTts()
    }

    fun updateSettings(pitch: Float, rate: Float) {
        this.pitch = pitch
        this.rate = rate
        androidTts?.setPitch(pitch)
        androidTts?.setSpeechRate(rate)
    }

    fun setElevenLabsClient(client: ElevenLabsClient?) {
        this.elevenLabsClient = client
    }

    fun setForceAndroidTts(force: Boolean) {
        this.forceAndroidTts = force
    }

    fun shutdown() {
        stop()
        androidTts?.shutdown()
        androidTts = null
    }

    companion object {
        const val ENGINE_ELEVENLABS = "elevenlabs"
        const val ENGINE_ANDROID = "android"
    }
}