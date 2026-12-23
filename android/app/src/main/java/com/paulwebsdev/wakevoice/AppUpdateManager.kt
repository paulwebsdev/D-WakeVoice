package com.paulwebsdev.wakevoice

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

data class WakeVoiceUpdate(
    val versionName: String,
    val downloadUrl: String,
    val releaseUrl: String
)

object AppUpdateManager {
    private const val RELEASE_API = "https://api.github.com/repos/paulwebsdev/D-WakeVoice/releases/latest"
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun check(context: Context, callback: (Result<WakeVoiceUpdate?>) -> Unit) {
        executor.execute {
            val result = runCatching {
                val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "WakeVoice-Android")
                }
                try {
                    if (connection.responseCode !in 200..299) error("Update service returned HTTP ${connection.responseCode}.")
                    val json = connection.inputStream.bufferedReader().use { it.readText() }
                    val release = JSONObject(json)
                    val latestVersion = release.optString("tag_name").removePrefix("v")
                    val currentVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.0.0"
                    val assetUrl = release.optJSONArray("assets")?.let { assets ->
                        (0 until assets.length()).map { assets.getJSONObject(it) }
                            .firstOrNull { it.optString("name") == "WakeVoice.apk" }
                            ?.optString("browser_download_url")
                    }
                    if (latestVersion.isBlank() || assetUrl.isNullOrBlank()) {
                        error("The latest release does not contain the WakeVoice.apk installer yet.")
                    }
                    if (compareVersions(latestVersion, currentVersion) <= 0) null
                    else WakeVoiceUpdate(latestVersion, assetUrl, release.optString("html_url"))
                } finally {
                    connection.disconnect()
                }
            }
            mainHandler.post { callback(result) }
        }
    }

    fun download(context: Context, update: WakeVoiceUpdate): Long {
        val request = DownloadManager.Request(Uri.parse(update.downloadUrl))
            .setTitle("WakeVoice update ${update.versionName}")
            .setDescription("Downloading the latest WakeVoice installer")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "WakeVoice-update-${update.versionName}.apk")
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        return manager.enqueue(request)
    }

    private fun compareVersions(first: String, second: String): Int {
        val a = first.split('.', '-', '+').map { it.toIntOrNull() ?: 0 }
        val b = second.split('.', '-', '+').map { it.toIntOrNull() ?: 0 }
        for (index in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(index) { 0 }
            val right = b.getOrElse(index) { 0 }
            if (left != right) return left.compareTo(right)
        }
        return 0
    }
}
