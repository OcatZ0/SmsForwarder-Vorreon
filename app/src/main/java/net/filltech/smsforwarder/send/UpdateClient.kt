package net.filltech.smsforwarder.send

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONException
import org.json.JSONObject

data class Release(val tag: String, val downloadUrl: String)

sealed interface UpdateCheck {
    data class Found(val release: Release) : UpdateCheck
    data object NoRelease : UpdateCheck
    data object Failed : UpdateCheck
}

object UpdateClient {
    private const val LATEST_URL = "https://api.github.com/repos/OcatZ0/SmsForwarder-Vorreon/releases/latest"

    fun latest(): UpdateCheck = try {
        val conn = URL(LATEST_URL).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            when (conn.responseCode) {
                200 -> {
                    val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    val assets = json.optJSONArray("assets")
                    val apk = (0 until (assets?.length() ?: 0)).map { assets!!.getJSONObject(it) }
                        .firstOrNull { it.optString("name").endsWith(".apk") }
                    UpdateCheck.Found(Release(json.getString("tag_name"), apk?.optString("browser_download_url") ?: json.getString("html_url")))
                }
                404 -> UpdateCheck.NoRelease
                else -> UpdateCheck.Failed
            }
        } finally {
            conn.disconnect()
        }
    } catch (e: IOException) {
        UpdateCheck.Failed
    } catch (e: JSONException) {
        UpdateCheck.Failed
    }
}
