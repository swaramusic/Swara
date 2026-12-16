package com.swara.nativeapp.data

import com.swara.nativeapp.model.LyricLine
import com.swara.nativeapp.model.LyricsData
import com.swara.nativeapp.model.Shelf
import com.swara.nativeapp.model.Track
import com.swara.nativeapp.model.stringsFor
import java.util.concurrent.TimeUnit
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

// Same Innertube backend as music.youtube.com; some ISP/router DNS filters block the music subdomain.
private const val API = "https://www.youtube.com/youtubei/v1"

class YouTubeMusicClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Volatile
    private var vrBlocked = false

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
                        client.newCall(builder.build()).execute().use { res ->
                            val body = res.body?.string() ?: ""
                            val headersMap = res.headers.toMultimap()
                            return NpResponse(
                                res.code,
                                res.message,
                                headersMap,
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

    suspend fun fetchHomeTracks(hl: String = "id", gl: String = "ID"): List<Track> =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("browseId", "FEmusic_home")
                put("context", webRemixContext(hl, gl))
            }
            val root = postJson("$API/browse?prettyPrint=false", payload)
            val found = mutableListOf<Track>()
            collectTracksRecursive(root, found, limit = 24)
            found.distinctBy { it.id }
        }

    suspend fun fetchHomeShelves(hl: String = "id", gl: String = "ID"): List<Shelf> =
        withContext(Dispatchers.IO) {
            parseBrowseShelves("FEmusic_home", hl, gl).distinctBy { it.title }
        }

    suspend fun fetchExploreShelves(hl: String = "id", gl: String = "ID"): List<Shelf> =
        withContext(Dispatchers.IO) {
            parseBrowseShelves("FEmusic_explore", hl, gl)
        }

    suspend fun fetchChartShelves(
        hl: String = "id",
        gl: String = "ID",
        countryName: String = "Indonesia"
    ): List<Shelf> = withContext(Dispatchers.IO) {
        val s = stringsFor(hl)
        val out = mutableListOf<Shelf>()
        val charts = parseBrowseShelves("FEmusic_charts", hl, gl)
        val topCountry = charts.firstOrNull { it.tracks.any { t -> t.browseId.isBlank() } }?.tracks
            ?.takeIf { it.isNotEmpty() }
            ?: runCatching {
                searchTracks("Top 50 $countryName songs", hl, gl).take(10)
            }.getOrDefault(emptyList())
        if (topCountry.isNotEmpty()) {
            out.add(Shelf("Top Chart \u2022 $countryName", topCountry.take(10), isList = true))
        }
        val trendingPlaylists = charts.firstOrNull {
            it.tracks.any { t -> t.browseId.isNotBlank() }
        }?.tracks
            ?.takeIf { it.isNotEmpty() }
            ?: runCatching {
                searchTracks("Trending playlist $countryName 2026", hl, gl).take(10)
            }.getOrDefault(emptyList())
        if (trendingPlaylists.isNotEmpty()) {
            out.add(
                Shelf(
                    "Trending Playlist \u2022 $countryName",
                    trendingPlaylists.take(10),
                    isList = false
                )
            )
        }
        val topArtistsCountry = charts.firstOrNull {
            it.title.contains("artist", ignoreCase = true) || it.title.contains("artis", ignoreCase = true)
        }?.tracks?.takeIf { it.isNotEmpty() }
            ?: runCatching {
                searchTracks("Top artists $countryName 2026", hl, gl)
                    .distinctBy { it.artist.trim().lowercase() }
                    .take(10)
            }.getOrDefault(emptyList())
        if (topArtistsCountry.isNotEmpty()) {
            out.add(
                Shelf(
                    "${s.topArtistsShelf} \u2022 $countryName",
                    topArtistsCountry,
                    isList = false
                )
            )
        }
        out
    }

    suspend fun identifyBySnippet(
        snippet: String,
        hl: String = "id",
        gl: String = "ID"
    ): List<Track> = withContext(Dispatchers.IO) {
        val q = java.net.URLEncoder.encode(snippet.trim(), "UTF-8")
        val arr = getJsonArray("https://lrclib.net/api/search?q=$q")
        val found = mutableListOf<Track>()
        if (arr != null) {
            for (i in 0 until minOf(arr.length(), 4)) {
                val o = arr.optJSONObject(i) ?: continue
                val t = o.optString("trackName").trim()
                val a = o.optString("artistName").trim()
                if (t.isNotBlank()) {
                    runCatching {
                        searchTracks(
                            "$t $a",
                            hl,
                            gl
                        ).firstOrNull()
                    }.getOrNull()?.let { found.add(it) }
                }
            }
        }
        if (found.isEmpty()) {
            runCatching {
                searchTracks(
                    snippet.trim(),
                    hl,
                    gl
                ).take(6)
            }.getOrDefault(emptyList())
        } else {
            found.distinctBy { it.id }
        }
    }

    data class ImportedPlaylist(
        val title: String,
        val artworkUrl: String,
        val tracks: List<Track>
    )

    suspend fun fetchPlaylistTracks(
        browseId: String,
        hl: String = "id",
        gl: String = "ID"
    ): List<Track> = fetchPlaylistWithArtwork(browseId, hl, gl).tracks

    suspend fun fetchPlaylistWithTitle(
        browseId: String,
        hl: String = "id",
        gl: String = "ID"
    ): Pair<String, List<Track>> {
        val res = fetchPlaylistWithArtwork(browseId, hl, gl)
        return res.title to res.tracks
    }

    suspend fun fetchPlaylistWithArtwork(
        browseId: String,
        hl: String = "id",
        gl: String = "ID"
    ): ImportedPlaylist = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("browseId", browseId)
            put("context", webRemixContext(hl, gl))
        }
        val root = postJson("$API/browse?prettyPrint=false", payload)
        val title = extractPlaylistTitle(root) ?: "Playlist YouTube"
        val headerArtwork = extractPlaylistArtwork(root)
        val found = mutableListOf<Track>()

        val playlistShelf = findPlaylistShelf(root)
        if (playlistShelf != null) {
            val initialArray = playlistShelf.optJSONArray("contents")
            collectTracksRecursive(initialArray, found, limit = Int.MAX_VALUE)
            val seenTokens = mutableSetOf<String>()
            var token = extractContinuationToken(playlistShelf)
            while (!token.isNullOrBlank() && seenTokens.add(token)) {
                val contPayload = JSONObject().apply {
                    put("continuation", token)
                    put("context", webRemixContext(hl, gl))
                }
                val contRoot = runCatching {
                    postJson("$API/browse?prettyPrint=false", contPayload)
                }.getOrNull() ?: break
                val contItems = findContinuationItems(contRoot) ?: break
                val before = found.size
                collectTracksRecursive(contItems, found, limit = Int.MAX_VALUE)
                if (found.size == before) break
                token = extractContinuationToken(contItems) ?: extractContinuationToken(contRoot)
            }
        } else {
            // Only scan the primary browse results tab, never unrelated sidebars/recommendations
            val primaryTab = root.optJSONObject("contents")
                ?.optJSONObject("singleColumnBrowseResultsRenderer")
                ?.optJSONArray("tabs")
                ?.optJSONObject(0)
                ?.optJSONObject("tabRenderer")
                ?.optJSONObject("content")
            if (primaryTab != null) {
                collectTracksRecursive(primaryTab, found, limit = Int.MAX_VALUE)
            }
        }

        val finalTracks = found.filter { it.browseId.isBlank() }.distinctBy { it.id }
        val artwork = headerArtwork.ifBlank { finalTracks.firstOrNull()?.artworkUrl.orEmpty() }
        ImportedPlaylist(title, artwork, finalTracks)
    }

    private fun extractPlaylistArtwork(root: JSONObject): String {
        val header = root.optJSONObject("header")
        val candidates = listOfNotNull(
            header?.optJSONObject("musicResponsiveHeaderRenderer")?.optJSONObject("thumbnail"),
            header?.optJSONObject("musicDetailHeaderRenderer")?.optJSONObject("thumbnail"),
            header?.optJSONObject("musicEditablePlaylistDetailHeaderRenderer")
                ?.optJSONObject(
                    "header"
                )?.optJSONObject("musicResponsiveHeaderRenderer")?.optJSONObject("thumbnail"),
            header?.optJSONObject("musicEditablePlaylistDetailHeaderRenderer")
                ?.optJSONObject(
                    "header"
                )?.optJSONObject("musicDetailHeaderRenderer")?.optJSONObject("thumbnail")
        )
        for (thumb in candidates) {
            val arr = thumb.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
                ?: thumb.optJSONArray("thumbnails")
            val url = arr?.optJSONObject(arr.length() - 1)?.optString("url")?.trim()
            if (!url.isNullOrBlank()) return upgradeThumbnailQuality(url)
        }
        val mfThumbs = root.optJSONObject("microformat")
            ?.optJSONObject("microformatDataRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
        val mfUrl = mfThumbs?.optJSONObject(mfThumbs.length() - 1)?.optString("url")?.trim()
        return if (!mfUrl.isNullOrBlank()) upgradeThumbnailQuality(mfUrl) else ""
    }

    private fun extractPlaylistTitle(root: JSONObject): String? {
        val header = root.optJSONObject("header")
        val hTitle = extractRunsText(header?.optJSONObject("musicResponsiveHeaderRenderer")?.optJSONObject("title"))
            ?: extractRunsText(header?.optJSONObject("musicDetailHeaderRenderer")?.optJSONObject("title"))
            ?: extractRunsText(
                header?.optJSONObject("musicEditablePlaylistDetailHeaderRenderer")
                    ?.optJSONObject("header")?.optJSONObject("musicResponsiveHeaderRenderer")?.optJSONObject("title")
            )
            ?: extractRunsText(
                header?.optJSONObject("musicEditablePlaylistDetailHeaderRenderer")
                    ?.optJSONObject("header")?.optJSONObject("musicDetailHeaderRenderer")?.optJSONObject("title")
            )
        if (!hTitle.isNullOrBlank()) return hTitle
        val mf = root.optJSONObject(
            "microformat"
        )?.optJSONObject("microformatDataRenderer")?.optString("title")
            ?.removeSuffix(" - YouTube Music")?.trim()
        return mf?.takeIf { it.isNotBlank() }
    }

    private fun findPlaylistShelf(node: Any?): JSONObject? {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("musicPlaylistShelfRenderer")?.let { return it }
                node.optJSONObject("playlistVideoListRenderer")?.let { return it }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val found = findPlaylistShelf(node.opt(keys.next()))
                    if (found != null) return found
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    val found = findPlaylistShelf(node.opt(i))
                    if (found != null) return found
                }
            }
        }
        return null
    }

    private fun findContinuationItems(root: JSONObject): JSONArray? {
        root.optJSONObject("continuationContents")
            ?.optJSONObject("musicPlaylistShelfContinuation")
            ?.optJSONArray("contents")?.let { return it }
        root.optJSONObject("continuationContents")
            ?.optJSONObject("musicShelfContinuation")
            ?.optJSONArray("contents")?.let { return it }
        val actions = root.optJSONArray("onResponseReceivedActions")
        if (actions != null) {
            for (i in 0 until actions.length()) {
                actions.optJSONObject(i)
                    ?.optJSONObject("appendContinuationItemsAction")
                    ?.optJSONArray("continuationItems")?.let { return it }
            }
        }
        return null
    }

    private fun extractContinuationToken(node: Any?): String? {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("continuationEndpoint")
                    ?.optJSONObject("continuationCommand")
                    ?.optString("token")?.takeIf { it.isNotBlank() }?.let { return it }
                node.optJSONObject("nextContinuationData")
                    ?.optString("continuation")?.takeIf { it.isNotBlank() }?.let { return it }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val t = extractContinuationToken(node.opt(keys.next()))
                    if (t != null) return t
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    val t = extractContinuationToken(node.opt(i))
                    if (t != null) return t
                }
            }
        }
        return null
    }

    suspend fun importPlaylistFromUrl(
        rawUrl: String,
        hl: String = "id",
        gl: String = "ID"
    ): Result<ImportedPlaylist> = withContext(Dispatchers.IO) {
        try {
            val url = rawUrl.trim()
            val spMatch = Regex(
                "spotify\\.com/(?:intl-[^/]+/)?playlist/([A-Za-z0-9]+)"
            ).find(url)
            if (spMatch != null) {
                val plId = spMatch.groupValues[1]
                val ua = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                val req = Request.Builder()
                    .url("https://open.spotify.com/embed/playlist/$plId")
                    .header("User-Agent", ua)
                    .build()
                val html = client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) {
                        return@withContext Result.failure(
                            Exception("Spotify HTTP ${res.code}")
                        )
                    }
                    res.body?.string().orEmpty()
                }
                val token = Regex(
                    "\"accessToken\":\"([^\"]+)\""
                ).find(html)?.groupValues?.get(1)
                var plTitle = "Playlist Spotify"
                var plArtwork = Regex(
                    "<meta\\s+property=[\"']og:image[\"']\\s+content=[\"']([^\"']+)[\"']"
                )
                    .find(html)?.groupValues?.get(1)?.trim().orEmpty()
                val queries = mutableListOf<Pair<String, String>>()

                if (!token.isNullOrBlank()) {
                    var queryHash = "21ea11a6ac75a5f3e01fd365d29c18e0a4a8b7dc09f89bbb5d73910190c6acaf"
                    var hashRefreshed = false
                    var offset = 0
                    var totalCount = Int.MAX_VALUE
                    while (offset < totalCount) {
                        val varsJson = JSONObject().apply {
                            put("uri", "spotify:playlist:$plId")
                            put("offset", offset)
                            put("limit", 100)
                            put("enableWatchFeedEntrypoint", false)
                        }.toString()
                        val extJson = JSONObject().apply {
                            put(
                                "persistedQuery",
                                JSONObject().apply {
                                    put("version", 1)
                                    put("sha256Hash", queryHash)
                                }
                            )
                        }.toString()
                        val pfUrl = "https://api-partner.spotify.com/pathfinder/v1/query" +
                            "?operationName=fetchPlaylist" +
                            "&variables=${java.net.URLEncoder.encode(varsJson, "UTF-8")}" +
                            "&extensions=${java.net.URLEncoder.encode(extJson, "UTF-8")}"
                        val pfReq = Request.Builder()
                            .url(pfUrl)
                            .header("Authorization", "Bearer $token")
                            .header("User-Agent", ua)
                            .header("app-platform", "WebPlayer")
                            .build()
                        val pfBody = client.newCall(pfReq).execute().use { res ->
                            if (res.isSuccessful) res.body?.string().orEmpty() else ""
                        }
                        if (pfBody.isBlank()) break
                        val pfJson = JSONObject(pfBody)
                        if (pfJson.has("errors") && !hashRefreshed) {
                            hashRefreshed = true
                            val webHtml = runCatching {
                                client.newCall(
                                    Request.Builder().url(
                                        "https://open.spotify.com/playlist/$plId"
                                    ).header("User-Agent", ua).build()
                                )
                                    .execute().use { it.body?.string().orEmpty() }
                            }.getOrDefault("")
                            val jsUrl = Regex(
                                "https://open\\.spotifycdn\\.com/cdn/build/web-player/web-player\\.[^\"']+\\.js"
                            ).find(webHtml)?.value
                            if (!jsUrl.isNullOrBlank()) {
                                val jsBody = runCatching {
                                    client.newCall(
                                        Request.Builder().url(
                                            jsUrl
                                        ).header("User-Agent", ua).build()
                                    )
                                        .execute().use { it.body?.string().orEmpty() }
                                }.getOrDefault("")
                                val newHash = Regex(
                                    "\"fetchPlaylist\",\"query\",\"([0-9a-f]{64})\""
                                ).find(jsBody)?.groupValues?.get(1)
                                if (!newHash.isNullOrBlank() && newHash != queryHash) {
                                    queryHash = newHash
                                    continue
                                }
                            }
                        }
                        val plV2 = pfJson.optJSONObject("data")?.optJSONObject("playlistV2") ?: break
                        val name = plV2.optString("name").trim()
                        if (name.isNotBlank()) plTitle = name
                        if (plArtwork.isBlank()) {
                            val imgSources = plV2.optJSONObject("images")
                                ?.optJSONArray("items")
                                ?.optJSONObject(0)
                                ?.optJSONArray("sources")
                            val bestImg = imgSources?.optJSONObject(0)?.optString("url")?.trim()
                            if (!bestImg.isNullOrBlank()) plArtwork = bestImg
                        }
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
                                        val aName = artistItems.optJSONObject(
                                            j
                                        )?.optJSONObject(
                                            "profile"
                                        )?.optString("name")?.trim().orEmpty()
                                        if (aName.isNotBlank()) add(aName)
                                    }
                                }
                            }.joinToString(" ")
                            queries.add(tTitle to artists)
                        }
                        offset += items.length()
                    }
                }

                // Fallback to embed __NEXT_DATA__ if pathfinder returned nothing
                if (queries.isEmpty()) {
                    val marker = html.indexOf("__NEXT_DATA__")
                    if (marker < 0) {
                        return@withContext Result.failure(
                            Exception("Playlist Spotify tidak ditemukan / privat")
                        )
                    }
                    val start = html.indexOf('>', marker) + 1
                    val end = html.indexOf("</script>", start)
                    val json = JSONObject(html.substring(start, end))
                    val entity = json.optJSONObject("props")?.optJSONObject("pageProps")
                        ?.optJSONObject("state")?.optJSONObject("data")?.optJSONObject("entity")
                        ?: return@withContext Result.failure(Exception("Data playlist Spotify kosong"))
                    plTitle = entity.optString("name").ifBlank {
                        entity.optString("title")
                    }.ifBlank { "Playlist Spotify" }
                    if (plArtwork.isBlank()) {
                        val coverSources = entity.optJSONObject("coverArt")?.optJSONArray("sources")
                            ?: entity.optJSONObject("visualIdentity")?.optJSONArray("image")
                        val bestCover = coverSources?.optJSONObject(0)?.optString("url")?.trim()
                        if (!bestCover.isNullOrBlank()) plArtwork = bestCover
                    }
                    val trackList = entity.optJSONArray("trackList") ?: JSONArray()
                    for (i in 0 until trackList.length()) {
                        val item = trackList.optJSONObject(i) ?: continue
                        val tTitle = item.optString("title").trim()
                        val tArtist = item.optString("subtitle").replace('\u00A0', ' ').trim()
                        if (tTitle.isNotBlank()) queries.add(tTitle to tArtist)
                    }
                }

                val resolved = resolveQueriesToTracks(queries, hl, gl)
                return@withContext if (resolved.isEmpty()) {
                    Result.failure(Exception("Tidak ada lagu Spotify yang cocok ditemukan"))
                } else {
                    val finalArt = plArtwork.ifBlank { resolved.firstOrNull()?.artworkUrl.orEmpty() }
                    Result.success(ImportedPlaylist(plTitle, finalArt, resolved))
                }
            }

            val deezerMatch = Regex("deezer\\.com/(?:[a-z-]+/)?playlist/(\\d+)").find(url)
            if (deezerMatch != null) {
                val dzId = deezerMatch.groupValues[1]
                val dzObj = getJsonObject("https://api.deezer.com/playlist/$dzId")
                    ?: return@withContext Result.failure(Exception("Playlist Deezer tidak ditemukan"))
                val plTitle = dzObj.optString("title").trim().ifBlank { "Playlist Deezer" }
                val plArtwork = dzObj.optString(
                    "picture_big"
                ).ifBlank { dzObj.optString("picture_medium") }
                val arr = dzObj.optJSONObject("tracks")?.optJSONArray("data") ?: JSONArray()
                val queries = (0 until arr.length()).mapNotNull { i ->
                    val item = arr.optJSONObject(i) ?: return@mapNotNull null
                    val tTitle = item.optString("title").trim()
                    val tArtist = item.optJSONObject(
                        "artist"
                    )?.optString("name")?.trim().orEmpty()
                    if (tTitle.isBlank()) null else tTitle to tArtist
                }
                val resolved = resolveQueriesToTracks(queries, hl, gl)
                return@withContext if (resolved.isEmpty()) {
                    Result.failure(Exception("Tidak ada lagu Deezer yang cocok ditemukan"))
                } else {
                    Result.success(
                        ImportedPlaylist(
                            plTitle,
                            plArtwork.ifBlank {
                                resolved.first().artworkUrl
                            },
                            resolved
                        )
                    )
                }
            }

            val appleMatch = Regex(
                "music\\.apple\\.com/[^/]+/playlist/[^/]+/(pl\\.[A-Za-z0-9-]+)"
            ).find(url)
            if (appleMatch != null) {
                val ua = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                val html = client.newCall(
                    Request.Builder().url(url).header("User-Agent", ua).build()
                ).execute().use { res ->
                    if (!res.isSuccessful) {
                        return@withContext Result.failure(
                            Exception("Apple Music HTTP ${res.code}")
                        )
                    }
                    res.body?.string().orEmpty()
                }
                val plTitle = Regex(
                    "<meta\\s+property=[\"']og:title[\"']\\s+content=[\"']([^\"']+)[\"']"
                )
                    .find(
                        html
                    )?.groupValues?.get(1)?.substringBefore(" - ")?.trim().orEmpty().ifBlank {
                        "Apple Music Playlist"
                    }
                val plArtwork = Regex(
                    "<meta\\s+property=[\"']og:image[\"']\\s+content=[\"']([^\"']+)[\"']"
                )
                    .find(html)?.groupValues?.get(1)?.trim().orEmpty()
                val queries = Regex(
                    "\"name\"\\s*:\\s*\"([^\"]+)\"[^}]*?\"byArtist\"[^}]*?\"name\"\\s*:\\s*\"([^\"]+)\""
                )
                    .findAll(html)
                    .map { it.groupValues[1].trim() to it.groupValues[2].trim() }
                    .filter { it.first.isNotBlank() }
                    .distinct()
                    .take(120)
                    .toList()
                val resolved = resolveQueriesToTracks(queries, hl, gl)
                return@withContext if (resolved.isEmpty()) {
                    Result.failure(Exception("Tidak ada lagu Apple Music yang dapat dibaca"))
                } else {
                    Result.success(
                        ImportedPlaylist(
                            plTitle,
                            plArtwork.ifBlank {
                                resolved.first().artworkUrl
                            },
                            resolved
                        )
                    )
                }
            }

            val ytMatch = Regex("[?&]list=([A-Za-z0-9_-]+)").find(url)
            if (ytMatch != null) {
                val rawList = ytMatch.groupValues[1]
                val browseId = if (rawList.startsWith("VL")) rawList else "VL$rawList"
                val imported = fetchPlaylistWithArtwork(browseId, hl, gl)
                return@withContext if (imported.tracks.isEmpty()) {
                    Result.failure(Exception("Playlist YouTube kosong atau privat"))
                } else {
                    Result.success(imported)
                }
            }

            Result.failure(
                Exception(
                    "Tempel link playlist YouTube Music, Spotify, Deezer, atau Apple Music"
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception("Gagal impor: ${e.message ?: "Error"}"))
        }
    }

    suspend fun resolveQueriesToTracks(
        queries: List<Pair<String, String>>,
        hl: String = "id",
        gl: String = "ID"
    ): List<Track> {
        if (queries.isEmpty()) return emptyList()
        val sem = Semaphore(8)
        return coroutineScope {
            queries.map { (tTitle, tArtist) ->
                async {
                    sem.withPermit {
                        runCatching {
                            searchTracks(
                                "$tTitle $tArtist".trim(),
                                hl,
                                gl
                            ).firstOrNull()
                        }.getOrNull()
                    }
                }
            }.awaitAll().filterNotNull().distinctBy { it.id }
        }
    }

    private fun parseBrowseShelves(browseId: String, hl: String, gl: String): List<Shelf> {
        val payload = JSONObject().apply {
            put("browseId", browseId)
            put("context", webRemixContext(hl, gl))
        }
        val root = postJson("$API/browse?prettyPrint=false", payload)
        val sections = root.optJSONObject("contents")
            ?.optJSONObject("singleColumnBrowseResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")?.optJSONArray("contents")
            ?: JSONArray()
        val shelves = mutableListOf<Shelf>()
        for (i in 0 until sections.length()) {
            val shelf = sections.optJSONObject(i)?.optJSONObject("musicCarouselShelfRenderer") ?: continue
            val title = extractRunsText(
                shelf.optJSONObject("header")
                    ?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
                    ?.optJSONObject("title")
            ) ?: continue
            val items = shelf.optJSONArray("contents") ?: continue
            val tracks = mutableListOf<Track>()
            collectTracksRecursive(items, tracks, limit = 30)
            if (tracks.size < 2) continue
            val isList = items.optJSONObject(0)?.has("musicResponsiveListItemRenderer") == true
            shelves.add(Shelf(title, tracks.distinctBy { it.id }, isList))
        }
        return shelves
    }

    suspend fun fetchArtistPhotoUrl(
        artistName: String,
        hl: String = "en",
        gl: String = "ID"
    ): String? = withContext(Dispatchers.IO) {
        val clean = artistName.trim()
        if (clean.isEmpty()) return@withContext null

        val ytmUrl = runCatching {
            val payload = JSONObject().apply {
                put("query", clean)
                put("params", "EgWKAQIgAWoKEAMQBBAJEAoQBQ==")
                put("context", webRemixContext(hl, gl))
            }
            val root = postJson("$API/search?prettyPrint=false", payload)
            var found: String? = null
            fun walk(node: Any?) {
                if (found != null || node == null) return
                when (node) {
                    is JSONObject -> {
                        node.optJSONObject("musicResponsiveListItemRenderer")?.let { r ->
                            val thumb = r.optJSONObject("thumbnail")
                                ?.optJSONObject("musicThumbnailRenderer")
                                ?.optJSONObject("thumbnail")
                                ?.optJSONArray("thumbnails")
                                ?.let { arr ->
                                    arr.optJSONObject(
                                        arr.length() - 1
                                    )?.optString("url")
                                }
                                .orEmpty()
                            if (thumb.startsWith("http")) {
                                found = thumb.replace(Regex("=w\\d+-h\\d+.*"), "=w544-h544-l90-rj")
                                return
                            }
                        }
                        val keys = node.keys()
                        while (keys.hasNext() && found == null) walk(node.opt(keys.next()))
                    }
                    is JSONArray -> {
                        for (i in 0 until node.length()) {
                            if (found != null) break
                            walk(node.opt(i))
                        }
                    }
                }
            }
            walk(root)
            found
        }.getOrNull()

        ytmUrl ?: runCatching<String?> {
            val enc = java.net.URLEncoder.encode(clean, "UTF-8")
            val req = okhttp3.Request.Builder()
                .url("https://api.deezer.com/search/artist?q=$enc")
                .header("User-Agent", "Mozilla/5.0")
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val arr = JSONObject(res.body?.string().orEmpty()).optJSONArray("data") ?: return@use null
                arr.optJSONObject(0)?.optString("picture_big")?.takeIf { it.startsWith("http") }
            }
        }.getOrNull()
    }

    suspend fun searchTracks(query: String, hl: String = "id", gl: String = "ID"): List<Track> =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("query", query)
                put("params", "EgWKAQIIAWoKEAMQBBAJEAoQBQ%3D%3D")
                put("context", webRemixContext(hl, gl))
            }
            val root = postJson("$API/search?prettyPrint=false", payload)
            val found = mutableListOf<Track>()
            collectTracksRecursive(root, found, limit = Int.MAX_VALUE)
            found.distinctBy { it.id }
        }

    suspend fun fetchRelatedTracks(
        videoId: String,
        hl: String = "id",
        gl: String = "ID"
    ): List<Track> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("videoId", videoId)
            put("playlistId", "RDAMVM$videoId")
            put("isAudioOnly", true)
            put("context", webRemixContext(hl, gl))
        }
        val root = postJson("$API/next?prettyPrint=false", payload)
        val found = mutableListOf<Track>()
        collectTracksRecursive(root, found, limit = Int.MAX_VALUE)
        found.filter { it.id != videoId && it.browseId.isBlank() }.distinctBy { it.id }
    }

    internal fun cleanTrackTitleForLyrics(raw: String): String =
        raw.replace(Regex("\\s*[\\[(].*?[\\])]"), "")
            .replace(Regex("\\s*\\|.*$"), "")
            .replace(
                Regex(
                    "\\s*-\\s*(?:Official|Lyric|Audio|Music|MV|Video).*$",
                    RegexOption.IGNORE_CASE
                ),
                ""
            )
            .replace(Regex("\\s+(?:feat\\.|ft\\.)\\s+.*$", RegexOption.IGNORE_CASE), "")
            .trim()

    internal fun cleanArtistForLyrics(raw: String): String =
        raw.replace(Regex("\\s*-\\s*Topic$", RegexOption.IGNORE_CASE), "")
            .split(",", "&", "feat.", "ft.", " x ", " X ")
            .firstOrNull()
            ?.trim()
            .orEmpty()

    suspend fun fetchLyrics(title: String, artist: String, durationSec: Int = 0): LyricsData? =
        withContext(Dispatchers.IO) {
            try {
                val cleanTitle = cleanTrackTitleForLyrics(title)
                val cleanArtist = cleanArtistForLyrics(artist)
                if (cleanTitle.isBlank()) return@withContext null

                val encodedTrack = java.net.URLEncoder.encode(cleanTitle, "UTF-8")
                val encodedArtist = java.net.URLEncoder.encode(cleanArtist, "UTF-8")
                val durParam = if (durationSec > 0) "&duration=$durationSec" else ""
                val getUrl = "https://lrclib.net/api/get?track_name=$encodedTrack&artist_name=$encodedArtist$durParam"

                val directObj = getJsonObject(getUrl)?.takeIf { cand ->
                    val candDur = cand.optDouble("duration", 0.0)
                    durationSec <= 0 || candDur <= 0.0 || kotlin.math.abs(candDur - durationSec) <= 25.0
                }

                val obj = directObj ?: run {
                    val searchUrl = if (cleanArtist.isNotBlank()) {
                        "https://lrclib.net/api/search?track_name=$encodedTrack&artist_name=$encodedArtist"
                    } else {
                        "https://lrclib.net/api/search?q=$encodedTrack"
                    }
                    val arr = getJsonArray(searchUrl)
                        ?: getJsonArray("https://lrclib.net/api/search?q=${java.net.URLEncoder.encode("$cleanTitle $cleanArtist".trim(), "UTF-8")}")
                    pickBestLyricsCandidate(arr, cleanTitle, cleanArtist, durationSec)
                }

                if (obj != null) {
                    val synced = obj.optString("syncedLyrics")
                    if (synced.isNotBlank()) {
                        val parsed = parseLrc(synced)
                        if (parsed.isNotEmpty()) {
                            return@withContext LyricsData(synced = true, lines = parsed)
                        }
                    }
                    val plain = obj.optString("plainLyrics")
                    if (plain.isNotBlank()) {
                        val lines = plain.lines().map { it.trim() }.filter { it.isNotEmpty() }
                            .map { LyricLine(0L, it) }
                        if (lines.isNotEmpty()) {
                            return@withContext LyricsData(synced = false, lines = lines)
                        }
                    }
                }
                fetchLyricsPlusFallback(cleanTitle, cleanArtist, durationSec)
                    ?: fetchKugouLyricsFallback(cleanTitle, cleanArtist, durationSec)
            } catch (_: Exception) {
                null
            }
        }

    private fun fetchLyricsPlusFallback(
        title: String,
        artist: String,
        durationSec: Int
    ): LyricsData? = runCatching {
        val t = java.net.URLEncoder.encode(title, "UTF-8")
        val a = java.net.URLEncoder.encode(artist, "UTF-8")
        val dur = if (durationSec > 0) "&duration=$durationSec" else ""
        val obj = getJsonObject("https://lyricsplus.binimum.org/v2/lyrics/get?title=$t&artist=$a$dur")
            ?: return@runCatching null
        val lyricsArr = obj.optJSONArray("lyrics") ?: return@runCatching null
        val out = mutableListOf<LyricLine>()
        for (i in 0 until lyricsArr.length()) {
            val item = lyricsArr.optJSONObject(i) ?: continue
            val timeMs = item.optLong("time", -1L)
            val text = item.optString("text").trim()
            if (text.isNotEmpty() && timeMs >= 0L) {
                val syllabus = item.optJSONArray("syllabus")
                val words = if (syllabus != null && syllabus.length() > 0) {
                    (0 until syllabus.length()).mapNotNull { j ->
                        val s = syllabus.optJSONObject(j) ?: return@mapNotNull null
                        val wt = s.optString("text").trim()
                        val wTime = s.optLong("time", -1L)
                        if (wt.isNotEmpty() && wTime >= 0L) {
                            com.swara.nativeapp.model.LyricWord(
                                wTime,
                                wt
                            )
                        } else {
                            null
                        }
                    }
                } else {
                    emptyList()
                }
                out.add(LyricLine(timeMs, text, words = words))
            }
        }
        if (out.isNotEmpty()) {
            LyricsData(
                synced = true,
                lines = out.sortedBy { it.startMs }
            )
        } else {
            null
        }
    }.getOrNull()

    private fun fetchKugouLyricsFallback(
        title: String,
        artist: String,
        durationSec: Int
    ): LyricsData? = runCatching {
        val kw = java.net.URLEncoder.encode("$title $artist".trim(), "UTF-8")
        val durMs = (durationSec.coerceAtLeast(1) * 1000)
        val searchObj = getJsonObject(
            "https://lyrics.kugou.com/search?ver=1&man=yes&client=pc&keyword=$kw&duration=$durMs"
        ) ?: return@runCatching null
        val first = searchObj.optJSONArray("candidates")?.optJSONObject(0) ?: return@runCatching null
        val id = first.optString("id")
        val key = first.optString("accesskey")
        if (id.isBlank() || key.isBlank()) return@runCatching null
        val dlObj = getJsonObject(
            "https://lyrics.kugou.com/download?ver=1&client=pc&id=$id&accesskey=$key&fmt=lrc"
        ) ?: return@runCatching null
        val contentB64 = dlObj.optString("content").trim()
        if (contentB64.isBlank()) return@runCatching null
        val decoded = String(java.util.Base64.getDecoder().decode(contentB64), Charsets.UTF_8)
        val parsed = parseLrc(decoded)
        if (parsed.isNotEmpty()) LyricsData(synced = true, lines = parsed) else null
    }.getOrNull()

    private fun pickBestLyricsCandidate(
        arr: JSONArray?,
        cleanTitle: String,
        cleanArtist: String,
        durationSec: Int
    ): JSONObject? {
        if (arr == null || arr.length() == 0) return null
        var bestObj: JSONObject? = null
        var bestScore = Int.MIN_VALUE
        for (i in 0 until arr.length()) {
            val cand = arr.optJSONObject(i) ?: continue
            val hasLyrics = cand.optString("syncedLyrics").isNotBlank() || cand.optString("plainLyrics").isNotBlank()
            if (!hasLyrics) continue

            val cTitle = cand.optString("trackName").trim()
            val cArtist = cand.optString("artistName").trim()
            val cDur = cand.optDouble("duration", 0.0)

            // Reject tracks whose duration is way off (> 45s difference) when duration is known
            if (durationSec > 0 && cDur > 0.0 && kotlin.math.abs(cDur - durationSec) > 45.0) continue

            var score = 0
            if (cTitle.equals(cleanTitle, ignoreCase = true)) {
                score += 50
            } else if (cTitle.contains(cleanTitle, ignoreCase = true) || cleanTitle.contains(cTitle, ignoreCase = true)) score += 25

            if (cleanArtist.isNotBlank()) {
                if (cArtist.equals(cleanArtist, ignoreCase = true)) {
                    score += 50
                } else if (cArtist.contains(cleanArtist, ignoreCase = true) || cleanArtist.contains(cArtist, ignoreCase = true)) {
                    score += 30
                } else {
                    score -= 40 // Wrong artist penalty
                }
            }

            if (durationSec > 0 && cDur > 0.0) {
                val diff = kotlin.math.abs(cDur - durationSec)
                score += when {
                    diff <= 5.0 -> 30
                    diff <= 15.0 -> 15
                    else -> -10
                }
            }
            if (cand.optString("syncedLyrics").isNotBlank()) score += 10

            if (score > bestScore) {
                bestScore = score
                bestObj = cand
            }
        }
        return if (bestScore >= 20) bestObj else null
    }

    private fun getJsonObject(url: String): JSONObject? {
        val req = Request.Builder().url(url).header("User-Agent", "SwaraNative/1.0").build()
        return client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@use null
            val raw = res.body?.string().orEmpty()
            if (raw.isBlank()) null else JSONObject(raw)
        }
    }

    private fun getJsonArray(url: String): JSONArray? {
        val req = Request.Builder().url(url).header("User-Agent", "SwaraNative/1.0").build()
        return client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@use null
            val raw = res.body?.string().orEmpty()
            if (raw.isBlank()) null else JSONArray(raw)
        }
    }

    internal fun parseLrc(lrc: String): List<LyricLine> {
        val lineRegex = Regex("^\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?](.*)$")
        val wordRegex = Regex("<(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?>([^<]*)")
        val out = mutableListOf<LyricLine>()
        for (rawLine in lrc.lines()) {
            val m = lineRegex.matchEntire(rawLine.trim()) ?: continue
            val lineMs = parseLrcTimestamp(m.groupValues[1], m.groupValues[2], m.groupValues[3])
            val body = m.groupValues[4].trim()
            if (body.isEmpty()) continue
            val wordMatches = wordRegex.findAll(body).toList()
            val words = wordMatches.mapNotNull { wm ->
                val wText = wm.groupValues[4].trim()
                if (wText.isEmpty()) {
                    null
                } else {
                    com.swara.nativeapp.model.LyricWord(
                        startMs = parseLrcTimestamp(
                            wm.groupValues[1],
                            wm.groupValues[2],
                            wm.groupValues[3]
                        ),
                        text = wText
                    )
                }
            }
            val cleanText = if (words.isNotEmpty()) {
                words.joinToString(" ") { it.text }
            } else {
                body.replace(Regex("<[^>]+>"), "").trim()
            }
            if (cleanText.isNotEmpty()) {
                out.add(LyricLine(startMs = lineMs, text = cleanText, words = words))
            }
        }
        return out.sortedBy { it.startMs }
    }

    private fun parseLrcTimestamp(minStr: String, secStr: String, fracStr: String): Long {
        val min = minStr.toLongOrNull() ?: 0L
        val sec = secStr.toLongOrNull() ?: 0L
        val msPart = when (fracStr.length) {
            1 -> fracStr.toLong() * 100
            2 -> fracStr.toLong() * 10
            3 -> fracStr.toLong()
            else -> 0L
        }
        return (min * 60 + sec) * 1000 + msPart
    }

    suspend fun resolveAudioUrl(
        videoId: String,
        hl: String = "id",
        gl: String = "ID",
        quality: String = "high",
        preferNewPipe: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        val vrError = if (!vrBlocked && !preferNewPipe) {
            try {
                val payload = JSONObject().apply {
                    put("videoId", videoId)
                    put(
                        "context",
                        JSONObject().apply {
                            put(
                                "client",
                                JSONObject().apply {
                                    put("clientName", "ANDROID_VR")
                                    put("clientVersion", "1.60.19")
                                    put("hl", hl)
                                    put("gl", gl)
                                }
                            )
                        }
                    )
                }
                val req = Request.Builder()
                    .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .header("Content-Type", "application/json")
                    .header(
                        "User-Agent",
                        "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"
                    )
                    .build()

                client.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (res.isSuccessful && raw.isNotBlank()) {
                        val json = JSONObject(raw)
                        val formats = json.optJSONObject(
                            "streamingData"
                        )?.optJSONArray("adaptiveFormats")
                        if (formats != null) {
                            data class AudioCandidate(
                                val url: String,
                                val isMp4: Boolean,
                                val bitrate: Int
                            )
                            val candidates = mutableListOf<AudioCandidate>()
                            for (i in 0 until formats.length()) {
                                val f = formats.optJSONObject(i) ?: continue
                                val mime = f.optString("mimeType")
                                val url = f.optString("url")
                                val br = f.optInt("bitrate", 0)
                                if (url.isBlank() || !mime.startsWith("audio/")) continue
                                candidates.add(AudioCandidate(url, mime.contains("audio/mp4"), br))
                            }
                            val chosen = when (quality) {
                                "low" -> candidates.minByOrNull { it.bitrate }
                                "medium" -> candidates.minByOrNull {
                                    kotlin.math.abs(
                                        it.bitrate - 128_000
                                    )
                                }
                                else -> candidates.maxByOrNull { it.bitrate }
                            }
                            if (chosen != null) return@withContext Result.success(chosen.url)
                        }
                        val status = json.optJSONObject(
                            "playabilityStatus"
                        )?.optString("status").orEmpty()
                        val reason = json.optJSONObject(
                            "playabilityStatus"
                        )?.optString("reason").orEmpty()
                        if (status == "LOGIN_REQUIRED") vrBlocked = true
                        reason.ifBlank { "Stream tidak tersedia ($status)" }
                    } else {
                        "HTTP ${res.code} dari YouTube"
                    }
                }
            } catch (e: Exception) {
                e.message ?: "Timeout/jaringan"
            }
        } else {
            "VR skipped"
        }

        // Secondary client rotation: IOS client context
        if (!preferNewPipe) {
            runCatching {
                val iosPayload = JSONObject().apply {
                    put("videoId", videoId)
                    put(
                        "context",
                        JSONObject().apply {
                            put(
                                "client",
                                JSONObject().apply {
                                    put("clientName", "IOS")
                                    put("clientVersion", "19.29.1")
                                    put("deviceModel", "iPhone16,2")
                                    put("hl", hl)
                                    put("gl", gl)
                                }
                            )
                        }
                    )
                }
                val iosReq = Request.Builder()
                    .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
                    .post(iosPayload.toString().toRequestBody(jsonMediaType))
                    .header("Content-Type", "application/json")
                    .header(
                        "User-Agent",
                        "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X;)"
                    )
                    .build()
                client.newCall(iosReq).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (res.isSuccessful && raw.isNotBlank()) {
                        val json = JSONObject(raw)
                        val formats = json.optJSONObject(
                            "streamingData"
                        )?.optJSONArray("adaptiveFormats")
                        if (formats != null) {
                            data class IosAudio(
                                val url: String,
                                val isMp4: Boolean,
                                val bitrate: Int
                            )
                            val candidates = mutableListOf<IosAudio>()
                            for (i in 0 until formats.length()) {
                                val f = formats.optJSONObject(i) ?: continue
                                val mime = f.optString("mimeType")
                                val url = f.optString("url")
                                val br = f.optInt("bitrate", 0)
                                if (url.isBlank() || !mime.startsWith("audio/")) continue
                                candidates.add(IosAudio(url, mime.contains("audio/mp4"), br))
                            }
                            val chosen = when (quality) {
                                "low" -> candidates.minByOrNull { it.bitrate }
                                "medium" -> candidates.minByOrNull {
                                    kotlin.math.abs(
                                        it.bitrate - 128_000
                                    )
                                }
                                else -> candidates.maxByOrNull { it.bitrate }
                            }
                            if (chosen != null) return@withContext Result.success(chosen.url)
                        }
                    }
                }
            }
        }

        // Fallback to NewPipeExtractor (local signature/stream extraction, zero login/cookie)
        try {
            initNewPipeIfNeeded()
            val extractor = ServiceList.YouTube.getStreamExtractor(
                "https://www.youtube.com/watch?v=$videoId"
            )
            extractor.fetchPage()
            val audioStreams = extractor.audioStreams.filter { !it.content.isNullOrBlank() }
            val best = when (quality) {
                "low" -> audioStreams.minByOrNull { it.averageBitrate }
                "medium" -> audioStreams.minByOrNull {
                    kotlin.math.abs(
                        it.averageBitrate - 128
                    )
                }
                else -> audioStreams.maxByOrNull { it.averageBitrate }
            }
            if (best != null && !best.content.isNullOrBlank()) {
                return@withContext Result.success(best.content)
            }
        } catch (e: Exception) {
            return@withContext Result.failure(
                Exception("Gagal memuat audio: ${e.message ?: vrError}")
            )
        }

        Result.failure(Exception("Audio tidak tersedia: $vrError"))
    }

    suspend fun resolveVideoUrl(
        videoId: String,
        maxHeight: Int = 720,
        hl: String = "id",
        gl: String = "ID"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            initNewPipeIfNeeded()
            val extractor = ServiceList.YouTube.getStreamExtractor(
                "https://www.youtube.com/watch?v=$videoId"
            )
            extractor.fetchPage()
            val muxed = extractor.videoStreams.filter { !it.isVideoOnly && !it.content.isNullOrBlank() }
            val chosen = muxed.filter { it.height <= maxHeight }.maxByOrNull { it.height }
                ?: muxed.minByOrNull { it.height }
            if (chosen != null && !chosen.content.isNullOrBlank()) {
                return@withContext Result.success(chosen.content)
            }
        } catch (_: Exception) {
        }
        resolveAudioUrl(videoId, hl = hl, gl = gl)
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
        val reqBuilder = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .header("Content-Type", "application/json")
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
        client.newCall(reqBuilder.build()).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            return if (raw.isBlank()) JSONObject() else JSONObject(raw)
        }
    }

    private fun collectTracksRecursive(node: Any?, out: MutableList<Track>, limit: Int) {
        if (out.size >= limit || node == null) return
        when (node) {
            is JSONObject -> {
                val renderer = node.optJSONObject("musicResponsiveListItemRenderer")
                    ?: node.optJSONObject("musicTwoRowItemRenderer")
                    ?: node.optJSONObject("playlistPanelVideoRenderer")
                    ?: node.optJSONObject("playlistVideoRenderer")
                if (renderer != null) {
                    parseTrackFromRenderer(renderer)?.let { out.add(it) }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < limit) {
                    val k = keys.next()
                    collectTracksRecursive(node.opt(k), out, limit)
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

    private fun parseTrackFromRenderer(r: JSONObject): Track? {
        val videoId = r.optString("videoId").takeIf { it.isNotBlank() }
            ?: r.optJSONObject("playlistItemData")?.optString("videoId")?.takeIf { it.isNotBlank() }
            ?: r.optJSONObject("navigationEndpoint")
                ?.optJSONObject("watchEndpoint")
                ?.optString("videoId")
                ?.takeIf { it.isNotBlank() }
            ?: r.optJSONObject("overlay")
                ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("musicPlayButtonRenderer")
                ?.optJSONObject("playNavigationEndpoint")
                ?.optJSONObject("watchEndpoint")
                ?.optString("videoId")
                ?.takeIf { it.isNotBlank() }
            ?: ""

        val browseId = if (videoId.isBlank()) {
            r.optJSONObject("navigationEndpoint")
                ?.optJSONObject("browseEndpoint")
                ?.optString("browseId")
                ?.takeIf { it.startsWith("VL") || it.startsWith("MPRE") || it.startsWith("UC") }
                ?: ""
        } else {
            ""
        }

        if (videoId.isBlank() && browseId.isBlank()) return null

        val title = extractRunsText(r.optJSONObject("title"))
            ?: r.optJSONObject("title")?.optString("simpleText")?.takeIf { it.isNotBlank() }
            ?: extractFlexColumnText(r, 0)
            ?: return null

        val artist = extractRunsText(r.optJSONObject("subtitle"))
            ?: extractRunsText(r.optJSONObject("shortBylineText"))
            ?: extractRunsText(r.optJSONObject("longBylineText"))
            ?: extractFlexColumnText(r, 1)
            ?: "YouTube Music"

        val thumbs = r.optJSONObject("thumbnail")
            ?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
            ?: r.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")
            ?: r.optJSONObject("thumbnailRenderer")
                ?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")
                ?.optJSONArray("thumbnails")

        val rawArtwork = thumbs?.optJSONObject(thumbs.length() - 1)?.optString("url")
            ?.takeIf { it.isNotBlank() }
            ?: if (videoId.isNotBlank()) "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" else ""

        val artworkUrl = upgradeThumbnailQuality(rawArtwork)

        if (artworkUrl.isBlank()) return null

        return Track(
            id = if (videoId.isNotBlank()) videoId else "browse:$browseId",
            title = title,
            artist = artist.substringBefore(" • ").trim(),
            artworkUrl = artworkUrl,
            browseId = browseId
        )
    }

    private fun upgradeThumbnailQuality(url: String): String {
        if (url.isBlank()) return url
        return url
            .replace(Regex("=w\\d+-h\\d+[^&\\s]*"), "=w544-h544-l90-rj")
            .replace(Regex("=s\\d+[^&\\s]*"), "=s544-c-k-c0x00ffffff-no-rj")
    }

    private fun extractRunsText(obj: JSONObject?): String? {
        val runs = obj?.optJSONArray("runs") ?: return null
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
        }
        return sb.toString().trim().takeIf { it.isNotBlank() }
    }

    private fun extractFlexColumnText(r: JSONObject, index: Int): String? {
        val cols = r.optJSONArray("flexColumns") ?: return null
        val col = cols.optJSONObject(index)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
        return extractRunsText(col)
    }
}
