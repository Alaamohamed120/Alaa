package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "SpeechRecController"

sealed interface SpeechListenState {
    data object Idle : SpeechListenState
    data object Listening : SpeechListenState
    data class Partial(val text: String) : SpeechListenState
    data class Result(val text: String) : SpeechListenState
    data class Error(val messageAr: String) : SpeechListenState
}

class SpeechRecognitionController(context: Context) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow<SpeechListenState>(SpeechListenState.Idle)
    val state: StateFlow<SpeechListenState> = _state.asStateFlow()

    private val _rmsDb = MutableStateFlow(0f)
    val rmsDb: StateFlow<Float> = _rmsDb.asStateFlow()

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(appContext)

    fun startListening(accent: String = "US") {
        if (!isAvailable()) {
            _state.value = SpeechListenState.Error(
                "خدمة التعرف على الصوت غير متوفرة على هذا الجهاز. يمكنك استخدام ميزة التقييم اليدوي أو المحادثة النصية."
            )
            return
        }
        stopListening()
        try {
            val sr = SpeechRecognizer.createSpeechRecognizer(appContext)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = SpeechListenState.Listening
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    _rmsDb.value = rmsdB.coerceIn(0f, 12f)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    _rmsDb.value = 0f
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "لم أسمع الكلمات بوضوح، جرّب مرة أخرى."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "انتهى وقت الاستماع. اضغط المايك وتحدث فوراً."
                        SpeechRecognizer.ERROR_AUDIO -> "مشكلة في الميكروفون."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يرجى السماح بصلاحية الميكروفون."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "التعرف الصوتي السحابي يحتاج اتصال بالإنترنت حالياً."
                        else -> "حدث خطأ بسيط في الاستماع، حاول مجدداً."
                    }
                    Log.w(TAG, "SpeechRecognizer error=$error")
                    _state.value = SpeechListenState.Error(msg)
                }

                override fun onResults(results: Bundle?) {
                    _rmsDb.value = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull().orEmpty()
                    if (best.isBlank()) {
                        _state.value = SpeechListenState.Error("لم أتمكن من التقاط صوتك، حاول مرة أخرى.")
                    } else {
                        _state.value = SpeechListenState.Result(best)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) {
                        _state.value = SpeechListenState.Partial(text)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            recognizer = sr

            val langTag = if (accent.equals("UK", ignoreCase = true)) "en-GB" else "en-US"
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            _state.value = SpeechListenState.Listening
            sr.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            _state.value = SpeechListenState.Error("تعذر تشغيل الميكروفون حالياً.")
        }
    }

    fun reset() {
        _state.value = SpeechListenState.Idle
        _rmsDb.value = 0f
    }

    fun stopListening() {
        try {
            recognizer?.stopListening()
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
        _rmsDb.value = 0f
    }
}
