package com.denmark.assistant.data

import android.content.Context
import android.content.SharedPreferences
import com.denmark.assistant.model.ChatMessage
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MemoryStore(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("denmark_memory", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val messagesKey = "conversation_history"
    private val memoryKey = "long_term_memory"
    private val maxHistorySize = 50

    suspend fun saveMessage(message: ChatMessage) = withContext(Dispatchers.IO) {
        val messages = getMessages()
        val updated = (messages + message).takeLast(maxHistorySize)
        saveMessages(updated)
    }

    suspend fun saveMessages(messages: List<ChatMessage>) = withContext(Dispatchers.IO) {
        val json = gson.toJson(messages)
        prefs.edit().putString(messagesKey, json).apply()
    }

    suspend fun getMessages(): List<ChatMessage> = withContext(Dispatchers.IO) {
        val json = prefs.getString(messagesKey, "[]") ?: "[]"
        try {
            gson.fromJson(json, object : TypeToken<List<ChatMessage>>() {}.type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun clearMessages() = withContext(Dispatchers.IO) {
        prefs.edit().remove(messagesKey).apply()
    }

    suspend fun saveLongTermMemory(key: String, value: String) = withContext(Dispatchers.IO) {
        val memories = getLongTermMemory()
        memories[key] = value
        val json = gson.toJson(memories)
        prefs.edit().putString(memoryKey, json).apply()
    }

    suspend fun getLongTermMemory(key: String): String? = withContext(Dispatchers.IO) {
        val memories = getLongTermMemory()
        memories[key]
    }

    suspend fun getLongTermMemory(): Map<String, String> = withContext(Dispatchers.IO) {
        val json = prefs.getString(memoryKey, "{}") ?: "{}"
        try {
            gson.fromJson(json, object : TypeToken<Map<String, String>>() {}.type) ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }

    suspend fun clearLongTermMemory() = withContext(Dispatchers.IO) {
        prefs.edit().remove(memoryKey).apply()
    }
}