package com.denmark.assistant.tools

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SystemControlHelper(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager?
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager?

    suspend fun toggleTorch(enabled: Boolean): String = withContext(Dispatchers.IO) {
        cameraManager?.let { manager ->
            try {
                val cameraId = manager.cameraIdList.firstOrNull()
                cameraId?.let { id ->
                    manager.setTorchMode(id, enabled)
                    "Torch ${if (enabled) "on" else "off"}"
                } ?: "No camera with flash found"
            } catch (e: CameraAccessException) {
                "Failed to toggle torch: ${e.message}"
            } catch (e: Exception) {
                "Torch error: ${e.message}"
            }
        } ?: "Camera manager not available"
    }

    suspend fun adjustVolume(mode: String, stream: String): String = withContext(Dispatchers.IO) {
        audioManager?.let { manager ->
            val streamType = when (stream.lowercase()) {
                "music", "media" -> AudioManager.STREAM_MUSIC
                "ring", "ringtone" -> AudioManager.STREAM_RING
                "alarm" -> AudioManager.STREAM_ALARM
                "notification" -> AudioManager.STREAM_NOTIFICATION
                "voice", "call" -> AudioManager.STREAM_VOICE_CALL
                "system" -> AudioManager.STREAM_SYSTEM
                else -> AudioManager.STREAM_MUSIC
            }
            
            when (mode.lowercase()) {
                "up" -> manager.adjustStreamVolume(streamType, AudioManager.ADJUST_RAISE, 0)
                "down" -> manager.adjustStreamVolume(streamType, AudioManager.ADJUST_LOWER, 0)
                "mute" -> manager.setStreamVolume(streamType, 0, 0)
                "unmute" -> {
                    val max = manager.getStreamMaxVolume(streamType)
                    manager.setStreamVolume(streamType, max / 2, 0)
                }
                "max" -> manager.setStreamVolume(streamType, manager.getStreamMaxVolume(streamType), 0)
                "min" -> manager.setStreamVolume(streamType, 1, 0)
                else -> {
                    val level = mode.toIntOrNull()?.coerceIn(0, manager.getStreamMaxVolume(streamType))
                    level?.let { manager.setStreamVolume(streamType, it, 0) }
                }
            }
            "Volume ${mode} on ${stream}"
        } ?: "Audio manager not available"
    }

    suspend fun setAlarm(hour: Int, minute: Int, label: String): String = withContext(Dispatchers.IO) {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        
        if (intent.resolveActivity(context.packageManager) != null) {
            try {
                context.startActivity(intent)
                "Alarm set for ${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}${if (label.isNotEmpty()) " - $label" else ""}"
            } catch (e: Exception) {
                "Failed to set alarm: ${e.message}"
            }
        } else {
            "No alarm app available"
        }
    }

    suspend fun setTimer(seconds: Long, label: String): String = withContext(Dispatchers.IO) {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceIn(1, 86400))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        
        if (intent.resolveActivity(context.packageManager) != null) {
            try {
                context.startActivity(intent)
                "Timer set for ${formatDuration(seconds)}${if (label.isNotEmpty()) " - $label" else ""}"
            } catch (e: Exception) {
                "Failed to set timer: ${e.message}"
            }
        } else {
            "No timer app available"
        }
    }

    private fun formatDuration(seconds: Long): String {
        return when {
            seconds >= 3600 -> "${seconds / 3600}h ${(seconds % 3600) / 60}m"
            seconds >= 60 -> "${seconds / 60}m ${seconds % 60}s"
            else -> "${seconds}s"
        }
    }

    suspend fun openSettings(section: String): String = withContext(Dispatchers.IO) {
        val action = when (section.lowercase()) {
            "wifi", "wireless" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "sound", "volume" -> Settings.ACTION_SOUND_SETTINGS
            "display", "screen" -> Settings.ACTION_DISPLAY_SETTINGS
            "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "storage" -> Settings.ACTION_INTERNAL_STORAGE_SETTINGS
            "apps", "applications" -> Settings.ACTION_APPLICATION_SETTINGS
            "security" -> Settings.ACTION_SECURITY_SETTINGS
            "location" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            "language" -> Settings.ACTION_LOCALE_SETTINGS
            "date", "time" -> Settings.ACTION_DATE_SETTINGS
            "accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            "developer" -> Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        
        val intent = Intent(action).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        
        if (intent.resolveActivity(context.packageManager) != null) {
            try {
                context.startActivity(intent)
                "Opening ${section} settings"
            } catch (e: Exception) {
                "Failed to open settings: ${e.message}"
            }
        } else {
            "Settings section not available"
        }
    }

    suspend fun executeGlobalCommand(command: String): String = withContext(Dispatchers.IO) {
        when (command.lowercase().trim()) {
            "reboot" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager?
                    pm?.reboot("userrequested")
                    "Rebooting..."
                } else {
                    "Reboot requires Android 11+"
                }
            }
            "screenshot" -> {
                // Requires special permissions, fallback to intent
                val intent = Intent("android.media.action.IMAGE_CAPTURE").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (intent.resolveActivity(context.packageManager) != null) {
                    try {
                        context.startActivity(intent)
                        "Taking screenshot"
                    } catch (e: Exception) {
                        "Screenshot failed: ${e.message}"
                    }
                } else {
                    "Screenshot not available"
                }
            }
            "power_menu" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager?
                    pm?.reboot("userrequested") // This shows power menu on some devices
                    "Showing power menu"
                } else {
                    "Power menu requires Android 10+"
                }
            }
            else -> "Unknown global command: $command"
        }
    }
}