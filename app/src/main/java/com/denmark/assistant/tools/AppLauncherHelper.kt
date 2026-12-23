package com.denmark.assistant.tools

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppLauncherHelper(private val context: Context) {

    private val appAliases = mapOf(
        "youtube" to listOf("com.google.android.youtube", "YouTube", "yt"),
        "instagram" to listOf("com.instagram.android", "Instagram", "insta", "ig"),
        "whatsapp" to listOf("com.whatsapp", "WhatsApp", "wa"),
        "camera" to listOf("com.android.camera", "com.google.android.GoogleCamera", "Camera", "cam"),
        "calculator" to listOf("com.android.calculator2", "com.google.android.calculator", "Calculator", "calc"),
        "chrome" to listOf("com.android.chrome", "Chrome", "browser"),
        "maps" to listOf("com.google.android.apps.maps", "Maps", "Google Maps", "gmaps"),
        "settings" to listOf("com.android.settings", "Settings"),
        "spotify" to listOf("com.spotify.music", "Spotify"),
        "phone" to listOf("com.android.dialer", "com.google.android.dialer", "Phone", "Dialer"),
        "messages" to listOf("com.android.mms", "com.google.android.apps.messaging", "Messages", "SMS"),
        "gallery" to listOf("com.android.gallery3d", "com.google.android.apps.photos", "Gallery", "Photos"),
        "calendar" to listOf("com.android.calendar", "com.google.android.calendar", "Calendar"),
        "clock" to listOf("com.android.deskclock", "com.google.android.deskclock", "Clock", "Alarm"),
        "files" to listOf("com.android.documentsui", "com.google.android.apps.nbu.files", "Files", "File Manager"),
        "gmail" to listOf("com.google.android.gm", "Gmail"),
        "drive" to listOf("com.google.android.apps.docs", "Drive"),
        "photos" to listOf("com.google.android.apps.photos", "Photos"),
        "play store" to listOf("com.android.vending", "Play Store", "PlayStore"),
        "youtube music" to listOf("com.google.android.apps.youtube.music", "YouTube Music", "ytmusic"),
    )

    suspend fun launch(appName: String): String = withContext(Dispatchers.IO) {
        val normalized = appName.lowercase().trim()
        
        // Check aliases first
        val packageName = appAliases.entries.firstOrNull { (_, aliases) ->
            aliases.any { it.lowercase() == normalized || normalized.contains(it.lowercase()) }
        }?.key?.let { appAliases[it]?.first() }
        
        if (packageName != null) {
            return@withContext launchByPackage(packageName)
        }
        
        // Fuzzy match against installed apps
        val pm = context.packageManager
        val queryIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = pm.queryIntentActivities(queryIntent, 0)
        
        val bestMatch = apps.maxByOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase()
            val pkg = info.activityInfo.packageName.lowercase()
            when {
                label == normalized -> 100
                label.contains(normalized) -> 80
                pkg.contains(normalized) -> 60
                normalized.contains(label) -> 40
                else -> 0
            }
        }
        
        bestMatch?.let {
            val pkg = it.activityInfo.packageName
            return@withContext launchByPackage(pkg)
        }
        
        "Could not find app: $appName"
    }

    private fun launchByPackage(packageName: String): String {
        return try {
            val pm = context.packageManager
            val intent = pm.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            intent?.let {
                context.startActivity(it)
                "Launching ${packageName}"
            } ?: "No launch intent for $packageName"
        } catch (e: Exception) {
            "Failed to launch $packageName: ${e.message}"
        }
    }

    suspend fun getInstalledApps(): List<String> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val queryIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        pm.queryIntentActivities(queryIntent, 0)
            .map { it.loadLabel(pm).toString() }
            .distinct()
            .sorted()
    }
}