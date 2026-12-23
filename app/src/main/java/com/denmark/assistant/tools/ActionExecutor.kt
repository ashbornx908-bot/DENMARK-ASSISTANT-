package com.denmark.assistant.tools

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.denmark.assistant.model.DenmarkAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ActionExecutor(
    private val context: Context,
    private val youtubeHelper: YouTubeHelper,
    private val appLauncherHelper: AppLauncherHelper,
    private val systemControlHelper: SystemControlHelper,
    private val communicationHelper: CommunicationHelper,
    private val webSearchHelper: WebSearchHelper,
    private val accessibilityService: DenmarkAccessibilityService?
) {

    suspend fun execute(action: DenmarkAction): String = withContext(Dispatchers.IO) {
        return@withContext when (action) {
            is DenmarkAction.None -> "No action needed"
            is DenmarkAction.YouTubeSearch -> youtubeHelper.search(action.query)
            is DenmarkAction.YouTubePlay -> youtubeHelper.play(action.query, accessibilityService)
            is DenmarkAction.OpenApp -> appLauncherHelper.launch(action.appName)
            is DenmarkAction.Dial -> communicationHelper.dial(action.phoneNumber)
            is DenmarkAction.Call -> communicationHelper.call(action.phoneNumber)
            is DenmarkAction.Sms -> communicationHelper.sendSms(action.phoneNumber, action.message)
            is DenmarkAction.WhatsApp -> communicationHelper.sendWhatsApp(action.phoneNumber, action.message)
            is DenmarkAction.WebSearch -> webSearchHelper.search(action.query)
            is DenmarkAction.OpenUrl -> webSearchHelper.openUrl(action.url)
            is DenmarkAction.MapsNavigate -> webSearchHelper.navigate(action.destination)
            is DenmarkAction.Torch -> systemControlHelper.toggleTorch(action.enabled)
            is DenmarkAction.Volume -> systemControlHelper.adjustVolume(action.mode, action.stream)
            is DenmarkAction.SetAlarm -> systemControlHelper.setAlarm(action.hour, action.minute, action.label)
            is DenmarkAction.SetTimer -> systemControlHelper.setTimer(action.seconds, action.label)
            is DenmarkAction.OpenSettings -> systemControlHelper.openSettings(action.section)
            is DenmarkAction.AccessibilityClick -> accessibilityService?.clickByText(action.targetText) ?: "Accessibility not enabled"
            is DenmarkAction.AccessibilityTap -> accessibilityService?.tapByCoordinates(action.x, action.y) ?: "Accessibility not enabled"
            is DenmarkAction.AccessibilitySwipe -> accessibilityService?.swipeByCoordinates(action.startX, action.startY, action.endX, action.endY, action.durationMs) ?: "Accessibility not enabled"
            is DenmarkAction.AccessibilityScroll -> accessibilityService?.scroll(action.direction) ?: "Accessibility not enabled"
            is DenmarkAction.AccessibilityType -> accessibilityService?.typeText(action.text) ?: "Accessibility not enabled"
            is DenmarkAction.SystemGlobal -> systemControlHelper.executeGlobalCommand(action.command)
        }
    }

    fun hasCallPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, android.Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
    }
}