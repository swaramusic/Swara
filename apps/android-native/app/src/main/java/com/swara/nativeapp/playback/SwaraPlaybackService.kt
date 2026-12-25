package com.swara.nativeapp.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.AuxEffectInfo
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.swara.nativeapp.MainActivity
import com.swara.nativeapp.data.AudioTelemetry
import com.swara.nativeapp.data.SponsorSegment
import com.swara.nativeapp.data.SwaraDatabaseHelper
import com.swara.nativeapp.data.SwaraHiResAudio
import com.swara.nativeapp.data.SwaraMediaEnhancements
import com.swara.nativeapp.data.YouTubeMusicClient
import com.swara.nativeapp.model.Track
import com.swara.nativeapp.widget.SwaraWidgetProvider
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.roundToInt
import kotlinx.coroutines.runBlocking

class SwaraPlaybackService : MediaLibraryService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaLibrarySession? = null
    private val yt = YouTubeMusicClient()
    private val db by lazy { SwaraDatabaseHelper(applicationContext) }
    private val mainHandler = Handler(Looper.getMainLooper())
    private val imgExecutor = Executors.newFixedThreadPool(2)
    private val cacheExecutor = Executors.newFixedThreadPool(2)
    private val artCache = ConcurrentHashMap<String, Bitmap>()
    private val retriedStreamIds = ConcurrentHashMap.newKeySet<String>()
    private val scrobbledTrackIds = ConcurrentHashMap.newKeySet<String>()

    @Volatile private var activeSponsorTrackId: String? = null

    @Volatile private var activeSponsorSegments: List<SponsorSegment> = emptyList()

    @Volatile private var autoQueueInFlightForId: String? = null
    private var playbackWakeLock: android.os.PowerManager.WakeLock? = null
    private var wifiLock: android.net.wifi.WifiManager.WifiLock? = null

    private fun updatePlaybackLocks(playing: Boolean) {
        if (playing) {
            if (playbackWakeLock == null) {
                val pm = getSystemService(
                    android.content.Context.POWER_SERVICE
                ) as? android.os.PowerManager
                playbackWakeLock = pm?.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "Swara::PlaybackAudio")
            }
            if (playbackWakeLock?.isHeld == false) {
                runCatching { playbackWakeLock?.acquire(6 * 60 * 60 * 1000L) }
            }
            if (wifiLock == null) {
                val wm = applicationContext.getSystemService(
                    android.content.Context.WIFI_SERVICE
                ) as? android.net.wifi.WifiManager
                @Suppress("DEPRECATION")
                wifiLock = wm?.createWifiLock(android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF, "Swara::PlaybackWifi")
            }
            if (wifiLock?.isHeld == false) {
                runCatching { wifiLock?.acquire() }
            }
        } else {
            runCatching { if (playbackWakeLock?.isHeld == true) playbackWakeLock?.release() }
            runCatching { if (wifiLock?.isHeld == true) wifiLock?.release() }
        }
    }

    private var islandRoot: LinearLayout? = null
    private var isIslandExpanded = false
    private var lastBuiltExpanded: Boolean? = null

    private var artView: ImageView? = null
    private var titleView: TextView? = null
    private var artistView: TextView? = null
    private var elapsedView: TextView? = null
    private var remainView: TextView? = null
    private var squigglyProgressView: SquigglyIslandProgressView? = null
    private var playPauseIcon: ImageView? = null
    private var shuffleIcon: ImageView? = null
    private var repeatIcon: ImageView? = null
    private val waveBars = mutableListOf<View>()
    private var waveStep = 0

    // shortcut: stream URLs expire after ~6h, so a song left paused longer than that may need a skip; add TTL if reported.
    private val streamCache = ConcurrentHashMap<String, String>()

    private val ticker = object : Runnable {
        override fun run() {
            if (islandRoot != null) {
                if (isIslandExpanded) updateExpandedProgress()
                if (player?.isPlaying == true && waveBars.isNotEmpty()) {
                    animateWaveBars()
                }
                mainHandler.postDelayed(this, 180L)
            }
        }
    }

    companion object {
        private const val SCHEME = "swara"

        fun trackUri(videoId: String): Uri = Uri.parse("$SCHEME://$videoId")

        @Volatile
        private var activeService: SwaraPlaybackService? = null

        @Volatile
        private var equalizer: Equalizer? = null

        @Volatile
        private var bassBoost: BassBoost? = null

        @Volatile
        private var presetReverb: PresetReverb? = null

        @Volatile
        private var virtualizer: Virtualizer? = null

        @Volatile
        private var loudnessEnhancer: LoudnessEnhancer? = null

        @Volatile
        private var pendingBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f)

        @Volatile
        private var pendingReverbPct: Int = 0

        @Volatile
        private var pending8D: Boolean = false

        @Volatile
        var audioQuality: String = "high"

        @Volatile
        var accentColorInt: Int = 0xFF2563EB.toInt()

        private val localTrackUris = ConcurrentHashMap<String, String>()

        fun registerLocalTrack(id: String, uri: String) {
            localTrackUris[id] = uri
        }

        fun setAccentColor(colorInt: Int) {
            accentColorInt = colorInt
            activeService?.mainHandler?.post {
                activeService?.waveBars?.forEach { v ->
                    (v.background as? GradientDrawable)?.setColor(colorInt)
                }
            }
        }

        private const val PLAYBACK_CHANNEL_ID = "swara_playback"
        private const val PLAYBACK_NOTIFICATION_ID = 1001

        @Volatile
        var appInForeground: Boolean = true
            private set

        @Volatile
        var dynamicIslandEnabled: Boolean = true

        @Volatile
        var songCacheEnabled: Boolean = true

        @Volatile
        var maxSongCacheMb: Int = 1126

        @Volatile
        var crossfadeSeconds: Int = 0

        @Volatile
        var userVolume: Float = 1f

        @Volatile
        var skipSilenceEnabled: Boolean = false

        @Volatile
        var audioNormalizationEnabled: Boolean = false

        @Volatile
        var sponsorBlockEnabled: Boolean = true

        @Volatile
        var listenBrainzEnabled: Boolean = false

        @Volatile
        var listenBrainzToken: String = ""

        @Volatile
        var lastFmEnabled: Boolean = false

        @Volatile
        var lastFmApiKey: String = ""

        @Volatile
        var lastFmApiSecret: String = ""

        @Volatile
        var lastFmSessionKey: String = ""

        @Volatile
        var losslessModuleUrl: String = ""

        @Volatile
        var audioQualityWifi: String = "high"

        @Volatile
        var audioQualityMobile: String = "medium"

        @Volatile
        var bitPerfectUsbEnabled: Boolean = false

        @Volatile
        var automixEnabled: Boolean = false

        @Volatile
        var audioOffloadEnabled: Boolean = false

        @Volatile
        var jiosaavnEnabled: Boolean = true

        @Volatile
        var directSourceStreamEnabled: Boolean = false

        @Volatile
        var latestTelemetry: AudioTelemetry = AudioTelemetry()

        private val trackMetaMap = ConcurrentHashMap<String, Pair<String, String>>()
        private val activeSourceMap = ConcurrentHashMap<String, String>()

        fun registerTrackMeta(id: String, title: String, artist: String) {
            if (id.isNotBlank()) trackMetaMap[id] = title to artist
        }

        fun togglePlayPauseFromTile(): Boolean {
            val svc = activeService ?: return false
            val exo = svc.player ?: return false
            svc.mainHandler.post {
                if (exo.isPlaying) {
                    exo.pause()
                } else {
                    if (exo.playbackState == Player.STATE_IDLE) exo.prepare()
                    exo.play()
                }
            }
            return true
        }

        fun tilePlaybackSummary(): Pair<Boolean, String?> {
            val exo = activeService?.player ?: return false to null
            val title = exo.currentMediaItem?.mediaMetadata?.title?.toString()
            return exo.isPlaying to title
        }

        @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
        fun applyAudioOffload(enabled: Boolean) {
            audioOffloadEnabled = enabled
            val svc = activeService ?: return
            val exo = svc.player ?: return
            val mode = if (enabled) {
                androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
            } else {
                androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
            }
            val offloadPrefs = androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences.Builder()
                .setAudioOffloadMode(mode)
                .setIsGaplessSupportRequired(false)
                .build()
            exo.trackSelectionParameters = exo.trackSelectionParameters
                .buildUpon()
                .setAudioOffloadPreferences(offloadPrefs)
                .build()
        }

        @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
        fun applyBitPerfectUsb(enabled: Boolean): Boolean {
            bitPerfectUsbEnabled = enabled
            val svc = activeService ?: return false
            val ctx = svc.applicationContext
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                val usbDev = if (enabled) SwaraHiResAudio.findUsbDacDevice(ctx) else null
                svc.mainHandler.post {
                    runCatching { svc.player?.setPreferredAudioDevice(usbDev) }
                }
            }
            return SwaraHiResAudio.applyBitPerfectUsbOutput(ctx, enabled)
        }

        private var listenWakeLock: android.os.PowerManager.WakeLock? = null

        fun setListenRoomKeepAlive(active: Boolean) {
            val svc = activeService ?: return
            if (active) {
                if (listenWakeLock == null) {
                    val pm = svc.getSystemService(
                        android.content.Context.POWER_SERVICE
                    ) as? android.os.PowerManager
                    listenWakeLock = pm?.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "Swara::ListenTogether")
                }
                if (listenWakeLock?.isHeld == false) {
                    runCatching { listenWakeLock?.acquire(4 * 60 * 60 * 1000L) }
                }
            } else {
                runCatching { if (listenWakeLock?.isHeld == true) listenWakeLock?.release() }
            }
        }

        @Volatile
        var videoModeEnabled: Boolean = false

        @Volatile
        var videoMaxHeight: Int = 720

        fun clearStreamUrl(videoId: String) {
            activeService?.streamCache?.remove(videoId)
        }

        @OptIn(UnstableApi::class)
        fun applySkipSilence(enabled: Boolean) {
            skipSilenceEnabled = enabled
            activeService?.mainHandler?.post {
                activeService?.player?.skipSilenceEnabled = enabled
            }
        }

        @OptIn(UnstableApi::class)
        fun applyLoudnessNormalization(enabled: Boolean) {
            audioNormalizationEnabled = enabled
            val exo = activeService?.player
            if (!enabled) {
                runCatching { loudnessEnhancer?.enabled = false }
                runCatching { loudnessEnhancer?.release() }
                loudnessEnhancer = null
                return
            }
            if (loudnessEnhancer == null && exo != null) {
                val sid = exo.audioSessionId
                if (sid != C.AUDIO_SESSION_ID_UNSET && sid != 0) {
                    loudnessEnhancer = runCatching { LoudnessEnhancer(sid) }.getOrNull()
                }
            }
            runCatching {
                loudnessEnhancer?.setTargetGain(450)
                loudnessEnhancer?.enabled = true
            }
        }

        fun enforceSongCacheLimit(ctx: android.content.Context) {
            val maxBytes = maxSongCacheMb.toLong().coerceAtLeast(128L) * 1024L * 1024L
            val songDir = java.io.File(ctx.cacheDir, "song_cache")
            val imgDir = java.io.File(ctx.cacheDir, "image_cache")
            val files = ((songDir.listFiles()?.toList().orEmpty()) + (imgDir.listFiles()?.toList().orEmpty()))
                .filter { it.isFile }
                .sortedBy { it.lastModified() }
                .toMutableList()
            var total = files.sumOf { it.length() }
            while (total > maxBytes && files.isNotEmpty()) {
                val oldest = files.removeAt(0)
                val len = oldest.length()
                if (oldest.delete()) total -= len
            }
        }

        fun setAppInForeground(inForeground: Boolean) {
            appInForeground = inForeground
            activeService?.mainHandler?.post {
                if (inForeground) activeService?.isIslandExpanded = false
                activeService?.refreshDynamicIsland()
            }
        }

        fun refreshIslandFromUi() {
            activeService?.mainHandler?.post {
                activeService?.refreshDynamicIsland()
            }
        }

        fun clearStreamCache() {
            activeService?.streamCache?.clear()
        }

        @OptIn(UnstableApi::class)
        fun setSpatial8D(enabled: Boolean) {
            pending8D = enabled
            val svc = activeService
            val exo = svc?.player
            if (!enabled) {
                runCatching { virtualizer?.enabled = false }
                runCatching { virtualizer?.release() }
                virtualizer = null
                return
            }
            if (virtualizer == null && exo != null) {
                val sid = exo.audioSessionId
                if (sid != C.AUDIO_SESSION_ID_UNSET && sid != 0) {
                    virtualizer = runCatching { Virtualizer(0, sid) }.getOrNull()
                }
            }
            val v = virtualizer ?: return
            try {
                if (v.strengthSupported) {
                    v.setStrength(1000)
                }
                v.enabled = true
            } catch (_: Exception) {
            }
        }

        fun prefetchTrack(videoId: String) {
            if (videoId.isBlank() || videoId.startsWith("browse:")) return
            val svc = activeService ?: return
            if (svc.streamCache.containsKey(videoId)) return
            svc.cacheExecutor.execute {
                runBlocking {
                    svc.yt.resolveAudioUrl(
                        videoId,
                        quality = audioQuality
                    )
                }.onSuccess { url ->
                    svc.streamCache[videoId] = url
                }
            }
        }

        fun isEqualizerAttached(): Boolean = equalizer != null

        @OptIn(UnstableApi::class)
        fun applyRoomReverb(percent: Int) {
            pendingReverbPct = percent.coerceIn(0, 100)
            val svc = activeService
            val exo = svc?.player
            if (pendingReverbPct <= 2) {
                runCatching { presetReverb?.enabled = false }
                runCatching { presetReverb?.preset = PresetReverb.PRESET_NONE }
                runCatching { presetReverb?.release() }
                presetReverb = null
                runCatching { exo?.setAuxEffectInfo(AuxEffectInfo(0, 0f)) }
                return
            }
            if (presetReverb == null && exo != null) {
                val sid = exo.audioSessionId
                if (sid != C.AUDIO_SESSION_ID_UNSET && sid != 0) {
                    presetReverb = runCatching { PresetReverb(0, 0) }.getOrNull()
                }
            }
            val rev = presetReverb ?: return
            try {
                rev.preset = when {
                    pendingReverbPct < 35 -> PresetReverb.PRESET_SMALLROOM
                    pendingReverbPct < 60 -> PresetReverb.PRESET_MEDIUMROOM
                    pendingReverbPct < 80 -> PresetReverb.PRESET_LARGEHALL
                    else -> PresetReverb.PRESET_PLATE
                }
                rev.enabled = true
                exo?.setAuxEffectInfo(
                    AuxEffectInfo(rev.id, (pendingReverbPct / 100f).coerceIn(0.15f, 1.0f))
                )
            } catch (_: Exception) {
            }
        }

        @OptIn(UnstableApi::class)
        fun applyEqualizerBands(bandsDb: List<Float>) {
            pendingBandsDb = bandsDb
            val isFlat = bandsDb.all { kotlin.math.abs(it) < 0.25f }
            if (isFlat) {
                runCatching { equalizer?.enabled = false }
                runCatching { equalizer?.release() }
                equalizer = null
                runCatching { bassBoost?.enabled = false }
                runCatching { bassBoost?.release() }
                bassBoost = null
                return
            }
            val svc = activeService
            val exo = svc?.player
            if (equalizer == null && exo != null) {
                val sid = exo.audioSessionId
                if (sid != C.AUDIO_SESSION_ID_UNSET && sid != 0) {
                    equalizer = runCatching { Equalizer(0, sid) }.getOrNull()
                    bassBoost = runCatching { BassBoost(0, sid) }.getOrNull()
                }
            }
            val eq = equalizer ?: return
            try {
                eq.enabled = true
                val numBands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                for (i in 0 until numBands) {
                    val srcIdx = ((i.toFloat() * (bandsDb.size - 1)) / maxOf(1, numBands - 1))
                        .roundToInt()
                        .coerceIn(0, bandsDb.lastIndex)
                    val mb = (bandsDb[srcIdx] * 100f).roundToInt().coerceIn(minMb, maxMb)
                    eq.setBandLevel(i.toShort(), mb.toShort())
                }
                bassBoost?.let { bb ->
                    val bassGain = bandsDb.firstOrNull() ?: 0f
                    bb.enabled = bassGain > 0.5f
                    if (bb.strengthSupported && bassGain > 0.5f) {
                        bb.setStrength(
                            ((bassGain / 12f) * 800f).roundToInt().coerceIn(0, 1000).toShort()
                        )
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private val crossfadeTicker = object : Runnable {
        override fun run() {
            val exo = player
            if (exo != null && exo.isPlaying) {
                val dur = exo.duration
                val pos = exo.currentPosition
                val fadeMs = crossfadeSeconds * 1000L
                if (fadeMs > 0L && dur > fadeMs * 2 && pos >= 0L) {
                    val remain = dur - pos
                    val rawFrac = when {
                        remain in 1L..fadeMs -> (remain.toFloat() / fadeMs.toFloat()).coerceIn(
                            0.08f,
                            1f
                        )
                        pos < fadeMs -> (0.12f + 0.88f * (pos.toFloat() / fadeMs.toFloat())).coerceIn(
                            0.12f,
                            1f
                        )
                        else -> 1f
                    }
                    val mix = if (automixEnabled && rawFrac < 1f) {
                        com.swara.nativeapp.data.SwaraAutomixEngine.computeTransition(rawFrac)
                    } else {
                        null
                    }
                    val vol = mix?.outgoingVolume ?: rawFrac
                    val targetVol = (vol * userVolume).coerceIn(0f, 1f)
                    if (kotlin.math.abs(exo.volume - targetVol) > 0.02f) exo.volume = targetVol
                }
                val item = exo.currentMediaItem
                val curId = item?.mediaId.orEmpty()
                if (sponsorBlockEnabled && curId.isNotBlank() && curId == activeSponsorTrackId) {
                    val seg = activeSponsorSegments.firstOrNull { pos in it.startMs until (it.endMs - 300L) }
                    if (seg != null) exo.seekTo(seg.endMs)
                }
                val scrobbleAllowed = (listenBrainzEnabled && listenBrainzToken.isNotBlank()) ||
                    (lastFmEnabled && lastFmSessionKey.isNotBlank())
                if (scrobbleAllowed && item != null && curId.isNotBlank()) {
                    val reachedThreshold = pos >= 30_000L || (dur > 0L && pos >= dur / 2)
                    if (reachedThreshold && scrobbledTrackIds.add(curId)) {
                        val tr = Track(
                            id = curId,
                            title = item.mediaMetadata.title?.toString().orEmpty(),
                            artist = item.mediaMetadata.artist?.toString().orEmpty(),
                            artworkUrl = "",
                            durationMs = dur.coerceAtLeast(0L)
                        )
                        val lbTok = listenBrainzToken
                        val lbOn = listenBrainzEnabled && lbTok.isNotBlank()
                        val lfmOn = lastFmEnabled && lastFmSessionKey.isNotBlank()
                        val lfmKey = lastFmApiKey
                        val lfmSec = lastFmApiSecret
                        val lfmSk = lastFmSessionKey
                        cacheExecutor.execute {
                            if (lbOn) {
                                SwaraMediaEnhancements.submitListenBrainz(
                                    lbTok,
                                    tr,
                                    isPlayingNow = false
                                )
                            }
                            if (lfmOn) {
                                SwaraMediaEnhancements.submitLastFm(
                                    lfmKey,
                                    lfmSec,
                                    lfmSk,
                                    tr,
                                    isNowPlaying = false
                                )
                            }
                        }
                    }
                }
            }
            if (player != null) mainHandler.postDelayed(this, 160L)
        }
    }

    private fun toPlayableMediaItem(t: Track): MediaItem = MediaItem.Builder()
        .setMediaId(t.id)
        .setUri(trackUri(t.id))
        .setMediaMetadata(
            androidx.media3.common.MediaMetadata.Builder()
                .setTitle(t.title)
                .setArtist(t.artist)
                .setArtworkUri(Uri.parse(t.artworkUrl))
                .setIsPlayable(true)
                .setIsBrowsable(false)
                .build()
        )
        .build()

    private fun browsableItem(id: String, title: String, subtitle: String): MediaItem =
        MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setIsPlayable(false)
                    .setIsBrowsable(true)
                    .setMediaType(androidx.media3.common.MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS)
                    .build()
            )
            .build()

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        activeService = this
        ensurePlaybackNotificationChannel()
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(PLAYBACK_CHANNEL_ID)
                .setNotificationId(PLAYBACK_NOTIFICATION_ID)
                .build()
        )
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(
                "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"
            )
            .setAllowCrossProtocolRedirects(false)
            .setConnectTimeoutMs(8000)
            .setReadTimeoutMs(12000)

        val baseFactory = DefaultDataSource.Factory(this, httpFactory)

        val safeIdRegex = Regex("^[A-Za-z0-9_-]{1,64}$")
        val dataSourceFactory = ResolvingDataSource.Factory(baseFactory) { spec ->
            if (spec.uri.scheme != SCHEME) return@Factory spec
            val videoId = spec.uri.host.orEmpty()
            localTrackUris[videoId]?.let { localUri ->
                val metaTitle = trackMetaMap[videoId]?.first.orEmpty()
                if (com.swara.nativeapp.data.SwaraDsdAudio.isDsdFileName(localUri) ||
                    com.swara.nativeapp.data.SwaraDsdAudio.isDsdFileName(metaTitle)
                ) {
                    val dsdOut = java.io.File(cacheDir, "dsd_cache/$videoId.wav")
                    if (!dsdOut.exists() || dsdOut.length() <= 44L) {
                        val uriObj = Uri.parse(localUri)
                        contentResolver.openInputStream(uriObj)?.use { inp ->
                            com.swara.nativeapp.data.SwaraDsdAudio.transcodeStreamToPcmWav(
                                inp,
                                dsdOut
                            )
                        }
                    }
                    if (dsdOut.exists() && dsdOut.length() > 44L) {
                        activeSourceMap[videoId] = "Local DSD (24-bit/88.2kHz)"
                        return@Factory spec.withUri(Uri.fromFile(dsdOut))
                    }
                }
                activeSourceMap[videoId] = "Local Lossless"
                return@Factory spec.withUri(Uri.parse(localUri))
            }
            if (!safeIdRegex.matches(videoId)) {
                throw IOException("ID trek tidak valid")
            }
            val effectiveQuality = runCatching {
                val cm = getSystemService(CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                val caps = cm?.activeNetwork?.let { cm.getNetworkCapabilities(it) }
                if (caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true) {
                    audioQualityWifi
                } else {
                    audioQualityMobile
                }
            }.getOrDefault(audioQuality)
            if (videoModeEnabled) {
                val url = streamCache[videoId] ?: runBlocking {
                    yt.resolveVideoUrl(videoId, maxHeight = videoMaxHeight)
                }
                    .getOrElse { throw IOException(it.message ?: "Video tidak tersedia", it) }
                    .also { streamCache[videoId] = it }
                return@Factory spec.withUri(Uri.parse(url))
            }
            val downloadsDir = java.io.File(filesDir, "downloads")
            val offlineFile = java.io.File(downloadsDir, "$videoId.m4a")
            if (offlineFile.canonicalPath.startsWith(downloadsDir.canonicalPath + java.io.File.separator) &&
                offlineFile.exists() && offlineFile.length() > 1024L
            ) {
                return@Factory spec.withUri(Uri.fromFile(offlineFile))
            }
            val songCacheDir = java.io.File(cacheDir, "song_cache")
            val cachedFile = java.io.File(songCacheDir, "$videoId.m4a")
            if (!directSourceStreamEnabled &&
                songCacheEnabled &&
                cachedFile.canonicalPath.startsWith(songCacheDir.canonicalPath + java.io.File.separator) &&
                cachedFile.exists() && cachedFile.length() > 1024L
            ) {
                cachedFile.setLastModified(System.currentTimeMillis())
                return@Factory spec.withUri(Uri.fromFile(cachedFile))
            }
            val cachedUrl = streamCache[videoId]
            val url = cachedUrl ?: run {
                val modUrl = losslessModuleUrl
                val meta = trackMetaMap[videoId]
                val hiRes = if (modUrl.isNotBlank() && meta != null &&
                    (effectiveQuality == "high" || effectiveQuality == "lossless")
                ) {
                    val isDav = modUrl.contains("/dav", ignoreCase = true) || modUrl.endsWith("/")
                    (
                        if (isDav) {
                            com.swara.nativeapp.data.SwaraWebDavSource
                                .resolveAudioUrl(modUrl, "", "", meta.first, meta.second)?.first
                        } else {
                            null
                        }
                        ) ?: com.swara.nativeapp.data.SwaraHiResAudio
                        .resolveLosslessStreamUrl(modUrl, meta.first, meta.second)
                } else {
                    null
                }
                if (!hiRes.isNullOrBlank()) {
                    activeSourceMap[videoId] = "Lossless Addon"
                    hiRes
                } else {
                    val jioMatch = if (jiosaavnEnabled && meta != null && effectiveQuality != "low") {
                        com.swara.nativeapp.data.SwaraJioSaavnSource.resolveStreamUrl(
                            meta.first,
                            meta.second,
                            effectiveQuality
                        )
                    } else {
                        null
                    }
                    if (jioMatch != null) {
                        activeSourceMap[videoId] = "JioSaavn ${jioMatch.bitrateKbps}k"
                        jioMatch.streamUrl
                    } else {
                        activeSourceMap[videoId] = "YouTube Music"
                        val ytQuality = if (effectiveQuality == "lossless") "high" else effectiveQuality
                        runBlocking { yt.resolveAudioUrl(videoId, quality = ytQuality) }
                            .getOrElse { throw IOException(it.message ?: "Audio tidak tersedia", it) }
                    }
                }
            }.also { streamCache[videoId] = it }
            if (!directSourceStreamEnabled && songCacheEnabled && !cachedFile.exists()) {
                cacheExecutor.execute {
                    runCatching {
                        songCacheDir.mkdirs()
                        val tmp = java.io.File(songCacheDir, "$videoId.m4a.tmp")
                        val req = okhttp3.Request.Builder().url(url).build()
                        artHttpClient.newCall(req).execute().use { res ->
                            if (res.isSuccessful) {
                                res.body?.byteStream()?.use { inp ->
                                    tmp.outputStream().use { out -> inp.copyTo(out) }
                                }
                                if (tmp.length() > 1024L) tmp.renameTo(cachedFile) else tmp.delete()
                            }
                        }
                        enforceSongCacheLimit(applicationContext)
                    }
                }
            }
            spec.withUri(Uri.parse(url))
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 50_000, 800, 2_000)
            .build()

        val renderersFactory = object : androidx.media3.exoplayer.DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: android.content.Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): androidx.media3.exoplayer.audio.AudioSink =
                androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(true)
                    .setEnableAudioTrackPlaybackParams(true)
                    .build()
        }

        val exo = ExoPlayer.Builder(this, renderersFactory)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .apply {
                skipSilenceEnabled = SwaraPlaybackService.skipSilenceEnabled
                if (audioOffloadEnabled) applyAudioOffload(true)
            }

        exo.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                initEqualizer(audioSessionId)
                if (audioNormalizationEnabled) applyLoudnessNormalization(true)
                if (bitPerfectUsbEnabled) applyBitPerfectUsb(true)
            }

            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                val vid = exo.currentMediaItem?.mediaId.orEmpty()
                val src = activeSourceMap[vid] ?: if (vid.startsWith("loc_")) "Local Lossless" else "YouTube Music"
                latestTelemetry = SwaraHiResAudio.buildTelemetry(
                    applicationContext,
                    exo.audioFormat,
                    bitPerfectUsbEnabled,
                    src
                )
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updatePlaybackLocks(isPlaying)
                if (isPlaying && equalizer == null) {
                    initEqualizer(exo.audioSessionId)
                }
                refreshDynamicIsland()
                refreshWidget()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                refreshDynamicIsland()
                refreshWidget()
                activeSponsorSegments = emptyList()
                val trackId = mediaItem?.mediaId.orEmpty()
                activeSponsorTrackId = trackId
                if (trackId.isNotBlank()) {
                    scrobbledTrackIds.remove(trackId)
                    if (sponsorBlockEnabled && !trackId.startsWith("loc_")) {
                        cacheExecutor.execute {
                            val segs = SwaraMediaEnhancements.fetchSponsorSegments(trackId)
                            if (activeSponsorTrackId == trackId) activeSponsorSegments = segs
                        }
                    }
                    if ((listenBrainzEnabled && listenBrainzToken.isNotBlank()) ||
                        (lastFmEnabled && lastFmSessionKey.isNotBlank())
                    ) {
                        val tr = Track(
                            id = trackId,
                            title = mediaItem?.mediaMetadata?.title?.toString().orEmpty(),
                            artist = mediaItem?.mediaMetadata?.artist?.toString().orEmpty(),
                            artworkUrl = ""
                        )
                        val lbTok = listenBrainzToken
                        val lbOn = listenBrainzEnabled && lbTok.isNotBlank()
                        val lfmOn = lastFmEnabled && lastFmSessionKey.isNotBlank()
                        val lfmKey = lastFmApiKey
                        val lfmSec = lastFmApiSecret
                        val lfmSk = lastFmSessionKey
                        cacheExecutor.execute {
                            if (lbOn) {
                                SwaraMediaEnhancements.submitListenBrainz(
                                    lbTok,
                                    tr,
                                    isPlayingNow = true
                                )
                            }
                            if (lfmOn) {
                                SwaraMediaEnhancements.submitLastFm(
                                    lfmKey,
                                    lfmSec,
                                    lfmSk,
                                    tr,
                                    isNowPlaying = true
                                )
                            }
                        }
                    }
                }
                // Pre-warm artwork bitmap immediately so Dynamic Island & Widget covers render instantly
                mediaItem?.let { item ->
                    val url = item.mediaMetadata.artworkUri?.toString().orEmpty()
                        .ifBlank {
                            if (item.mediaId.isNotBlank()) "https://i.ytimg.com/vi/${item.mediaId}/hqdefault.jpg" else ""
                        }
                    if (url.isNotBlank() && !artCache.containsKey(url)) {
                        imgExecutor.execute {
                            fetchSafeBitmap(url)?.let { bmp ->
                                artCache[url] = bmp
                                mainHandler.post { refreshWidget() }
                            }
                        }
                    }
                }
                val timeline = exo.currentTimeline
                val curIdx = exo.currentMediaItemIndex
                val nextIdx = if (!timeline.isEmpty && curIdx in 0 until exo.mediaItemCount) {
                    timeline.getNextWindowIndex(curIdx, exo.repeatMode, exo.shuffleModeEnabled)
                } else {
                    C.INDEX_UNSET
                }
                if (nextIdx != C.INDEX_UNSET && nextIdx in 0 until exo.mediaItemCount) {
                    prefetchTrack(exo.getMediaItemAt(nextIdx).mediaId)
                }
                if (exo.repeatMode == Player.REPEAT_MODE_OFF && hasAtMostRemainingTracks(exo, 2)) {
                    enqueueRelatedContinuation(exo, playNextOnAdd = false)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && exo.repeatMode == Player.REPEAT_MODE_OFF && exo.mediaItemCount > 0) {
                    enqueueRelatedContinuation(exo, playNextOnAdd = true)
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                val failedId = exo.currentMediaItem?.mediaId
                if (failedId != null) streamCache.remove(failedId)
                // Auto-refresh expired stream URL once at saved position before skipping
                if (failedId != null && !failedId.startsWith("loc_") && retriedStreamIds.add(failedId)) {
                    val savedPos = exo.currentPosition.coerceAtLeast(0L)
                    cacheExecutor.execute {
                        val refreshed = runCatching {
                            runBlocking {
                                yt.resolveAudioUrl(
                                    failedId,
                                    quality = audioQuality,
                                    preferNewPipe = true
                                )
                            }
                        }.getOrNull()?.getOrNull()
                        mainHandler.post {
                            if (player !== exo) return@post
                            if (!refreshed.isNullOrBlank()) {
                                streamCache[failedId] = refreshed
                                exo.seekTo(savedPos)
                                exo.prepare()
                                exo.play()
                            } else if (exo.hasNextMediaItem()) {
                                exo.seekToNextMediaItem()
                                exo.prepare()
                                exo.play()
                            }
                        }
                    }
                    return
                }
                if (exo.hasNextMediaItem()) {
                    exo.seekToNextMediaItem()
                    exo.prepare()
                    exo.play()
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                refreshDynamicIsland()
                refreshWidget()
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                refreshDynamicIsland()
                refreshWidget()
            }
        })

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        player = exo
        mainHandler.post(crossfadeTicker)
        // Allow smartwatch, Bluetooth AVRCP, Android Auto, Wear OS, and SystemUI
        mediaSession = MediaLibrarySession.Builder(
            this,
            exo,
            object : MediaLibrarySession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult =
                    MediaSession.ConnectionResult.AcceptedResultBuilder(session).build()

                override fun onGetLibraryRoot(
                    session: MediaLibrarySession,
                    browser: MediaSession.ControllerInfo,
                    params: LibraryParams?
                ): ListenableFuture<LibraryResult<MediaItem>> =
                    Futures.immediateFuture(LibraryResult.ofItem(browsableItem("root", "Swara", "Music"), params))

                override fun onGetChildren(
                    session: MediaLibrarySession,
                    browser: MediaSession.ControllerInfo,
                    parentId: String,
                    page: Int,
                    pageSize: Int,
                    params: LibraryParams?
                ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
                    val prefs = getSharedPreferences("swara_native_prefs", MODE_PRIVATE)
                    val items: List<MediaItem> = when {
                        parentId == "root" -> {
                            val baseFolders = listOf(
                                browsableItem("liked", "Liked Songs", "Your favorites"),
                                browsableItem("recent", "Recently Played", "Listening history")
                            )
                            val plFolders = db.loadPlaylists(prefs).map { pl ->
                                browsableItem("pl:${pl.id}", pl.name, "${pl.tracks.size} songs")
                            }
                            baseFolders + plFolders
                        }
                        parentId == "liked" -> db.loadTrackList("liked", prefs).map(::toPlayableMediaItem)
                        parentId == "recent" -> db.loadTrackList("recent", prefs).map(::toPlayableMediaItem)
                        parentId.startsWith("pl:") -> {
                            val plId = parentId.removePrefix("pl:")
                            db.loadPlaylists(prefs).firstOrNull { it.id == plId }?.tracks.orEmpty().map(::toPlayableMediaItem)
                        }
                        else -> emptyList()
                    }
                    return Futures.immediateFuture(LibraryResult.ofItemList(ImmutableList.copyOf(items), params))
                }
            }
        )
            .setSessionActivity(sessionActivity)
            .build()
    }

    private fun ensurePlaybackNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val existing = nm.getNotificationChannel(PLAYBACK_CHANNEL_ID)
            if (existing == null || existing.importance == NotificationManager.IMPORTANCE_NONE) {
                val ch = NotificationChannel(
                    PLAYBACK_CHANNEL_ID,
                    "Swara Playback",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Kontrol pemutaran musik di notifikasi"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            SwaraWidgetProvider.ACTION_PLAY_PAUSE -> {
                val exo = player
                if (exo != null) {
                    if (exo.isPlaying) {
                        exo.pause()
                    } else {
                        if (exo.playbackState == Player.STATE_IDLE) exo.prepare()
                        exo.play()
                    }
                    refreshWidget()
                }
            }
            SwaraWidgetProvider.ACTION_NEXT -> {
                player?.let { exo ->
                    if (exo.hasNextMediaItem()) {
                        exo.seekToNextMediaItem()
                        if (exo.playbackState == Player.STATE_IDLE) exo.prepare()
                        exo.play()
                    }
                    refreshWidget()
                }
            }
            SwaraWidgetProvider.ACTION_PREV -> {
                player?.let { exo ->
                    exo.seekToPrevious()
                    if (exo.playbackState == Player.STATE_IDLE) exo.prepare()
                    exo.play()
                    refreshWidget()
                }
            }
            SwaraWidgetProvider.ACTION_SHUFFLE -> {
                player?.let { exo ->
                    exo.shuffleModeEnabled = !exo.shuffleModeEnabled
                    refreshWidget()
                }
            }
            SwaraWidgetProvider.ACTION_REPEAT -> {
                player?.let { exo ->
                    exo.repeatMode = when (exo.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                    refreshWidget()
                }
            }
            SwaraWidgetProvider.ACTION_TOGGLE_LIKE -> {
                val item = player?.currentMediaItem
                val tid = item?.mediaId.orEmpty()
                if (tid.isNotBlank() && !tid.startsWith("browse:")) {
                    val prefs = getSharedPreferences("swara_native_prefs", MODE_PRIVATE)
                    val curLiked = db.loadTrackList("liked", prefs).toMutableList()
                    val idx = curLiked.indexOfFirst { it.id == tid }
                    if (idx >= 0) {
                        curLiked.removeAt(idx)
                    } else {
                        curLiked.add(
                            0,
                            Track(
                                id = tid,
                                title = item?.mediaMetadata?.title?.toString().orEmpty(),
                                artist = item?.mediaMetadata?.artist?.toString().orEmpty(),
                                artworkUrl = item?.mediaMetadata?.artworkUri?.toString().orEmpty()
                            )
                        )
                    }
                    db.saveTrackList("liked", curLiked)
                    refreshWidget()
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun hasAtMostRemainingTracks(exo: ExoPlayer, maxRemaining: Int): Boolean {
        val timeline = exo.currentTimeline
        var idx = exo.currentMediaItemIndex
        if (timeline.isEmpty || idx == C.INDEX_UNSET) return true
        repeat(maxRemaining + 1) {
            idx = timeline.getNextWindowIndex(idx, exo.repeatMode, exo.shuffleModeEnabled)
            if (idx == C.INDEX_UNSET) return true
        }
        return false
    }

    private fun enqueueRelatedContinuation(exo: ExoPlayer, playNextOnAdd: Boolean) {
        val current = exo.currentMediaItem ?: return
        val videoId = current.mediaId
        val seedTitle = current.mediaMetadata.title?.toString().orEmpty()
        val seedArtist = current.mediaMetadata.artist?.toString().orEmpty()
        if (videoId.isBlank() || videoId.startsWith("loc_") || videoId.startsWith("browse:")) {
            if (playNextOnAdd && exo.mediaItemCount > 0) {
                exo.seekTo(0, 0L)
                exo.prepare()
                exo.play()
            }
            return
        }
        if (autoQueueInFlightForId == videoId && !playNextOnAdd) return
        autoQueueInFlightForId = videoId
        val tailStart = (exo.mediaItemCount - 40).coerceAtLeast(0)
        val initialExistingIds = (
            (tailStart until exo.mediaItemCount).map {
                exo.getMediaItemAt(it).mediaId
            } + videoId
            ).toSet()
        cacheExecutor.execute {
            val related = runCatching {
                runBlocking { yt.fetchRelatedTracks(videoId) }
            }.getOrDefault(emptyList())
            val relatedFresh = related.filter { it.id !in initialExistingIds && it.browseId.isBlank() }
            val fallbackSearch = if (relatedFresh.isEmpty() && (seedTitle.isNotBlank() || seedArtist.isNotBlank())) {
                runCatching {
                    runBlocking {
                        val q = if (seedArtist.isNotBlank()) "$seedArtist $seedTitle mix" else "$seedTitle mix"
                        yt.searchTracks(q.trim()).ifEmpty {
                            if (seedArtist.isNotBlank()) {
                                yt.searchTracks(
                                    seedArtist
                                )
                            } else {
                                emptyList()
                            }
                        }
                    }
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            val combinedPool = (relatedFresh + fallbackSearch).distinctBy { it.id }
            mainHandler.post {
                if (player !== exo) return@post
                val curTailStart = (exo.mediaItemCount - 40).coerceAtLeast(0)
                val existingIds = (
                    (curTailStart until exo.mediaItemCount).map {
                        exo.getMediaItemAt(it).mediaId
                    } + videoId
                    ).toSet()
                val fresh = combinedPool
                    .filter { it.id !in existingIds && it.browseId.isBlank() }
                    .shuffled()
                if (fresh.isNotEmpty()) {
                    val items = fresh.map { t ->
                        MediaItem.Builder()
                            .setMediaId(t.id)
                            .setUri(trackUri(t.id))
                            .setMediaMetadata(
                                androidx.media3.common.MediaMetadata.Builder()
                                    .setTitle(t.title)
                                    .setArtist(t.artist)
                                    .setArtworkUri(Uri.parse(t.artworkUrl))
                                    .build()
                            )
                            .build()
                    }
                    exo.addMediaItems(items)
                    if (playNextOnAdd || exo.playbackState == Player.STATE_ENDED) {
                        exo.seekToNextMediaItem()
                        exo.prepare()
                        exo.play()
                    }
                } else if (playNextOnAdd && exo.mediaItemCount > 0) {
                    exo.seekTo(0, 0L)
                    exo.prepare()
                    exo.play()
                }
                autoQueueInFlightForId = null
            }
        }
    }

    private fun refreshWidget() {
        val exo = player ?: return
        val item = exo.currentMediaItem
        val title = item?.mediaMetadata?.title?.toString().orEmpty().ifBlank { "Swara Music" }
        val artist = item?.mediaMetadata?.artist?.toString().orEmpty().ifBlank { "Tap to open player" }
        val artUrl = item?.mediaMetadata?.artworkUri?.toString().orEmpty()
            .ifBlank {
                val id = item?.mediaId.orEmpty()
                if (id.isNotBlank()) "https://i.ytimg.com/vi/$id/hqdefault.jpg" else ""
            }
        val bmp = if (artUrl.isNotBlank()) artCache[artUrl] else null
        val prefs = getSharedPreferences("swara_native_prefs", MODE_PRIVATE)
        val tid = item?.mediaId.orEmpty()
        val isLiked = tid.isNotBlank() && db.loadTrackList("liked", prefs).any { it.id == tid }
        SwaraWidgetProvider.updateAllWidgets(
            this,
            title,
            artist,
            exo.isPlaying,
            bmp,
            exo.shuffleModeEnabled,
            exo.repeatMode,
            exo.currentPosition,
            exo.duration,
            isLiked
        )
    }

    @OptIn(UnstableApi::class)
    private fun initEqualizer(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return
        try {
            equalizer?.release()
            bassBoost?.release()
            presetReverb?.release()
            virtualizer?.release()
            equalizer = null
            bassBoost = null
            presetReverb = null
            virtualizer = null
            // Keep pure untouched stereo AudioTrack unless an effect is actively requested
            if (pendingBandsDb.any { kotlin.math.abs(it) >= 0.25f }) {
                applyEqualizerBands(pendingBandsDb)
            }
            if (pendingReverbPct > 2) {
                applyRoomReverb(pendingReverbPct)
            }
            if (pending8D) {
                setSpatial8D(true)
            }
        } catch (_: Exception) {
            equalizer = null
            bassBoost = null
            presetReverb = null
            virtualizer = null
        }
    }

    private fun makeWaveform(dp: (Int) -> Int): LinearLayout {
        waveBars.clear()
        val heights = listOf(8, 16, 11, 14, 7)
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            heights.forEachIndexed { idx, h ->
                val bar = View(this@SwaraPlaybackService).apply {
                    background = GradientDrawable().apply {
                        setColor(accentColorInt)
                        cornerRadius = dp(2).toFloat()
                    }
                }
                waveBars.add(bar)
                addView(
                    bar,
                    LinearLayout.LayoutParams(dp(3), dp(h)).apply {
                        if (idx < heights.lastIndex) marginEnd = dp(3)
                    }
                )
            }
        }
    }

    private fun animateWaveBars() {
        val density = resources.displayMetrics.density
        val frames = arrayOf(
            intArrayOf(7, 15, 10, 17, 8),
            intArrayOf(13, 8, 17, 9, 14),
            intArrayOf(10, 17, 8, 14, 6),
            intArrayOf(16, 10, 14, 7, 12)
        )
        val cur = frames[waveStep % frames.size]
        waveStep++
        waveBars.forEachIndexed { idx, v ->
            val h = (cur[idx % cur.size] * density).roundToInt()
            val lp = v.layoutParams
            if (lp.height != h) {
                lp.height = h
                v.layoutParams = lp
            }
        }
    }

    private fun drawMediaIcon(kind: String, sizePx: Int, tintColor: Int = Color.WHITE): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintColor
            style = Paint.Style.FILL
        }
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintColor
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.09f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val s = sizePx.toFloat()
        when (kind) {
            "pause" -> {
                val w = s * 0.16f
                val r = s * 0.06f
                c.drawRoundRect(RectF(s * 0.27f, s * 0.2f, s * 0.27f + w, s * 0.8f), r, r, p)
                c.drawRoundRect(RectF(s * 0.57f, s * 0.2f, s * 0.57f + w, s * 0.8f), r, r, p)
            }
            "play" -> {
                val path = Path().apply {
                    moveTo(s * 0.30f, s * 0.20f)
                    lineTo(s * 0.80f, s * 0.50f)
                    lineTo(s * 0.30f, s * 0.80f)
                    close()
                }
                c.drawPath(path, p)
            }
            "prev" -> {
                c.drawRoundRect(
                    RectF(s * 0.20f, s * 0.24f, s * 0.29f, s * 0.76f),
                    s * 0.03f,
                    s * 0.03f,
                    p
                )
                val path = Path().apply {
                    moveTo(s * 0.78f, s * 0.24f)
                    lineTo(s * 0.34f, s * 0.50f)
                    lineTo(s * 0.78f, s * 0.76f)
                    close()
                }
                c.drawPath(path, p)
            }
            "next" -> {
                c.drawRoundRect(
                    RectF(s * 0.71f, s * 0.24f, s * 0.80f, s * 0.76f),
                    s * 0.03f,
                    s * 0.03f,
                    p
                )
                val path = Path().apply {
                    moveTo(s * 0.22f, s * 0.24f)
                    lineTo(s * 0.66f, s * 0.50f)
                    lineTo(s * 0.22f, s * 0.76f)
                    close()
                }
                c.drawPath(path, p)
            }
            "shuffle" -> {
                val path1 = Path().apply {
                    moveTo(s * 0.16f, s * 0.30f)
                    lineTo(s * 0.38f, s * 0.30f)
                    lineTo(s * 0.64f, s * 0.70f)
                    lineTo(s * 0.82f, s * 0.70f)
                }
                val path2 = Path().apply {
                    moveTo(s * 0.16f, s * 0.70f)
                    lineTo(s * 0.38f, s * 0.70f)
                    lineTo(s * 0.64f, s * 0.30f)
                    lineTo(s * 0.82f, s * 0.30f)
                }
                c.drawPath(path1, strokeP)
                c.drawPath(path2, strokeP)
                val head1 = Path().apply {
                    moveTo(s * 0.74f, s * 0.21f)
                    lineTo(s * 0.87f, s * 0.30f)
                    lineTo(s * 0.74f, s * 0.39f)
                    close()
                }
                val head2 = Path().apply {
                    moveTo(s * 0.74f, s * 0.61f)
                    lineTo(s * 0.87f, s * 0.70f)
                    lineTo(s * 0.74f, s * 0.79f)
                    close()
                }
                c.drawPath(head1, p)
                c.drawPath(head2, p)
            }
            "repeat", "repeat_one" -> {
                val topArc = Path().apply {
                    moveTo(s * 0.22f, s * 0.45f)
                    lineTo(s * 0.22f, s * 0.32f)
                    lineTo(s * 0.74f, s * 0.32f)
                }
                val botArc = Path().apply {
                    moveTo(s * 0.78f, s * 0.55f)
                    lineTo(s * 0.78f, s * 0.68f)
                    lineTo(s * 0.26f, s * 0.68f)
                }
                c.drawPath(topArc, strokeP)
                c.drawPath(botArc, strokeP)
                val hTop = Path().apply {
                    moveTo(s * 0.68f, s * 0.22f)
                    lineTo(s * 0.82f, s * 0.32f)
                    lineTo(s * 0.68f, s * 0.42f)
                    close()
                }
                val hBot = Path().apply {
                    moveTo(s * 0.32f, s * 0.58f)
                    lineTo(s * 0.18f, s * 0.68f)
                    lineTo(s * 0.32f, s * 0.78f)
                    close()
                }
                c.drawPath(hTop, p)
                c.drawPath(hBot, p)
                if (kind == "repeat_one") {
                    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = tintColor
                        textSize = s * 0.34f
                        textAlign = Paint.Align.CENTER
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                    }
                    c.drawText("1", s * 0.50f, s * 0.61f, tp)
                }
            }
        }
        return bmp
    }

    private fun refreshDynamicIsland() {
        val exo = player
        // Keep visible even when paused so tapping Pause doesn't make the Dynamic Island vanish.
        val shouldShow = dynamicIslandEnabled &&
            !appInForeground &&
            exo != null &&
            exo.currentMediaItem != null &&
            Settings.canDrawOverlays(this)

        if (!shouldShow) {
            hideDynamicIsland()
            return
        }

        val item = exo?.currentMediaItem ?: return
        val title = item.mediaMetadata.title?.toString().orEmpty().ifBlank { "Swara" }
        val artist = item.mediaMetadata.artist?.toString().orEmpty()
        val artUrl = item.mediaMetadata.artworkUri?.toString().orEmpty()
            .ifBlank {
                if (item.mediaId.isNotBlank()) "https://i.ytimg.com/vi/${item.mediaId}/hqdefault.jpg" else ""
            }

        if (islandRoot == null || lastBuiltExpanded != isIslandExpanded) {
            hideDynamicIsland()
            buildDynamicIsland(isIslandExpanded)
            lastBuiltExpanded = isIslandExpanded
        }

        titleView?.text = title
        artistView?.text = artist
        val iconSize = (28 * resources.displayMetrics.density).roundToInt()
        playPauseIcon?.setImageBitmap(
            drawMediaIcon(if (exo.isPlaying) "pause" else "play", iconSize)
        )
        val subIconSize = (22 * resources.displayMetrics.density).roundToInt()
        val dimColor = Color.parseColor("#88FFFFFF")
        shuffleIcon?.setImageBitmap(
            drawMediaIcon(
                "shuffle",
                subIconSize,
                if (exo.shuffleModeEnabled) accentColorInt else dimColor
            )
        )
        val repKind = if (exo.repeatMode == Player.REPEAT_MODE_ONE) "repeat_one" else "repeat"
        val repColor = if (exo.repeatMode == Player.REPEAT_MODE_OFF) dimColor else accentColorInt
        repeatIcon?.setImageBitmap(drawMediaIcon(repKind, subIconSize, repColor))

        if (artUrl.isNotBlank()) {
            val cached = artCache[artUrl]
            if (cached != null) {
                artView?.setImageBitmap(cached)
            } else {
                imgExecutor.execute {
                    val bmp = fetchSafeBitmap(artUrl) ?: run {
                        val safeId = item.mediaId.takeIf { Regex("^[A-Za-z0-9_-]{1,64}$").matches(it) }
                        if (safeId != null) fetchSafeBitmap("https://i.ytimg.com/vi/$safeId/hqdefault.jpg") else null
                    }
                    if (bmp != null) {
                        artCache[artUrl] = bmp
                        mainHandler.post { artView?.setImageBitmap(bmp) }
                    }
                }
            }
        }

        if (isIslandExpanded) updateExpandedProgress()
        mainHandler.removeCallbacks(ticker)
        mainHandler.post(ticker)
    }

    private val artHttpClient by lazy {
        okhttp3.OkHttpClient.Builder()
            .connectTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .callTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    private fun fetchSafeBitmap(rawUrl: String): android.graphics.Bitmap? {
        if (!rawUrl.startsWith("https://", ignoreCase = true)) return null
        return runCatching {
            val req = okhttp3.Request.Builder().url(rawUrl).build()
            artHttpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val body = res.body ?: return@use null
                val maxBytes = 5L * 1024L * 1024L
                if (body.contentLength() > maxBytes) return@use null
                val bytes = body.byteStream().use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n == -1) break
                        total += n
                        if (total > maxBytes) return@use null
                        out.write(buf, 0, n)
                    }
                    out.toByteArray()
                } ?: return@use null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
    }

    private fun buildDynamicIsland(expanded: Boolean) {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val density = resources.displayMetrics.density
        val dp = { v: Int -> (v * density).roundToInt() }

        val bg = GradientDrawable().apply {
            setColor(Color.BLACK)
            cornerRadius = dp(28).toFloat()
            setStroke(dp(1), Color.parseColor("#2AFFFFFF"))
        }

        val root = object : LinearLayout(this) {
            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (expanded && event.action == MotionEvent.ACTION_OUTSIDE) {
                    isIslandExpanded = false
                    refreshDynamicIsland()
                    return true
                }
                return super.onTouchEvent(event)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            background = bg
        }

        val roundedClip = { radiusDp: Int ->
            object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, dp(radiusDp).toFloat())
                }
            }
        }

        if (!expanded) {
            root.setPadding(dp(10), dp(6), dp(12), dp(6))
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val iv = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                outlineProvider = roundedClip(8)
                clipToOutline = true
                setBackgroundColor(Color.parseColor("#1A1A22"))
            }
            artView = iv
            row.addView(iv, LinearLayout.LayoutParams(dp(26), dp(26)))

            val spacer = View(this)
            row.addView(spacer, LinearLayout.LayoutParams(0, 1, 1f))

            row.addView(makeWaveform(dp))
            root.addView(row)
            root.setOnClickListener {
                isIslandExpanded = true
                refreshDynamicIsland()
            }
            titleView = null
            artistView = null
            elapsedView = null
            remainView = null
            squigglyProgressView = null
            playPauseIcon = null
            shuffleIcon = null
            repeatIcon = null
        } else {
            root.setPadding(dp(18), dp(16), dp(18), dp(14))

            val top = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val iv = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                outlineProvider = roundedClip(12)
                clipToOutline = true
                setBackgroundColor(Color.parseColor("#1A1A22"))
                setOnClickListener { openMainApp() }
            }
            artView = iv
            top.addView(iv, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(12) })

            val textCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setOnClickListener { openMainApp() }
            }
            val tvTitle = TextView(this).apply {
                setTextColor(Color.WHITE)
                textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            titleView = tvTitle
            val tvArtist = TextView(this).apply {
                setTextColor(Color.parseColor("#99FFFFFF"))
                textSize = 13f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            artistView = tvArtist
            textCol.addView(tvTitle)
            textCol.addView(tvArtist)
            top.addView(
                textCol,
                LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply {
                    marginEnd = dp(8)
                }
            )

            val wf = makeWaveform(dp).apply {
                setPadding(dp(8), dp(8), dp(6), dp(8))
                setOnClickListener {
                    isIslandExpanded = false
                    refreshDynamicIsland()
                }
            }
            top.addView(wf)

            val closeBtn = TextView(this).apply {
                text = "✕"
                setTextColor(Color.parseColor("#AAFFFFFF"))
                textSize = 15f
                setPadding(dp(8), dp(6), dp(2), dp(6))
                setOnClickListener {
                    isIslandExpanded = false
                    player?.pause()
                    player?.stop()
                    player?.clearMediaItems()
                    hideDynamicIsland()
                }
            }
            top.addView(closeBtn)
            root.addView(top)

            val progRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val tvElapsed = TextView(this).apply {
                setTextColor(Color.parseColor("#99FFFFFF"))
                textSize = 11f
                text = "0:00"
            }
            elapsedView = tvElapsed

            val pb = SquigglyIslandProgressView(this).apply {
                setAccentColor(accentColorInt)
            }
            squigglyProgressView = pb

            val tvRemain = TextView(this).apply {
                setTextColor(Color.parseColor("#99FFFFFF"))
                textSize = 11f
                text = "-0:00"
            }
            remainView = tvRemain

            progRow.addView(tvElapsed)
            progRow.addView(
                pb,
                LinearLayout.LayoutParams(0, dp(18), 1f).apply {
                    marginStart = dp(10)
                    marginEnd = dp(10)
                }
            )
            progRow.addView(tvRemain)
            root.addView(
                progRow,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(14)
                    bottomMargin = dp(10)
                }
            )

            val ctrlRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            val iconPx = dp(28)
            val subIconPx = dp(22)
            val makeIconBtn = { kind: String, sizePx: Int, onClick: () -> Unit ->
                ImageView(this).apply {
                    setImageBitmap(drawMediaIcon(kind, sizePx))
                    setPadding(dp(12), dp(4), dp(12), dp(2))
                    setOnClickListener { onClick() }
                }
            }
            val repBtn = makeIconBtn("repeat", subIconPx) {
                val exo = player ?: return@makeIconBtn
                exo.repeatMode = when (exo.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
                refreshDynamicIsland()
            }
            repeatIcon = repBtn
            ctrlRow.addView(repBtn)
            ctrlRow.addView(makeIconBtn("prev", iconPx) { player?.seekToPrevious() })
            val pBtn = makeIconBtn("pause", iconPx) {
                val exo = player ?: return@makeIconBtn
                if (exo.isPlaying) exo.pause() else exo.play()
            }
            playPauseIcon = pBtn
            ctrlRow.addView(pBtn)
            ctrlRow.addView(makeIconBtn("next", iconPx) { player?.seekToNextMediaItem() })
            val shufBtn = makeIconBtn("shuffle", subIconPx) {
                val exo = player ?: return@makeIconBtn
                exo.shuffleModeEnabled = !exo.shuffleModeEnabled
                refreshDynamicIsland()
            }
            shuffleIcon = shufBtn
            ctrlRow.addView(shufBtn)
            root.addView(ctrlRow)
        }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            dp(if (expanded) 340 else 190),
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(8)
        }
        runCatching {
            wm.addView(root, params)
            islandRoot = root
        }
    }

    private fun openMainApp() {
        isIslandExpanded = false
        hideDynamicIsland()
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        )
    }

    private fun updateExpandedProgress() {
        val exo = player ?: return
        val pos = exo.currentPosition.coerceAtLeast(0L)
        val dur = exo.duration.coerceAtLeast(0L)
        elapsedView?.text = fmt(pos)
        remainView?.text = if (dur > pos) "-${fmt(dur - pos)}" else "-0:00"
        val frac = if (dur > 0) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
        squigglyProgressView?.updateState(frac, exo.isPlaying)
    }

    private fun fmt(ms: Long): String {
        val s = (ms / 1000L).coerceAtLeast(0L)
        return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
    }

    private fun hideDynamicIsland() {
        mainHandler.removeCallbacks(ticker)
        waveBars.clear()
        val view = islandRoot ?: return
        runCatching {
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            wm.removeView(view)
        }
        islandRoot = null
        lastBuiltExpanded = null
        artView = null
        titleView = null
        artistView = null
        elapsedView = null
        remainView = null
        squigglyProgressView = null
        playPauseIcon = null
        shuffleIcon = null
        repeatIcon = null
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val exo = player
        if (exo == null || !exo.playWhenReady || exo.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        activeService = null
        updatePlaybackLocks(false)
        mainHandler.removeCallbacks(crossfadeTicker)
        hideDynamicIsland()
        try {
            equalizer?.release()
            bassBoost?.release()
            presetReverb?.release()
            virtualizer?.release()
            loudnessEnhancer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        bassBoost = null
        presetReverb = null
        virtualizer = null
        loudnessEnhancer = null
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        runCatching { imgExecutor.shutdownNow() }
        runCatching { cacheExecutor.shutdownNow() }
        super.onDestroy()
    }
}

private class SquigglyIslandProgressView(ctx: android.content.Context) : View(ctx) {
    private var fraction = 0f
    private var playing = false
    private var phase = 0f
    private var lastFrameMs = 0L
    private val density = ctx.resources.displayMetrics.density

    private val trackPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38FFFFFF")
        strokeWidth = 2.5f * density
        strokeCap = android.graphics.Paint.Cap.ROUND
        style = android.graphics.Paint.Style.STROKE
    }
    private val activePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2563EB")
        strokeWidth = 3f * density
        strokeCap = android.graphics.Paint.Cap.ROUND
        style = android.graphics.Paint.Style.STROKE
    }
    private val thumbPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = android.graphics.Paint.Style.FILL
    }
    private val wavePath = android.graphics.Path()

    fun setAccentColor(color: Int) {
        activePaint.color = color
        invalidate()
    }

    fun updateState(newFraction: Float, isPlaying: Boolean) {
        fraction = newFraction.coerceIn(0f, 1f)
        val wasPlaying = playing
        playing = isPlaying
        if (playing && !wasPlaying) lastFrameMs = android.os.SystemClock.uptimeMillis()
        invalidate()
    }

    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val cy = height / 2f
        if (w <= 0f) return
        val thumbX = fraction * w

        canvas.drawLine(thumbX, cy, w, cy, trackPaint)

        if (thumbX > 2f) {
            if (playing) {
                val now = android.os.SystemClock.uptimeMillis()
                val dt = if (lastFrameMs > 0L) ((now - lastFrameMs).coerceIn(0L, 64L)) / 1000f else 0.016f
                lastFrameMs = now
                phase = (phase + dt * 5.7f) % (2f * Math.PI.toFloat())
            }
            val amp = if (playing) 3.2f * density else 0f
            val freq = 0.055f / density * 3f
            wavePath.reset()
            wavePath.moveTo(0f, cy + kotlin.math.sin(phase.toDouble()).toFloat() * amp)
            var x = 0f
            val step = (3f * density).coerceAtLeast(2f)
            while (x < thumbX) {
                x = (x + step).coerceAtMost(thumbX)
                val y = cy + kotlin.math.sin((x * freq + phase).toDouble()).toFloat() * amp
                wavePath.lineTo(x, y)
            }
            canvas.drawPath(wavePath, activePaint)
        }

        canvas.drawCircle(
            thumbX.coerceIn(3f * density, w - 3f * density),
            cy,
            4f * density,
            thumbPaint
        )
        if (playing) postInvalidateOnAnimation()
    }
}
