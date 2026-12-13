package com.swara.desktop

import com.swara.core.domain.ScrobbleEntry
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import com.github.kwhat.jnativehook.GlobalScreen
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent
import com.github.kwhat.jnativehook.keyboard.NativeKeyListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.net.InetAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.SecureRandom
import java.util.Base64
import java.util.logging.Level
import java.util.logging.Logger
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Global OS media-key listener using JNativeHook so Play/Pause/Next/Prev work when unfocused or minimized to tray.
 */
class SwaraGlobalHotkeys(
    private val onPlayPause: () -> Unit,
    private val onNext: () -> Unit,
    private val onPrev: () -> Unit,
) : NativeKeyListener {
    private var registered = false

    fun register() {
        if (registered) return
        runCatching {
            Logger.getLogger(GlobalScreen::class.java.getPackage().name).apply {
                level = Level.OFF
                useParentHandlers = false
            }
            GlobalScreen.registerNativeHook()
            GlobalScreen.addNativeKeyListener(this)
            registered = true
        }
    }

    fun unregister() {
        if (!registered) return
        runCatching {
            GlobalScreen.removeNativeKeyListener(this)
            GlobalScreen.unregisterNativeHook()
            registered = false
        }
    }

    override fun nativeKeyPressed(e: NativeKeyEvent) {
        when (e.keyCode) {
            NativeKeyEvent.VC_MEDIA_PLAY -> onPlayPause()
            NativeKeyEvent.VC_MEDIA_NEXT -> onNext()
            NativeKeyEvent.VC_MEDIA_PREVIOUS -> onPrev()
        }
    }

    override fun nativeKeyReleased(e: NativeKeyEvent) {}
    override fun nativeKeyTyped(e: NativeKeyEvent) {}
}

/**
 * Pure-Kotlin Discord Rich Presence IPC client (Windows named pipe \\.\pipe\discord-ipc-0).
 */
class SwaraDiscordRpc(private val clientId: String = "1220000000000000000") {
    private var pipe: RandomAccessFile? = null
    private var connected = false
    private val pid = ProcessHandle.current().pid().toInt()

    @Synchronized
    fun updatePresence(track: DesktopTrack?, isPlaying: Boolean, posMs: Long, durationMs: Long, statusFormat: String = "song") {
        if (track == null) {
            clearPresence()
            return
        }
        runCatching {
            if (!connected) connect()
            val p = pipe ?: return@runCatching
            val nowSec = System.currentTimeMillis() / 1000L
            val startSec = nowSec - (posMs / 1000L)
            val endSec = if (durationMs > 0L) startSec + (durationMs / 1000L) else 0L

            val activity = JSONObject().apply {
                put("type", 2) // Listening
                when (statusFormat) {
                    "artist" -> {
                        put("details", track.artist.take(120))
                        put("state", track.title.take(120))
                    }
                    "name" -> {
                        put("details", "Swara Desktop")
                        put("state", "${track.title} — ${track.artist}".take(120))
                    }
                    else -> {
                        put("details", track.title.take(120))
                        put("state", "by ${track.artist}".take(120))
                    }
                }
                if (isPlaying && endSec > startSec) {
                    put("timestamps", JSONObject().put("start", startSec).put("end", endSec))
                }
                if (track.artworkUrl.startsWith("http")) {
                    put("assets", JSONObject().put("large_image", track.artworkUrl).put("large_text", "Swara Desktop"))
                }
            }
            val payload = JSONObject()
                .put("cmd", "SET_ACTIVITY")
                .put("args", JSONObject().put("pid", pid).put("activity", activity))
                .put("nonce", System.nanoTime().toString())
            writeFrame(p, 1, payload.toString())
        }.onFailure {
            close()
        }
    }

    @Synchronized
    fun clearPresence() {
        runCatching {
            val p = pipe ?: return
            val payload = JSONObject()
                .put("cmd", "SET_ACTIVITY")
                .put("args", JSONObject().put("pid", pid).put("activity", JSONObject.NULL))
                .put("nonce", System.nanoTime().toString())
            writeFrame(p, 1, payload.toString())
        }
    }

    private fun connect() {
        for (i in 0..4) {
            val path = "\\\\.\\pipe\\discord-ipc-$i"
            val f = runCatching { RandomAccessFile(path, "rw") }.getOrNull() ?: continue
            val handshake = JSONObject().put("v", 1).put("client_id", clientId).toString()
            writeFrame(f, 0, handshake)
            pipe = f
            connected = true
            return
        }
    }

    private fun writeFrame(p: RandomAccessFile, opcode: Int, json: String) {
        val bytes = json.toByteArray(Charsets.UTF_8)
        val header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(opcode)
            .putInt(bytes.size)
            .array()
        p.write(header)
        p.write(bytes)
    }

    @Synchronized
    fun close() {
        connected = false
        runCatching { pipe?.close() }
        pipe = null
    }
}

/**
 * Encrypted local credential vault (PBKDF2 + AES-GCM) for ListenBrainz token, Last.fm session, and optional cookies.
 */
object SwaraCredentialVault {
    private val vaultFile = File(System.getProperty("user.home"), ".swara_desktop/vault.dat")

    private fun deriveKey(): SecretKeySpec {
        val machineSeed = "${System.getProperty("user.name")}@${runCatching { InetAddress.getLocalHost().hostName }.getOrDefault("swara")}"
        val salt = "swara-desktop-vault-v1".toByteArray()
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(machineSeed.toCharArray(), salt, 65_536, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    fun loadAll(): Map<String, String> = runCatching {
        if (!vaultFile.exists()) return emptyMap()
        val raw = Base64.getDecoder().decode(vaultFile.readText())
        if (raw.size < 13) return emptyMap()
        val iv = raw.copyOfRange(0, 12)
        val cipherText = raw.copyOfRange(12, raw.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(), GCMParameterSpec(128, iv))
        val json = JSONObject(String(cipher.doFinal(cipherText), Charsets.UTF_8))
        buildMap {
            for (k in json.keys()) put(k, json.optString(k, ""))
        }
    }.getOrDefault(emptyMap())

    fun saveEntry(key: String, value: String) {
        runCatching {
            val current = loadAll().toMutableMap()
            if (value.isBlank()) current.remove(key) else current[key] = value
            val jsonBytes = JSONObject(current).toString().toByteArray(Charsets.UTF_8)
            val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, deriveKey(), GCMParameterSpec(128, iv))
            val encrypted = cipher.doFinal(jsonBytes)
            vaultFile.parentFile?.mkdirs()
            vaultFile.writeText(Base64.getEncoder().encodeToString(iv + encrypted))
        }
    }
}

/**
 * ListenBrainz Scrobbler with offline queue persistence.
 */
object SwaraScrobbler {
    private val http = OkHttpClient()
    private val queueFile = File(System.getProperty("user.home"), ".swara_desktop/scrobble_queue.json")

    fun submitListenBrainz(entry: ScrobbleEntry, token: String): Boolean {
        if (token.isBlank()) return false
        val bodyJson = JSONObject().apply {
            put("listen_type", "single")
            put("payload", JSONArray().put(JSONObject().apply {
                put("listened_at", entry.timestampSec)
                put("track_metadata", JSONObject().apply {
                    put("artist_name", entry.artist)
                    put("track_name", entry.title)
                    if (entry.album.isNotBlank()) put("release_name", entry.album)
                })
            }))
        }
        val req = Request.Builder()
            .url("https://api.listenbrainz.org/1/submit-listens")
            .header("Authorization", "Token $token")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()
        val ok = runCatching { http.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
        if (!ok) enqueueOffline(entry)
        return ok
    }

    private fun enqueueOffline(entry: ScrobbleEntry) {
        runCatching {
            val arr = if (queueFile.exists()) JSONArray(queueFile.readText()) else JSONArray()
            arr.put(JSONObject().apply {
                put("title", entry.title)
                put("artist", entry.artist)
                put("album", entry.album)
                put("ts", entry.timestampSec)
            })
            queueFile.parentFile?.mkdirs()
            queueFile.writeText(arr.toString())
        }
    }

    fun flushOffline(token: String): Int {
        if (token.isBlank() || !queueFile.exists()) return 0
        val arr = runCatching { JSONArray(queueFile.readText()) }.getOrNull() ?: return 0
        var sent = 0
        val remaining = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val entry = ScrobbleEntry(o.optString("title"), o.optString("artist"), o.optString("album"), o.optLong("ts"))
            if (submitListenBrainz(entry, token)) sent++ else remaining.put(o)
        }
        queueFile.writeText(remaining.toString())
        return sent
    }

    fun offlineCount(): Int = runCatching {
        if (!queueFile.exists()) 0 else JSONArray(queueFile.readText()).length()
    }.getOrDefault(0)

    fun submitLastFm(
        apiKey: String,
        apiSecret: String,
        sessionKey: String,
        title: String,
        artist: String,
        isNowPlaying: Boolean,
        timestampSec: Long = System.currentTimeMillis() / 1000L,
    ): Boolean {
        val key = apiKey.trim()
        val sec = apiSecret.trim()
        val sk = sessionKey.trim()
        if (key.isBlank() || sec.isBlank() || sk.isBlank() || title.isBlank()) return false
        val params = mutableMapOf(
            "method" to if (isNowPlaying) "track.updateNowPlaying" else "track.scrobble",
            "api_key" to key,
            "sk" to sk,
            "track" to title,
            "artist" to artist.ifBlank { "Unknown Artist" },
        )
        if (!isNowPlaying) params["timestamp"] = timestampSec.toString()
        val raw = params.toSortedMap().entries.joinToString("") { "${it.key}${it.value}" } + sec
        val md5 = java.security.MessageDigest.getInstance("MD5").digest(raw.toByteArray(Charsets.UTF_8))
        val sig = md5.joinToString("") { "%02x".format(it) }
        val form = okhttp3.FormBody.Builder().apply {
            params.forEach { (k, v) -> add(k, v) }
            add("api_sig", sig)
            add("format", "json")
        }.build()
        return runCatching {
            val req = Request.Builder().url("https://ws.audioscrobbler.com/2.0/").post(form).build()
            http.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    fun fetchSponsorSegments(videoId: String): List<Pair<Long, Long>> {
        if (videoId.isBlank() || videoId.startsWith("loc_")) return emptyList()
        val cats = """["sponsor","intro","outro","music_offtopic"]"""
        val url = "https://sponsor.ajay.app/api/skipSegments?videoID=$videoId&categories=${java.net.URLEncoder.encode(cats, "UTF-8")}"
        return runCatching {
            val req = Request.Builder().url(url).build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use emptyList()
                val arr = JSONArray(res.body?.string().orEmpty())
                (0 until arr.length()).mapNotNull { i ->
                    val seg = arr.optJSONObject(i)?.optJSONArray("segment") ?: return@mapNotNull null
                    val s = (seg.optDouble(0, -1.0) * 1000).toLong()
                    val e = (seg.optDouble(1, -1.0) * 1000).toLong()
                    if (s >= 0 && e > s + 500) s to e else null
                }
            }
        }.getOrDefault(emptyList())
    }

    fun translateLines(lines: List<String>, targetLang: String): List<String> {
        if (lines.isEmpty() || targetLang.isBlank()) return lines
        val joined = lines.joinToString("\n")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetLang&dt=t&q=${java.net.URLEncoder.encode(joined, "UTF-8")}"
        return runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use lines
                val arr = JSONArray(res.body?.string().orEmpty()).optJSONArray(0) ?: return@use lines
                val sb = StringBuilder()
                for (i in 0 until arr.length()) {
                    sb.append(arr.optJSONArray(i)?.optString(0).orEmpty())
                }
                val translated = sb.toString().lines()
                if (translated.size == lines.size) translated else lines
            }
        }.getOrDefault(lines)
    }

    fun checkLatestGithubRelease(currentVersion: String = "1.0.0"): String {
        return runCatching {
            val req = Request.Builder()
                .url("https://api.github.com/repos/swaramusic/Swara/releases?per_page=10")
                .header("Accept", "application/vnd.github+json")
                .build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use "Check failed (HTTP ${res.code})"
                val arr = org.json.JSONArray(res.body?.string().orEmpty())
                var tag = ""
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val raw = item.optString("tag_name").trim()
                    if (raw.startsWith("desktop-", ignoreCase = true)) {
                        tag = raw
                        break
                    }
                }
                if (tag.isBlank()) return@use "Swara Desktop $currentVersion — Up to date"
                val cleanTag = tag.removePrefix("desktop-v").removePrefix("desktop-").removePrefix("v")
                if (cleanTag == currentVersion) "Swara Desktop $currentVersion — Up to date" else "New release available: $tag"
            }
        }.getOrElse { "Update check failed: ${it.message}" }
    }

    fun buildM3uPlaylist(tracks: List<DesktopTrack>): String = buildString {
        appendLine("#EXTM3U")
        tracks.forEach { t ->
            appendLine("#EXTINF:-1,${t.artist} - ${t.title}")
            appendLine("https://music.youtube.com/watch?v=${t.id}")
        }
    }
}

/**
 * Hybrid local audio folder scanner (.mp3, .flac, .wav, .ogg, .m4a, .opus).
 */
object SwaraLocalScanner {
    private val supportedExt = setOf("mp3", "flac", "wav", "ogg", "m4a", "opus", "dsf", "dff")

    fun scanFolder(folder: File): List<Pair<DesktopTrack, String>> {
        if (!folder.exists() || !folder.isDirectory) return emptyList()
        val results = mutableListOf<Pair<DesktopTrack, String>>()
        folder.walkTopDown()
            .maxDepth(4)
            .filter { it.isFile && it.extension.lowercase() in supportedExt }
            .take(500)
            .forEach { file ->
                val base = file.nameWithoutExtension
                val parts = base.split(" - ", limit = 2)
                val artist = if (parts.size == 2) parts[0].trim() else (file.parentFile?.name ?: "Local Audio")
                val title = if (parts.size == 2) parts[1].trim() else base
                val id = "loc_${file.absolutePath.hashCode().toUInt()}"
                results += DesktopTrack(id = id, title = title, artist = artist, artworkUrl = "") to file.absolutePath
            }
        return results
    }
}

/**
 * Bidirectional Swara Mobile <-> Desktop Library & Playlist Sync (Direct LAN HTTP server + ntfy.sh relay code).
 */
object SwaraMobileLibrarySync {
    private val http = OkHttpClient()
    private var serverSocket: java.net.ServerSocket? = null

    fun encodeLibraryPayload(liked: List<DesktopTrack>, playlists: List<DesktopPlaylist>): String {
        fun trackArr(list: List<DesktopTrack>) = JSONArray().apply {
            list.forEach { t ->
                put(JSONObject().put("id", t.id).put("title", t.title).put("artist", t.artist).put("artworkUrl", t.artworkUrl))
            }
        }
        return JSONObject().apply {
            put("sender", "desktop")
            put("likedTracks", trackArr(liked))
            put("playlists", JSONArray().apply {
                playlists.forEach { pl ->
                    put(JSONObject().put("id", pl.id).put("name", pl.name).put("tracks", trackArr(pl.tracks)))
                }
            })
        }.toString()
    }

    fun decodeLibraryPayload(raw: String): Pair<List<DesktopTrack>, List<DesktopPlaylist>>? = runCatching {
        val obj = JSONObject(raw)
        fun parseTracks(arr: JSONArray?): List<DesktopTrack> {
            if (arr == null) return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val title = o.optString("title")
                    if (id.isNotBlank() && title.isNotBlank()) {
                        val rawArt = o.optString("artworkUrl", "").trim()
                        val artUrl = if (rawArt.startsWith("http")) rawArt else if (id.length == 11) "https://i.ytimg.com/vi/$id/hqdefault.jpg" else rawArt
                        add(DesktopTrack(id, title, o.optString("artist", "Unknown"), artUrl))
                    }
                }
            }
        }
        val liked = parseTracks(obj.optJSONArray("likedTracks"))
        val plsArr = obj.optJSONArray("playlists") ?: JSONArray()
        val pls = buildList {
            for (i in 0 until plsArr.length()) {
                val p = plsArr.optJSONObject(i) ?: continue
                val id = p.optString("id").ifBlank { "mob_${System.currentTimeMillis()}_$i" }
                val name = p.optString("name").ifBlank { "Mobile Playlist" }
                add(DesktopPlaylist(id, name, parseTracks(p.optJSONArray("tracks"))))
            }
        }
        liked to pls
    }.getOrNull()

    fun pushRelay(code: String, jsonPayload: String): Boolean = runCatching {
        val clean = code.trim().uppercase()
        if (clean.length < 4) return@runCatching false
        val req = Request.Builder()
            .url("https://ntfy.sh/swara-sync-lib-$clean")
            .post(jsonPayload.toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { it.isSuccessful }
    }.getOrDefault(false)

    fun pullRelay(code: String): Pair<List<DesktopTrack>, List<DesktopPlaylist>>? = runCatching {
        val clean = code.trim().uppercase()
        if (clean.length < 4) return@runCatching null
        val req = Request.Builder().url("https://ntfy.sh/swara-sync-lib-$clean/json?poll=1").get().build()
        http.newCall(req).execute().use { res ->
            val lines = res.body?.string()?.lines().orEmpty().reversed()
            for (line in lines) {
                if (line.isBlank()) continue
                val msg = runCatching { JSONObject(line).optString("message") }.getOrNull().orEmpty()
                if ((msg.contains("likedTracks") || msg.contains("playlists")) &&
                    !msg.contains("\"sender\":\"desktop\"")
                ) {
                    decodeLibraryPayload(msg)?.let { return@use it }
                }
            }
            null
        }
    }.getOrNull()

    fun startLanServer(
        port: Int = 48290,
        getPayload: () -> String,
        onReceiveSync: (List<DesktopTrack>, List<DesktopPlaylist>) -> Unit,
    ) {
        if (serverSocket != null) return
        runCatching {
            val srv = java.net.ServerSocket(port)
            serverSocket = srv
            Thread {
                while (!srv.isClosed) {
                    runCatching {
                        srv.accept().use { sock ->
                            val reader = sock.getInputStream().bufferedReader()
                            val firstLine = reader.readLine() ?: return@use
                            var contentLen = 0
                            while (true) {
                                val h = reader.readLine() ?: break
                                if (h.isEmpty()) break
                                if (h.startsWith("Content-Length:", ignoreCase = true)) {
                                    contentLen = h.substringAfter(":").trim().toIntOrNull() ?: 0
                                }
                            }
                            val out = sock.getOutputStream()
                            if (firstLine.startsWith("POST")) {
                                val buf = CharArray(contentLen.coerceIn(0, 2_000_000))
                                var readTotal = 0
                                while (readTotal < buf.size) {
                                    val r = reader.read(buf, readTotal, buf.size - readTotal)
                                    if (r <= 0) break
                                    readTotal += r
                                }
                                val body = String(buf, 0, readTotal)
                                val parsed = decodeLibraryPayload(body)
                                if (parsed != null) onReceiveSync(parsed.first, parsed.second)
                                val okBody = "{\"ok\":true}"
                                val resp = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${okBody.toByteArray().size}\r\nConnection: close\r\n\r\n$okBody"
                                out.write(resp.toByteArray())
                            } else {
                                val json = getPayload()
                                val resp = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${json.toByteArray().size}\r\nConnection: close\r\n\r\n$json"
                                out.write(resp.toByteArray())
                            }
                            out.flush()
                        }
                    }
                }
            }.apply { isDaemon = true }.start()
        }
    }
}
