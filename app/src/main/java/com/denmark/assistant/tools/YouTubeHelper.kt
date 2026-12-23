package com.denmark.assistant.tools

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.denmark.assistant.service.DenmarkAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class YouTubeHelper(private val context: Context) {

    private val youtubePackage = "com.google.android.youtube"
    private val autoClickDelayMs = 1200L

    suspend fun search(query: String): String = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage(youtubePackage)
            putExtra("query", query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        
        if (isPackageAvailable(youtubePackage)) {
            try {
                context.startActivity(intent)
                "Searching YouTube for '$query'"
            } catch (e: Exception) {
                fallbackToBrowserSearch(query)
            }
        } else {
            fallbackToBrowserSearch(query)
        }
    }

    suspend fun play(query: String, accessibilityService: DenmarkAccessibilityService?): String = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage(youtubePackage)
            putExtra("query", query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        
        if (isPackageAvailable(youtubePackage)) {
            try {
                context.startActivity(intent)
                
                // Try media play from search intent
                val mediaIntent = Intent("android.media.action.MEDIA_PLAY_FROM_SEARCH").apply {
                    putExtra(android.media.MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/video")
                    putExtra(android.media.MediaStore.EXTRA_MEDIA_TITLE, query)
                    putExtra(android.media.MediaStore.EXTRA_MEDIA_ARTIST, "")
                    putExtra(android.media.MediaStore.EXTRA_MEDIA_ALBUM, "")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                
                if (mediaIntent.resolveActivity(context.packageManager) != null) {
                    try {
                        context.startActivity(mediaIntent)
                    } catch (e: Exception) {
                        // Ignore, fallback below
                    }
                }
                
                // Auto-click first result if enabled and accessibility available
                if (accessibilityService != null && accessibilityService.isConnected) {
                    Handler(Looper.getMainLooper()).postDelayed({
                        accessibilityService.clickByText(query)
                    }, autoClickDelayMs)
                }
                
                "Playing '$query' on YouTube"
            } catch (e: Exception) {
                fallbackToBrowserSearch(query)
            }
        } else {
            fallbackToBrowserSearch(query)
        }
    }

    private fun fallbackToBrowserSearch(query: String): String {
        val url = "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
            "Opening YouTube search for '$query' in browser"
        } catch (e: Exception) {
            "Failed to open YouTube: ${e.message}"
        }
    }

    private fun isPackageAvailable(packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }
}