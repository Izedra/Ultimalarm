package com.ultimalarm.update

import com.ultimalarm.BuildConfig
import com.ultimalarm.core.isNewer
import com.ultimalarm.core.versionCodeFromTag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Una versión publicada en GitHub Releases. */
data class UpdateInfo(val versionCode: Int, val versionName: String, val apkUrl: String)

/**
 * Busca en las Releases públicas del repositorio si hay una versión más nueva
 * que la instalada. No necesita cuenta ni token.
 */
object UpdateChecker {
    private const val LATEST_URL = "https://api.github.com/repos/Izedra/Ultimalarm/releases/latest"

    /** Solo las APK compiladas en GitHub tienen un número de versión real. */
    val enabled: Boolean get() = BuildConfig.UPDATES_ENABLED

    suspend fun check(): UpdateInfo? = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext null
        val connection = (URL(LATEST_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = json.optString("tag_name")
            val code = versionCodeFromTag(tag)
            if (!isNewer(code, BuildConfig.VERSION_CODE)) return@withContext null
            val assets = json.optJSONArray("assets") ?: return@withContext null
            val apk = (0 until assets.length())
                .map { assets.getJSONObject(it) }
                .firstOrNull { it.optString("name").endsWith(".apk") }
                ?: return@withContext null
            UpdateInfo(code!!, tag.removePrefix("v"), apk.getString("browser_download_url"))
        } finally {
            connection.disconnect()
        }
    }
}
