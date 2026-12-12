package com.example.ui.tutor

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AiTutorRepository
import com.example.data.model.CefrLevel
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "AiTutorVM"

data class TutorChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val arabicExplanation: String? = null,
    val isExplaining: Boolean = false,
)

sealed interface TutorStreamState {
    data object Idle : TutorStreamState
    data object Loading : TutorStreamState
    data class Streaming(val partialText: String) : TutorStreamState
    data class Error(val message: String) : TutorStreamState
}

class AiTutorViewModel(
    private val aiRepo: AiTutorRepository = AiTutorRepository(),
) : ViewModel() {

    private val _scenarioTitle = MutableStateFlow("University Campus Chat")
    val scenarioTitle: StateFlow<String> = _scenarioTitle.asStateFlow()

    private val _messages = MutableStateFlow(
        listOf(
            TutorChatMessage(
                id = "welcome_1",
                fromUser = false,
                text = "Hi! I am your NileSpeak speaking partner. What is your name, and what do you study at university?",
            )
        )
    )
    val messages: StateFlow<List<TutorChatMessage>> = _messages.asStateFlow()

    private val _streamState = MutableStateFlow<TutorStreamState>(TutorStreamState.Idle)
    val streamState: StateFlow<TutorStreamState> = _streamState.asStateFlow()

    private val chatHistory = mutableListOf<Content>(
        content("model") {
            text("Hi! I am your NileSpeak speaking partner. What is your name, and what do you study at university?")
        }
    )

    fun startScenario(scenario: String, openerEn: String) {
        _scenarioTitle.value = scenario
        chatHistory.clear()
        chatHistory.add(content("model") { text(openerEn) })
        _messages.value = listOf(
            TutorChatMessage(
                id = "opener_${System.currentTimeMillis()}",
                fromUser = false,
                text = openerEn,
            )
        )
        _streamState.value = TutorStreamState.Idle
    }

    fun sendMessage(userText: String, level: CefrLevel) {
        val trimmed = userText.trim()
        if (trimmed.isBlank() || _streamState.value is TutorStreamState.Loading || _streamState.value is TutorStreamState.Streaming) {
            return
        }

        val userMsg = TutorChatMessage(
            id = "u_${System.currentTimeMillis()}",
            fromUser = true,
            text = trimmed,
        )
        _messages.value = _messages.value + userMsg
        _streamState.value = TutorStreamState.Loading

        viewModelScope.launch {
            try {
                val reply = aiRepo.sendTurnStream(
                    level = level,
                    scenarioTitle = _scenarioTitle.value,
                    history = chatHistory.toList(),
                    userMessage = trimmed,
                    onPartialText = { partial ->
                        _streamState.value = TutorStreamState.Streaming(partial)
                    },
                )
                if (reply.isNotBlank()) {
                    chatHistory.add(content("user") { text(trimmed) })
                    chatHistory.add(content("model") { text(reply) })
                    _messages.value = _messages.value + TutorChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        fromUser = false,
                        text = reply,
                    )
                    _streamState.value = TutorStreamState.Idle
                } else {
                    _streamState.value = TutorStreamState.Error("لم يتم استلام رد من المعلم الذكي. حاول مرة أخرى.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Tutor timed out", e)
                _streamState.value = TutorStreamState.Error("انتهى وقت الاتصال بالمعلم الذكي. تأكد من الإنترنت وحاول مجدداً.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Tutor failed", e)
                _streamState.value = TutorStreamState.Error(e.localizedMessage ?: "تعذر الاتصال بالمعلم الذكي.")
            }
        }
    }

    fun requestArabicExplanation(messageId: String, level: CefrLevel) {
        val target = _messages.value.firstOrNull { it.id == messageId } ?: return
        if (target.fromUser || target.isExplaining || !target.arabicExplanation.isNullOrBlank()) return

        _messages.value = _messages.value.map {
            if (it.id == messageId) it.copy(isExplaining = true) else it
        }

        viewModelScope.launch {
            try {
                val explanation = aiRepo.explainInArabic(level, target.text)
                _messages.value = _messages.value.map {
                    if (it.id == messageId) it.copy(isExplaining = false, arabicExplanation = explanation) else it
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Explain in Arabic failed", e)
                _messages.value = _messages.value.map {
                    if (it.id == messageId) it.copy(isExplaining = false) else it
                }
                _streamState.value = TutorStreamState.Error(e.localizedMessage ?: "تعذر الشرح بالعربية الآن.")
            }
        }
    }
}
