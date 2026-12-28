package com.ludet.language_dna.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class NativeSpeechRecognizer(
    private val context: Context,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private var isListening = false

    fun isInlineRecognitionAvailable(): Boolean {
        if (SpeechRecognizer.isRecognitionAvailable(context)) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        }
        return false
    }

    fun startListening(localeTag: String) {
        if (isListening) {
            stopListening()
            return
        }

        val activeRecognizer = ensureRecognizer()
        if (activeRecognizer == null) {
            onError("Speech recognition service is not available on this device.")
            return
        }

        val intent = buildRecognizerIntent(localeTag = localeTag, prompt = null)
        runCatching {
            isListening = true
            onListeningChanged(true)
            activeRecognizer.startListening(intent)
        }.onFailure { throwable ->
            isListening = false
            onListeningChanged(false)
            onError("Could not start voice recording: ${throwable.localizedMessage ?: "unknown error"}")
        }
    }

    fun stopListening() {
        if (!isListening) return
        runCatching {
            recognizer?.stopListening()
        }
        isListening = false
        onListeningChanged(false)
    }

    fun cancel() {
        runCatching {
            recognizer?.cancel()
        }
        isListening = false
        onListeningChanged(false)
    }

    fun destroy() {
        runCatching {
            recognizer?.destroy()
        }
        recognizer = null
        isListening = false
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        recognizer?.let { return it }

        val created = when {
            SpeechRecognizer.isRecognitionAvailable(context) -> {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(context) -> {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            }
            else -> null
        } ?: return null

        created.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                onListeningChanged(true)
            }

            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                isListening = false
                onListeningChanged(false)
            }

            override fun onError(error: Int) {
                isListening = false
                onListeningChanged(false)
                if (error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                    destroy()
                }
                onError(errorMessageFor(error))
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                onListeningChanged(false)
                val transcript = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!transcript.isNullOrEmpty()) {
                    onFinalResult(transcript)
                } else {
                    onError("Didn't catch that — try speaking again.")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!partial.isNullOrEmpty()) {
                    onPartialResult(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        recognizer = created
        return created
    }

    companion object {
        fun buildRecognizerIntent(localeTag: String, prompt: String?): Intent =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                if (localeTag.isNotBlank()) {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                }
                if (!prompt.isNullOrBlank()) {
                    putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    putExtra(
                        RecognizerIntent.EXTRA_ENABLE_FORMATTING,
                        RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY
                    )
                }
            }

        private fun errorMessageFor(errorCode: Int): String = when (errorCode) {
            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error — check microphone access."
            SpeechRecognizer.ERROR_CLIENT -> "Speech recognizer was interrupted — tap Record to try again."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice recording."
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during speech recognition. Check your connection or try System Voice."
            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch any words — tap Record and try again."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy — wait a moment and try again."
            SpeechRecognizer.ERROR_SERVER -> "Speech recognition service returned an error — try again."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected — tap Record and start speaking."
            else -> "Speech recognition error (code $errorCode)."
        }
    }
}
