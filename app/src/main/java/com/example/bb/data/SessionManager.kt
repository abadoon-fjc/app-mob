package com.example.bb.data

import android.content.Context
import com.example.bb.BuildConfig
import com.example.bb.net.AiConfig

class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var userId: Long
        get() = prefs.getLong(KEY_USER_ID, NO_USER)
        set(value) {
            prefs.edit().putLong(KEY_USER_ID, value).apply()
        }

    fun logout() {
        prefs.edit().remove(KEY_USER_ID).apply()
    }

    fun aiConfig(): AiConfig = AiConfig(
        apiKey = BuildConfig.OPENAI_API_KEY,
        baseUrl = BuildConfig.OPENAI_BASE_URL.ifBlank { DEFAULT_BASE_URL },
        model = BuildConfig.OPENAI_MODEL.ifBlank { DEFAULT_MODEL }
    )

    companion object {
        const val NO_USER = -1L
        private const val PREFS_NAME = "bb_session"
        private const val KEY_USER_ID = "user_id"
        private const val DEFAULT_BASE_URL = "https://api.openai.com/v1"
        private const val DEFAULT_MODEL = "gpt-4o-mini"
    }
}
