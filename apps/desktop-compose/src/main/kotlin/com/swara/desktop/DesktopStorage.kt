package com.swara.desktop

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.concurrent.TimeUnit

data class DesktopPlaylist(
    val id: String,
    val name: String,
    val tracks: List<DesktopTrack>,
)

data class PersistedDesktopState(
    val likedTracks: List<DesktopTrack> = emptyList(),
    val recentTracks: List<DesktopTrack> = emptyList(),
    val downloadedTracks: List<DesktopTrack> = emptyList(),
    val localTracks: List<DesktopTrack> = emptyList(),
    val localPaths: Map<String, String> = emptyMap(),
    val playlists: List<DesktopPlaylist> = emptyList(),
    val followedArtists: List<String> = emptyList(),
    val artistCounts: Map<String, Int> = emptyMap(),
    val songCounts: Map<String, Int> = emptyMap(),
    val totalPlays: Int = 0,
    val totalSeconds: Long = 0L,
    val streakDays: Int = 0,
    val lastPlayDate: String = "",
    val themeMode: String = "dark",
    val accentId: String = "cobalt",
    val audioQuality: String = "high",
    val country: String = "ID",
    val language: String = "en",
    val romanizeLyrics: Boolean = false,
)

object DesktopStorage {
    private val baseDir = File(System.getProperty("user.home"), ".swara_desktop").apply { mkdirs() }
    private val stateFile = File(baseDir, "state.json")
    val downloadsDir = File(baseDir, "downloads").apply { mkdirs() }

    private val dlHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun load(): PersistedDesktopState {
        if (!stateFile.exists()) return PersistedDesktopState()
        return runCatching {
            val root = JSONObject(stateFile.readText())
            PersistedDesktopState(
                likedTracks = decodeTracks(root.optJSONArray("liked")),
                recentTracks = decodeTracks(root.optJSONArray("recent")),
                downloadedTracks = decodeTracks(root.optJSONArray("downloads")),
                localTracks = decodeTracks(root.optJSONArray("local")),
                localPaths = decodeStringMap(root.optJSONObject("localPaths")),
                playlists = decodePlaylists(root.optJSONArray("playlists")),
                followedArtists = decodeStringList(root.optJSONArray("followedArtists")),
                artistCounts = decodeIntMap(root.optJSONObject("artistCounts")),
                songCounts = decodeIntMap(root.optJSONObject("songCounts")),
                totalPlays = root.optInt("totalPlays", 0),
                totalSeconds = root.optLong("totalSeconds", 0L),
                streakDays = root.optInt("streakDays", 0),
                lastPlayDate = root.optString("lastPlayDate", ""),
                themeMode = root.optString("themeMode", "dark"),
                accentId = root.optString("accentId", "cobalt"),
                audioQuality = root.optString("audioQuality", "high"),
                country = root.optString("country", "ID"),
                language = root.optString("language", "en"),
                romanizeLyrics = root.optBoolean("romanizeLyrics", false),
            )
        }.getOrDefault(PersistedDesktopState())
    }

    fun save(state: PersistedDesktopState) {
        runCatching {
            val root = JSONObject().apply {
                put("liked", encodeTracks(state.likedTracks))
                put("recent", encodeTracks(state.recentTracks))
                put("downloads", encodeTracks(state.downloadedTracks))
                put("local", encodeTracks(state.localTracks))
                put("localPaths", JSONObject(state.localPaths))
                put("playlists", encodePlaylists(state.playlists))
                put("followedArtists", JSONArray(state.followedArtists))
                put("artistCounts", JSONObject(state.artistCounts))
                put("songCounts", JSONObject(state.songCounts))
                put("totalPlays", state.totalPlays)
                put("totalSeconds", state.totalSeconds)
                put("streakDays", state.streakDays)
                put("lastPlayDate", state.lastPlayDate)
                put("themeMode", state.themeMode)
                put("accentId", state.accentId)
                put("audioQuality", state.audioQuality)
                put("country", state.country)
                put("language", state.language)
                put("romanizeLyrics", state.romanizeLyrics)
            }
            stateFile.writeText(root.toString())
        }
    }

    fun downloadedFileFor(trackId: String): File = File(downloadsDir, "$trackId.m4a")

    fun downloadTrack(track: DesktopTrack, streamUrl: String): Result<File> = runCatching {
        val out = downloadedFileFor(track.id)
        val req = Request.Builder()
            .url(streamUrl)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
            )
            .build()
        dlHttp.newCall(req).execute().use { res ->
            if (!res.isSuccessful) error("HTTP ${res.code}")
            res.body?.byteStream()?.use { inp ->
                out.outputStream().use { fos -> inp.copyTo(fos) }
            } ?: error("Empty body")
        }
        out
    }

    fun downloadsTotalBytes(): Long =
        downloadsDir.listFiles()?.sumOf { it.length() } ?: 0L

    fun clearDownloads() {
        downloadsDir.listFiles()?.forEach { it.delete() }
    }

    fun updatedStreak(prevDate: String, prevStreak: Int): Pair<String, Int> {
        val today = LocalDate.now()
        val todayStr = today.toString()
        if (prevDate == todayStr) return todayStr to prevStreak.coerceAtLeast(1)
        val yesterdayStr = today.minusDays(1).toString()
        val next = if (prevDate == yesterdayStr) prevStreak + 1 else 1
        return todayStr to next
    }

    private fun encodeTracks(list: List<DesktopTrack>): JSONArray = JSONArray().apply {
        list.forEach { t ->
            put(JSONObject().put("id", t.id).put("t", t.title).put("a", t.artist).put("img", t.artworkUrl))
        }
    }

    private fun decodeTracks(arr: JSONArray?): List<DesktopTrack> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id")
            if (id.isBlank()) null else DesktopTrack(id, o.optString("t"), o.optString("a"), o.optString("img"))
        }
    }

    private fun encodePlaylists(list: List<DesktopPlaylist>): JSONArray = JSONArray().apply {
        list.forEach { pl ->
            put(JSONObject().put("id", pl.id).put("name", pl.name).put("tracks", encodeTracks(pl.tracks)))
        }
    }

    private fun decodePlaylists(arr: JSONArray?): List<DesktopPlaylist> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id")
            val name = o.optString("name")
            if (id.isBlank() || name.isBlank()) null else DesktopPlaylist(id, name, decodeTracks(o.optJSONArray("tracks")))
        }
    }

    private fun decodeStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }

    private fun decodeStringMap(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val out = mutableMapOf<String, String>()
        obj.keys().forEach { k -> out[k] = obj.optString(k) }
        return out
    }

    private fun decodeIntMap(obj: JSONObject?): Map<String, Int> {
        if (obj == null) return emptyMap()
        val out = mutableMapOf<String, Int>()
        obj.keys().forEach { k -> out[k] = obj.optInt(k, 0) }
        return out
    }
}
