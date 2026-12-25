package com.swara.desktop

import javafx.application.Platform
import javafx.scene.media.Media
import javafx.scene.media.MediaPlayer
import javafx.util.Duration
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jflac.FLACDecoder
import org.jflac.PCMProcessor
import org.jflac.metadata.StreamInfo
import org.jflac.util.ByteData
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.FloatControl
import javax.sound.sampled.Mixer
import javax.sound.sampled.SourceDataLine
import kotlin.math.abs

val DESKTOP_EQ_PRESETS: Map<String, List<Float>> = mapOf(
    "Flat" to listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
    "Bass Boost" to listOf(7f, 6f, 5f, 3f, 1f, 0f, 0f, 0f, 0f, 0f),
    "Vocal" to listOf(-2f, -1f, 0f, 2f, 4f, 5f, 4f, 2f, 0f, -1f),
    "Pop" to listOf(-1f, 1f, 3f, 4f, 3f, 0f, -1f, 1f, 3f, 3f),
    "Rock" to listOf(5f, 4f, 2f, 0f, -1f, 1f, 3f, 4f, 5f, 4f),
    "Acoustic" to listOf(3f, 2f, 1f, 1f, 2f, 2f, 3f, 3f, 2f, 2f),
    "Electronic" to listOf(6f, 5f, 2f, 0f, -2f, 2f, 3f, 4f, 6f, 5f),
    "Jazz" to listOf(3f, 2f, 1f, 2f, -1f, -1f, 1f, 3f, 4f, 3f),
    "Late Night" to listOf(3f, 2f, 1f, -1f, -2f, -2f, 0f, 1f, 3f, 4f),
)

data class AudioPipelineStats(
    val sourceLabel: String = "Idle",
    val codec: String = "-",
    val sampleRateHz: Int = 0,
    val bitDepth: Int = 0,
    val bitrateKbps: Int = 0,
    val outputMode: String = "Standard Mixer",
    val outputDevice: String = "System Default",
    val isLossless: Boolean = false,
)

class DesktopAudioPlayer(
    private val onStateChanged: (isPlaying: Boolean, posMs: Long, durationMs: Long) -> Unit,
    private val onEnded: () -> Unit,
    private val onError: (String) -> Unit,
) {
    private val fxStarted = AtomicBoolean(false)
    private var player: MediaPlayer? = null
    private var outgoingPlayer: MediaPlayer? = null

    @Volatile private var directThread: Thread? = null
    @Volatile private var directLine: SourceDataLine? = null
    @Volatile private var directStopRequested = false
    @Volatile private var directPaused = false
    @Volatile private var directActive = false
    @Volatile var liveAudioLevel: Float = 0f
        private set
    @Volatile var currentPipelineStats: AudioPipelineStats = AudioPipelineStats()
        private set

    private var currentVolume = 0.85
    private var currentRate = 1.0
    private var currentEqBands = List(10) { 0f }
    private var crossfadeSeconds = 0
    private var replayGainEnabled = false
    private var bitPerfectEnabled = true
    private var skipSilenceEnabled = false
    private var preferredOutputDevice = "System Default"
    @Volatile var startPausedOnLoad: Boolean = false

    private val proxyTargetUrl = AtomicReference<String?>(null)
    @Volatile private var lastSeekAtMs: Long = 0L
    @Volatile private var lastSeekTargetMs: Long = -1L
    @Volatile private var pendingSeekWhilePausedMs: Long = -1L
    private val proxyPort: Int by lazy { startLocalProxy() }
    private val proxyExecutor = Executors.newCachedThreadPool()
    private val http = OkHttpClient.Builder()
        .connectionPool(okhttp3.ConnectionPool(8, 5, TimeUnit.MINUTES))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private fun startLocalProxy(): Int {
        val server = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
        val port = server.localPort
        Thread {
            while (!server.isClosed) {
                runCatching {
                    val sock = server.accept()
                    proxyExecutor.submit { handleProxyClient(sock) }
                }
            }
        }.apply { isDaemon = true }.start()
        return port
    }

    private fun handleProxyClient(sock: java.net.Socket) {
        sock.use { s ->
            val reader = BufferedReader(InputStreamReader(s.getInputStream()))
            val reqLine = reader.readLine() ?: return
            val isHead = reqLine.startsWith("HEAD")
            var rangeHeader: String? = null
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
                if (line.startsWith("Range:", ignoreCase = true)) {
                    rangeHeader = line.substringAfter(":").trim()
                }
            }

            val target = proxyTargetUrl.get() ?: return
            val reqBuilder = Request.Builder()
                .url(target)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                )
            if (rangeHeader != null) reqBuilder.header("Range", rangeHeader)

            http.newCall(reqBuilder.build()).execute().use { res ->
                val out = s.getOutputStream()
                if (!res.isSuccessful) {
                    out.write("HTTP/1.1 ${res.code} ${res.message}\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
                    out.flush()
                    return
                }
                val statusLine = if (res.code == 206) "HTTP/1.1 206 Partial Content" else "HTTP/1.1 ${res.code} ${res.message}"
                val headers = StringBuilder()
                headers.append("$statusLine\r\n")
                headers.append("Content-Type: audio/mp4\r\n")
                headers.append("Accept-Ranges: bytes\r\n")
                res.header("Content-Length")?.let { headers.append("Content-Length: $it\r\n") }
                res.header("Content-Range")?.let { headers.append("Content-Range: $it\r\n") }
                headers.append("Connection: close\r\n\r\n")
                out.write(headers.toString().toByteArray(Charsets.US_ASCII))
                if (!isHead) {
                    res.body?.byteStream()?.use { inp ->
                        val buf = ByteArray(32768)
                        while (true) {
                            val n = inp.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                        }
                    }
                }
                out.flush()
            }
        }
    }

    private fun ensureFx() {
        if (fxStarted.compareAndSet(false, true)) {
            try {
                Platform.startup {}
            } catch (_: IllegalStateException) {
            }
        }
    }

    private fun stopDirectPlayback() {
        directStopRequested = true
        directPaused = false
        directActive = false
        liveAudioLevel = 0f
        runCatching { directLine?.stop(); directLine?.close() }
        directLine = null
        directThread?.interrupt()
        directThread = null
    }

    private inline fun runOnFx(crossinline block: () -> Unit) {
        if (!fxStarted.get()) return
        runCatching { Platform.runLater { block() } }
    }

    private fun stopFxPlayback() {
        runOnFx {
            runCatching {
                outgoingPlayer?.stop()
                outgoingPlayer?.dispose()
                outgoingPlayer = null
                player?.stop()
                player?.dispose()
                player = null
            }
        }
    }

    fun playLocalFile(file: File, seekMs: Long = 0L) {
        val ext = file.extension.lowercase()
        when (ext) {
            "flac" -> playFlacDirect(sourceLabel = "Local FLAC", inputProvider = { BufferedInputStream(FileInputStream(file)) })
            "wav" -> playWavDirect(file)
            "dsf", "dff" -> {
                Thread {
                    runCatching {
                        val tmpWav = File(System.getProperty("java.io.tmpdir"), "swara_dsd_${file.nameWithoutExtension}.wav")
                        val hdr = FileInputStream(file).use { SwaraDesktopDsdAudio.transcodeStreamToPcmWav(it, tmpWav) }
                        if (hdr != null && tmpWav.exists()) {
                            currentPipelineStats = AudioPipelineStats(
                                sourceLabel = "Local ${hdr.format} (DSD)",
                                codec = "DSD -> 24-bit PCM",
                                sampleRateHz = if (hdr.sampleRateHz >= 5_644_800) 176400 else 88200,
                                bitDepth = 24,
                                bitrateKbps = (hdr.sampleRateHz * hdr.channels) / 1000,
                                outputMode = if (bitPerfectEnabled) "Bit-Perfect Direct DAC" else "Java Sound Mixer",
                                outputDevice = preferredOutputDevice,
                                isLossless = true
                            )
                            playWavDirect(tmpWav)
                        } else {
                            onError("Invalid DSD audio header")
                        }
                    }.onFailure { onError(it.message ?: "Failed to decode DSD") }
                }.start()
            }
            else -> {
                currentPipelineStats = AudioPipelineStats(
                    sourceLabel = "Local ${ext.uppercase()}",
                    codec = ext.uppercase(),
                    sampleRateHz = 44100,
                    bitDepth = 16,
                    bitrateKbps = 320,
                    outputMode = "JavaFX Media Engine",
                    outputDevice = preferredOutputDevice,
                    isLossless = false
                )
                playMediaUri(file.toURI().toString(), seekMs)
            }
        }
    }

    fun playLosslessUrl(stream: ResolvedLosslessStream) {
        playFlacDirect(
            sourceLabel = stream.sourceName,
            expectedBitrateKbps = stream.bitrateKbps,
            inputProvider = {
                val req = Request.Builder().url(stream.url).get().build()
                val res = http.newCall(req).execute()
                BufferedInputStream(res.body?.byteStream() ?: error("Empty lossless stream"))
            }
        )
    }

    fun playUrl(
        url: String,
        seekMs: Long = 0L,
        qualityLabel: String = "high",
        actualBitrateKbps: Int = 0,
        actualSampleRateHz: Int = 44100,
        sourceLabel: String = "YouTube Music",
        codec: String = "AAC",
    ) {
        val kbps = if (actualBitrateKbps > 0) actualBitrateKbps else when (qualityLabel) {
            "low" -> 48
            "medium" -> 128
            else -> 256
        }
        currentPipelineStats = AudioPipelineStats(
            sourceLabel = sourceLabel,
            codec = codec,
            sampleRateHz = actualSampleRateHz,
            bitDepth = 16,
            bitrateKbps = kbps,
            outputMode = "JavaFX Media Engine",
            outputDevice = preferredOutputDevice,
            isLossless = false
        )
        proxyTargetUrl.set(url)
        val localUrl = "http://127.0.0.1:$proxyPort/audio.m4a?t=${System.nanoTime()}"
        playMediaUri(localUrl, seekMs)
    }

    private fun openDirectLine(format: AudioFormat): SourceDataLine {
        val info = DataLine.Info(SourceDataLine::class.java, format)
        val mixerInfo: Mixer.Info? = AudioSystem.getMixerInfo().firstOrNull { it.name == preferredOutputDevice }
        val line = if (mixerInfo != null) {
            val mixer = AudioSystem.getMixer(mixerInfo)
            if (mixer.isLineSupported(info)) mixer.getLine(info) as SourceDataLine
            else AudioSystem.getLine(info) as SourceDataLine
        } else {
            AudioSystem.getLine(info) as SourceDataLine
        }
        line.open(format)
        applyLineVolume(line)
        line.start()
        return line
    }

    private fun applyLineVolume(line: SourceDataLine) {
        runCatching {
            if (line.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                val gain = line.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
                val eff = effectiveVolume().coerceIn(0.0001, 1.0)
                val db = (20.0 * kotlin.math.log10(eff)).toFloat().coerceIn(gain.minimum, gain.maximum)
                gain.value = db
            }
        }
    }

    private fun playWavDirect(file: File) {
        stopDirectPlayback()
        stopFxPlayback()
        directStopRequested = false
        directPaused = false
        directActive = true
        directThread = Thread {
            try {
                AudioSystem.getAudioInputStream(file).use { ais ->
                    val fmt = ais.format
                    val durMs = ((ais.frameLength.toDouble() / fmt.frameRate.toDouble()) * 1000.0).toLong().coerceAtLeast(0L)
                    currentPipelineStats = AudioPipelineStats(
                        sourceLabel = "Local WAV (PCM)",
                        codec = "PCM",
                        sampleRateHz = fmt.sampleRate.toInt(),
                        bitDepth = fmt.sampleSizeInBits,
                        bitrateKbps = ((fmt.sampleRate * fmt.sampleSizeInBits * fmt.channels) / 1000).toInt(),
                        outputMode = if (bitPerfectEnabled) "Bit-Perfect Direct DAC" else "Java Sound Mixer",
                        outputDevice = preferredOutputDevice,
                        isLossless = true
                    )
                    val line = openDirectLine(fmt)
                    directLine = line
                    val buf = ByteArray(8192)
                    var bytesPlayed = 0L
                    val bytesPerSec = (fmt.frameRate * fmt.frameSize).toDouble().coerceAtLeast(1.0)
                    onStateChanged(true, 0L, durMs)
                    while (!directStopRequested) {
                        if (directPaused) {
                            liveAudioLevel = 0f
                            Thread.sleep(40)
                            continue
                        }
                        val n = ais.read(buf, 0, buf.size)
                        if (n <= 0) break
                        if (skipSilenceEnabled && isSilentPcm(buf, n)) {
                            bytesPlayed += n
                            continue
                        }
                        liveAudioLevel = computePcmLevel(buf, n)
                        line.write(buf, 0, n)
                        bytesPlayed += n
                        val posMs = ((bytesPlayed / bytesPerSec) * 1000.0).toLong()
                        onStateChanged(true, posMs, durMs)
                    }
                    line.drain()
                    line.close()
                    if (!directStopRequested) onEnded()
                }
            } catch (e: Exception) {
                if (!directStopRequested) onError(e.message ?: "WAV playback error")
            } finally {
                directActive = false
                liveAudioLevel = 0f
            }
        }.apply { isDaemon = true; start() }
    }

    private fun playFlacDirect(
        sourceLabel: String,
        expectedBitrateKbps: Int = 1411,
        inputProvider: () -> InputStream,
    ) {
        stopDirectPlayback()
        stopFxPlayback()
        directStopRequested = false
        directPaused = false
        directActive = true
        directThread = Thread {
            try {
                inputProvider().use { inp ->
                    val decoder = FLACDecoder(inp)
                    var line: SourceDataLine? = null
                    var sampleRate = 44100
                    var bitDepth = 16
                    var totalSamples = 0L
                    var samplesPlayed = 0L

                    decoder.addPCMProcessor(object : PCMProcessor {
                        override fun processStreamInfo(streamInfo: StreamInfo) {
                            sampleRate = streamInfo.sampleRate
                            bitDepth = streamInfo.bitsPerSample
                            totalSamples = streamInfo.totalSamples
                            val channels = streamInfo.channels
                            val fmt = AudioFormat(
                                AudioFormat.Encoding.PCM_SIGNED,
                                sampleRate.toFloat(),
                                bitDepth,
                                channels,
                                (bitDepth / 8) * channels,
                                sampleRate.toFloat(),
                                false
                            )
                            val durMs = if (sampleRate > 0) (totalSamples * 1000L) / sampleRate else 0L
                            currentPipelineStats = AudioPipelineStats(
                                sourceLabel = sourceLabel,
                                codec = "FLAC",
                                sampleRateHz = sampleRate,
                                bitDepth = bitDepth,
                                bitrateKbps = expectedBitrateKbps,
                                outputMode = if (bitPerfectEnabled) "Bit-Perfect Direct DAC" else "Java Sound Mixer",
                                outputDevice = preferredOutputDevice,
                                isLossless = true
                            )
                            line = openDirectLine(fmt)
                            directLine = line
                            onStateChanged(true, 0L, durMs)
                        }

                        override fun processPCM(pcm: ByteData) {
                            if (directStopRequested) throw InterruptedException("Stopped")
                            while (directPaused && !directStopRequested) {
                                liveAudioLevel = 0f
                                Thread.sleep(40)
                            }
                            if (directStopRequested) throw InterruptedException("Stopped")
                            val data = pcm.data
                            val len = pcm.len
                            val activeLine = line ?: return
                            if (skipSilenceEnabled && isSilentPcm(data, len)) {
                                return
                            }
                            liveAudioLevel = computePcmLevel(data, len)
                            if (!bitPerfectEnabled && bitDepth == 16 && (reverbPct > 1f || fadeMultiplier < 0.999 || replayGainEnabled || currentEqBands.any { kotlin.math.abs(it) > 0.2f })) {
                                val avgDb = currentEqBands.average().toDouble()
                                val eqGain = kotlin.math.exp(kotlin.math.ln(10.0) * ((avgDb * 0.4) / 20.0)).toFloat().coerceIn(0.5f, 1.8f)
                                val rgGain = if (replayGainEnabled) 0.82f else 1.0f
                                val totalGain = (eqGain * rgGain * fadeMultiplier.toFloat()).coerceIn(0.0f, 1.8f)
                                val wet = (reverbPct / 100f) * 0.35f
                                val echoOffsetBytes = (sampleRate / 12) * 2
                                val proc = data.copyOf(len)
                                var idx = 0
                                while (idx + 1 < len) {
                                    var s = ((proc[idx + 1].toInt() shl 8) or (proc[idx].toInt() and 0xFF)).toFloat() * totalGain
                                    if (wet > 0.005f && idx >= echoOffsetBytes) {
                                        val prevIdx = idx - echoOffsetBytes
                                        val prevS = ((proc[prevIdx + 1].toInt() shl 8) or (proc[prevIdx].toInt() and 0xFF)).toFloat()
                                        s += prevS * wet
                                    }
                                    val clamped = s.toInt().coerceIn(-32768, 32767)
                                    proc[idx] = (clamped and 0xFF).toByte()
                                    proc[idx + 1] = ((clamped ushr 8) and 0xFF).toByte()
                                    idx += 2
                                }
                                activeLine.write(proc, 0, len)
                            } else {
                                activeLine.write(data, 0, len)
                            }
                            val bytesPerFrame = (bitDepth / 8).coerceAtLeast(1) * 2
                            samplesPlayed += (len / bytesPerFrame)
                            val durMs = if (sampleRate > 0) (totalSamples * 1000L) / sampleRate else 0L
                            val posMs = if (sampleRate > 0) (samplesPlayed * 1000L) / sampleRate else 0L
                            onStateChanged(true, posMs, durMs)
                        }
                    })
                    decoder.decode()
                    line?.drain()
                    line?.close()
                    if (!directStopRequested) onEnded()
                }
            } catch (_: InterruptedException) {
            } catch (e: Exception) {
                if (!directStopRequested) onError(e.message ?: "FLAC decode error")
            } finally {
                directActive = false
                liveAudioLevel = 0f
            }
        }.apply { isDaemon = true; start() }
    }

    private fun computePcmLevel(buf: ByteArray, len: Int): Float {
        var sum = 0L
        var count = 0
        var i = 0
        while (i + 1 < len) {
            val sample = (buf[i + 1].toInt() shl 8) or (buf[i].toInt() and 0xFF)
            sum += abs(sample)
            count++
            i += 8
        }
        if (count == 0) return 0f
        return ((sum.toFloat() / count) / 32768f).coerceIn(0f, 1f)
    }

    private fun isSilentPcm(buf: ByteArray, len: Int): Boolean = computePcmLevel(buf, len) < 0.002f

    @Volatile
    private var automixEnabled: Boolean = false

    @Volatile
    private var reverbPct: Float = 0f

    @Volatile
    private var fadeMultiplier: Double = 1.0

    fun setAutomixEnabled(enabled: Boolean) {
        automixEnabled = enabled
        if (enabled && crossfadeSeconds < 5) crossfadeSeconds = 5
    }

    fun setReverbPct(pct: Float) {
        reverbPct = pct.coerceIn(0f, 100f)
    }

    private fun effectiveVolume(): Double {
        if (currentVolume <= 0.001) return 0.0
        val perceptual = currentVolume * currentVolume
        val rg = if (replayGainEnabled) perceptual * 0.82 else perceptual
        return (rg * fadeMultiplier).coerceIn(0.0, 1.0)
    }

    private fun playMediaUri(mediaUri: String, seekMs: Long) {
        stopDirectPlayback()
        ensureFx()
        Platform.runLater {
            try {
                outgoingPlayer?.stop()
                outgoingPlayer?.dispose()
                outgoingPlayer = null

                val prev = player
                val useCrossfade = (crossfadeSeconds > 0 || automixEnabled)
                if (prev != null && useCrossfade && prev.status == MediaPlayer.Status.PLAYING) {
                    outgoingPlayer = prev
                    val fadeSecs = crossfadeSeconds.coerceAtLeast(if (automixEnabled) 5 else 1)
                    val steps = (fadeSecs * 10).coerceIn(5, 80)
                    val startVol = prev.volume
                    Thread {
                        for (i in 1..steps) {
                            Thread.sleep(80)
                            val frac = 1.0 - (i.toDouble() / steps)
                            val t = SwaraDesktopAutomixEngine.computeTransition(frac.toFloat())
                            Platform.runLater {
                                runCatching {
                                    outgoingPlayer?.volume = (startVol * t.outgoingVolume).coerceAtLeast(0.0)
                                    player?.volume = (effectiveVolume() * (1.0 - t.outgoingVolume.toDouble() + 0.15).coerceIn(0.0, 1.0))
                                }
                            }
                        }
                        Platform.runLater {
                            runCatching {
                                player?.volume = effectiveVolume()
                                outgoingPlayer?.stop()
                                outgoingPlayer?.dispose()
                                outgoingPlayer = null
                            }
                        }
                    }.apply { isDaemon = true }.start()
                } else {
                    prev?.stop()
                    prev?.dispose()
                }

                val media = Media(mediaUri)
                val mp = MediaPlayer(media)
                pendingSeekWhilePausedMs = -1L
                lastSeekTargetMs = -1L
                mp.volume = effectiveVolume()
                mp.rate = currentRate
                applyEqToPlayer(mp, currentEqBands)
                mp.setOnReady {
                    if (seekMs > 0L) {
                        lastSeekAtMs = System.currentTimeMillis()
                        lastSeekTargetMs = seekMs
                        mp.seek(Duration.millis(seekMs.toDouble()))
                    }
                    if (!startPausedOnLoad) {
                        mp.play()
                        onStateChanged(true, seekMs, media.duration.toMillis().toLong().coerceAtLeast(0L))
                    } else {
                        pendingSeekWhilePausedMs = if (seekMs > 0L) seekMs else -1L
                        onStateChanged(false, seekMs, media.duration.toMillis().toLong().coerceAtLeast(0L))
                    }
                }
                mp.currentTimeProperty().addListener { _, _, newVal ->
                    val dur = mp.totalDuration?.toMillis()?.toLong()?.coerceAtLeast(0L) ?: 0L
                    val playing = mp.status == MediaPlayer.Status.PLAYING
                    val newMs = newVal.toMillis().toLong().coerceAtLeast(0L)
                    val sinceSeek = System.currentTimeMillis() - lastSeekAtMs
                    // Ignore stale JavaFX currentTime ticks right after a seek so the UI slider doesn't snap back.
                    if (sinceSeek < 650L && lastSeekTargetMs >= 0L && abs(newMs - lastSeekTargetMs) > 1500L) {
                        return@addListener
                    }
                    liveAudioLevel = if (playing) 0.48f else 0f
                    onStateChanged(playing, newMs, dur)
                }
                mp.setOnPlaying {
                    val dur = mp.totalDuration?.toMillis()?.toLong()?.coerceAtLeast(0L) ?: 0L
                    val pending = pendingSeekWhilePausedMs
                    if (pending >= 0L) {
                        pendingSeekWhilePausedMs = -1L
                        lastSeekAtMs = System.currentTimeMillis()
                        lastSeekTargetMs = pending
                        mp.seek(Duration.millis(pending.toDouble()))
                        onStateChanged(true, pending, dur)
                    } else {
                        onStateChanged(true, mp.currentTime.toMillis().toLong(), dur)
                    }
                }
                mp.setOnPaused {
                    val dur = mp.totalDuration?.toMillis()?.toLong()?.coerceAtLeast(0L) ?: 0L
                    liveAudioLevel = 0f
                    onStateChanged(false, mp.currentTime.toMillis().toLong(), dur)
                }
                mp.setOnEndOfMedia { onEnded() }
                mp.setOnError { onError(mp.error?.message ?: "Failed to play audio") }
                player = mp
            } catch (e: Exception) {
                onError(e.message ?: "Audio player error")
            }
        }
    }

    private fun applyEqToPlayer(mp: MediaPlayer, bands: List<Float>) {
        runCatching {
            val eq = mp.audioEqualizer
            val isFlat = bands.all { it == 0f }
            eq.isEnabled = !isFlat
            if (isFlat) return
            val count = eq.bands.size
            val maxIdx = (bands.size - 1).coerceAtLeast(1)
            if (count > 0) {
                for (i in 0 until count) {
                    val mappedIdx = ((i.toFloat() / (count - 1).coerceAtLeast(1)) * maxIdx).toInt().coerceIn(0, maxIdx)
                    eq.bands[i].gain = bands.getOrElse(mappedIdx) { 0f }.toDouble()
                }
            }
        }
    }

    fun setEqualizer(bands: List<Float>) {
        currentEqBands = bands
        runOnFx {
            player?.let { applyEqToPlayer(it, bands) }
        }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        crossfadeSeconds = seconds.coerceIn(0, 12)
    }

    fun setReplayGainEnabled(enabled: Boolean) {
        replayGainEnabled = enabled
        directLine?.let { applyLineVolume(it) }
        runOnFx { player?.volume = effectiveVolume() }
    }

    fun setBitPerfectEnabled(enabled: Boolean) {
        bitPerfectEnabled = enabled
    }

    fun setSkipSilenceEnabled(enabled: Boolean) {
        skipSilenceEnabled = enabled
    }

    fun setPreferredOutputDevice(deviceName: String) {
        preferredOutputDevice = deviceName
    }

    fun listAudioOutputDevices(): List<String> = runCatching {
        AudioSystem.getMixerInfo()
            .filter { info -> AudioSystem.getMixer(info).isLineSupported(javax.sound.sampled.Line.Info(SourceDataLine::class.java)) }
            .map { it.name }
            .distinct()
    }.getOrDefault(listOf("System Default"))

    fun setRate(rate: Double) {
        currentRate = rate.coerceIn(0.5, 2.0)
        runOnFx {
            player?.rate = currentRate
        }
    }

    fun togglePlayPause() {
        if (directActive) {
            directPaused = !directPaused
            onStateChanged(!directPaused, 0L, 0L)
            return
        }
        runOnFx {
            val mp = player ?: return@runOnFx
            if (mp.status == MediaPlayer.Status.PLAYING) {
                mp.pause()
            } else {
                val pending = pendingSeekWhilePausedMs
                mp.play()
                if (pending >= 0L) {
                    pendingSeekWhilePausedMs = -1L
                    lastSeekAtMs = System.currentTimeMillis()
                    lastSeekTargetMs = pending
                    mp.seek(Duration.millis(pending.toDouble()))
                }
            }
        }
    }

    fun pause() {
        if (directActive) {
            directPaused = true
            return
        }
        runOnFx { player?.pause() }
    }

    fun resume() {
        if (directActive) {
            directPaused = false
            return
        }
        runOnFx {
            val mp = player ?: return@runOnFx
            val pending = pendingSeekWhilePausedMs
            mp.play()
            if (pending >= 0L) {
                pendingSeekWhilePausedMs = -1L
                lastSeekAtMs = System.currentTimeMillis()
                lastSeekTargetMs = pending
                mp.seek(Duration.millis(pending.toDouble()))
            }
        }
    }

    fun seekToMs(ms: Long) {
        val target = ms.coerceAtLeast(0L)
        lastSeekAtMs = System.currentTimeMillis()
        lastSeekTargetMs = target
        runOnFx {
            val mp = player ?: return@runOnFx
            if (mp.status != MediaPlayer.Status.PLAYING) {
                // JavaFX MediaPlayer on Windows often drops paused HTTP seeks once play() is called; re-apply on resume.
                pendingSeekWhilePausedMs = target
            } else {
                pendingSeekWhilePausedMs = -1L
            }
            mp.seek(Duration.millis(target.toDouble()))
        }
    }

    fun setVolume(vol: Double) {
        currentVolume = vol.coerceIn(0.0, 1.0)
        directLine?.let { applyLineVolume(it) }
        runOnFx { player?.volume = effectiveVolume() }
    }

    @Volatile
    private var spatial8dEnabled = false
    private var spatialThread: Thread? = null

    fun setSpatial8D(enabled: Boolean) {
        spatial8dEnabled = enabled
        spatialThread?.interrupt()
        spatialThread = null
        if (!enabled) {
            runOnFx { player?.balance = 0.0 }
            return
        }
        spatialThread = Thread {
            var phase = 0.0
            while (spatial8dEnabled && !Thread.currentThread().isInterrupted) {
                val pan = kotlin.math.sin(phase) * 0.78
                runOnFx { player?.balance = pan }
                phase += 0.14
                try {
                    Thread.sleep(75L)
                } catch (_: InterruptedException) {
                    break
                }
            }
            runOnFx { player?.balance = 0.0 }
        }.apply { isDaemon = true; start() }
    }

    fun setFadeMultiplier(multiplier: Double) {
        fadeMultiplier = multiplier.coerceIn(0.0, 1.0)
        directLine?.let { applyLineVolume(it) }
        runOnFx { player?.volume = effectiveVolume() }
    }
}
