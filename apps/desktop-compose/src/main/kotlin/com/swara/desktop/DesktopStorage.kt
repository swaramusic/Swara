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
    val customCoverPath: String = "",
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
    val uiZoomScale: Float = 1.0f,
    val listDensityCompact: Boolean = false,
    val cardCornerStyle: String = "medium",
    val showGreetingOnHome: Boolean = true,
    val showRecentOnHome: Boolean = true,
    val squigglySeekbar: Boolean = true,
    val autoplaySimilar: Boolean = true,
    val startupVolume: Float = -1f,
    val prevRestartsAfterSec: Int = 3,
    val lyricsFontSize: String = "medium",
    val lyricsWordSweep: Boolean = true,
    val lyricsBlurInactive: Boolean = false,
    val defaultSearchFilter: String = "Songs",
    val saveListenHistory: Boolean = true,
    val saveSearchHistory: Boolean = true,
    val hideTitleInWindow: Boolean = false,
    val autoDownloadLiked: Boolean = false,
    val alwaysOnTop: Boolean = false,
    val islandTheme: String = "artwork",
    val islandShape: String = "square",
    val islandSize: String = "medium",
    val islandOpacity: Float = 1.0f,
    val islandShowArtist: Boolean = true,
    val islandShowLyrics: Boolean = true,
    val islandShowHeart: Boolean = true,
    val islandShowProgress: Boolean = true,
    val islandShowEqualizer: Boolean = true,
    val syncCode: String = "",
    val paletteStyle: String = "tonal",
    val uiEnhancements: Boolean = true,
    val libraryGridColumns: Int = 6,
    val startPage: String = "home",
    val hideVideoSongs: Boolean = false,
    val hideShortSongs: Boolean = false,
    val minSongDurationSec: Int = 30,
    val seekDurationSec: Int = 10,
    val playbackSpeed: Float = 1.0f,
    val skipOnError: Boolean = true,
    val keepPausedOnTrackChange: Boolean = false,
    val lyricsTextSize: Int = 28,
    val lyricsLineSpacing: Float = 1.3f,
    val lyricsOffsetMs: Int = 0,
    val autoScrollLyrics: Boolean = true,
    val tapLyricsToSeek: Boolean = true,
    val hideControlsInLyricsFullscreen: Boolean = false,
    val lyricsProgressiveBlur: Boolean = false,
    val lyricsAlignment: String = "center",
    val lyricsActiveAlignment: String = "center",
    val historyDurationSec: Int = 15,
    val autoHistoryPlaylists: Boolean = false,
    val blockedTrackIds: List<String> = emptyList(),
    val blockedArtists: List<String> = emptyList(),
    val diagnosticLogging: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val updateNotifications: Boolean = true,
    val maxSongCacheMb: Int = 512,
    val maxImageCacheMb: Int = 256,
    val customAccentArgb: Long = 0L,
    val customInkArgb: Long = 0L,
    val dynamicArtColorEnabled: Boolean = true,
    val hideExplicit: Boolean = false,
    val hideAiTracks: Boolean = false,
    val bitPerfectEnabled: Boolean = true,
    val skipSilenceEnabled: Boolean = false,
    val discordRpcEnabled: Boolean = true,
    val discordStatusFormat: String = "song",
    val crossfadeSec: Int = 0,
    val replayGainEnabled: Boolean = false,
    val automixEnabled: Boolean = false,
    val sponsorBlockEnabled: Boolean = true,
    val jioSaavnEnabled: Boolean = true,
    val songCacheEnabled: Boolean = true,
    val directSourceStream: Boolean = false,
    val translateLyrics: Boolean = false,
    val contentFilterMode: String = "all",
    val lastFmEnabled: Boolean = false,
    val lastFmApiKey: String = "",
    val lastFmApiSecret: String = "",
    val lastFmSessionKey: String = "",
    val customEqPresetsJson: String = "[]",
    val soundStyle: String = "Normal",
    val reverbPct: Int = 0,
    val dailyPlayCounts: Map<String, Int> = emptyMap(),
    val searchHistory: List<String> = emptyList(),
    val videoModeEnabled: Boolean = false,
    val videoMaxHeight: Int = 720,
    val resumePositions: Map<String, Long> = emptyMap(),
    val sleepAtEndOfTrack: Boolean = false,
)

object DesktopStorage {
    val baseDir = File(System.getProperty("user.home"), ".swara_desktop").apply { mkdirs() }
    private val stateFile = File(baseDir, "state.json")
    val downloadsDir = File(baseDir, "downloads").apply { mkdirs() }
    val songCacheDir = File(baseDir, "song_cache").apply { mkdirs() }
    val logFile = File(baseDir, "swara.log")

    fun appendLog(msg: String, enabled: Boolean) {
        if (!enabled) return
        runCatching {
            val ts = java.time.LocalDateTime.now().toString().take(19)
            logFile.appendText("[$ts] $msg\n")
        }
    }

    fun generateSyncCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rng = java.security.SecureRandom()
        return "SW" + buildString(6) { repeat(6) { append(alphabet[rng.nextInt(alphabet.length)]) } }
    }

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
                uiZoomScale = root.optDouble("uiZoomScale", 1.0).toFloat().coerceIn(0.75f, 1.3f),
                listDensityCompact = root.optBoolean("listDensityCompact", false),
                cardCornerStyle = root.optString("cardCornerStyle", "medium"),
                showGreetingOnHome = root.optBoolean("showGreetingOnHome", true),
                showRecentOnHome = root.optBoolean("showRecentOnHome", true),
                squigglySeekbar = root.optBoolean("squigglySeekbar", true),
                autoplaySimilar = root.optBoolean("autoplaySimilar", true),
                startupVolume = root.optDouble("startupVolume", -1.0).toFloat(),
                prevRestartsAfterSec = root.optInt("prevRestartsAfterSec", 3),
                lyricsFontSize = root.optString("lyricsFontSize", "medium"),
                lyricsWordSweep = root.optBoolean("lyricsWordSweep", true),
                lyricsBlurInactive = root.optBoolean("lyricsBlurInactive", false),
                defaultSearchFilter = root.optString("defaultSearchFilter", "Songs"),
                saveListenHistory = root.optBoolean("saveListenHistory", true),
                saveSearchHistory = root.optBoolean("saveSearchHistory", true),
                hideTitleInWindow = root.optBoolean("hideTitleInWindow", false),
                autoDownloadLiked = root.optBoolean("autoDownloadLiked", false),
                alwaysOnTop = root.optBoolean("alwaysOnTop", false),
                islandTheme = root.optString("islandTheme", "artwork"),
                islandShape = root.optString("islandShape", "square"),
                islandSize = root.optString("islandSize", "medium"),
                islandOpacity = root.optDouble("islandOpacity", 1.0).toFloat().coerceIn(0.4f, 1.0f),
                islandShowArtist = root.optBoolean("islandShowArtist", true),
                islandShowLyrics = root.optBoolean("islandShowLyrics", true),
                islandShowHeart = root.optBoolean("islandShowHeart", true),
                islandShowProgress = root.optBoolean("islandShowProgress", true),
                islandShowEqualizer = root.optBoolean("islandShowEqualizer", true),
                syncCode = root.optString("syncCode", "").ifBlank { generateSyncCode() },
                paletteStyle = root.optString("paletteStyle", "tonal"),
                uiEnhancements = root.optBoolean("uiEnhancements", true),
                libraryGridColumns = root.optInt("libraryGridColumns", 6).coerceIn(3, 7),
                startPage = root.optString("startPage", "home"),
                hideVideoSongs = root.optBoolean("hideVideoSongs", false),
                hideShortSongs = root.optBoolean("hideShortSongs", false),
                minSongDurationSec = root.optInt("minSongDurationSec", 30),
                seekDurationSec = root.optInt("seekDurationSec", 10),
                playbackSpeed = root.optDouble("playbackSpeed", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                skipOnError = root.optBoolean("skipOnError", true),
                keepPausedOnTrackChange = root.optBoolean("keepPausedOnTrackChange", false),
                lyricsTextSize = root.optInt("lyricsTextSize", 28).coerceIn(20, 40),
                lyricsLineSpacing = root.optDouble("lyricsLineSpacing", 1.3).toFloat().coerceIn(1.0f, 2.0f),
                lyricsOffsetMs = root.optInt("lyricsOffsetMs", 0).coerceIn(-2000, 2000),
                autoScrollLyrics = root.optBoolean("autoScrollLyrics", true),
                tapLyricsToSeek = root.optBoolean("tapLyricsToSeek", true),
                hideControlsInLyricsFullscreen = root.optBoolean("hideControlsInLyricsFullscreen", false),
                lyricsProgressiveBlur = root.optBoolean("lyricsProgressiveBlur", false),
                lyricsAlignment = root.optString("lyricsAlignment", "center"),
                lyricsActiveAlignment = root.optString("lyricsActiveAlignment", "center"),
                historyDurationSec = root.optInt("historyDurationSec", 15).coerceIn(5, 60),
                autoHistoryPlaylists = root.optBoolean("autoHistoryPlaylists", false),
                blockedTrackIds = decodeStringList(root.optJSONArray("blockedTrackIds")),
                blockedArtists = decodeStringList(root.optJSONArray("blockedArtists")),
                diagnosticLogging = root.optBoolean("diagnosticLogging", false),
                autoCheckUpdates = root.optBoolean("autoCheckUpdates", true),
                updateNotifications = root.optBoolean("updateNotifications", true),
                maxSongCacheMb = root.optInt("maxSongCacheMb", 512).coerceIn(128, 2048),
                maxImageCacheMb = root.optInt("maxImageCacheMb", 256).coerceIn(64, 1024),
                customAccentArgb = root.optLong("customAccentArgb", 0L),
                customInkArgb = root.optLong("customInkArgb", 0L),
                dynamicArtColorEnabled = root.optBoolean("dynamicArtColorEnabled", true),
                hideExplicit = root.optBoolean("hideExplicit", false),
                hideAiTracks = root.optBoolean("hideAiTracks", false),
                bitPerfectEnabled = root.optBoolean("bitPerfectEnabled", true),
                skipSilenceEnabled = root.optBoolean("skipSilenceEnabled", false),
                discordRpcEnabled = root.optBoolean("discordRpcEnabled", true),
                discordStatusFormat = root.optString("discordStatusFormat", "song"),
                crossfadeSec = root.optInt("crossfadeSec", 0).coerceIn(0, 10),
                replayGainEnabled = root.optBoolean("replayGainEnabled", false),
                automixEnabled = root.optBoolean("automixEnabled", false),
                sponsorBlockEnabled = root.optBoolean("sponsorBlockEnabled", true),
                jioSaavnEnabled = root.optBoolean("jioSaavnEnabled", true),
                songCacheEnabled = root.optBoolean("songCacheEnabled", true),
                directSourceStream = root.optBoolean("directSourceStream", false),
                translateLyrics = root.optBoolean("translateLyrics", false),
                contentFilterMode = root.optString("contentFilterMode", "all"),
                lastFmEnabled = root.optBoolean("lastFmEnabled", false),
                lastFmApiKey = root.optString("lastFmApiKey", ""),
                lastFmApiSecret = root.optString("lastFmApiSecret", ""),
                lastFmSessionKey = root.optString("lastFmSessionKey", ""),
                customEqPresetsJson = root.optString("customEqPresetsJson", "[]"),
                soundStyle = root.optString("soundStyle", "Normal"),
                reverbPct = root.optInt("reverbPct", 0).coerceIn(0, 100),
                dailyPlayCounts = decodeIntMap(root.optJSONObject("dailyPlayCounts")),
                searchHistory = decodeStringList(root.optJSONArray("searchHistory")),
                videoModeEnabled = root.optBoolean("videoModeEnabled", false),
                videoMaxHeight = root.optInt("videoMaxHeight", 720),
                resumePositions = decodeLongMap(root.optJSONObject("resumePositions")),
                sleepAtEndOfTrack = root.optBoolean("sleepAtEndOfTrack", false),
            )
        }.getOrDefault(PersistedDesktopState(syncCode = generateSyncCode()))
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
                put("uiZoomScale", state.uiZoomScale.toDouble())
                put("listDensityCompact", state.listDensityCompact)
                put("cardCornerStyle", state.cardCornerStyle)
                put("showGreetingOnHome", state.showGreetingOnHome)
                put("showRecentOnHome", state.showRecentOnHome)
                put("squigglySeekbar", state.squigglySeekbar)
                put("autoplaySimilar", state.autoplaySimilar)
                put("startupVolume", state.startupVolume.toDouble())
                put("prevRestartsAfterSec", state.prevRestartsAfterSec)
                put("lyricsFontSize", state.lyricsFontSize)
                put("lyricsWordSweep", state.lyricsWordSweep)
                put("lyricsBlurInactive", state.lyricsBlurInactive)
                put("defaultSearchFilter", state.defaultSearchFilter)
                put("saveListenHistory", state.saveListenHistory)
                put("saveSearchHistory", state.saveSearchHistory)
                put("hideTitleInWindow", state.hideTitleInWindow)
                put("autoDownloadLiked", state.autoDownloadLiked)
                put("alwaysOnTop", state.alwaysOnTop)
                put("islandTheme", state.islandTheme)
                put("islandShape", state.islandShape)
                put("islandSize", state.islandSize)
                put("islandOpacity", state.islandOpacity.toDouble())
                put("islandShowArtist", state.islandShowArtist)
                put("islandShowLyrics", state.islandShowLyrics)
                put("islandShowHeart", state.islandShowHeart)
                put("islandShowProgress", state.islandShowProgress)
                put("islandShowEqualizer", state.islandShowEqualizer)
                put("syncCode", state.syncCode.ifBlank { generateSyncCode() })
                put("paletteStyle", state.paletteStyle)
                put("uiEnhancements", state.uiEnhancements)
                put("libraryGridColumns", state.libraryGridColumns)
                put("startPage", state.startPage)
                put("hideVideoSongs", state.hideVideoSongs)
                put("hideShortSongs", state.hideShortSongs)
                put("minSongDurationSec", state.minSongDurationSec)
                put("seekDurationSec", state.seekDurationSec)
                put("playbackSpeed", state.playbackSpeed.toDouble())
                put("skipOnError", state.skipOnError)
                put("keepPausedOnTrackChange", state.keepPausedOnTrackChange)
                put("lyricsTextSize", state.lyricsTextSize)
                put("lyricsLineSpacing", state.lyricsLineSpacing.toDouble())
                put("lyricsOffsetMs", state.lyricsOffsetMs)
                put("autoScrollLyrics", state.autoScrollLyrics)
                put("tapLyricsToSeek", state.tapLyricsToSeek)
                put("hideControlsInLyricsFullscreen", state.hideControlsInLyricsFullscreen)
                put("lyricsProgressiveBlur", state.lyricsProgressiveBlur)
                put("lyricsAlignment", state.lyricsAlignment)
                put("lyricsActiveAlignment", state.lyricsActiveAlignment)
                put("historyDurationSec", state.historyDurationSec)
                put("autoHistoryPlaylists", state.autoHistoryPlaylists)
                put("blockedTrackIds", JSONArray(state.blockedTrackIds))
                put("blockedArtists", JSONArray(state.blockedArtists))
                put("diagnosticLogging", state.diagnosticLogging)
                put("autoCheckUpdates", state.autoCheckUpdates)
                put("updateNotifications", state.updateNotifications)
                put("maxSongCacheMb", state.maxSongCacheMb)
                put("maxImageCacheMb", state.maxImageCacheMb)
                put("customAccentArgb", state.customAccentArgb)
                put("customInkArgb", state.customInkArgb)
                put("dynamicArtColorEnabled", state.dynamicArtColorEnabled)
                put("hideExplicit", state.hideExplicit)
                put("hideAiTracks", state.hideAiTracks)
                put("bitPerfectEnabled", state.bitPerfectEnabled)
                put("skipSilenceEnabled", state.skipSilenceEnabled)
                put("discordRpcEnabled", state.discordRpcEnabled)
                put("discordStatusFormat", state.discordStatusFormat)
                put("crossfadeSec", state.crossfadeSec)
                put("replayGainEnabled", state.replayGainEnabled)
                put("automixEnabled", state.automixEnabled)
                put("sponsorBlockEnabled", state.sponsorBlockEnabled)
                put("jioSaavnEnabled", state.jioSaavnEnabled)
                put("songCacheEnabled", state.songCacheEnabled)
                put("directSourceStream", state.directSourceStream)
                put("translateLyrics", state.translateLyrics)
                put("contentFilterMode", state.contentFilterMode)
                put("lastFmEnabled", state.lastFmEnabled)
                put("lastFmApiKey", state.lastFmApiKey)
                put("lastFmApiSecret", state.lastFmApiSecret)
                put("lastFmSessionKey", state.lastFmSessionKey)
                put("customEqPresetsJson", state.customEqPresetsJson)
                put("soundStyle", state.soundStyle)
                put("reverbPct", state.reverbPct)
                put("dailyPlayCounts", JSONObject(state.dailyPlayCounts))
                put("searchHistory", JSONArray(state.searchHistory))
                put("videoModeEnabled", state.videoModeEnabled)
                put("videoMaxHeight", state.videoMaxHeight)
                put("resumePositions", JSONObject(state.resumePositions))
                put("sleepAtEndOfTrack", state.sleepAtEndOfTrack)
            }
            stateFile.writeText(root.toString())
        }
    }

    fun downloadedFileFor(trackId: String): File = File(downloadsDir, "$trackId.m4a")
    fun songCacheFileFor(trackId: String): File = File(songCacheDir, "$trackId.m4a")
    fun songCacheBytes(): Long = songCacheDir.listFiles()?.sumOf { it.length() } ?: 0L
    fun clearSongCache() {
        songCacheDir.listFiles()?.forEach { it.delete() }
    }

    private fun decodeLongMap(obj: JSONObject?): Map<String, Long> {
        if (obj == null) return emptyMap()
        val out = mutableMapOf<String, Long>()
        obj.keys().forEach { k -> out[k] = obj.optLong(k, 0L) }
        return out
    }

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
            put(JSONObject().put("id", pl.id).put("name", pl.name).put("tracks", encodeTracks(pl.tracks)).put("customCoverPath", pl.customCoverPath))
        }
    }

    private fun decodePlaylists(arr: JSONArray?): List<DesktopPlaylist> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id")
            val name = o.optString("name")
            if (id.isBlank() || name.isBlank()) null else DesktopPlaylist(id, name, decodeTracks(o.optJSONArray("tracks")), o.optString("customCoverPath", ""))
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
