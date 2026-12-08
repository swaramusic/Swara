package com.swara.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request as NpRequest
import org.schabi.newpipe.extractor.downloader.Response as NpResponse
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class DesktopTrack(
    val id: String,
    val title: String,
    val artist: String,
    val artworkUrl: String,
)

data class DesktopShelf(
    val title: String,
    val tracks: List<DesktopTrack>,
)

data class DesktopLyricLine(
    val timeMs: Long,
    val text: String,
)

data class ImportedDesktopPlaylist(
    val title: String,
    val artworkUrl: String,
    val tracks: List<DesktopTrack>,
)

class YouTubeMusicDesktopClient {
    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val api = "https://www.youtube.com/youtubei/v1"
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val streamCache = ConcurrentHashMap<String, Pair<String, Long>>()

    @Volatile
    private var innertubePlayerBlocked = false

    init {
        initNewPipeIfNeeded()
    }

    private fun initNewPipeIfNeeded() {
        try {
            if (NewPipe.getDownloader() == null) {
                NewPipe.init(object : Downloader() {
                    override fun execute(request: NpRequest): NpResponse {
                        val builder = Request.Builder().url(request.url())
                        request.headers().forEach { (k, vals) ->
                            vals.forEach { v -> builder.addHeader(k, v) }
                        }
                        if (request.headers()["User-Agent"].isNullOrEmpty()) {
                            builder.header(
                                "User-Agent",
                                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                            )
                        }
                        val data = request.dataToSend()
                        when (request.httpMethod().uppercase()) {
                            "POST" -> builder.post((data ?: ByteArray(0)).toRequestBody(null))
                            "HEAD" -> builder.head()
                            else -> builder.get()
                        }
                        http.newCall(builder.build()).execute().use { res ->
                            val body = res.body?.string() ?: ""
                            return NpResponse(
                                res.code,
                                res.message,
                                res.headers.toMultimap(),
                                body,
                                res.request.url.toString()
                            )
                        }
                    }
                })
            }
        } catch (_: Exception) {
        }
    }

    suspend fun fetchHomeShelves(hl: String = "id", gl: String = "ID"): List<DesktopShelf> =
        withContext(Dispatchers.IO) {
            parseBrowseShelves("FEmusic_home", hl, gl).distinctBy { it.title }
        }

    suspend fun fetchExploreShelves(hl: String = "id", gl: String = "ID"): List<DesktopShelf> =
        withContext(Dispatchers.IO) {
            parseBrowseShelves("FEmusic_explore", hl, gl).distinctBy { it.title }
        }

    suspend fun fetchSearchSuggestions(query: String, hl: String = "en", gl: String = "ID"): List<String> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            if (q.isEmpty()) return@withContext emptyList()
            val ytSuggest = runCatching {
                val enc = URLEncoder.encode(q, "UTF-8")
                val url = "https://suggestqueries-clients6.youtube.com/complete/search?client=youtube&ds=yt&q=$enc"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/126.0.0.0 Safari/537.36")
                    .build()
                http.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    val start = raw.indexOf('(')
                    val end = raw.lastIndexOf(')')
                    if (start >= 0 && end > start) {
                        val arr = JSONArray(raw.substring(start + 1, end)).optJSONArray(1) ?: JSONArray()
                        buildList {
                            for (i in 0 until arr.length()) {
                                val text = arr.optJSONArray(i)?.optString(0)?.trim().orEmpty()
                                if (text.isNotBlank()) add(text)
                            }
                        }
                    } else emptyList()
                }
            }.getOrDefault(emptyList())
            if (ytSuggest.isNotEmpty()) return@withContext ytSuggest.distinct().take(8)

            runCatching {
                val payload = JSONObject().apply {
                    put("input", q)
                    put("context", webRemixContext(hl, gl))
                }
                val root = postJson("$api/music/get_search_suggestions?prettyPrint=false", payload)
                val out = mutableListOf<String>()
                fun walk(node: Any?) {
                    when (node) {
                        is JSONObject -> {
                            node.optJSONObject("searchSuggestionRenderer")
                                ?.optJSONObject("suggestion")
                                ?.let { runsText(it) }
                                ?.takeIf { it.isNotBlank() }
                                ?.let { out.add(it) }
                            val keys = node.keys()
                            while (keys.hasNext() && out.size < 8) walk(node.opt(keys.next()))
                        }
                        is JSONArray -> {
                            for (i in 0 until node.length()) {
                                if (out.size >= 8) break
                                walk(node.opt(i))
                            }
                        }
                    }
                }
                walk(root)
                out.distinct().take(8)
            }.getOrDefault(emptyList())
        }

    private fun parseBrowseShelves(browseId: String, hl: String, gl: String): List<DesktopShelf> {
        val payload = JSONObject().apply {
            put("browseId", browseId)
            put("context", webRemixContext(hl, gl))
        }
        val root = postJson("$api/browse?prettyPrint=false", payload)
        val shelves = mutableListOf<DesktopShelf>()
        collectShelvesRecursive(root, shelves)
        return shelves
    }

    private fun collectShelvesRecursive(node: Any?, out: MutableList<DesktopShelf>) {
        if (node == null || out.size >= 14) return
        when (node) {
            is JSONObject -> {
                val carousel = node.optJSONObject("musicCarouselShelfRenderer")
                    ?: node.optJSONObject("musicShelfRenderer")
                if (carousel != null) {
                    val title = runsText(
                        carousel.optJSONObject("header")
                            ?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
                            ?.optJSONObject("title")
                    ) ?: runsText(carousel.optJSONObject("title")) ?: "Pilihan"
                    val tracks = mutableListOf<DesktopTrack>()
                    collectTracksRecursive(carousel.optJSONArray("contents"), tracks, limit = 28)
                    val unique = tracks.distinctBy { it.id }
                    if (unique.isNotEmpty()) out.add(DesktopShelf(title, unique))
                } else {
                    val keys = node.keys()
                    while (keys.hasNext() && out.size < 14) {
                        collectShelvesRecursive(node.opt(keys.next()), out)
                    }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 14) break
                    collectShelvesRecursive(node.opt(i), out)
                }
            }
        }
    }

    suspend fun importPlaylistFromUrl(
        rawUrl: String,
        hl: String = "en",
        gl: String = "ID",
    ): Result<ImportedDesktopPlaylist> = withContext(Dispatchers.IO) {
        try {
            val url = rawUrl.trim()
            val spMatch = Regex("spotify\\.com/(?:intl-[^/]+/)?playlist/([A-Za-z0-9]+)").find(url)
            if (spMatch != null) {
                val plId = spMatch.groupValues[1]
                val ua = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                val html = http.newCall(
                    Request.Builder().url("https://open.spotify.com/embed/playlist/$plId").header("User-Agent", ua).build()
                ).execute().use { res ->
                    if (!res.isSuccessful) return@withContext Result.failure(Exception("Spotify HTTP ${res.code}"))
                    res.body?.string().orEmpty()
                }
                val token = Regex("\"accessToken\":\"([^\"]+)\"").find(html)?.groupValues?.get(1)
                var plTitle = "Spotify Playlist"
                var plArtwork = Regex("<meta\\s+property=[\"']og:image[\"']\\s+content=[\"']([^\"']+)[\"']")
                    .find(html)?.groupValues?.get(1)?.trim().orEmpty()
                val queries = mutableListOf<Pair<String, String>>()

                if (!token.isNullOrBlank()) {
                    val queryHash = "21ea11a6ac75a5f3e01fd365d29c18e0a4a8b7dc09f89bbb5d73910190c6acaf"
                    var offset = 0
                    var totalCount = Int.MAX_VALUE
                    while (offset < totalCount) {
                        val varsJson = JSONObject()
                            .put("uri", "spotify:playlist:$plId")
                            .put("offset", offset)
                            .put("limit", 100)
                            .put("enableWatchFeedEntrypoint", false)
                            .toString()
                        val extJson = JSONObject().put(
                            "persistedQuery",
                            JSONObject().put("version", 1).put("sha256Hash", queryHash)
                        ).toString()
                        val pfUrl = "https://api-partner.spotify.com/pathfinder/v1/query?operationName=fetchPlaylist" +
                            "&variables=${URLEncoder.encode(varsJson, "UTF-8")}" +
                            "&extensions=${URLEncoder.encode(extJson, "UTF-8")}"
                        val pfBody = http.newCall(
                            Request.Builder().url(pfUrl).header("Authorization", "Bearer $token")
                                .header("User-Agent", ua).header("app-platform", "WebPlayer").build()
                        ).execute().use { res -> if (res.isSuccessful) res.body?.string().orEmpty() else "" }
                        if (pfBody.isBlank()) break
                        val pfJson = JSONObject(pfBody)
                        val plV2 = pfJson.optJSONObject("data")?.optJSONObject("playlistV2") ?: break
                        plV2.optString("name").trim().takeIf { it.isNotBlank() }?.let { plTitle = it }
                        val content = plV2.optJSONObject("content") ?: break
                        totalCount = content.optInt("totalCount", 0)
                        val items = content.optJSONArray("items") ?: break
                        if (items.length() == 0) break
                        for (i in 0 until items.length()) {
                            val tr = items.optJSONObject(i)?.optJSONObject("itemV2")?.optJSONObject("data") ?: continue
                            val tTitle = tr.optString("name").trim()
                            if (tTitle.isBlank()) continue
                            val artistItems = tr.optJSONObject("artists")?.optJSONArray("items")
                            val artists = buildList {
                                if (artistItems != null) {
                                    for (j in 0 until artistItems.length()) {
                                        val aName = artistItems.optJSONObject(j)?.optJSONObject("profile")?.optString("name")?.trim().orEmpty()
                                        if (aName.isNotBlank()) add(aName)
                                    }
                                }
                            }.joinToString(" ")
                            queries.add(tTitle to artists)
                        }
                        offset += items.length()
                    }
                }

                if (queries.isEmpty()) {
                    val marker = html.indexOf("__NEXT_DATA__")
                    if (marker >= 0) {
                        val start = html.indexOf('>', marker) + 1
                        val end = html.indexOf("</script>", start)
                        val json = JSONObject(html.substring(start, end))
                        val entity = json.optJSONObject("props")?.optJSONObject("pageProps")
                            ?.optJSONObject("state")?.optJSONObject("data")?.optJSONObject("entity")
                        if (entity != null) {
                            plTitle = entity.optString("name").ifBlank { entity.optString("title") }.ifBlank { "Spotify Playlist" }
                            val trackList = entity.optJSONArray("trackList") ?: JSONArray()
                            for (i in 0 until trackList.length()) {
                                val item = trackList.optJSONObject(i) ?: continue
                                val tTitle = item.optString("title").trim()
                                val tArtist = item.optString("subtitle").replace('\u00A0', ' ').trim()
                                if (tTitle.isNotBlank()) queries.add(tTitle to tArtist)
                            }
                        }
                    }
                }

                if (queries.isEmpty()) {
                    return@withContext Result.failure(Exception("Spotify playlist not found or private"))
                }
                val sem = Semaphore(8)
                val resolved = coroutineScope {
                    queries.map { (tTitle, tArtist) ->
                        async { sem.withPermit { runCatching { searchTracks("$tTitle $tArtist", hl, gl).firstOrNull() }.getOrNull() } }
                    }.awaitAll().filterNotNull().distinctBy { it.id }
                }
                if (resolved.isEmpty()) return@withContext Result.failure(Exception("No matching tracks found"))
                return@withContext Result.success(
                    ImportedDesktopPlaylist(plTitle, plArtwork.ifBlank { resolved.first().artworkUrl }, resolved)
                )
            }

            val ytMatch = Regex("[?&]list=([A-Za-z0-9_-]+)").find(url)
            if (ytMatch != null) {
                val rawList = ytMatch.groupValues[1]
                val browseId = if (rawList.startsWith("VL")) rawList else "VL$rawList"
                val root = postJson("$api/browse?prettyPrint=false", JSONObject().put("browseId", browseId).put("context", webRemixContext(hl, gl)))
                val plTitle = runsText(
                    root.optJSONObject("header")?.optJSONObject("musicResponsiveHeaderRenderer")?.optJSONObject("title")
                        ?: root.optJSONObject("header")?.optJSONObject("musicDetailHeaderRenderer")?.optJSONObject("title")
                ) ?: "YouTube Playlist"
                val found = mutableListOf<DesktopTrack>()
                val primaryTab = root.optJSONObject("contents")
                    ?.optJSONObject("singleColumnBrowseResultsRenderer")
                    ?.optJSONArray("tabs")?.optJSONObject(0)
                    ?.optJSONObject("tabRenderer")?.optJSONObject("content") ?: root
                collectTracksRecursive(primaryTab, found, limit = 150)
                val distinct = found.distinctBy { it.id }
                if (distinct.isEmpty()) return@withContext Result.failure(Exception("YouTube playlist is empty or private"))
                return@withContext Result.success(ImportedDesktopPlaylist(plTitle, distinct.first().artworkUrl, distinct))
            }

            Result.failure(Exception("Paste a valid Spotify or YouTube Music playlist link"))
        } catch (e: Exception) {
            Result.failure(Exception("Import failed: ${e.message ?: "Error"}"))
        }
    }

    suspend fun searchTracks(query: String, hl: String = "id", gl: String = "ID"): List<DesktopTrack> =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("query", query)
                put("params", "EgWKAQIIAWoKEAMQBBAJEAoQBQ%3D%3D")
                put("context", webRemixContext(hl, gl))
            }
            val root = postJson("$api/search?prettyPrint=false", payload)
            val found = mutableListOf<DesktopTrack>()
            collectTracksRecursive(root, found, limit = 30)
            found.distinctBy { it.id }
        }

    suspend fun resolveAudioUrl(videoId: String, quality: String = "high"): Result<String> =
        withContext(Dispatchers.IO) {
            val cacheKey = "$videoId:$quality"
            streamCache[cacheKey]?.let { (cachedUrl, ts) ->
                if (System.currentTimeMillis() - ts < 3_600_000L) {
                    return@withContext Result.success(cachedUrl)
                }
            }

            var lastErr = "Stream tidak tersedia"
            if (!innertubePlayerBlocked) {
                val contexts = listOf(
                    Triple(
                        "ANDROID_VR",
                        "1.60.19",
                        "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"
                    ),
                    Triple(
                        "IOS",
                        "19.29.1",
                        "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X;)"
                    )
                )

                for ((clientName, clientVersion, ua) in contexts) {
                    runCatching {
                        val clientObj = JSONObject().apply {
                            put("clientName", clientName)
                            put("clientVersion", clientVersion)
                            put("hl", "id")
                            put("gl", "ID")
                            if (clientName == "IOS") put("deviceModel", "iPhone16,2")
                        }
                        val payload = JSONObject().apply {
                            put("videoId", videoId)
                            put("context", JSONObject().put("client", clientObj))
                        }
                        val req = Request.Builder()
                            .url("$api/player?prettyPrint=false")
                            .post(payload.toString().toRequestBody(jsonType))
                            .header("User-Agent", ua)
                            .build()

                        http.newCall(req).execute().use { res ->
                            val raw = res.body?.string().orEmpty()
                            if (res.isSuccessful && raw.isNotBlank()) {
                                val json = JSONObject(raw)
                                val formats = json.optJSONObject("streamingData")?.optJSONArray("adaptiveFormats")
                                if (formats != null) {
                                    data class Candidate(val url: String, val isMp4: Boolean, val bitrate: Int)
                                    val list = mutableListOf<Candidate>()
                                    for (i in 0 until formats.length()) {
                                        val f = formats.optJSONObject(i) ?: continue
                                        val mime = f.optString("mimeType")
                                        val url = f.optString("url")
                                        val br = f.optInt("bitrate", 0)
                                        if (url.isNotBlank() && mime.startsWith("audio/")) {
                                            list.add(Candidate(url, mime.contains("audio/mp4"), br))
                                        }
                                    }
                                    val mp4 = list.filter { it.isMp4 }.ifEmpty { list }
                                    val chosen = when (quality) {
                                        "low" -> mp4.minByOrNull { it.bitrate }
                                        "medium" -> mp4.minByOrNull { abs(it.bitrate - 128_000) }
                                        else -> mp4.maxByOrNull { it.bitrate }
                                    }
                                    if (chosen != null) {
                                        streamCache[cacheKey] = chosen.url to System.currentTimeMillis()
                                        return@withContext Result.success(chosen.url)
                                    }
                                }
                                val status = json.optJSONObject("playabilityStatus")?.optString("status").orEmpty()
                                if (status == "LOGIN_REQUIRED") innertubePlayerBlocked = true
                                lastErr = json.optJSONObject("playabilityStatus")?.optString("reason")
                                    ?.ifBlank { null } ?: "HTTP ${res.code}"
                            }
                        }
                    }.onFailure { e ->
                        lastErr = e.message ?: lastErr
                    }
                }
            }

            // Fallback to NewPipeExtractor (cached fast path once Innertube player is blocked)
            try {
                initNewPipeIfNeeded()
                val extractor = ServiceList.YouTube.getStreamExtractor("https://www.youtube.com/watch?v=$videoId")
                extractor.fetchPage()
                val streams = extractor.audioStreams.filter { !it.content.isNullOrBlank() }
                val mp4 = streams.filter { it.format?.mimeType?.contains("mp4") == true }.ifEmpty { streams }
                val chosen = when (quality) {
                    "low" -> mp4.minByOrNull { it.averageBitrate }
                    "medium" -> mp4.minByOrNull { abs(it.averageBitrate - 128) }
                    else -> mp4.maxByOrNull { it.averageBitrate }
                }
                if (chosen != null && !chosen.content.isNullOrBlank()) {
                    streamCache[cacheKey] = chosen.content to System.currentTimeMillis()
                    return@withContext Result.success(chosen.content)
                }
            } catch (e: Exception) {
                return@withContext Result.failure(Exception("Gagal memuat audio: ${e.message ?: lastErr}"))
            }

            Result.failure(Exception("Audio tidak tersedia: $lastErr"))
        }

    suspend fun fetchLyrics(title: String, artist: String): List<DesktopLyricLine> =
        withContext(Dispatchers.IO) {
            val cleanT = title.replace(Regex("\\s*[\\(\\[].*?[\\)\\]]"), "").trim()
            val cleanA = artist.split(",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty()
            val q = URLEncoder.encode("$cleanT $cleanA", "UTF-8")
            val req = Request.Builder().url("https://lrclib.net/api/search?q=$q").build()
            runCatching {
                http.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    val arr = JSONArray(raw)
                    var out: List<DesktopLyricLine> = emptyList()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val synced = obj.optString("syncedLyrics")
                        if (synced.isNotBlank()) {
                            out = parseLrc(synced)
                            break
                        }
                        val plain = obj.optString("plainLyrics")
                        if (plain.isNotBlank()) {
                            out = plain.lines().filter { it.isNotBlank() }
                                .map { DesktopLyricLine(0L, it) }
                            break
                        }
                    }
                    out
                }
            }.getOrDefault(emptyList())
        }

    private fun parseLrc(lrc: String): List<DesktopLyricLine> {
        val regex = Regex("\\[(\\d{2}):(\\d{2})\\.(\\d{2,3})\\](.*)")
        return lrc.lines().mapNotNull { line ->
            val m = regex.find(line) ?: return@mapNotNull null
            val min = m.groupValues[1].toLongOrNull() ?: 0L
            val sec = m.groupValues[2].toLongOrNull() ?: 0L
            val msPart = m.groupValues[3]
            val ms = (msPart.toLongOrNull() ?: 0L) * if (msPart.length == 2) 10L else 1L
            val txt = m.groupValues[4].trim()
            if (txt.isEmpty()) null else DesktopLyricLine(min * 60_000L + sec * 1000L + ms, txt)
        }
    }

    private fun webRemixContext(hl: String, gl: String): JSONObject = JSONObject().apply {
        put(
            "client",
            JSONObject().apply {
                put("clientName", "WEB_REMIX")
                put("clientVersion", "1.20241118.01.00")
                put("hl", hl)
                put("gl", gl)
            }
        )
    }

    private fun postJson(url: String, payload: JSONObject): JSONObject {
        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonType))
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
            )
            .build()
        http.newCall(req).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            return if (raw.isNotBlank()) JSONObject(raw) else JSONObject()
        }
    }

    private fun collectTracksRecursive(node: Any?, out: MutableList<DesktopTrack>, limit: Int) {
        if (out.size >= limit || node == null) return
        when (node) {
            is JSONObject -> {
                if (node.has("musicResponsiveListItemRenderer") || node.has("musicTwoRowItemRenderer")) {
                    parseTrack(node)?.let { out.add(it) }
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < limit) {
                    collectTracksRecursive(node.opt(keys.next()), out, limit)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= limit) break
                    collectTracksRecursive(node.opt(i), out, limit)
                }
            }
        }
    }

    private fun parseTrack(r: JSONObject): DesktopTrack? {
        r.optJSONObject("musicResponsiveListItemRenderer")?.let { m ->
            val vid = m.optJSONObject("playlistItemData")?.optString("videoId")
                ?.takeIf { it.length == 11 }
                ?: m.optJSONObject("overlay")
                    ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                    ?.optJSONObject("content")
                    ?.optJSONObject("musicPlayButtonRenderer")
                    ?.optJSONObject("playNavigationEndpoint")
                    ?.optJSONObject("watchEndpoint")
                    ?.optString("videoId")
                    ?.takeIf { it.length == 11 }
                ?: return null
            val title = flexText(m, 0) ?: return null
            val artistRaw = flexText(m, 1) ?: "Unknown Artist"
            val artist = artistRaw.substringBefore(" • ").trim()
            val thumb = m.optJSONObject("thumbnail")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
                ?.let { arr -> arr.optJSONObject(arr.length() - 1)?.optString("url") }
                .orEmpty()
            val artwork = if (thumb.isBlank()) "https://i.ytimg.com/vi/$vid/hqdefault.jpg" else upgradeThumb(thumb)
            return DesktopTrack(vid, title, artist, artwork)
        }

        r.optJSONObject("musicTwoRowItemRenderer")?.let { m ->
            val vid = m.optJSONObject("navigationEndpoint")
                ?.optJSONObject("watchEndpoint")
                ?.optString("videoId")
                ?.takeIf { it.length == 11 }
                ?: return null
            val title = runsText(m.optJSONObject("title")) ?: return null
            val sub = runsText(m.optJSONObject("subtitle")) ?: "Unknown Artist"
            val artist = sub.substringBefore(" • ").trim()
            val thumb = m.optJSONObject("thumbnailRenderer")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
                ?.let { arr -> arr.optJSONObject(arr.length() - 1)?.optString("url") }
                .orEmpty()
            val artwork = if (thumb.isBlank()) "https://i.ytimg.com/vi/$vid/hqdefault.jpg" else upgradeThumb(thumb)
            return DesktopTrack(vid, title, artist, artwork)
        }

        return null
    }

    private fun upgradeThumb(url: String): String {
        if (url.contains("googleusercontent.com") || url.contains("ggpht.com")) {
            val idx = url.indexOf("=w")
            if (idx > 0) return url.substring(0, idx) + "=w544-h544-l90-rj"
        }
        return url
    }

    private fun runsText(obj: JSONObject?): String? {
        val runs = obj?.optJSONArray("runs") ?: return null
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
        }
        return sb.toString().trim().ifEmpty { null }
    }

    private fun flexText(r: JSONObject, index: Int): String? {
        val cols = r.optJSONArray("flexColumns") ?: return null
        val col = cols.optJSONObject(index) ?: return null
        val textObj = col.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text")
        return runsText(textObj)
    }
}
