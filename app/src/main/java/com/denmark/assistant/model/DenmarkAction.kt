package com.denmark.assistant.model

import kotlinx.serialization.Serializable

sealed interface DenmarkAction {
    @Serializable
    data class None : DenmarkAction

    @Serializable
    data class YouTubeSearch(val query: String) : DenmarkAction

    @Serializable
    data class YouTubePlay(val query: String) : DenmarkAction

    @Serializable
    data class OpenApp(val appName: String) : DenmarkAction

    @Serializable
    data class Dial(val phoneNumber: String) : DenmarkAction

    @Serializable
    data class Call(val phoneNumber: String) : DenmarkAction

    @Serializable
    data class Sms(val phoneNumber: String, val message: String) : DenmarkAction

    @Serializable
    data class WhatsApp(val phoneNumber: String, val message: String) : DenmarkAction

    @Serializable
    data class WebSearch(val query: String) : DenmarkAction

    @Serializable
    data class OpenUrl(val url: String) : DenmarkAction

    @Serializable
    data class MapsNavigate(val destination: String) : DenmarkAction

    @Serializable
    data class Torch(val enabled: Boolean) : DenmarkAction

    @Serializable
    data class Volume(
        val mode: String, // "up", "down", "set", "mute", "unmute"
        val stream: String = "music"
    ) : DenmarkAction

    @Serializable
    data class SetAlarm(val hour: Int, val minute: Int, val label: String = "") : DenmarkAction

    @Serializable
    data class SetTimer(val seconds: Long, val label: String = "") : DenmarkAction

    @Serializable
    data class OpenSettings(val section: String) : DenmarkAction

    @Serializable
    data class AccessibilityClick(val targetText: String) : DenmarkAction

    @Serializable
    data class AccessibilityTap(val x: Float, val y: Float) : DenmarkAction

    @Serializable
    data class AccessibilitySwipe(
        val startX: Float,
        val startY: Float,
        val endX: Float,
        val endY: Float,
        val durationMs: Long = 350L
    ) : DenmarkAction

    @Serializable
    data class AccessibilityScroll(val direction: String) : DenmarkAction // "up", "down", "left", "right"

    @Serializable
    data class AccessibilityType(val text: String) : DenmarkAction

    @Serializable
    data class SystemGlobal(val command: String) : DenmarkAction
}