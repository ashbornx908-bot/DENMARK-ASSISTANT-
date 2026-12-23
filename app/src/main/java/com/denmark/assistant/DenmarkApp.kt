package com.denmark.assistant

import android.app.Application
import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.denmark.assistant.data.SecurePrefs

class DenmarkApp : Application() {
    private var securePrefsInstance: SecurePrefs? = null

    override fun onCreate() {
        super.onCreate()
        initializeSecurePrefs()
    }

    private fun initializeSecurePrefs() {
        try {
            val masterKey = MasterKey.Builder(this)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val encryptedSharedPreferences = EncryptedSharedPreferences.create(
                this,
                "denmark_secure_prefs",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
            securePrefsInstance = SecurePrefs(encryptedSharedPreferences)
        } catch (e: Exception) {
            val fallbackPrefs = getSharedPreferences("denmark_fallback_prefs", Context.MODE_PRIVATE)
            securePrefsInstance = SecurePrefs(fallbackPrefs)
        }
    }

    fun getSecurePrefs(): SecurePrefs {
        return securePrefsInstance ?: SecurePrefs(getSharedPreferences("denmark_fallback_prefs", Context.MODE_PRIVATE))
    }

    companion object {
        @Suppress("UNUSED_PARAMETER")
        fun getInstance(context: Context): DenmarkApp {
            return context.applicationContext as DenmarkApp
        }
    }
}