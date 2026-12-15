package net.filltech.smsforwarder.send

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import net.filltech.smsforwarder.data.Settings
import org.json.JSONObject

object RelayClient {
    fun send(settings: Settings, phone: String, message: String): Int? = try {
        val conn = URL(settings.relayUrl.trimEnd('/') + "/api/forward").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 15_000
            conn.readTimeout = 30_000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Authorization", "Bearer ${settings.token}")
            conn.outputStream.use { it.write(JSONObject().put("phone", phone).put("message", message).toString().toByteArray()) }
            conn.responseCode
        } finally {
            conn.disconnect()
        }
    } catch (e: IOException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }
}
