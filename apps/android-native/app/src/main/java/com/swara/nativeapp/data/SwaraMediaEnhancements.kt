package com.swara.nativeapp.data

import com.swara.nativeapp.model.EqPreset
import com.swara.nativeapp.model.LyricLine
import com.swara.nativeapp.model.Track
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class SponsorSegment(
    val startMs: Long,
    val endMs: Long,
    val category: String
)

object SwaraMediaEnhancements {
    private val http = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val explicitRegex =
        Regex("\\b(explicit|18\\+|nsfw|uncensored|dirty version)\\b", RegexOption.IGNORE_CASE)
    private val aiSpamRegex =
        Regex(
            "\\b(ai cover|ai generated|suno ai|udio ai|made with ai|ai version)\\b",
            RegexOption.IGNORE_CASE
        )

    fun parseSponsorSegments(rawJson: String): List<SponsorSegment> = runCatching {
        val arr = JSONArray(rawJson)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val seg = obj.optJSONArray("segment") ?: continue
                if (seg.length() < 2) continue
                val startMs = (seg.optDouble(0, 0.0) * 1000.0).toLong().coerceAtLeast(0L)
                val endMs = (seg.optDouble(1, 0.0) * 1000.0).toLong().coerceAtLeast(0L)
                if (endMs > startMs + 400L) {
                    add(SponsorSegment(startMs, endMs, obj.optString("category", "sponsor")))
                }
            }
        }.sortedBy { it.startMs }
    }.getOrDefault(emptyList())

    fun fetchSponsorSegments(videoId: String): List<SponsorSegment> {
        if (videoId.isBlank() || videoId.startsWith("loc_") || videoId.startsWith("browse:")) return emptyList()
        val cats = URLEncoder.encode(
            """["sponsor","selfpromo","interaction","intro","outro","music_offtopic"]""",
            "UTF-8"
        )
        val url = "https://sponsor.ajay.app/api/skipSegments?videoID=${URLEncoder.encode(
            videoId,
            "UTF-8"
        )}&categories=$cats"
        return runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "SwaraMusic/1.0").build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    emptyList()
                } else {
                    parseSponsorSegments(
                        res.body?.string().orEmpty()
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun filterTracksByContentMode(
        tracks: List<Track>,
        mode: String,
        filterAi: Boolean
    ): List<Track> = tracks.filter { t ->
        val text = "${t.title} ${t.artist}"
        if (filterAi && aiSpamRegex.containsMatchIn(text)) return@filter false
        when (mode) {
            "sfw" -> !explicitRegex.containsMatchIn(text)
            "explicit" -> explicitRegex.containsMatchIn(text)
            else -> true
        }
    }

    fun buildM3uPlaylist(name: String, tracks: List<Track>): String = buildString {
        appendLine("#EXTM3U")
        appendLine("#PLAYLIST:${name.replace("\n", " ").trim()}")
        for (t in tracks) {
            val sec = (t.durationMs / 1000L).coerceAtLeast(0L)
            val artist = t.artist.ifBlank { "Unknown" }.replace("\n", " ")
            val title = t.title.replace("\n", " ")
            appendLine("#EXTINF:$sec,$artist - $title")
            appendLine("https://music.youtube.com/watch?v=${t.id}")
        }
    }

    /** Parses M3U / M3U8 playlists into `(playlistName, listOf(title to artist))`. */
    fun parseM3uPlaylist(
        content: String,
        fallbackName: String = "Imported M3U"
    ): Pair<String, List<Pair<String, String>>> {
        var name = fallbackName
        val items = mutableListOf<Pair<String, String>>()
        var pendingMeta: Pair<String, String>? = null
        for (rawLine in content.lines()) {
            val line = rawLine.trim()
            if (line.isBlank()) continue
            if (line.startsWith("#PLAYLIST:", ignoreCase = true)) {
                val pName = line.substringAfter(":").trim()
                if (pName.isNotBlank()) name = pName
                continue
            }
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                val meta = line.substringAfter(",").trim()
                pendingMeta = splitArtistTitle(meta)
                continue
            }
            if (line.startsWith("#")) continue
            val entry = pendingMeta ?: splitArtistTitle(line.substringAfterLast("/").substringAfterLast("\\").substringBeforeLast("."))
            pendingMeta = null
            if (entry.first.isNotBlank()) items.add(entry)
        }
        return name to items
    }

    /** Parses CSV playlists (`title,artist` or `artist,title` header-aware) into `listOf(title to artist)`. */
    fun parseCsvPlaylist(content: String): List<Pair<String, String>> {
        val lines = content.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val firstCols = splitCsvRow(lines.first()).map { it.lowercase() }
        val hasHeader = firstCols.any {
            it.contains("title") || it.contains("track") || it.contains("song") || it.contains("artist")
        }
        val titleIdx = firstCols.indexOfFirst {
            it.contains("title") || it.contains("track") || it.contains("song")
        }.let { if (it >= 0) it else 0 }
        val artistIdx = firstCols.indexOfFirst {
            it.contains(
                "artist"
            )
        }.let { if (it >= 0) it else 1 }
        val dataLines = if (hasHeader) lines.drop(1) else lines
        return dataLines.mapNotNull { row ->
            val cols = splitCsvRow(row)
            val title = cols.getOrNull(titleIdx)?.trim().orEmpty()
            val artist = cols.getOrNull(artistIdx)?.trim().orEmpty()
            if (title.isBlank()) null else title to artist
        }
    }

    private fun splitCsvRow(row: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        for (ch in row) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    out.add(cur.toString())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
        }
        out.add(cur.toString())
        return out
    }

    private fun splitArtistTitle(raw: String): Pair<String, String> {
        val clean = raw.trim()
        val sep = clean.indexOf(" - ")
        return if (sep > 0) {
            val artist = clean.substring(0, sep).trim()
            val title = clean.substring(sep + 3).trim()
            title to artist
        } else {
            clean to ""
        }
    }

    fun translateLyricsLines(lines: List<LyricLine>, targetLang: String): List<LyricLine> {
        if (lines.isEmpty() || targetLang.isBlank()) return lines
        val tl = targetLang.lowercase().take(5)
        // Batch lines in chunks of 18 separated by newline to minimize HTTP calls
        val out = lines.toMutableList()
        val chunkSize = 18
        var offset = 0
        while (offset < lines.size) {
            val end = minOf(offset + chunkSize, lines.size)
            val chunk = lines.subList(offset, end)
            val joined = chunk.joinToString("\n") { it.text.replace("\n", " ") }
            val translatedText = translateBatchText(joined, tl)
            if (translatedText != null) {
                val parts = translatedText.split("\n")
                for (i in chunk.indices) {
                    val tr = parts.getOrNull(i)?.trim().orEmpty()
                    if (tr.isNotBlank() && !tr.equals(chunk[i].text.trim(), ignoreCase = true)) {
                        out[offset + i] = chunk[i].copy(translated = tr)
                    }
                }
            }
            offset = end
        }
        return out
    }

    private fun translateBatchText(text: String, targetLang: String): String? = runCatching {
        val q = URLEncoder.encode(text, "UTF-8")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetLang&dt=t&q=$q"
        val req = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return null
            val root = JSONArray(res.body?.string().orEmpty())
            val sentences = root.optJSONArray(0) ?: return null
            buildString {
                for (i in 0 until sentences.length()) {
                    append(sentences.optJSONArray(i)?.optString(0).orEmpty())
                }
            }
        }
    }.getOrNull()

    fun buildListenBrainzPayload(
        track: Track,
        isPlayingNow: Boolean,
        listenedAtSec: Long
    ): JSONObject {
        val meta = JSONObject()
            .put("track_name", track.title)
            .put("artist_name", track.artist.ifBlank { "Unknown Artist" })
        val item = JSONObject().put("track_metadata", meta)
        if (!isPlayingNow) item.put("listened_at", listenedAtSec)
        return JSONObject()
            .put("listen_type", if (isPlayingNow) "playing_now" else "single")
            .put("payload", JSONArray().put(item))
    }

    fun submitListenBrainz(token: String, track: Track, isPlayingNow: Boolean): Boolean {
        val cleanToken = token.trim()
        if (cleanToken.isBlank() || track.title.isBlank()) return false
        val bodyJson = buildListenBrainzPayload(
            track,
            isPlayingNow,
            System.currentTimeMillis() / 1000L
        ).toString()
        return runCatching {
            val req = Request.Builder()
                .url("https://api.listenbrainz.org/1/submit-listens")
                .header("Authorization", "Token $cleanToken")
                .header("Content-Type", "application/json")
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()
            http.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    fun buildLastFmSignature(params: Map<String, String>, secret: String): String {
        val raw = params.toSortedMap().entries.joinToString("") { "${it.key}${it.value}" } + secret.trim()
        val bytes = MessageDigest.getInstance("MD5").digest(raw.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun submitLastFm(
        apiKey: String,
        apiSecret: String,
        sessionKey: String,
        track: Track,
        isNowPlaying: Boolean,
        timestampSec: Long = System.currentTimeMillis() / 1000L
    ): Boolean {
        val key = apiKey.trim()
        val sec = apiSecret.trim()
        val sk = sessionKey.trim()
        if (key.isBlank() || sec.isBlank() || sk.isBlank() || track.title.isBlank()) return false
        val params = mutableMapOf(
            "method" to if (isNowPlaying) "track.updateNowPlaying" else "track.scrobble",
            "api_key" to key,
            "sk" to sk,
            "track" to track.title,
            "artist" to track.artist.ifBlank { "Unknown Artist" }
        )
        if (!isNowPlaying) params["timestamp"] = timestampSec.toString()
        val sig = buildLastFmSignature(params, sec)
        val form = FormBody.Builder().apply {
            params.forEach { (k, v) -> add(k, v) }
            add("api_sig", sig)
            add("format", "json")
        }.build()
        return runCatching {
            val req = Request.Builder().url("https://ws.audioscrobbler.com/2.0/").post(form).build()
            http.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    data class LosslessSourceModule(
        val id: String,
        val name: String,
        val url: String,
        val enabled: Boolean = true,
        val lastStatus: String = ""
    )

    fun decodeLosslessModules(raw: String): List<LosslessSourceModule> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val url = o.optString("url").trim()
            if (url.isBlank()) return@mapNotNull null
            LosslessSourceModule(
                id = o.optString("id").ifBlank { "mod_$i" },
                name = o.optString("name").ifBlank { "Lossless Source ${i + 1}" },
                url = url,
                enabled = o.optBoolean("enabled", true),
                lastStatus = o.optString("lastStatus")
            )
        }
    }.getOrDefault(emptyList())

    fun encodeLosslessModules(modules: List<LosslessSourceModule>): String = JSONArray().apply {
        modules.forEach { m ->
            put(
                JSONObject()
                    .put("id", m.id)
                    .put("name", m.name)
                    .put("url", m.url)
                    .put("enabled", m.enabled)
                    .put("lastStatus", m.lastStatus)
            )
        }
    }.toString()

    fun enqueueOfflineScrobble(existingJson: String, track: Track, tsSec: Long): String {
        val arr = runCatching { JSONArray(existingJson) }.getOrDefault(JSONArray())
        arr.put(
            JSONObject()
                .put("id", track.id)
                .put("title", track.title)
                .put("artist", track.artist)
                .put("ts", tsSec)
        )
        return arr.toString()
    }

    fun countOfflineScrobbles(existingJson: String): Int =
        runCatching { JSONArray(existingJson).length() }.getOrDefault(0)

    fun flushOfflineScrobbles(existingJson: String, token: String): Pair<Int, String> {
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) return 0 to existingJson
        val arr = runCatching { JSONArray(existingJson) }.getOrDefault(JSONArray())
        if (arr.length() == 0) return 0 to "[]"
        val remaining = JSONArray()
        var flushed = 0
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val t = Track(
                id = o.optString("id"),
                title = o.optString("title"),
                artist = o.optString("artist"),
                artworkUrl = ""
            )
            val ts = o.optLong("ts", System.currentTimeMillis() / 1000L)
            val bodyJson = buildListenBrainzPayload(t, false, ts).toString()
            val ok = runCatching {
                val req = Request.Builder()
                    .url("https://api.listenbrainz.org/1/submit-listens")
                    .header("Authorization", "Token $cleanToken")
                    .header("Content-Type", "application/json")
                    .post(bodyJson.toRequestBody("application/json".toMediaType()))
                    .build()
                http.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (ok) flushed++ else remaining.put(o)
        }
        return flushed to remaining.toString()
    }

    fun encodeEqPresets(presets: List<EqPreset>): String = JSONArray().apply {
        presets.forEach { p ->
            put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("bands", JSONArray(p.bandsDb.map { it.toDouble() }))
            )
        }
    }.toString()

    fun decodeEqPresets(raw: String): List<EqPreset> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val name = o.optString("name").trim()
                val bArr = o.optJSONArray("bands") ?: continue
                val bands = (0 until bArr.length()).map { bArr.optDouble(it, 0.0).toFloat() }
                if (id.isNotBlank() && name.isNotBlank() && bands.size == 5) {
                    add(EqPreset(id, name, bands))
                }
            }
        }
    }.getOrDefault(emptyList())
}
