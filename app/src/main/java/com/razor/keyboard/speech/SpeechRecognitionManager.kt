package com.razor.keyboard.speech

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

sealed class VoiceState {
    object Idle : VoiceState()
    object Listening : VoiceState()
    data class Success(val text: String) : VoiceState()
    data class Error(val message: String) : VoiceState()
}

class SpeechRecognitionManager(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private val _voiceState = MutableStateFlow<VoiceState>(VoiceState.Idle)
    val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionGeneration = AtomicInteger(0)
    private val isActiveSession = AtomicBoolean(false)

    @Volatile
    var isContinuousListening: Boolean = false
        private set

    var onResultReceived: ((String) -> Unit)? = null

    fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    private fun runOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    fun startListening(continuous: Boolean = true) {
        if (!hasRecordAudioPermission()) {
            _voiceState.value = VoiceState.Error("Microphone permission required")
            return
        }

        if (!isRecognitionAvailable()) {
            _voiceState.value = VoiceState.Error("Speech recognition not available on device")
            return
        }

        runOnMain {
            isActiveSession.set(true)
            isContinuousListening = continuous
            val generation = sessionGeneration.incrementAndGet()
            startSpeechSessionOnMain(generation)
        }
    }

    private fun teardownRecognizerOnly() {
        val existing = speechRecognizer ?: return
        speechRecognizer = null
        try {
            existing.stopListening()
        } catch (_: Exception) {
        }
        try {
            existing.cancel()
        } catch (_: Exception) {
        }
        try {
            existing.destroy()
        } catch (_: Exception) {
        }
    }

    private fun startSpeechSessionOnMain(expectedGeneration: Int) {
        if (!isActiveSession.get() || sessionGeneration.get() != expectedGeneration) {
            return
        }

        teardownRecognizerOnly()

        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                private fun isStale(): Boolean {
                    return !isActiveSession.get() || sessionGeneration.get() != expectedGeneration
                }

                override fun onReadyForSpeech(params: Bundle?) {
                    if (isStale()) return
                    _voiceState.value = VoiceState.Listening
                }

                override fun onBeginningOfSpeech() {
                    if (isStale()) return
                    _voiceState.value = VoiceState.Listening
                }

                override fun onRmsChanged(rmsdB: Float) {}

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    if (isStale()) return
                    if (isContinuousListening) {
                        scheduleRestart(expectedGeneration)
                    } else {
                        stopListening()
                    }
                }

                override fun onError(error: Int) {
                    if (isStale()) return
                    if (!isContinuousListening) {
                        val errorMsg = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                            SpeechRecognizer.ERROR_CLIENT -> "Client error"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permission error"
                            SpeechRecognizer.ERROR_NETWORK -> "Network error"
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                            SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized"
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Service busy"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
                            else -> "Speech recognition error ($error)"
                        }
                        teardownRecognizerOnly()
                        isActiveSession.set(false)
                        _voiceState.value = VoiceState.Error(errorMsg)
                    } else if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        scheduleRestart(expectedGeneration)
                    } else {
                        // Fatal or permission error terminates continuous listening cleanly
                        stopListening()
                    }
                }

                override fun onResults(results: Bundle?) {
                    if (isStale()) return
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spokenText = matches?.firstOrNull() ?: ""
                    if (spokenText.isNotBlank()) {
                        _voiceState.value = VoiceState.Success(spokenText)
                        onResultReceived?.invoke(spokenText)
                    }
                    if (isContinuousListening && !isStale()) {
                        scheduleRestart(expectedGeneration)
                    } else {
                        stopListening()
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (isStale()) return
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull() ?: ""
                    if (text.isNotBlank()) {
                        _voiceState.value = VoiceState.Success(text)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }

            recognizer.startListening(intent)
            _voiceState.value = VoiceState.Listening
        } catch (e: Exception) {
            isActiveSession.set(false)
            isContinuousListening = false
            teardownRecognizerOnly()
            _voiceState.value = VoiceState.Error(e.localizedMessage ?: "Failed to start speech recognition")
        }
    }

    private fun scheduleRestart(expectedGeneration: Int) {
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.postDelayed({
            if (isActiveSession.get() && isContinuousListening && sessionGeneration.get() == expectedGeneration) {
                startSpeechSessionOnMain(expectedGeneration)
            }
        }, 300)
    }

    fun stopListening() {
        isActiveSession.set(false)
        isContinuousListening = false
        sessionGeneration.incrementAndGet()
        mainHandler.removeCallbacksAndMessages(null)
        _voiceState.value = VoiceState.Idle
        runOnMain {
            teardownRecognizerOnly()
            _voiceState.value = VoiceState.Idle
        }
    }

    fun resetState() {
        stopListening()
    }

    fun destroy() {
        stopListening()
    }
}
