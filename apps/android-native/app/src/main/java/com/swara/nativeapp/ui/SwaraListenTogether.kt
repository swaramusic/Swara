package com.swara.nativeapp.ui

import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import com.swara.nativeapp.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

/** Listen Together room host/guest SSE sync logic for SwaraViewModel. */
fun SwaraViewModel.createListenRoom() {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val rng = java.security.SecureRandom()
    val code = buildString(10) {
        repeat(10) { append(alphabet[rng.nextInt(alphabet.length)]) }
    }
    listenJob?.cancel()
    com.swara.nativeapp.playback.SwaraPlaybackService.setListenRoomKeepAlive(true)
    _ui.update {
        it.copy(
            listenRoomCode = code,
            listenIsHost = true,
            listenPeerCount = 0,
            listenStatus = "Host aktif • Kode: $code • 0 bergabung"
        )
    }
    val mc = controller
    broadcastRoomState(_ui.value.currentTrack, mc?.currentPosition ?: 0L, mc?.isPlaying ?: false)
    listenJob = viewModelScope.launch(Dispatchers.IO) {
        val peers = java.util.concurrent.ConcurrentHashMap<String, Long>()
        // Periodic host state heartbeat ensures guests never stay stuck on an old track if an SSE event was missed.
        val stateSyncLoop = launch {
            while (true) {
                delay(4_000L)
                val cur = _ui.value.currentTrack ?: continue
                val pos = _progress.value.first
                val playing = _ui.value.isPlaying
                broadcastRoomState(cur, pos, playing)
            }
        }
        try {
            while (currentCoroutineContext()[Job]?.isActive == true) {
                runCatching {
                    val req = okhttp3.Request.Builder().url("https://ntfy.sh/swara-room-$code/sse?since=10s").build()
                    sseClient.newCall(req).execute().use { res ->
                        val reader = res.body?.byteStream()?.bufferedReader() ?: return@use
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (!line.startsWith("data:")) continue
                            val raw = line.removePrefix("data:").trim()
                            val outer = runCatching { org.json.JSONObject(raw) }.getOrNull() ?: continue
                            val msg = outer.optString("message")
                            if (!msg.startsWith("{")) continue
                            val obj = runCatching { org.json.JSONObject(msg) }.getOrNull() ?: continue
                            val ev = obj.optString("ev")
                            val peer = obj.optString("peer")
                            if ((ev == "join" || ev == "ping") && peer.isNotBlank()) {
                                val now = System.currentTimeMillis()
                                peers[peer] = now
                                peers.entries.removeIf { now - it.value > 55_000L }
                                val cnt = peers.size
                                _ui.update {
                                    it.copy(listenPeerCount = cnt, listenStatus = "Host aktif • Kode: $code • $cnt bergabung")
                                }
                                if (ev == "join") {
                                    val cur = _ui.value.currentTrack
                                    broadcastRoomState(cur, _progress.value.first, _ui.value.isPlaying)
                                }
                            } else if (ev == "leave" && peer.isNotBlank()) {
                                peers.remove(peer)
                                val cnt = peers.size
                                _ui.update {
                                    it.copy(listenPeerCount = cnt, listenStatus = "Host aktif • Kode: $code • $cnt bergabung")
                                }
                            }
                        }
                    }
                }
                delay(1500L)
            }
        } finally {
            stateSyncLoop.cancel()
            com.swara.nativeapp.playback.SwaraPlaybackService.setListenRoomKeepAlive(false)
        }
    }
}

fun SwaraViewModel.joinListenRoom(rawCode: String) {
    val code = rawCode.trim().uppercase()
    if (!safeRoomRegex.matches(code)) return
    listenJob?.cancel()
    com.swara.nativeapp.playback.SwaraPlaybackService.setListenRoomKeepAlive(true)
    val peerId = "p_${System.currentTimeMillis()}_${(100..999).random()}"
    _ui.update {
        it.copy(
            listenRoomCode = code,
            listenIsHost = false,
            listenPeerCount = 0,
            listenStatus = "Menghubungkan ke ruang $code..."
        )
    }
    listenJob = viewModelScope.launch(Dispatchers.IO) {
        val heartbeat = launch {
            sendPeerEvent(code, "join", peerId)
            while (true) {
                delay(20_000L)
                sendPeerEvent(code, "ping", peerId)
            }
        }
        var lastEventId = ""
        var lastAppliedTs = 0L
        try {
            while (currentCoroutineContext()[Job]?.isActive == true) {
                try {
                    val sinceParam = if (lastEventId.isNotBlank()) lastEventId else "15s"
                    val req = okhttp3.Request.Builder().url("https://ntfy.sh/swara-room-$code/sse?since=$sinceParam").build()
                    sseClient.newCall(req).execute().use { res ->
                        val reader = res.body?.byteStream()?.bufferedReader() ?: return@use
                        _ui.update { it.copy(listenStatus = "Terhubung ke ruang $code") }
                        sendPeerEvent(code, "join", peerId)
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (!line.startsWith("data:")) continue
                            val raw = line.removePrefix("data:").trim()
                            val outer = runCatching { org.json.JSONObject(raw) }.getOrNull() ?: continue
                            val evtId = outer.optString("id")
                            if (evtId.isNotBlank()) lastEventId = evtId
                            val msg = outer.optString("message")
                            if (!msg.startsWith("{")) continue
                            val stateObj = runCatching { org.json.JSONObject(msg) }.getOrNull() ?: continue
                            val vid = stateObj.optString("id")
                            if (!safeIdRegex.matches(vid)) continue
                            val ts = stateObj.optLong("ts", 0L)
                            if (ts > 0L && ts < lastAppliedTs) continue
                            if (ts > 0L) lastAppliedTs = ts
                            val title = stateObj.optString("t").take(200)
                            val artist = stateObj.optString("a").take(200)
                            val img = sanitizeRemoteArtworkUrl(stateObj.optString("img"))
                            val pos = stateObj.optLong("pos", 0L).coerceAtLeast(0L)
                            val playing = stateObj.optBoolean("play", true)
                            val targetPos =
                                computeListenTargetPos(pos, playing, ts, System.currentTimeMillis())
                            viewModelScope.launch(Dispatchers.Main) {
                                syncGuestPlayback(Track(vid, title, artist, img), targetPos, playing)
                            }
                        }
                    }
                } catch (_: Exception) {
                    _ui.update { it.copy(listenStatus = "Menyambung ulang ke $code...") }
                }
                delay(1500L)
            }
        } finally {
            heartbeat.cancel()
            sendPeerEvent(code, "leave", peerId)
            com.swara.nativeapp.playback.SwaraPlaybackService.setListenRoomKeepAlive(false)
        }
    }
}

internal fun computeListenTargetPos(
    posMs: Long,
    playing: Boolean,
    sentTsMs: Long,
    nowMs: Long
): Long {
    val base = posMs.coerceAtLeast(0L)
    if (!playing || sentTsMs <= 0L) return base
    val delta = (nowMs - sentTsMs).coerceIn(0L, 5_000L)
    return base + delta
}

private fun SwaraViewModel.syncGuestPlayback(track: Track, targetPosMs: Long, playing: Boolean) {
    val mc = controller ?: return
    val currentId = mc.currentMediaItem?.mediaId ?: _ui.value.currentTrack?.id
    if (currentId != track.id) {
        // Set exact single track at host position; do NOT auto-queue unrelated radio tracks on guest.
        mc.setMediaItems(listOf(track.toMediaItem()), 0, targetPosMs)
        mc.prepare()
        if (playing) mc.play() else mc.pause()
        return
    }
    if (mc.playbackState == Player.STATE_READY && kotlin.math.abs(mc.currentPosition - targetPosMs) > 2_500L) {
        mc.seekTo(targetPosMs)
    }
    if (playing && !mc.isPlaying) {
        mc.play()
    } else if (!playing && mc.isPlaying) {
        mc.pause()
    }
}

private fun SwaraViewModel.sendPeerEvent(code: String, ev: String, peerId: String) {
    val payload = org.json.JSONObject().put("ev", ev).put("peer", peerId).toString()
    val req = okhttp3.Request.Builder()
        .url("https://ntfy.sh/swara-room-$code")
        .post(payload.toRequestBody("application/json".toMediaType()))
        .build()
    runCatching { dlClient.newCall(req).execute().close() }
}

fun SwaraViewModel.leaveListenRoom() {
    listenJob?.cancel()
    com.swara.nativeapp.playback.SwaraPlaybackService.setListenRoomKeepAlive(false)
    com.swara.nativeapp.playback.SwaraPlaybackService.setListenRoomKeepAlive(true)
    _ui.update {
        it.copy(
            listenRoomCode = null,
            listenIsHost = false,
            listenPeerCount = 0,
            listenStatus = null
        )
    }
}

internal fun SwaraViewModel.broadcastRoomState(track: Track?, posMs: Long, playing: Boolean) {
    val code = _ui.value.listenRoomCode ?: return
    if (track == null || !_ui.value.listenIsHost) return
    viewModelScope.launch(Dispatchers.IO) {
        val payload = org.json.JSONObject()
            .put("id", track.id)
            .put("t", track.title)
            .put("a", track.artist)
            .put("img", track.artworkUrl)
            .put("pos", posMs)
            .put("play", playing)
            .put("ts", System.currentTimeMillis())
            .toString()
        val req = okhttp3.Request.Builder()
            .url("https://ntfy.sh/swara-room-$code")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()
        runCatching { dlClient.newCall(req).execute().close() }
    }
}
