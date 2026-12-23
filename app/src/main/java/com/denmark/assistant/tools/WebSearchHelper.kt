package com.denmark.assistant.tools

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WebSearchHelper(private val context: Context) {

    suspend fun search(query: String): String = withContext(Dispatchers.IO) {
        val encodedQuery = Uri.encode(query)
        val url = "https://www.google.com/search?q=$encodedQuery"
        openUrl(url)
    }

    suspend fun openUrl(url: String): String = withContext(Dispatchers.IO) {
        var sanitizedUrl = url.trim()
        if (!sanitizedUrl.startsWith("http://") && !sanitizedUrl.startsWith("https://")) {
            sanitizedUrl = "https://$sanitizedUrl"
        }
        
        val uri = Uri.parse(sanitizedUrl)
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        
        if (intent.resolveActivity(context.packageManager) != null) {
            try {
                context.startActivity(intent)
                "Opening $sanitizedUrl"
            } catch (e: Exception) {
                "Failed to open URL: ${e.message}"
            }
        } else {
            "No browser available"
        }
    }

    suspend fun navigate(destination: String): String = withContext(Dispatchers.IO) {
        val encodedDest = Uri.encode(destination)
        
        // Try Google Maps navigation intent first
        var intent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$encodedDest")).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        
        if (intent.resolveActivity(context.packageManager) == null) {
            // Fallback to geo: URI
            intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encodedDest")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        
        if (intent.resolveActivity(context.packageManager) == null) {
            // Final fallback to browser
            val url = "https://www.google.com/maps/dir/?api=1&destination=$encodedDest"
            intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        
        try {
            context.startActivity(intent)
            "Navigating to $destination"
        } catch (e: Exception) {
            "Failed to navigate: ${e.message}"
        }
    }
}