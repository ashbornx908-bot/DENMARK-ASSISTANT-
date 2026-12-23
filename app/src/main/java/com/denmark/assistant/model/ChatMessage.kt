package com.denmark.assistant.model

import androidx.compose.foundation.layout.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import kotlinx.serialization.Serializable

@Serializable
data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val action: DenmarkAction? = null,
    val actionResult: String? = null
) {
    fun getActionBadge(): String? {
        return action?.let { action ->
            when (action) {
                is DenmarkAction.YouTubeSearch -> "YouTube"
                is DenmarkAction.YouTubePlay -> "YouTube"
                is DenmarkAction.OpenApp -> "App"
                is DenmarkAction.Dial, is DenmarkAction.Call -> "Call"
                is DenmarkAction.Sms -> "SMS"
                is DenmarkAction.WhatsApp -> "WhatsApp"
                is DenmarkAction.WebSearch -> "Web"
                is DenmarkAction.OpenUrl -> "Web"
                is DenmarkAction.MapsNavigate -> "Maps"
                is DenmarkAction.Torch -> "System"
                is DenmarkAction.Volume -> "System"
                is DenmarkAction.SetAlarm -> "System"
                is DenmarkAction.SetTimer -> "System"
                is DenmarkAction.OpenSettings -> "System"
                is DenmarkAction.AccessibilityClick -> "System"
                is DenmarkAction.AccessibilityTap -> "System"
                is DenmarkAction.AccessibilitySwipe -> "System"
                is DenmarkAction.AccessibilityScroll -> "System"
                is DenmarkAction.AccessibilityType -> "System"
                is DenmarkAction.SystemGlobal -> "System"
                else -> null
            }
        }
    }
}