package com.swara.desktop

import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

data class WebDavConfig(
    val enabled: Boolean = false,
    val baseUrl: String = "",
    val username: String = "",
    val password: String = "",
)

object SwaraWebDavSource {
    private val file = File(System.getProperty("user.home"), ".swara_desktop/webdav.json")
    private val http = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val audioExts = setOf("flac", "wav", "alac", "m4a", "mp3", "ogg", "opus", "aac", "dsf", "dff")

    fun loadConfig(): WebDavConfig {
        if (!file.exists()) return WebDavConfig()
        return runCatching {
            val o = JSONObject(file.readText())
            WebDavConfig(
                enabled = o.optBoolean("enabled", false),
                baseUrl = o.optString("baseUrl", ""),
                username = o.optString("username", ""),
                password = o.optString("password", ""),
            )
        }.getOrDefault(WebDavConfig())
    }

    fun saveConfig(cfg: WebDavConfig) {
        runCatching {
            file.parentFile?.mkdirs()
            val o = JSONObject().apply {
                put("enabled", cfg.enabled)
                put("baseUrl", cfg.baseUrl)
                put("username", cfg.username)
                put("password", cfg.password)
            }
            file.writeText(o.toString(2))
        }
    }

    internal fun parsePropfindAudioHrefs(xml: String, baseUrl: String): List<Pair<String, String>> {
        val hrefRegex = Regex("<(?:[A-Za-z0-9_]+:)?href>([^<]+)</(?:[A-Za-z0-9_]+:)?href>")
        val base = runCatching { URI(baseUrl) }.getOrNull() ?: return emptyList()
        return hrefRegex.findAll(xml).mapNotNull { m ->
            val rawHref = m.groupValues[1].trim()
            val resolved = runCatching { base.resolve(rawHref).toString() }.getOrNull() ?: return@mapNotNull null
            val cleanName = runCatching {
                URLDecoder.decode(resolved.substringAfterLast("/"), "UTF-8")
            }.getOrElse { resolved.substringAfterLast("/") }
            val ext = cleanName.substringAfterLast(".", "").lowercase()
            if (ext in audioExts) cleanName.substringBeforeLast(".") to resolved else null
        }.toList()
    }

    private fun norm(s: String): String =
        s.lowercase().replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()

    fun resolveAudioUrl(
        cfg: WebDavConfig,
        title: String,
        artist: String,
    ): Pair<String, Map<String, String>>? {
        if (!cfg.enabled) return null
        val cleanBase = cfg.baseUrl.trim().let { if (it.endsWith("/")) it else "$it/" }
        if ((!cleanBase.startsWith("https://") && !cleanBase.startsWith("http://")) || title.isBlank()) {
            return null
        }
        val headers = if (cfg.username.isNotBlank()) {
            mapOf("Authorization" to Credentials.basic(cfg.username, cfg.password))
        } else {
            emptyMap()
        }
        val propBody = (
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
                "<d:propfind xmlns:d=\"DAV:\"><d:prop><d:displayname/></d:prop></d:propfind>"
            ).toRequestBody("application/xml; charset=utf-8".toMediaType())
        return runCatching {
            val req = Request.Builder()
                .url(cleanBase)
                .method("PROPFIND", propBody)
                .header("Depth", "1")
                .apply { headers.forEach { (k, v) -> header(k, v) } }
                .build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful && res.code != 207) return@use null
                val entries = parsePropfindAudioHrefs(res.body?.string().orEmpty(), cleanBase)
                val wantTitle = norm(title)
                val wantArtist = norm(artist).split(" ").firstOrNull().orEmpty()
                val hit = entries.firstOrNull { (name, _) ->
                    val n = norm(name)
                    n.contains(wantTitle) && (wantArtist.isBlank() || n.contains(wantArtist))
                } ?: entries.firstOrNull { (name, _) -> norm(name).contains(wantTitle) }
                hit?.let { (_, url) -> url to headers }
            }
        }.getOrNull()
    }
}
