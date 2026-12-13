package com.swara.desktop

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class ListenTogetherSync(
    private val scope: CoroutineScope,
    private val onStatus: (code: String?, isHost: Boolean, peerCount: Int, status: String?) -> Unit,
    private val onPeerJoined: () -> Unit,
    private val onRemoteTrack: (track: DesktopTrack, posMs: Long, playing: Boolean) -> Unit,
) {
    private val sseClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private val postClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private var job: Job? = null
    private var activeCode: String? = null
    private var isHost: Boolean = false

    fun createRoom() {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rng = SecureRandom()
        val code = buildString(10) { repeat(10) { append(alphabet[rng.nextInt(alphabet.length)]) } }
        job?.cancel()
        activeCode = code
        isHost = true
        onStatus(code, true, 0, "Host aktif • Kode: $code • 0 bergabung")

        job = scope.launch(Dispatchers.IO) {
            val peers = ConcurrentHashMap<String, Long>()
            while (currentCoroutineContext()[Job]?.isActive == true) {
                runCatching {
                    val req = Request.Builder().url("https://ntfy.sh/swara-room-$code/sse").build()
                    sseClient.newCall(req).execute().use { res ->
                        val reader = res.body?.byteStream()?.bufferedReader() ?: return@use
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (!line.startsWith("data:")) continue
                            val outer = runCatching { JSONObject(line.removePrefix("data:").trim()) }.getOrNull() ?: continue
                            val msg = outer.optString("message")
                            if (!msg.startsWith("{")) continue
                            val obj = runCatching { JSONObject(msg) }.getOrNull() ?: continue
                            val ev = obj.optString("ev")
                            val peer = obj.optString("peer")
                            if ((ev == "join" || ev == "ping") && peer.isNotBlank()) {
                                val now = System.currentTimeMillis()
                                peers[peer] = now
                                peers.entries.removeIf { now - it.value > 50_000L }
                                onStatus(code, true, peers.size, "Host aktif • Kode: $code • ${peers.size} bergabung")
                                if (ev == "join") onPeerJoined()
                            } else if (ev == "leave" && peer.isNotBlank()) {
                                peers.remove(peer)
                                onStatus(code, true, peers.size, "Host aktif • Kode: $code • ${peers.size} bergabung")
                            }
                        }
                    }
                }
                delay(1500L)
            }
        }
    }

    fun joinRoom(rawCode: String) {
        val code = rawCode.trim().uppercase()
        if (code.length < 4 || !code.all { it.isLetterOrDigit() }) return
        job?.cancel()
        activeCode = code
        isHost = false
        val peerId = "p_${System.currentTimeMillis()}_${(100..999).random()}"
        onStatus(code, false, 0, "Menghubungkan ke ruang $code...")

        job = scope.launch(Dispatchers.IO) {
            val heartbeat = launch {
                sendPeerEvent(code, "join", peerId)
                while (true) {
                    delay(20_000L)
                    sendPeerEvent(code, "ping", peerId)
                }
            }
            try {
                while (currentCoroutineContext()[Job]?.isActive == true) {
                    runCatching {
                        val req = Request.Builder().url("https://ntfy.sh/swara-room-$code/sse").build()
                        sseClient.newCall(req).execute().use { res ->
                            val reader = res.body?.byteStream()?.bufferedReader() ?: return@use
                            onStatus(code, false, 0, "Terhubung ke ruang $code")
                            while (true) {
                                val line = reader.readLine() ?: break
                                if (!line.startsWith("data:")) continue
                                val outer = runCatching { JSONObject(line.removePrefix("data:").trim()) }.getOrNull() ?: continue
                                val msg = outer.optString("message")
                                if (!msg.startsWith("{")) continue
                                val obj = runCatching { JSONObject(msg) }.getOrNull() ?: continue
                                val vid = obj.optString("id")
                                if (vid.length != 11) continue
                                val track = DesktopTrack(
                                    id = vid,
                                    title = obj.optString("t").ifBlank { "Unknown" },
                                    artist = obj.optString("a").ifBlank { "Unknown Artist" },
                                    artworkUrl = obj.optString("img").ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" },
                                )
                                val pos = obj.optLong("pos", 0L).coerceAtLeast(0L)
                                val playing = obj.optBoolean("play", true)
                                onRemoteTrack(track, pos, playing)
                            }
                        }
                    }
                    delay(1500L)
                }
            } finally {
                heartbeat.cancel()
                sendPeerEvent(code, "leave", peerId)
            }
        }
    }

    fun leaveRoom() {
        job?.cancel()
        activeCode = null
        isHost = false
        onStatus(null, false, 0, null)
    }

    fun broadcastState(track: DesktopTrack?, posMs: Long, playing: Boolean) {
        val code = activeCode ?: return
        if (!isHost || track == null) return
        scope.launch(Dispatchers.IO) {
            val payload = JSONObject()
                .put("id", track.id)
                .put("t", track.title)
                .put("a", track.artist)
                .put("img", track.artworkUrl)
                .put("pos", posMs)
                .put("play", playing)
                .toString()
            val req = Request.Builder()
                .url("https://ntfy.sh/swara-room-$code")
                .post(payload.toRequestBody(null))
                .build()
            runCatching { postClient.newCall(req).execute().close() }
        }
    }

    private fun sendPeerEvent(code: String, ev: String, peerId: String) {
        val payload = JSONObject().put("ev", ev).put("peer", peerId).toString()
        val req = Request.Builder()
            .url("https://ntfy.sh/swara-room-$code")
            .post(payload.toRequestBody(null))
            .build()
        runCatching { postClient.newCall(req).execute().close() }
    }

    companion object {
        fun localLanIp(): String {
            val routed = runCatching {
                java.net.DatagramSocket().use { s ->
                    s.connect(java.net.InetAddress.getByName("8.8.8.8"), 80)
                    s.localAddress?.hostAddress?.takeIf { !it.startsWith("127.") }
                }
            }.getOrNull()
            if (!routed.isNullOrBlank()) return routed
            return runCatching {
                val all = NetworkInterface.getNetworkInterfaces().toList()
                    .filter { it.isUp && !it.isLoopback }
                    .flatMap { it.inetAddresses.toList() }
                    .filter { !it.isLoopbackAddress && !it.isLinkLocalAddress && it is Inet4Address }
                    .map { it.hostAddress }
                all.firstOrNull { it.startsWith("192.168.") }
                    ?: all.firstOrNull { it.startsWith("10.") }
                    ?: all.firstOrNull()
            }.getOrNull() ?: "127.0.0.1"
        }
    }
}
