package net.filltech.smsforwarder.data

import android.content.Context

class Settings(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var relayUrl: String
        get() = prefs.getString("relayUrl", "") ?: ""
        set(value) = prefs.edit().putString("relayUrl", value).apply()

    var lastSms: String
        get() = prefs.getString("lastSms", "") ?: ""
        set(value) = prefs.edit().putString("lastSms", value).apply()

    var token: String
        get() = prefs.getString("token", "") ?: ""
        set(value) = prefs.edit().putString("token", value).apply()
}
