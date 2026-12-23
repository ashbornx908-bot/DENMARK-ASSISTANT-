package com.denmark.assistant.model

import androidx.compose.foundation.layout.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class DenmarkUiState(
    val assistantState: AssistantState = AssistantState.IDLE,
    val messages: List<ChatMessage> = emptyList(),
    val partialTranscript: String = "",
    val rmsLevel: Float = 0f,
    val errorMessage: String? = null,
    val isAccessibilityConnected: Boolean = false,
    val geminiApiKeyStatus: ApiTestResult? = null,
    val elevenLabsApiKeyStatus: ApiTestResult? = null,
    val showSettings: Boolean = false
) {
    companion object {
        val empty = DenmarkUiState()
    }
}