package com.swara.desktop

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class LosslessSourceModule(
    val id: String,
    val name: String,
    val endpointTemplate: String, // e.g. https://example.com/api/stream?title={title}&artist={artist}&id={id}
    val enabled: Boolean = true,
    val lastStatus: String = "Untested",
)

data class ResolvedLosslessStream(
    val url: String,
    val codec: String,
    val sampleRateHz: Int,
    val bitDepth: Int,
    val bitrateKbps: Int,
    val sourceName: String,
)

/**
 * Clean-room pluggable lossless source module manager for Swara Desktop.
 * Queries user-configured JSON REST modules for FLAC/ALAC/Hi-Res streams before falling back to YouTube Music.
 */
object SwaraSourceModules {
    private val file = File(System.getProperty("user.home"), ".swara_desktop/sources.json")
    private val http = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun load(): List<LosslessSourceModule> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        LosslessSourceModule(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            endpointTemplate = o.optString("endpointTemplate"),
                            enabled = o.optBoolean("enabled", true),
                            lastStatus = o.optString("lastStatus", "Untested")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(modules: List<LosslessSourceModule>) {
        runCatching {
            file.parentFile?.mkdirs()
            val arr = JSONArray()
            modules.forEach { m ->
                arr.put(JSONObject().apply {
                    put("id", m.id)
                    put("name", m.name)
                    put("endpointTemplate", m.endpointTemplate)
                    put("enabled", m.enabled)
                    put("lastStatus", m.lastStatus)
                })
            }
            file.writeText(arr.toString(2))
        }
    }

    fun healthCheck(module: LosslessSourceModule): String {
        val base = module.endpointTemplate.substringBefore("?").substringBefore("{")
        if (!base.startsWith("http")) return "Invalid URL"
        return runCatching {
            val req = Request.Builder().url(base).head().build()
            http.newCall(req).execute().use { res ->
                if (res.code in 200..405) "Online (${res.code})" else "HTTP ${res.code}"
            }
        }.getOrElse { "Offline: ${it.message?.take(32) ?: "error"}" }
    }

    fun tryResolveLossless(track: DesktopTrack, modules: List<LosslessSourceModule>): ResolvedLosslessStream? {
        for (mod in modules) {
            if (!mod.enabled || mod.endpointTemplate.isBlank()) continue
            val tpl = mod.endpointTemplate.trim()
            val resolved = if (tpl.contains("{title}") || tpl.contains("{id}") || tpl.contains("{artist}")) {
                val url = tpl
                    .replace("{id}", URLEncoder.encode(track.id, "UTF-8"))
                    .replace("{title}", URLEncoder.encode(track.title, "UTF-8"))
                    .replace("{artist}", URLEncoder.encode(track.artist, "UTF-8"))
                fetchDirectStreamJson(url, mod.name)
            } else {
                resolveBaseHiFiAddon(tpl.trimEnd('/'), track, mod.name)
            }
            if (resolved != null) return resolved
        }
        return null
    }

    private fun fetchDirectStreamJson(url: String, sourceName: String): ResolvedLosslessStream? = runCatching {
        val req = Request.Builder().url(url).get().build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@use null
            val body = res.body?.string().orEmpty()
            val json = JSONObject(body)
            val streamUrl = json.optString("url", json.optString("streamUrl", json.optString("OriginalTrackUrl", "")))
            if (!streamUrl.startsWith("http")) return@use null
            ResolvedLosslessStream(
                url = streamUrl,
                codec = json.optString("codec", "FLAC").uppercase(),
                sampleRateHz = json.optInt("sampleRate", 44100),
                bitDepth = json.optInt("bitDepth", 16),
                bitrateKbps = json.optInt("bitrateKbps", 1411),
                sourceName = sourceName
            )
        }
    }.getOrNull()

    private fun resolveBaseHiFiAddon(baseUrl: String, track: DesktopTrack, sourceName: String): ResolvedLosslessStream? = runCatching {
        val q = URLEncoder.encode("${track.title} ${track.artist}".trim(), "UTF-8")
        val searchReq = Request.Builder().url("$baseUrl/search/?s=$q").get().build()
        val trackId = http.newCall(searchReq).execute().use { res ->
            if (!res.isSuccessful) return@use null
            val json = JSONObject(res.body?.string().orEmpty())
            val items = json.optJSONObject("data")?.optJSONArray("items") ?: json.optJSONArray("items") ?: return@use null
            if (items.length() == 0) return@use null
            items.optJSONObject(0)?.opt("id")?.toString()
        } ?: return@runCatching null

        val trackReq = Request.Builder().url("$baseUrl/track/?id=$trackId&quality=HI_RES_LOSSLESS").get().build()
        http.newCall(trackReq).execute().use { res ->
            if (!res.isSuccessful) return@use null
            val root = JSONObject(res.body?.string().orEmpty())
            val data = root.optJSONObject("data") ?: root
            val direct = data.optString("OriginalTrackUrl", data.optString("url", data.optString("streamUrl", "")))
            val streamUrl = if (direct.startsWith("http")) direct else {
                val manifestB64 = data.optString("manifest", "")
                if (manifestB64.isNotBlank()) {
                    val decoded = String(java.util.Base64.getDecoder().decode(manifestB64), Charsets.UTF_8)
                    val urls = JSONObject(decoded).optJSONArray("urls")
                    urls?.optString(0).orEmpty()
                } else ""
            }
            if (!streamUrl.startsWith("http")) return@use null
            ResolvedLosslessStream(
                url = streamUrl,
                codec = "FLAC",
                sampleRateHz = data.optInt("sampleRate", 44100),
                bitDepth = data.optInt("bitDepth", 24),
                bitrateKbps = data.optInt("bitrateKbps", 1411),
                sourceName = sourceName
            )
        }
    }.getOrNull()
}
