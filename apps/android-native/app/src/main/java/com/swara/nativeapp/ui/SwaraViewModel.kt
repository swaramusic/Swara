package com.swara.nativeapp.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.swara.nativeapp.data.YouTubeMusicClient
import com.swara.nativeapp.model.LyricsData
import com.swara.nativeapp.model.SUPPORTED_COUNTRIES
import com.swara.nativeapp.model.Shelf
import com.swara.nativeapp.model.Track
import com.swara.nativeapp.model.UserPlaylist
import com.swara.nativeapp.model.stringsFor
import com.swara.nativeapp.playback.SwaraPlaybackService
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SwaraUiState(
    val homeShelves: List<Shelf> = emptyList(),
    val exploreShelves: List<Shelf> = emptyList(),
    val homeTracks: List<Track> = emptyList(),
    val searchResults: List<Track> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val likedTracks: List<Track> = emptyList(),
    val recentTracks: List<Track> = emptyList(),
    val downloadedTracks: List<Track> = emptyList(),
    val localTracks: List<Track> = emptyList(),
    val downloadingIds: Set<String> = emptySet(),
    val downloadDone: Int = 0,
    val downloadTotal: Int = 0,
    val downloadCurrentTitle: String = "",
    val downloadTreeUri: String = "",
    val downloadStatusBanner: String? = null,
    val playlists: List<UserPlaylist> = emptyList(),
    val followedArtists: List<String> = emptyList(),
    val openedArtistName: String? = null,
    val openedArtistImage: String = "",
    val openedArtistTracks: List<Track> = emptyList(),
    val isLoadingArtist: Boolean = false,
    val openedPlaylistTitle: String? = null,
    val openedPlaylistTracks: List<Track> = emptyList(),
    val isLoadingPlaylist: Boolean = false,
    val openedAlbumTitle: String? = null,
    val openedAlbumTracks: List<Track> = emptyList(),
    val isLoadingAlbum: Boolean = false,
    val excludedTrackIds: Set<String> = emptySet(),
    val streakDays: Int = 1,
    val totalPlays: Int = 0,
    val totalMinutes: Int = 0,
    val topArtists: List<Pair<String, Int>> = emptyList(),
    val topSongs: List<Pair<Track, Int>> = emptyList(),
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val isLoadingHome: Boolean = true,
    val isSearching: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val activeEqId: String = "flat",
    val eqBands: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val customEqPresets: List<com.swara.nativeapp.model.EqPreset> = emptyList(),
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val reverbPct: Int = 0,
    val soundStyle: String = "Normal",
    val volume: Float = 1.0f,
    val lyrics: LyricsData? = null,
    val isLoadingLyrics: Boolean = false,
    val activeMood: String = "Semua",
    val country: String = "ID",
    val language: String = "en",
    val themeMode: String = "dark",
    val audioQuality: String = "high",
    val artistImages: Map<String, String> = emptyMap(),
    val accentId: String = "cobalt",
    val customAccentHex: Long = 0xFF2563EBL,
    val dynamicIslandEnabled: Boolean = true,
    val discordRpcEnabled: Boolean = false,
    val discordToken: String = "",
    val discordUsername: String = "",
    val discordStatus: String = "Off",
    val discordShowButtons: Boolean = true,
    val discordTemplate: String = "app",
    val sleepTimerRemainingSec: Int = 0,
    val sleepAtEndOfTrack: Boolean = false,
    val isImportingPlaylist: Boolean = false,
    val listenRoomCode: String? = null,
    val listenIsHost: Boolean = false,
    val listenStatus: String? = null,
    val listenPeerCount: Int = 0,
    val identifyResults: List<Track> = emptyList(),
    val isIdentifying: Boolean = false,
    val songCacheEnabled: Boolean = true,
    val maxSongCacheMb: Int = 1126,
    val romanizeLyrics: Boolean = false,
    val translateLyrics: Boolean = false,
    val crossfadeSeconds: Int = 0,
    val skipSilenceEnabled: Boolean = false,
    val audioNormalizationEnabled: Boolean = false,
    val sponsorBlockEnabled: Boolean = true,
    val listenBrainzEnabled: Boolean = false,
    val listenBrainzToken: String = "",
    val lastFmEnabled: Boolean = false,
    val lastFmApiKey: String = "",
    val lastFmApiSecret: String = "",
    val lastFmSessionKey: String = "",
    val autoDownloadLikedWifi: Boolean = false,
    val contentFilterMode: String = "all",
    val filterAiContent: Boolean = false,
    val videoModeEnabled: Boolean = false,
    val videoMaxHeight: Int = 720,
    val automixEnabled: Boolean = false,
    val bitPerfectUsbEnabled: Boolean = false,
    val losslessModuleUrl: String = "",
    val audioQualityWifi: String = "high",
    val audioQualityMobile: String = "medium",
    val dynamicCoverColorArgb: Int? = null,
    val audioTelemetry: com.swara.nativeapp.data.AudioTelemetry = com.swara.nativeapp.data.AudioTelemetry(),
    val audioOffloadEnabled: Boolean = false,
    val jiosaavnEnabled: Boolean = true,
    val directSourceStreamEnabled: Boolean = false,
    val paletteStyle: String = "tonal",
    val listDensityCompact: Boolean = false,
    val cardCornerStyle: String = "medium",
    val showGreetingOnHome: Boolean = true,
    val showRecentOnHome: Boolean = true,
    val startPage: String = "home",
    val squigglySeekbarEnabled: Boolean = true,
    val autoplaySimilar: Boolean = true,
    val prevRestartsAfterSec: Int = 3,
    val seekDurationSec: Int = 10,
    val lyricsFontSize: String = "medium",
    val lyricsBlurInactive: Boolean = false,
    val lyricsOffsetMs: Int = 0,
    val autoScrollLyrics: Boolean = true,
    val tapLyricsToSeek: Boolean = true,
    val saveListenHistory: Boolean = true,
    val saveSearchHistory: Boolean = true,
    val hideVideoSongs: Boolean = false,
    val hideShortSongs: Boolean = false,
    val minSongDurationSec: Int = 30,
    val blockedArtists: Set<String> = emptySet(),
    val diagnosticLogging: Boolean = false,
    val maxImageCacheMb: Int = 256,
    val dailyPlayCounts: Map<String, Int> = emptyMap(),
    val customInkHex: Long = 0L,
    val islandTheme: String = "artwork",
    val islandShape: String = "square",
    val islandSize: String = "medium",
    val islandOpacity: Float = 1.0f,
    val islandShowArtist: Boolean = true,
    val islandShowLyrics: Boolean = true,
    val islandShowHeart: Boolean = true,
    val islandShowProgress: Boolean = true,
    val islandShowEqualizer: Boolean = true,
    val losslessModules: List<com.swara.nativeapp.data.SwaraMediaEnhancements.LosslessSourceModule> =
        emptyList(),
    val offlineScrobbleCount: Int = 0,
    val availableUpdate: AppUpdateInfo? = null,
    val updateDownloadPct: Int? = null,
    val errorMessage: String? = null
)

class SwaraViewModel(app: Application) : AndroidViewModel(app) {
    internal val yt = YouTubeMusicClient()
    internal val db by lazy { com.swara.nativeapp.data.SwaraDatabaseHelper(app) }
    internal val prefs =
        app.getSharedPreferences("swara_native_prefs", 0).also {
            if (it.contains("discord_token")) it.edit().remove("discord_token").apply()
        }
    internal val dlClient =
        okhttp3.OkHttpClient.Builder()
            .connectTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .callTimeout(0, java.util.concurrent.TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    internal val sseClient =
        okhttp3.OkHttpClient.Builder()
            .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(0, java.util.concurrent.TimeUnit.SECONDS)
            .callTimeout(0, java.util.concurrent.TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

    @Suppress("ktlint:standard:property-naming")
    internal val _ui =
        MutableStateFlow(
            SwaraUiState(
                likedTracks = loadTrackList("liked"),
                recentTracks = loadTrackList("recent"),
                downloadedTracks = loadTrackList("downloads"),
                localTracks =
                loadTrackList("local").also {
                    val uriObj =
                        runCatching {
                            org.json.JSONObject(
                                prefs.getString("local_uris", "{}")
                            )
                        }.getOrNull()
                    if (uriObj != null) {
                        it.forEach { t ->
                            val u = uriObj.optString(t.id)
                            if (u.isNotBlank()) SwaraPlaybackService.registerLocalTrack(t.id, u)
                        }
                    }
                },
                playlists = loadPlaylists(),
                followedArtists = loadFollowedArtists(),
                streakDays = prefs.getInt("streak_days", 1),
                totalPlays = prefs.getInt("total_plays", 0),
                totalMinutes = prefs.getInt("total_seconds", 0) / 60,
                topArtists = loadTopArtists(),
                country = prefs.getString("country", "ID") ?: "ID",
                language = prefs.getString("lang", "en") ?: "en",
                themeMode = prefs.getString("theme_mode", "dark") ?: "dark",
                audioQuality =
                (prefs.getString("audio_quality", "high") ?: "high").also {
                    SwaraPlaybackService.audioQuality = it
                },
                artistImages = loadArtistImages(),
                excludedTrackIds = loadExcludedTrackIds(),
                accentId = prefs.getString("accent", "cobalt") ?: "cobalt",
                customAccentHex = prefs.getLong("custom_accent_hex", 0xFF2563EBL),
                dynamicIslandEnabled = prefs.getBoolean("dynamic_island", true),
                discordRpcEnabled = prefs.getBoolean("discord_rpc_enabled", false),
                discordToken = "",
                discordUsername = prefs.getString("discord_username", "") ?: "",
                discordShowButtons = prefs.getBoolean("discord_show_buttons", true),
                discordTemplate = prefs.getString("discord_template", "app") ?: "app",
                songCacheEnabled =
                prefs.getBoolean("song_cache_enabled", true).also {
                    SwaraPlaybackService.songCacheEnabled = it
                },
                maxSongCacheMb =
                prefs.getInt("max_song_cache_mb", 1126).also {
                    SwaraPlaybackService.maxSongCacheMb = it
                },
                romanizeLyrics = prefs.getBoolean("romanize_lyrics", false),
                translateLyrics = prefs.getBoolean("translate_lyrics", false),
                crossfadeSeconds = prefs.getInt("crossfade_sec", 0).also {
                    SwaraPlaybackService.crossfadeSeconds = it
                },
                skipSilenceEnabled = prefs.getBoolean("skip_silence", false).also {
                    SwaraPlaybackService.skipSilenceEnabled = it
                },
                audioNormalizationEnabled = prefs.getBoolean("audio_norm", false).also {
                    SwaraPlaybackService.audioNormalizationEnabled = it
                },
                sponsorBlockEnabled = prefs.getBoolean("sponsor_block", true).also {
                    SwaraPlaybackService.sponsorBlockEnabled = it
                },
                listenBrainzEnabled = prefs.getBoolean("listenbrainz_enabled", false).also {
                    SwaraPlaybackService.listenBrainzEnabled = it
                },
                listenBrainzToken = (prefs.getString("listenbrainz_token", "") ?: "").also {
                    SwaraPlaybackService.listenBrainzToken = it
                },
                lastFmEnabled = prefs.getBoolean("lastfm_enabled", false).also {
                    SwaraPlaybackService.lastFmEnabled = it
                },
                lastFmApiKey = (prefs.getString("lastfm_api_key", "") ?: "").also {
                    SwaraPlaybackService.lastFmApiKey = it
                },
                lastFmApiSecret = (prefs.getString("lastfm_api_secret", "") ?: "").also {
                    SwaraPlaybackService.lastFmApiSecret = it
                },
                lastFmSessionKey = (prefs.getString("lastfm_sk", "") ?: "").also {
                    SwaraPlaybackService.lastFmSessionKey = it
                },
                autoDownloadLikedWifi = prefs.getBoolean("auto_dl_liked_wifi", false),
                customEqPresets = com.swara.nativeapp.data.SwaraMediaEnhancements.decodeEqPresets(
                    prefs.getString("custom_eq_presets", "[]") ?: "[]"
                ),
                automixEnabled = prefs.getBoolean("automix_enabled", false).also {
                    SwaraPlaybackService.automixEnabled = it
                },
                bitPerfectUsbEnabled = prefs.getBoolean("bit_perfect_usb", false).also {
                    SwaraPlaybackService.bitPerfectUsbEnabled = it
                },
                losslessModuleUrl = (prefs.getString("lossless_module_url", "") ?: "").also {
                    SwaraPlaybackService.losslessModuleUrl = it
                },
                audioQualityWifi = (prefs.getString("audio_quality_wifi", "high") ?: "high").also {
                    SwaraPlaybackService.audioQualityWifi = it
                },
                audioQualityMobile = (prefs.getString("audio_quality_mobile", "medium") ?: "medium").also {
                    SwaraPlaybackService.audioQualityMobile = it
                },
                contentFilterMode = prefs.getString("content_filter_mode", "all") ?: "all",
                filterAiContent = prefs.getBoolean("filter_ai_content", false),
                downloadTreeUri = prefs.getString("download_tree_uri", "") ?: "",
                audioOffloadEnabled = prefs.getBoolean("audio_offload", false).also {
                    SwaraPlaybackService.audioOffloadEnabled = it
                },
                jiosaavnEnabled = prefs.getBoolean("source_jiosaavn", true).also {
                    SwaraPlaybackService.jiosaavnEnabled = it
                },
                directSourceStreamEnabled = prefs.getBoolean("direct_source_stream", false).also {
                    SwaraPlaybackService.directSourceStreamEnabled = it
                },
                speed = prefs.getFloat("playback_speed", 1.0f).coerceIn(0.5f, 2.0f),
                pitch = prefs.getFloat("playback_pitch", 1.0f).coerceIn(0.5f, 2.0f),
                soundStyle = prefs.getString("sound_style", "Normal") ?: "Normal",
                paletteStyle = prefs.getString("palette_style", "tonal") ?: "tonal",
                listDensityCompact = prefs.getBoolean("list_density_compact", false),
                cardCornerStyle = prefs.getString("card_corner_style", "medium") ?: "medium",
                showGreetingOnHome = prefs.getBoolean("show_greeting_home", true),
                showRecentOnHome = prefs.getBoolean("show_recent_home", true),
                startPage = prefs.getString("start_page", "home") ?: "home",
                squigglySeekbarEnabled = prefs.getBoolean("squiggly_seekbar", true),
                autoplaySimilar = prefs.getBoolean("autoplay_similar", true),
                prevRestartsAfterSec = prefs.getInt("prev_restarts_after_sec", 3),
                seekDurationSec = prefs.getInt("seek_duration_sec", 10),
                lyricsFontSize = prefs.getString("lyrics_font_size", "medium") ?: "medium",
                lyricsBlurInactive = prefs.getBoolean("lyrics_blur_inactive", false),
                lyricsOffsetMs = prefs.getInt("lyrics_offset_ms", 0),
                autoScrollLyrics = prefs.getBoolean("auto_scroll_lyrics", true),
                tapLyricsToSeek = prefs.getBoolean("tap_lyrics_to_seek", true),
                saveListenHistory = prefs.getBoolean("save_listen_history", true),
                saveSearchHistory = prefs.getBoolean("save_search_history", true),
                hideVideoSongs = prefs.getBoolean("hide_video_songs", false),
                hideShortSongs = prefs.getBoolean("hide_short_songs", false),
                minSongDurationSec = prefs.getInt("min_song_duration_sec", 30),
                blockedArtists = prefs.getStringSet("blocked_artists", emptySet()) ?: emptySet(),
                diagnosticLogging = prefs.getBoolean("diagnostic_logging", false),
                maxImageCacheMb = prefs.getInt("max_image_cache_mb", 256),
                dailyPlayCounts = loadDailyPlayCounts(),
                customInkHex = prefs.getLong("custom_ink_hex", 0L),
                islandTheme = prefs.getString("island_theme", "artwork") ?: "artwork",
                islandShape = prefs.getString("island_shape", "square") ?: "square",
                islandSize = prefs.getString("island_size", "medium") ?: "medium",
                islandOpacity = prefs.getFloat("island_opacity", 1.0f).coerceIn(0.4f, 1f),
                islandShowArtist = prefs.getBoolean("island_show_artist", true),
                islandShowLyrics = prefs.getBoolean("island_show_lyrics", true),
                islandShowHeart = prefs.getBoolean("island_show_heart", true),
                islandShowProgress = prefs.getBoolean("island_show_progress", true),
                islandShowEqualizer = prefs.getBoolean("island_show_equalizer", true),
                losslessModules = loadInitialLosslessModules(),
                offlineScrobbleCount = com.swara.nativeapp.data.SwaraMediaEnhancements.countOfflineScrobbles(
                    prefs.getString("offline_scrobbles_json", "[]") ?: "[]"
                )
            )
        )
    val ui: StateFlow<SwaraUiState> = _ui.asStateFlow()

    @Suppress("ktlint:standard:property-naming")
    internal val _progress = MutableStateFlow(0L to 0L)
    val progress: StateFlow<Pair<Long, Long>> = _progress.asStateFlow()

    internal var controller: MediaController? = null
    private var lastLyricsTrackId: String? = null
    private var sleepJob: Job? = null
    private var sleepEndTrackId: String? = null
    internal var listenJob: Job? = null
    private var unshuffledQueue: List<Track> = emptyList()

    init {
        val savedQueue = loadTrackList("saved_queue_tracks")
        val savedIdx = prefs.getInt(
            "saved_queue_idx",
            0
        ).coerceIn(0, (savedQueue.size - 1).coerceAtLeast(0))
        val savedPos = prefs.getLong("saved_queue_pos", 0L).coerceAtLeast(0L)
        _ui.update {
            it.copy(
                topSongs = loadTopSongs(),
                searchHistory = loadSearchHistory(),
                queue = savedQueue,
                currentIndex = savedIdx,
                currentTrack = savedQueue.getOrNull(savedIdx)
            )
        }
        if (savedPos > 0L) _progress.value = savedPos to (savedQueue.getOrNull(savedIdx)?.durationMs ?: 0L)
        SwaraPlaybackService.dynamicIslandEnabled = _ui.value.dynamicIslandEnabled
        connectMediaController()
        loadHome()
        resolveMissingArtistImages(
            (
                _ui.value.followedArtists + _ui.value.topArtists.map {
                    it.first
                }
                ).distinct()
        )
        startProgressLoop()
        checkAppUpdatesOnStartup()
    }

    fun checkAppUpdatesOnStartup() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val curVer = runCatching {
                ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "1.0.0"
            }.getOrDefault("1.0.0")
            val upd = SwaraUpdater.checkLatestUpdate(curVer)
            if (upd != null) {
                _ui.update { it.copy(availableUpdate = upd) }
            }
        }
    }

    fun dismissAvailableUpdate() {
        _ui.update { it.copy(availableUpdate = null, updateDownloadPct = null) }
    }

    fun installAvailableUpdate(context: android.content.Context) {
        val upd = _ui.value.availableUpdate ?: return
        if (_ui.value.updateDownloadPct != null) return
        val apk = upd.apkUrl
        if (apk == null) {
            runCatching {
                context.startActivity(
                    android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse(upd.htmlUrl)
                    )
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(updateDownloadPct = 0) }
            val res = SwaraUpdater.downloadAndInstallApk(context, apk, upd.version) { pct ->
                _ui.update { it.copy(updateDownloadPct = pct) }
            }
            _ui.update { it.copy(updateDownloadPct = null) }
            res.onFailure { err ->
                _ui.update { it.copy(errorMessage = "Update failed: ${err.message ?: "Error"}") }
            }
        }
    }

    private fun connectMediaController() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, SwaraPlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener(
            {
                try {
                    val mc = future.get()
                    controller = mc
                    val st = _ui.value
                    if (st.speed != 1.0f || st.pitch != 1.0f) {
                        mc.setPlaybackParameters(
                            androidx.media3.common.PlaybackParameters(st.speed, st.pitch)
                        )
                    }
                    if (mc.mediaItemCount == 0 && st.queue.isNotEmpty()) {
                        val savedIdx = st.currentIndex.coerceIn(0, st.queue.lastIndex)
                        val savedPos = prefs.getLong("saved_queue_pos", 0L).coerceAtLeast(0L)
                        mc.setMediaItems(st.queue.map { it.toMediaItem() }, savedIdx, savedPos)
                        mc.prepare()
                    }
                    syncFromPlayer(mc)
                    mc.addListener(
                        object : Player.Listener {
                            override fun onEvents(player: Player, events: Player.Events) {
                                // Queue, current item, play state, shuffle and repeat all live in the
                                // service's player so they survive the app being closed.
                                syncFromPlayer(mc)
                            }

                            override fun onPlayerError(error: PlaybackException) {
                                _ui.update {
                                    it.copy(
                                        isPlaying = false,
                                        errorMessage = "Gagal memutar: ${error.cause?.message ?: error.errorCodeName}"
                                    )
                                }
                            }
                        }
                    )
                } catch (_: Exception) {
                }
            },
            ContextCompat.getMainExecutor(ctx)
        )
    }

    private fun startProgressLoop() {
        viewModelScope.launch {
            var tick = 0
            while (true) {
                controller?.let { mc ->
                    if (mc.isPlaying) {
                        val pos = mc.currentPosition.coerceAtLeast(0L)
                        val dur = mc.duration.coerceAtLeast(0L)
                        if (pos != _progress.value.first || dur != _progress.value.second) {
                            _progress.value = pos to dur
                        }
                        if (++tick % 10 == 0) {
                            prefs.edit().putLong("saved_queue_pos", pos).apply()
                            if (dur > 600_000L) {
                                val tid = mc.currentMediaItem?.mediaId
                                if (!tid.isNullOrBlank()) {
                                    val saved = if (pos in 15_000L..(dur - 15_000L)) pos else 0L
                                    prefs.edit().putLong("resume_pos_$tid", saved).apply()
                                }
                            }
                        }
                    }
                }
                delay(500)
            }
        }
    }

    fun loadHome() {
        viewModelScope.launch {
            _ui.update { it.copy(isLoadingHome = true, errorMessage = null) }
            try {
                val gl = _ui.value.country
                val hl = _ui.value.language
                val countryName =
                    com.swara.nativeapp.model.ENGLISH_COUNTRY_NAMES[gl]
                        ?: SUPPORTED_COUNTRIES.find { it.first == gl }?.second ?: gl
                val mood = _ui.value.activeMood
                val shelves =
                    if (mood == "Semua") {
                        coroutineScope {
                            val baseDef = async { yt.fetchHomeShelves(hl = hl, gl = gl) }
                            val chartsDef =
                                async {
                                    runCatching {
                                        yt.fetchChartShelves(
                                            hl = hl,
                                            gl = gl,
                                            countryName = countryName
                                        )
                                    }.getOrDefault(emptyList())
                                }
                            val tasteSeed = _ui.value.recentTracks.firstOrNull() ?: _ui.value.likedTracks.firstOrNull()
                            val similarDef =
                                async {
                                    if (tasteSeed != null) {
                                        runCatching {
                                            yt.fetchRelatedTracks(
                                                tasteSeed.id,
                                                hl = hl,
                                                gl = gl
                                            )
                                        }.getOrDefault(emptyList())
                                    } else {
                                        emptyList()
                                    }
                                }
                            val topArtist = _ui.value.topArtists.firstOrNull()?.first
                            val artistDef =
                                async {
                                    if (!topArtist.isNullOrBlank()) {
                                        runCatching {
                                            yt.searchTracks(
                                                topArtist,
                                                hl = hl,
                                                gl = gl
                                            )
                                        }.getOrDefault(emptyList())
                                    } else {
                                        emptyList()
                                    }
                                }
                            val newRelQuery = "New music $countryName 2026"
                            val newRelDef =
                                async {
                                    runCatching {
                                        yt.searchTracks(
                                            newRelQuery,
                                            hl = hl,
                                            gl = gl
                                        ).take(10)
                                    }.getOrDefault(emptyList())
                                }
                            val albumQuery = if (!topArtist.isNullOrBlank()) "Full Album $topArtist" else "Best album $countryName"
                            val albumDef =
                                async {
                                    runCatching {
                                        yt.searchTracks(
                                            albumQuery,
                                            hl = hl,
                                            gl = gl
                                        ).take(10)
                                    }.getOrDefault(emptyList())
                                }
                            val countryMixDef =
                                async {
                                    runCatching {
                                        yt.searchTracks(
                                            "Popular music $countryName",
                                            hl = hl,
                                            gl = gl
                                        ).take(10)
                                    }.getOrDefault(emptyList())
                                }

                            val base = baseDef.await()
                            val charts = chartsDef.await()
                            val similar = similarDef.await()
                            val artistTracks = artistDef.await()
                            val newReleases = newRelDef.await()
                            val albumTracks = albumDef.await()
                            val countryMix = countryMixDef.await()

                            val str = stringsFor(hl)
                            val out = mutableListOf<Shelf>()
                            if (tasteSeed != null && similar.size >= 2) {
                                out.add(
                                    Shelf(
                                        "${str.moreLike} ${tasteSeed.artist}",
                                        similar,
                                        isList = false
                                    )
                                )
                            }
                            if (!topArtist.isNullOrBlank() && artistTracks.size >= 2) {
                                out.add(
                                    Shelf(
                                        "${str.mixedForYou} • $topArtist",
                                        artistTracks.take(4),
                                        isList = true
                                    )
                                )
                            } else if (countryMix.isNotEmpty()) {
                                out.add(
                                    Shelf(
                                        "${str.mixedForYou} • $countryName",
                                        countryMix.take(4),
                                        isList = true
                                    )
                                )
                            }
                            if (albumTracks.size >= 2) {
                                out.add(Shelf(str.albumForYou, albumTracks, isList = false))
                            }
                            if (newReleases.isNotEmpty()) {
                                out.add(
                                    Shelf(
                                        "${str.newRelease} • $countryName",
                                        newReleases,
                                        isList = false
                                    )
                                )
                            }
                            if (gl == "ID") {
                                base.forEach { s ->
                                    val title =
                                        when {
                                            s.title.contains("Hujan", ignoreCase = true) ||
                                                s.title.contains("Perasaan", ignoreCase = true) ||
                                                s.title.contains("Suasana", ignoreCase = true) ||
                                                s.title.contains("Mood", ignoreCase = true) ||
                                                s.title.contains("Rain", ignoreCase = true) ||
                                                s.title.contains("Feeling", ignoreCase = true) -> null
                                            s.title.contains("Mix", ignoreCase = true) || s.title.contains("Pilihan", ignoreCase = true) -> str.mixedForYou
                                            s.title.contains("Trending", ignoreCase = true) -> str.trendingForYou
                                            s.title.contains("Album", ignoreCase = true) -> null
                                            else -> s.title
                                        } ?: return@forEach
                                    if (out.none { it.title == title }) {
                                        out.add(s.copy(title = title))
                                    }
                                }
                            }
                            charts.forEach { c ->
                                if (out.none { it.title == c.title }) out.add(c)
                            }
                            out
                        }
                    } else {
                        val enMood =
                            when (mood) {
                                "Santai" -> "chill"
                                "Energi" -> "energy"
                                "Fokus" -> "focus"
                                "Romantis" -> "romantic"
                                "Galau" -> "sad"
                                else -> mood
                            }
                        val moodTracks = yt.searchTracks(
                            "trending $enMood music $countryName",
                            hl = hl,
                            gl = gl
                        ).filter { it.browseId.isBlank() }
                        if (moodTracks.isNotEmpty()) {
                            listOf(
                                Shelf("Trending $enMood • $countryName", moodTracks, isList = true)
                            )
                        } else {
                            emptyList()
                        }
                    }
                val explore =
                    if (mood == "Semua") {
                        shelves.filter {
                            it.title.startsWith("Top") ||
                                it.title.startsWith("Trending") ||
                                it.tracks.any { t -> t.browseId.isNotBlank() }
                        }
                    } else {
                        emptyList()
                    }
                _ui.update {
                    it.copy(
                        homeShelves = shelves,
                        exploreShelves = explore.ifEmpty { it.exploreShelves },
                        homeTracks = shelves.flatMap { s -> s.tracks }.distinctBy { t -> t.id },
                        isLoadingHome = false
                    )
                }
                // Pre-warm resume & top 4 visible home tracks so Play feels instant
                _ui.value.recentTracks.firstOrNull()?.id?.let {
                    SwaraPlaybackService.prefetchTrack(
                        it
                    )
                }
                shelves.take(2).flatMap { it.tracks }.distinctBy { it.id }.take(4).forEach {
                    SwaraPlaybackService.prefetchTrack(it.id)
                }
            } catch (e: Exception) {
                _ui.update {
                    it.copy(
                        isLoadingHome = false,
                        errorMessage = "Gagal memuat Beranda. Cek koneksi internet lalu ketuk muat ulang."
                    )
                }
            }
        }
    }

    fun selectMood(mood: String) {
        if (_ui.value.activeMood == mood) return
        _ui.update { it.copy(activeMood = mood) }
        loadHome()
    }

    fun setCountry(code: String) {
        if (_ui.value.country == code) return
        prefs.edit().putString("country", code).apply()
        _ui.update { it.copy(country = code) }
        loadHome()
    }

    fun setLanguage(code: String) {
        if (_ui.value.language == code) return
        prefs.edit().putString("lang", code).apply()
        _ui.update { it.copy(language = code) }
        loadHome()
    }

    fun setDynamicIslandEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("dynamic_island", enabled).apply()
        SwaraPlaybackService.dynamicIslandEnabled = enabled
        SwaraPlaybackService.refreshIslandFromUi()
        _ui.update { it.copy(dynamicIslandEnabled = enabled) }
    }

    fun setThemeMode(mode: String) {
        prefs.edit().putString("theme_mode", mode).apply()
        _ui.update { it.copy(themeMode = mode) }
    }

    fun setAudioQuality(quality: String) {
        prefs.edit().putString("audio_quality", quality).apply()
        SwaraPlaybackService.audioQuality = quality
        SwaraPlaybackService.clearStreamCache()
        _ui.update { it.copy(audioQuality = quality) }
    }

    fun setAccent(accentId: String) {
        prefs.edit().putString("accent", accentId).apply()
        _ui.update { it.copy(accentId = accentId) }
    }

    fun setCustomAccent(argb: Long) {
        prefs.edit().putString("accent", "custom").putLong("custom_accent_hex", argb).apply()
        _ui.update { it.copy(accentId = "custom", customAccentHex = argb) }
    }

    fun cycleSleepTimer() {
        val st = _ui.value
        if (st.sleepAtEndOfTrack) {
            sleepJob?.cancel()
            sleepEndTrackId = null
            _ui.update { it.copy(sleepTimerRemainingSec = 0, sleepAtEndOfTrack = false) }
            controller?.volume = st.volume
            return
        }
        val currentMin = (st.sleepTimerRemainingSec + 59) / 60
        val nextMin =
            when {
                currentMin <= 0 -> 15
                currentMin <= 15 -> 30
                currentMin <= 30 -> 45
                currentMin <= 45 -> 60
                else -> -1 // End of track
            }
        sleepJob?.cancel()
        if (nextMin == -1) {
            sleepEndTrackId = st.currentTrack?.id
            _ui.update { it.copy(sleepTimerRemainingSec = 0, sleepAtEndOfTrack = true) }
            return
        }
        sleepEndTrackId = null
        _ui.update { it.copy(sleepTimerRemainingSec = nextMin * 60, sleepAtEndOfTrack = false) }
        sleepJob =
            viewModelScope.launch {
                while (_ui.value.sleepTimerRemainingSec > 0) {
                    delay(1000)
                    val rem = (_ui.value.sleepTimerRemainingSec - 1).coerceAtLeast(0)
                    _ui.update { it.copy(sleepTimerRemainingSec = rem) }
                    val baseVol = _ui.value.volume
                    if (rem in 1..10) {
                        controller?.volume = (baseVol * (rem / 10f)).coerceIn(0.05f, 1f)
                    } else if (rem == 0) {
                        controller?.pause()
                        controller?.volume = baseVol
                    }
                }
            }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val mc = controller ?: return
        if (fromIndex in 0 until mc.mediaItemCount && toIndex in 0 until mc.mediaItemCount && fromIndex != toIndex) {
            mc.moveMediaItem(fromIndex, toIndex)
        }
    }

    fun removeFromQueue(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount && index != mc.currentMediaItemIndex) {
            mc.removeMediaItem(index)
        }
    }

    private var searchJob: Job? = null

    fun search(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _ui.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob =
            viewModelScope.launch {
                delay(350) // debounce typing so stale results never overwrite newer ones
                _ui.update { it.copy(isSearching = true, errorMessage = null) }
                try {
                    val q = query.trim()
                    val rawTracks = yt.searchTracks(q, hl = _ui.value.language, gl = _ui.value.country)
                    val tracks = filterTracksByPrefs(rawTracks)
                    addSearchHistory(q)
                    _ui.update { it.copy(searchResults = tracks, isSearching = false) }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _ui.update { it.copy(isSearching = false, errorMessage = "Pencarian gagal. Cek koneksi internet.") }
                }
            }
    }

    fun removeSearchHistory(query: String) {
        val next = _ui.value.searchHistory.filterNot { it.equals(query, ignoreCase = true) }
        saveSearchHistory(next)
        _ui.update { it.copy(searchHistory = next) }
    }

    fun clearSearchHistory() {
        saveSearchHistory(emptyList())
        _ui.update { it.copy(searchHistory = emptyList()) }
    }

    private fun addSearchHistory(q: String) {
        if (!_ui.value.saveSearchHistory || q.length < 2) return
        val next = (
            listOf(q) + _ui.value.searchHistory.filterNot {
                it.equals(q, ignoreCase = true)
            }
            ).take(12)
        saveSearchHistory(next)
        _ui.update { it.copy(searchHistory = next) }
    }

    private fun saveSearchHistory(list: List<String>) {
        val arr = org.json.JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString("search_history", arr.toString()).apply()
    }

    private fun loadSearchHistory(): List<String> = runCatching {
        val arr = org.json.JSONArray(prefs.getString("search_history", "[]"))
        (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }.getOrDefault(emptyList())

    /** Handles Android "play X" (MEDIA_PLAY_FROM_SEARCH): search and play the first hit. */
    fun playFromSearch(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            val tracks = runCatching { yt.searchTracks(query.trim()) }.getOrDefault(emptyList())
            if (tracks.isEmpty()) {
                _ui.update { it.copy(errorMessage = "Lagu \"$query\" tidak ditemukan") }
            } else {
                // Wait briefly for the MediaController connection on cold start.
                repeat(20) { if (controller == null) delay(250) }
                playFromList(listOf(tracks.first()), 0)
            }
        }
    }

    val mediaController: MediaController?
        get() = controller

    fun playTrackById(videoId: String) {
        val clean = videoId.trim()
        if (!safeIdRegex.matches(clean)) return
        viewModelScope.launch {
            val hit = runCatching {
                yt.searchTracks(clean, hl = _ui.value.language, gl = _ui.value.country).firstOrNull()
            }.getOrNull()
                ?: Track(clean, "Swara Track", "YouTube Music", "https://i.ytimg.com/vi/$clean/hqdefault.jpg")
            repeat(20) { if (controller == null) delay(250) }
            playFromList(listOf(hit), 0)
        }
    }

    fun setVideoMode(enabled: Boolean) {
        SwaraPlaybackService.videoModeEnabled = enabled
        _ui.update { it.copy(videoModeEnabled = enabled) }
        reloadCurrentStreamForVideoMode()
    }

    fun setVideoMaxHeight(height: Int) {
        val h = if (height in listOf(360, 480, 720, 1080)) height else 720
        SwaraPlaybackService.videoMaxHeight = h
        _ui.update { it.copy(videoMaxHeight = h) }
        if (_ui.value.videoModeEnabled) reloadCurrentStreamForVideoMode()
    }

    private fun reloadCurrentStreamForVideoMode() {
        val mc = controller ?: return
        val cur = mc.currentMediaItem ?: return
        if (cur.mediaId.startsWith("loc_")) return
        val savedPos = mc.currentPosition.coerceAtLeast(0L)
        val wasPlaying = mc.isPlaying
        SwaraPlaybackService.clearStreamUrl(cur.mediaId)
        val items = (0 until mc.mediaItemCount).map { mc.getMediaItemAt(it) }
        val idx = mc.currentMediaItemIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
        mc.setMediaItems(items, idx, savedPos)
        mc.prepare()
        if (wasPlaying) mc.play()
    }

    fun buildSmartPlaylists(): List<UserPlaylist> {
        val st = _ui.value
        val out = mutableListOf<UserPlaylist>()
        val top = st.topSongs.map { it.first }
        if (top.isNotEmpty()) {
            out.add(UserPlaylist("smart_top", "Most Played", top, top.first().artworkUrl))
        }
        if (st.recentTracks.isNotEmpty()) {
            out.add(
                UserPlaylist(
                    "smart_recent",
                    "Recently Played",
                    st.recentTracks,
                    st.recentTracks.first().artworkUrl
                )
            )
        }
        val offline = (st.downloadedTracks + st.localTracks).distinctBy { it.id }
        if (offline.isNotEmpty()) {
            out.add(
                UserPlaylist("smart_offline", "Offline Ready", offline, offline.first().artworkUrl)
            )
        }
        return out
    }

    fun playFromList(tracks: List<Track>, index: Int) {
        if (index !in tracks.indices) return
        val mc =
            controller ?: run {
                _ui.update { it.copy(errorMessage = "Layanan audio belum siap, coba ketuk lagi") }
                return
            }
        _ui.update { it.copy(errorMessage = null) }
        tracks.forEach { SwaraPlaybackService.registerTrackMeta(it.id, it.title, it.artist) }
        val startMs = if (tracks.size == 1) {
            prefs.getLong(
                "resume_pos_${tracks[0].id}",
                0L
            ).coerceAtLeast(0L)
        } else {
            0L
        }
        mc.setMediaItems(tracks.map { it.toMediaItem() }, index, startMs)
        mc.prepare()
        mc.play()
        // Pre-warm next 2 tracks in queue for zero-wait transitions
        tracks.getOrNull(index + 1)?.id?.let { SwaraPlaybackService.prefetchTrack(it) }
        tracks.getOrNull(index + 2)?.id?.let { SwaraPlaybackService.prefetchTrack(it) }
        if (tracks.size == 1) {
            val seedId = tracks[0].id
            viewModelScope.launch {
                val related =
                    runCatching {
                        yt.fetchRelatedTracks(
                            seedId,
                            gl = _ui.value.country
                        )
                    }.getOrDefault(emptyList())
                val c = controller ?: return@launch
                if (related.isNotEmpty() && c.mediaItemCount == 1 && c.currentMediaItem?.mediaId == seedId) {
                    c.addMediaItems(related.map { it.toMediaItem() })
                }
            }
        }
    }

    fun playSingleWithRadio(track: Track) {
        playFromList(listOf(track), 0)
    }

    fun playNextList(tracks: List<Track>) {
        val mc = controller ?: return
        val playable = tracks.filter { it.browseId.isBlank() }
        if (playable.isEmpty()) return
        if (mc.mediaItemCount == 0) {
            playFromList(playable, 0)
            return
        }
        val insertIdx = (mc.currentMediaItemIndex + 1).coerceIn(0, mc.mediaItemCount)
        playable.reversed().forEach { t ->
            mc.addMediaItem(insertIdx, t.toMediaItem())
        }
    }

    fun addToQueue(track: Track) {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            playFromList(listOf(track), 0)
            return
        }
        val exists = (0 until mc.mediaItemCount).any { mc.getMediaItemAt(it).mediaId == track.id }
        if (!exists) mc.addMediaItem(track.toMediaItem())
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.playbackState == Player.STATE_IDLE) mc.prepare()
            mc.play()
        }
    }

    fun playNext() {
        controller?.seekToNextMediaItem()
    }

    fun playPrevious() {
        val mc = controller ?: return
        val restartSec = _ui.value.prevRestartsAfterSec
        if (restartSec > 0 && mc.currentPosition > restartSec * 1000L) {
            mc.seekTo(0L)
        } else {
            mc.seekToPrevious()
        }
    }

    private fun syncFromPlayer(mc: MediaController) {
        val queue = (0 until mc.mediaItemCount).map { mc.getMediaItemAt(it).toTrack() }
        val current = mc.currentMediaItem?.toTrack()
        val dur = mc.duration.coerceAtLeast(0L)
        if (queue.isNotEmpty()) {
            saveTrackList("saved_queue_tracks", queue.take(80))
            prefs.edit().putInt(
                "saved_queue_idx",
                mc.currentMediaItemIndex.coerceAtLeast(0)
            ).apply()
        }
        _ui.update {
            it.copy(
                queue = queue,
                currentIndex = mc.currentMediaItemIndex,
                currentTrack = current,
                isPlaying = mc.isPlaying,
                shuffleEnabled = if (unshuffledQueue.isNotEmpty()) true else mc.shuffleModeEnabled,
                repeatMode = mc.repeatMode,
                durationMs = dur
            )
        }
        if (current != null && current.id != lastLyricsTrackId) {
            lastLyricsTrackId = current.id
            if (current.artworkUrl.isNotBlank()) {
                viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    val req = okhttp3.Request.Builder().url(current.artworkUrl).build()
                    val bmp = runCatching {
                        dlClient.newCall(req).execute().use { res ->
                            if (!res.isSuccessful) {
                                null
                            } else {
                                res.body?.byteStream()?.let {
                                    android.graphics.BitmapFactory.decodeStream(it)
                                }
                            }
                        }
                    }.getOrNull()
                    val dom = bmp?.let {
                        com.swara.nativeapp.data.SwaraHiResAudio.extractDominantColor(
                            it
                        )
                    }
                    if (dom != null && _ui.value.currentTrack?.id == current.id) {
                        _ui.update { it.copy(dynamicCoverColorArgb = dom) }
                    }
                }
            }
            val updatedRecent = if (_ui.value.saveListenHistory) {
                (
                    listOf(current) + _ui.value.recentTracks.filterNot {
                        it.id == current.id
                    }
                    ).take(30)
            } else {
                _ui.value.recentTracks
            }
            _ui.update {
                it.copy(
                    recentTracks = updatedRecent,
                    lyrics = null,
                    isLoadingLyrics = true
                )
            }
            if (_ui.value.saveListenHistory) {
                saveTrackList("recent", updatedRecent)
                recordPlayStats(current)
            }
            viewModelScope.launch {
                val raw = yt.fetchLyrics(current.title, current.artist, (dur / 1000).toInt())
                val res = if (raw != null && _ui.value.translateLyrics) {
                    val trLines = kotlinx.coroutines.withContext(
                        kotlinx.coroutines.Dispatchers.IO
                    ) {
                        com.swara.nativeapp.data.SwaraMediaEnhancements.translateLyricsLines(
                            raw.lines,
                            _ui.value.language
                        )
                    }
                    raw.copy(lines = trLines)
                } else {
                    raw
                }
                if (_ui.value.currentTrack?.id == current.id) {
                    _ui.update { it.copy(lyrics = res, isLoadingLyrics = false) }
                }
            }
        }
        if (!mc.isPlaying && current != null && dur > 600_000L) {
            val pos = mc.currentPosition.coerceAtLeast(0L)
            val saved = if (pos in 15_000L..(dur - 15_000L)) pos else 0L
            prefs.edit().putLong("resume_pos_${current.id}", saved).apply()
        }
        if (_ui.value.sleepAtEndOfTrack && current != null && sleepEndTrackId != null && current.id != sleepEndTrackId) {
            sleepEndTrackId = null
            _ui.update { it.copy(sleepAtEndOfTrack = false) }
            mc.pause()
        }
        if (_ui.value.audioTelemetry != SwaraPlaybackService.latestTelemetry) {
            _ui.update { it.copy(audioTelemetry = SwaraPlaybackService.latestTelemetry) }
        }
        if (_ui.value.listenIsHost && _ui.value.listenRoomCode != null) {
            broadcastRoomState(current, mc.currentPosition, mc.isPlaying)
        }
    }

    fun identifyBySnippet(snippet: String) {
        if (snippet.isBlank()) return
        viewModelScope.launch {
            _ui.update { it.copy(isIdentifying = true, identifyResults = emptyList()) }
            val hits =
                runCatching {
                    yt.identifyBySnippet(snippet, _ui.value.language, _ui.value.country)
                }.getOrDefault(emptyList())
            _ui.update { it.copy(identifyResults = hits, isIdentifying = false) }
        }
    }

    internal val safeIdRegex = Regex("^[A-Za-z0-9_-]{1,64}$")
    internal val safeRoomRegex = Regex("^[A-Z0-9]{4,32}$")

    fun setRomanizeLyrics(enabled: Boolean) {
        prefs.edit().putBoolean("romanize_lyrics", enabled).apply()
        _ui.update { it.copy(romanizeLyrics = enabled) }
    }

    fun setTranslateLyrics(enabled: Boolean) {
        prefs.edit().putBoolean("translate_lyrics", enabled).apply()
        _ui.update { it.copy(translateLyrics = enabled) }
        val cur = _ui.value.lyrics ?: return
        if (enabled) {
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                val trLines = com.swara.nativeapp.data.SwaraMediaEnhancements.translateLyricsLines(
                    cur.lines,
                    _ui.value.language
                )
                _ui.update { st ->
                    if (st.lyrics == cur) {
                        st.copy(
                            lyrics = cur.copy(lines = trLines)
                        )
                    } else {
                        st
                    }
                }
            }
        } else {
            _ui.update { st ->
                st.copy(
                    lyrics = cur.copy(
                        lines = cur.lines.map {
                            it.copy(translated = null)
                        }
                    )
                )
            }
        }
    }

    fun setListenBrainz(enabled: Boolean, token: String) {
        val clean = token.trim()
        prefs.edit()
            .putBoolean("listenbrainz_enabled", enabled)
            .putString("listenbrainz_token", clean)
            .apply()
        SwaraPlaybackService.listenBrainzEnabled = enabled
        SwaraPlaybackService.listenBrainzToken = clean
        _ui.update { it.copy(listenBrainzEnabled = enabled, listenBrainzToken = clean) }
    }

    fun setLastFm(enabled: Boolean, apiKey: String, apiSecret: String, sessionKey: String) {
        val k = apiKey.trim()
        val s = apiSecret.trim()
        val sk = sessionKey.trim()
        prefs.edit()
            .putBoolean("lastfm_enabled", enabled)
            .putString("lastfm_api_key", k)
            .putString("lastfm_api_secret", s)
            .putString("lastfm_sk", sk)
            .apply()
        SwaraPlaybackService.lastFmEnabled = enabled
        SwaraPlaybackService.lastFmApiKey = k
        SwaraPlaybackService.lastFmApiSecret = s
        SwaraPlaybackService.lastFmSessionKey = sk
        _ui.update {
            it.copy(
                lastFmEnabled = enabled,
                lastFmApiKey = k,
                lastFmApiSecret = s,
                lastFmSessionKey = sk
            )
        }
    }

    fun setAutoDownloadLikedWifi(enabled: Boolean) {
        prefs.edit().putBoolean("auto_dl_liked_wifi", enabled).apply()
        _ui.update { it.copy(autoDownloadLikedWifi = enabled) }
    }

    fun setContentFilterMode(mode: String) {
        val m = if (mode in listOf("all", "sfw", "explicit")) mode else "all"
        prefs.edit().putString("content_filter_mode", m).apply()
        _ui.update { it.copy(contentFilterMode = m) }
    }

    fun setFilterAiContent(enabled: Boolean) {
        prefs.edit().putBoolean("filter_ai_content", enabled).apply()
        _ui.update { it.copy(filterAiContent = enabled) }
    }

    fun seekTo(posMs: Long) {
        controller?.seekTo(posMs.coerceAtLeast(0L))
    }

    fun toggleShuffle() {
        val next = !_ui.value.shuffleEnabled
        val mc = controller
        val curQueue = _ui.value.queue
        val curIdx = _ui.value.currentIndex.coerceIn(0, (curQueue.size - 1).coerceAtLeast(0))
        val curTrack = curQueue.getOrNull(curIdx)

        if (curQueue.size > 1 && curTrack != null && mc != null) {
            if (next) {
                unshuffledQueue = curQueue
                val newQueue = buildShuffledQueue(curQueue, curIdx)
                val upcoming = newQueue.drop(1)
                mc.shuffleModeEnabled = false
                if (curIdx > 0) mc.removeMediaItems(0, curIdx)
                if (mc.mediaItemCount > 1) mc.removeMediaItems(1, mc.mediaItemCount)
                if (upcoming.isNotEmpty()) mc.addMediaItems(upcoming.map { it.toMediaItem() })
                _ui.update { it.copy(shuffleEnabled = true, queue = newQueue, currentIndex = 0) }
                return
            } else if (unshuffledQueue.isNotEmpty()) {
                val restored = unshuffledQueue
                val restoredIdx = restored.indexOfFirst { it.id == curTrack.id }.coerceAtLeast(0)
                val before = restored.take(restoredIdx)
                val after = restored.drop(restoredIdx + 1)
                mc.shuffleModeEnabled = false
                if (mc.mediaItemCount > 1) mc.removeMediaItems(1, mc.mediaItemCount)
                if (after.isNotEmpty()) mc.addMediaItems(after.map { it.toMediaItem() })
                if (before.isNotEmpty()) mc.addMediaItems(0, before.map { it.toMediaItem() })
                unshuffledQueue = emptyList()
                _ui.update {
                    it.copy(
                        shuffleEnabled = false,
                        queue = restored,
                        currentIndex = restoredIdx
                    )
                }
                return
            }
        }
        mc?.shuffleModeEnabled = next
        _ui.update { it.copy(shuffleEnabled = next) }
    }

    fun cycleRepeat() {
        val next =
            when (_ui.value.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        controller?.repeatMode = next
        _ui.update { it.copy(repeatMode = next) }
    }

    fun toggleLike(track: Track) {
        val wasLiked = _ui.value.likedTracks.any { it.id == track.id }
        _ui.update { st ->
            val exists = st.likedTracks.any { it.id == track.id }
            val next = if (exists) {
                st.likedTracks.filterNot {
                    it.id == track.id
                }
            } else {
                listOf(track) + st.likedTracks
            }
            st.copy(likedTracks = next)
        }
        saveTrackList("liked", _ui.value.likedTracks)
        if (!wasLiked && _ui.value.autoDownloadLikedWifi &&
            _ui.value.downloadedTracks.none { it.id == track.id } &&
            isOnWifi()
        ) {
            downloadTrack(track)
        }
    }

    private fun isOnWifi(): Boolean = runCatching {
        val cm = getApplication<Application>().getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
            as? android.net.ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrDefault(false)

    internal fun saveTrackList(key: String, list: List<Track>) {
        db.saveTrackList(key, list)
    }

    private fun loadTrackList(key: String): List<Track> = db.loadTrackList(key, prefs)

    fun setDiscordRpcEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("discord_rpc_enabled", false).apply()
        _ui.update { it.copy(discordRpcEnabled = false) }
    }

    fun setDiscordToken(token: String) {}

    fun disconnectDiscord() {
        prefs.edit().remove(
            "discord_token"
        ).remove("discord_username").putBoolean("discord_rpc_enabled", false).apply()
        _ui.update {
            it.copy(
                discordRpcEnabled = false,
                discordToken = "",
                discordUsername = "",
                discordStatus = "Off"
            )
        }
    }

    fun setDiscordShowButtons(show: Boolean) {
        prefs.edit().putBoolean("discord_show_buttons", show).apply()
        _ui.update { it.copy(discordShowButtons = show) }
    }

    fun setDiscordTemplate(template: String) {
        prefs.edit().putString("discord_template", template).apply()
        _ui.update { it.copy(discordTemplate = template) }
    }

    fun dismissError() {
        _ui.update { it.copy(errorMessage = null) }
    }

    fun setJioSaavnEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("source_jiosaavn", enabled).apply()
        SwaraPlaybackService.jiosaavnEnabled = enabled
        SwaraPlaybackService.clearStreamCache()
        _ui.update { it.copy(jiosaavnEnabled = enabled) }
    }

    fun setDirectSourceStream(enabled: Boolean) {
        prefs.edit().putBoolean("direct_source_stream", enabled).apply()
        SwaraPlaybackService.directSourceStreamEnabled = enabled
        _ui.update { it.copy(directSourceStreamEnabled = enabled) }
    }

    fun setPaletteStyle(style: String) {
        prefs.edit().putString("palette_style", style).apply()
        _ui.update { it.copy(paletteStyle = style) }
    }

    fun setListDensityCompact(compact: Boolean) {
        prefs.edit().putBoolean("list_density_compact", compact).apply()
        _ui.update { it.copy(listDensityCompact = compact) }
    }

    fun setCardCornerStyle(style: String) {
        prefs.edit().putString("card_corner_style", style).apply()
        _ui.update { it.copy(cardCornerStyle = style) }
    }

    fun setShowGreetingOnHome(show: Boolean) {
        prefs.edit().putBoolean("show_greeting_home", show).apply()
        _ui.update { it.copy(showGreetingOnHome = show) }
    }

    fun setShowRecentOnHome(show: Boolean) {
        prefs.edit().putBoolean("show_recent_home", show).apply()
        _ui.update { it.copy(showRecentOnHome = show) }
    }

    fun setStartPage(page: String) {
        prefs.edit().putString("start_page", page).apply()
        _ui.update { it.copy(startPage = page) }
    }

    fun setSquigglySeekbarEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("squiggly_seekbar", enabled).apply()
        _ui.update { it.copy(squigglySeekbarEnabled = enabled) }
    }

    fun setAutoplaySimilar(enabled: Boolean) {
        prefs.edit().putBoolean("autoplay_similar", enabled).apply()
        _ui.update { it.copy(autoplaySimilar = enabled) }
    }

    fun setPrevRestartsAfterSec(sec: Int) {
        prefs.edit().putInt("prev_restarts_after_sec", sec).apply()
        _ui.update { it.copy(prevRestartsAfterSec = sec) }
    }

    fun setSeekDurationSec(sec: Int) {
        prefs.edit().putInt("seek_duration_sec", sec).apply()
        _ui.update { it.copy(seekDurationSec = sec) }
    }

    fun seekRelative(forward: Boolean) {
        val mc = controller ?: return
        val delta = _ui.value.seekDurationSec * 1000L * if (forward) 1L else -1L
        val dur = mc.duration.coerceAtLeast(0L)
        mc.seekTo((mc.currentPosition + delta).coerceIn(0L, if (dur > 0L) dur else Long.MAX_VALUE))
    }

    fun setLyricsFontSize(size: String) {
        prefs.edit().putString("lyrics_font_size", size).apply()
        _ui.update { it.copy(lyricsFontSize = size) }
    }

    fun setLyricsBlurInactive(blur: Boolean) {
        prefs.edit().putBoolean("lyrics_blur_inactive", blur).apply()
        _ui.update { it.copy(lyricsBlurInactive = blur) }
    }

    fun setLyricsOffsetMs(offsetMs: Int) {
        val clamped = offsetMs.coerceIn(-2000, 2000)
        prefs.edit().putInt("lyrics_offset_ms", clamped).apply()
        _ui.update { it.copy(lyricsOffsetMs = clamped) }
    }

    fun setAutoScrollLyrics(enabled: Boolean) {
        prefs.edit().putBoolean("auto_scroll_lyrics", enabled).apply()
        _ui.update { it.copy(autoScrollLyrics = enabled) }
    }

    fun setTapLyricsToSeek(enabled: Boolean) {
        prefs.edit().putBoolean("tap_lyrics_to_seek", enabled).apply()
        _ui.update { it.copy(tapLyricsToSeek = enabled) }
    }

    fun setSaveListenHistory(enabled: Boolean) {
        prefs.edit().putBoolean("save_listen_history", enabled).apply()
        _ui.update { it.copy(saveListenHistory = enabled) }
    }

    fun setSaveSearchHistory(enabled: Boolean) {
        prefs.edit().putBoolean("save_search_history", enabled).apply()
        _ui.update { it.copy(saveSearchHistory = enabled) }
    }

    fun setHideVideoSongs(hide: Boolean) {
        prefs.edit().putBoolean("hide_video_songs", hide).apply()
        _ui.update { it.copy(hideVideoSongs = hide) }
    }

    fun setHideShortSongs(hide: Boolean) {
        prefs.edit().putBoolean("hide_short_songs", hide).apply()
        _ui.update { it.copy(hideShortSongs = hide) }
    }

    fun setMinSongDurationSec(sec: Int) {
        prefs.edit().putInt("min_song_duration_sec", sec).apply()
        _ui.update { it.copy(minSongDurationSec = sec) }
    }

    fun blockArtist(artist: String) {
        val clean = artist.trim()
        if (clean.isBlank()) return
        val next = _ui.value.blockedArtists + clean
        prefs.edit().putStringSet("blocked_artists", next).apply()
        _ui.update { it.copy(blockedArtists = next) }
    }

    fun unblockArtist(artist: String) {
        val next = _ui.value.blockedArtists - artist
        prefs.edit().putStringSet("blocked_artists", next).apply()
        _ui.update { it.copy(blockedArtists = next) }
    }

    fun unblockTrack(trackId: String) {
        val next = _ui.value.excludedTrackIds - trackId
        prefs.edit().putStringSet("excluded_track_ids", next).apply()
        _ui.update { it.copy(excludedTrackIds = next) }
    }

    fun setDiagnosticLogging(enabled: Boolean) {
        prefs.edit().putBoolean("diagnostic_logging", enabled).apply()
        _ui.update { it.copy(diagnosticLogging = enabled) }
        appendDiagnosticLog(
            if (enabled) "Diagnostic logging enabled" else "Diagnostic logging disabled"
        )
    }

    fun setMaxImageCacheMb(mb: Int) {
        val clamped = mb.coerceIn(64, 1024)
        prefs.edit().putInt("max_image_cache_mb", clamped).apply()
        _ui.update { it.copy(maxImageCacheMb = clamped) }
    }

    fun appendDiagnosticLog(msg: String) {
        if (!_ui.value.diagnosticLogging) return
        val stamp = java.time.LocalTime.now().toString().take(8)
        val prev = prefs.getString("diagnostic_logs", "") ?: ""
        val lines = (prev.lines().filter { it.isNotBlank() } + "[$stamp] $msg").takeLast(120)
        prefs.edit().putString("diagnostic_logs", lines.joinToString("\n")).apply()
    }

    fun getDiagnosticLogs(): String = prefs.getString("diagnostic_logs", "") ?: ""

    fun clearDiagnosticLogs() {
        prefs.edit().remove("diagnostic_logs").apply()
    }

    private fun loadDailyPlayCounts(): Map<String, Int> = runCatching {
        val obj = org.json.JSONObject(prefs.getString("daily_play_counts", "{}") ?: "{}")
        buildMap {
            obj.keys().forEach { k -> put(k, obj.optInt(k, 0)) }
        }
    }.getOrDefault(emptyMap())

    private fun loadInitialLosslessModules(): List<com.swara.nativeapp.data.SwaraMediaEnhancements.LosslessSourceModule> {
        val raw = prefs.getString("lossless_modules_json", "") ?: ""
        val decoded = com.swara.nativeapp.data.SwaraMediaEnhancements.decodeLosslessModules(raw)
        if (decoded.isNotEmpty()) return decoded
        val legacyUrl = (prefs.getString("lossless_module_url", "") ?: "").trim()
        return if (legacyUrl.isNotBlank()) {
            listOf(
                com.swara.nativeapp.data.SwaraMediaEnhancements.LosslessSourceModule(
                    id = "mod_primary",
                    name = "Primary Lossless Source",
                    url = legacyUrl,
                    enabled = true
                )
            )
        } else {
            emptyList()
        }
    }

    internal fun filterTracksByPrefs(tracks: List<Track>): List<Track> {
        val st = _ui.value
        val base = com.swara.nativeapp.data.SwaraMediaEnhancements.filterTracksByContentMode(
            tracks,
            st.contentFilterMode,
            st.filterAiContent
        )
        return base.filter { t ->
            if (t.id in st.excludedTrackIds) return@filter false
            if (st.blockedArtists.any { a ->
                    t.artist.contains(
                        a,
                        ignoreCase = true
                    )
                }
            ) {
                return@filter false
            }
            if (st.hideVideoSongs && (
                    t.title.contains("official video", ignoreCase = true) ||
                        t.title.contains("music video", ignoreCase = true) ||
                        t.title.contains("(mv)", ignoreCase = true)
                    )
            ) {
                return@filter false
            }
            if (st.hideShortSongs && t.durationMs in 1L until (st.minSongDurationSec * 1000L)) {
                return@filter false
            }
            true
        }
    }

    fun setCustomInkHex(hex: Long) {
        prefs.edit().putLong("custom_ink_hex", hex).apply()
        _ui.update { it.copy(customInkHex = hex) }
    }

    fun setIslandTheme(theme: String) {
        prefs.edit().putString("island_theme", theme).apply()
        _ui.update { it.copy(islandTheme = theme) }
    }

    fun setIslandShape(shape: String) {
        prefs.edit().putString("island_shape", shape).apply()
        _ui.update { it.copy(islandShape = shape) }
    }

    fun setIslandSize(size: String) {
        prefs.edit().putString("island_size", size).apply()
        _ui.update { it.copy(islandSize = size) }
    }

    fun setIslandOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0.4f, 1f)
        prefs.edit().putFloat("island_opacity", clamped).apply()
        _ui.update { it.copy(islandOpacity = clamped) }
    }

    fun setIslandToggle(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
        _ui.update {
            when (key) {
                "island_show_artist" -> it.copy(islandShowArtist = value)
                "island_show_lyrics" -> it.copy(islandShowLyrics = value)
                "island_show_heart" -> it.copy(islandShowHeart = value)
                "island_show_progress" -> it.copy(islandShowProgress = value)
                "island_show_equalizer" -> it.copy(islandShowEqualizer = value)
                else -> it
            }
        }
    }

    fun addLosslessModule(name: String, url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        val mod = com.swara.nativeapp.data.SwaraMediaEnhancements.LosslessSourceModule(
            id = "mod_${System.currentTimeMillis()}",
            name = name.trim().ifBlank { "Addon Source" },
            url = cleanUrl,
            enabled = true
        )
        val next = _ui.value.losslessModules + mod
        saveAndSyncLosslessModules(next)
    }

    fun toggleLosslessModule(id: String, enabled: Boolean) {
        val next = _ui.value.losslessModules.map {
            if (it.id == id) {
                it.copy(
                    enabled = enabled
                )
            } else {
                it
            }
        }
        saveAndSyncLosslessModules(next)
    }

    fun removeLosslessModule(id: String) {
        val next = _ui.value.losslessModules.filterNot { it.id == id }
        saveAndSyncLosslessModules(next)
    }

    fun testLosslessModule(id: String) {
        val mod = _ui.value.losslessModules.firstOrNull { it.id == id } ?: return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val status = com.swara.nativeapp.data.SwaraHiResAudio.testLosslessModule(
                mod.url
            ).fold(
                onSuccess = { "OK: $it" },
                onFailure = { "Error: ${it.message ?: "Failed"}" }
            )
            val next = _ui.value.losslessModules.map {
                if (it.id == id) {
                    it.copy(
                        lastStatus = status
                    )
                } else {
                    it
                }
            }
            saveAndSyncLosslessModules(next)
        }
    }

    private fun saveAndSyncLosslessModules(
        modules: List<com.swara.nativeapp.data.SwaraMediaEnhancements.LosslessSourceModule>
    ) {
        val encoded = com.swara.nativeapp.data.SwaraMediaEnhancements.encodeLosslessModules(modules)
        val activeUrl = modules.firstOrNull { it.enabled }?.url.orEmpty()
        prefs.edit()
            .putString("lossless_modules_json", encoded)
            .putString("lossless_module_url", activeUrl)
            .apply()
        SwaraPlaybackService.losslessModuleUrl = activeUrl
        SwaraPlaybackService.clearStreamCache()
        _ui.update { it.copy(losslessModules = modules, losslessModuleUrl = activeUrl) }
    }

    fun flushOfflineScrobbles(onResult: (String) -> Unit = {}) {
        val token = _ui.value.listenBrainzToken
        if (token.isBlank()) {
            onResult("Set ListenBrainz token first")
            return
        }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val curJson = prefs.getString("offline_scrobbles_json", "[]") ?: "[]"
            val (flushed, remJson) = com.swara.nativeapp.data.SwaraMediaEnhancements.flushOfflineScrobbles(
                curJson,
                token
            )
            prefs.edit().putString("offline_scrobbles_json", remJson).apply()
            val remCount = com.swara.nativeapp.data.SwaraMediaEnhancements.countOfflineScrobbles(
                remJson
            )
            _ui.update { it.copy(offlineScrobbleCount = remCount) }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                onResult("Flushed $flushed scrobbles ($remCount remaining)")
            }
        }
    }

    override fun onCleared() {
        controller?.release()
        super.onCleared()
    }
}

internal fun Track.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(SwaraPlaybackService.trackUri(id)) // resolved to a stream URL inside the service
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setArtworkUri(Uri.parse(artworkUrl))
            .build()
    )
    .build()

private fun MediaItem.toTrack(): Track = Track(
    id = mediaId,
    title = mediaMetadata.title?.toString().orEmpty(),
    artist = mediaMetadata.artist?.toString().orEmpty(),
    artworkUrl = mediaMetadata.artworkUri?.toString().orEmpty()
)

private val allowedArtworkHosts =
    setOf(
        "i.ytimg.com",
        "lh3.googleusercontent.com",
        "yt3.googleusercontent.com",
        "music.youtube.com"
    )

internal fun sanitizeRemoteArtworkUrl(raw: String): String {
    val parsed = runCatching { java.net.URI(raw) }.getOrNull() ?: return ""
    val host = parsed.host?.lowercase() ?: return ""
    return if (parsed.scheme == "https" && host in allowedArtworkHosts) raw else ""
}

internal fun buildShuffledQueue(queue: List<Track>, currentIndex: Int): List<Track> {
    if (queue.size <= 1) return queue
    val idx = currentIndex.coerceIn(0, queue.lastIndex)
    val current = queue[idx]
    val upcoming = queue.filterIndexed { i, _ -> i != idx }.shuffled()
    return listOf(current) + upcoming
}
