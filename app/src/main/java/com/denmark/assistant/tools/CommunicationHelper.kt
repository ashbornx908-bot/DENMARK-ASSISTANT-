package com.denmark.assistant.tools

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CommunicationHelper(
    private val context: Context,
    private val useDirectCall: Boolean
) {

    private val whatsappPackage = "com.whatsapp"

    suspend fun dial(phoneNumber: String): String = withContext(Dispatchers.IO) {
        val cleaned = cleanPhoneNumber(phoneNumber)
        val uri = Uri.parse("tel:$cleaned")
        val intent = Intent(Intent.ACTION_DIAL, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        
        if (intent.resolveActivity(context.packageManager) != null) {
            try {
                context.startActivity(intent)
                "Opening dialer for $cleaned"
            } catch (e: Exception) {
                "Failed to open dialer: ${e.message}"
            }
        } else {
            "No dialer app available"
        }
    }

    suspend fun call(phoneNumber: String): String = withContext(Dispatchers.IO) {
        val cleaned = cleanPhoneNumber(phoneNumber)
        
        if (useDirectCall) {
            val uri = Uri.parse("tel:$cleaned")
            val intent = Intent(Intent.ACTION_CALL, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            
            if (intent.resolveActivity(context.packageManager) != null) {
                try {
                    context.startActivity(intent)
                    "Calling $cleaned"
                } catch (e: Exception) {
                    "Failed to call: ${e.message}"
                }
            } else {
                "Call permission not granted or no phone app"
            }
        } else {
            dial(phoneNumber)
        }
    }

    suspend fun sendSms(phoneNumber: String, message: String): String = withContext(Dispatchers.IO) {
        val cleaned = cleanPhoneNumber(phoneNumber)
        val uri = Uri.parse("smsto:$cleaned")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        
        if (intent.resolveActivity(context.packageManager) != null) {
            try {
                context.startActivity(intent)
                "Opening SMS to $cleaned"
            } catch (e: Exception) {
                "Failed to open SMS: ${e.message}"
            }
        } else {
            "No SMS app available"
        }
    }

    suspend fun sendWhatsApp(phoneNumber: String, message: String): String = withContext(Dispatchers.IO) {
        var cleaned = cleanPhoneNumber(phoneNumber)
        
        // Auto-prefix 91 for 10-digit Indian numbers
        if (cleaned.length == 10 && cleaned.all { it.isDigit() }) {
            cleaned = "91$cleaned"
        }
        
        // Remove any non-digits except +
        cleaned = cleaned.replace("[^0-9+]".toRegex(), "")
        if (!cleaned.startsWith("+")) {
            cleaned = "+$cleaned"
        }
        
        val url = "https://api.whatsapp.com/send?phone=$cleaned&text=${Uri.encode(message)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage(whatsappPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        
        if (intent.resolveActivity(context.packageManager) != null) {
            try {
                context.startActivity(intent)
                "Opening WhatsApp for $cleaned"
            } catch (e: Exception) {
                "Failed to open WhatsApp: ${e.message}"
            }
        } else {
            // Fallback to browser
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(browserIntent)
                "Opening WhatsApp Web for $cleaned"
            } catch (e: Exception) {
                "Failed to open WhatsApp: ${e.message}"
            }
        }
    }

    private fun cleanPhoneNumber(phoneNumber: String): String {
        return phoneNumber
            .replace("[^0-9+]".toRegex(), "")
            .trim()
    }

    fun updateUseDirectCall(useDirectCall: Boolean) {
        // This would need a proper setter or recreation
    }
}