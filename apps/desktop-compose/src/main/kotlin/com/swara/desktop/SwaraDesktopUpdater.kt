package com.swara.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class DesktopUpdateInfo(
    val version: String,
    val installerUrl: String?,
    val htmlUrl: String,
    val notes: String,
)

object SwaraDesktopUpdater {
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun isVersionNewer(remote: String, current: String): Boolean {
        val r = remote.removePrefix("v").trim().split(".").map { it.toIntOrNull() ?: 0 }
        val c = current.removePrefix("v").trim().split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(r.size, c.size)
        for (i in 0 until maxLen) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    suspend fun checkLatestUpdate(currentVersion: String): DesktopUpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://api.github.com/repos/swaramusic/Swara/releases?per_page=10")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "SwaraDesktop/$currentVersion")
                .build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val list = org.json.JSONArray(res.body?.string().orEmpty())
                var json: JSONObject? = null
                for (i in 0 until list.length()) {
                    val item = list.optJSONObject(i) ?: continue
                    val rawTag = item.optString("tag_name").trim()
                    val assets = item.optJSONArray("assets")
                    var hasDesktopAsset = false
                    if (assets != null) {
                        for (j in 0 until assets.length()) {
                            val n = assets.optJSONObject(j)?.optString("name").orEmpty()
                            if (n.endsWith(".msi", true) || n.endsWith(".exe", true)) {
                                hasDesktopAsset = true
                                break
                            }
                        }
                    }
                    if (rawTag.startsWith("desktop-", ignoreCase = true) || hasDesktopAsset) {
                        json = item
                        break
                    }
                }
                val target = json ?: return@use null
                val tag = target.optString("tag_name")
                    .removePrefix("desktop-v")
                    .removePrefix("desktop-")
                    .removePrefix("v")
                    .trim()
                val html = target.optString("html_url").ifBlank { "https://github.com/swaramusic/Swara/releases" }
                if (tag.isBlank() || !isVersionNewer(tag, currentVersion)) return@use null
                val assets = target.optJSONArray("assets")
                var msiUrl: String? = null
                var exeUrl: String? = null
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        val dl = a.optString("browser_download_url")
                        if (!dl.startsWith("https://")) continue
                        when {
                            dl.endsWith(".msi", ignoreCase = true) -> msiUrl = dl
                            dl.endsWith(".exe", ignoreCase = true) -> exeUrl = dl
                        }
                    }
                }
                DesktopUpdateInfo(
                    version = tag,
                    installerUrl = msiUrl ?: exeUrl,
                    htmlUrl = html,
                    notes = target.optString("body").trim().take(240),
                )
            }
        }.getOrNull()
    }

    suspend fun downloadAndInstallUpdate(
        info: DesktopUpdateInfo,
        onProgress: (Int) -> Unit,
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val dlUrl = info.installerUrl ?: error("No Windows installer found in release")
            val dir = File(DesktopStorage.baseDir, "updates").apply { mkdirs() }
            dir.listFiles()?.forEach { if (it.isFile) runCatching { it.delete() } }
            val ext = if (dlUrl.endsWith(".msi", ignoreCase = true)) "msi" else "exe"
            val outFile = File(dir, "Swara-${info.version}.$ext")
            val tmpFile = File(dir, "Swara-${info.version}.$ext.tmp")

            val req = Request.Builder()
                .url(dlUrl)
                .header("User-Agent", "SwaraDesktop/${info.version}")
                .build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("HTTP ${res.code}")
                val body = res.body ?: error("Empty installer body")
                val total = body.contentLength()
                var downloaded = 0L
                body.byteStream().use { input ->
                    tmpFile.outputStream().use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val r = input.read(buf)
                            if (r == -1) break
                            output.write(buf, 0, r)
                            downloaded += r
                            if (total > 0L) {
                                onProgress(((downloaded * 100L) / total).toInt().coerceIn(0, 99))
                            }
                        }
                    }
                }
            }
            if (!tmpFile.exists() || tmpFile.length() < 100_000L) error("Invalid installer file")
            if (outFile.exists()) outFile.delete()
            if (!tmpFile.renameTo(outFile)) tmpFile.copyTo(outFile, overwrite = true)
            onProgress(100)

            if (ext == "msi") {
                ProcessBuilder("msiexec", "/i", outFile.absolutePath, "/passive", "/norestart").start()
            } else {
                ProcessBuilder(outFile.absolutePath).start()
            }
            true
        }
    }
}
