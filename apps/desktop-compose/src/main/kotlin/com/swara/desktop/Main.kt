package com.swara.desktop

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.zIndex
import com.swara.core.domain.ScrobbleEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jetbrains.skia.Image as SkiaImage
import java.awt.FileDialog
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

// Exact Swara Android Accent Presets (Track.kt)
private data class DesktopAccent(val id: String, val name: String, val primary: Color, val glow: Color)

private val BUILTIN_ACCENTS = listOf(
    DesktopAccent("cobalt", "Electric Cobalt", Color(0xFF2563EB), Color(0xFF101C36)),
    DesktopAccent("sakura", "Sakura Neon", Color(0xFFFF3B6B), Color(0xFF2B1324)),
    DesktopAccent("matcha", "Matcha Mint", Color(0xFF10B981), Color(0xFF0E2620)),
    DesktopAccent("tangerine", "Sunset Amber", Color(0xFFF97316), Color(0xFF2B180E)),
)

private val SUPPORTED_REGIONS = listOf("ID" to "Indonesia", "US" to "United States", "GB" to "United Kingdom", "JP" to "Japan", "KR" to "South Korea", "MY" to "Malaysia", "SG" to "Singapore")
private val SUPPORTED_LANGUAGES = listOf("en" to "English", "id" to "Indonesia", "ja" to "日本語", "ko" to "한국어", "ms" to "Melayu")

private val artworkCache = ConcurrentHashMap<String, ImageBitmap>()
private val artworkHttp = OkHttpClient.Builder()
    .dispatcher(okhttp3.Dispatcher().apply { maxRequests = 32; maxRequestsPerHost = 16 })
    .connectTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
    .readTimeout(12, java.util.concurrent.TimeUnit.SECONDS)
    .build()

@Composable
fun rememberArtwork(url: String, fallbackVideoId: String = ""): ImageBitmap? {
    val key = url.ifBlank { if (fallbackVideoId.length == 11) "https://i.ytimg.com/vi/$fallbackVideoId/hqdefault.jpg" else "" }
    var bmp by remember(key) { mutableStateOf(if (key.isNotEmpty()) artworkCache[key] else null) }
    LaunchedEffect(key) {
        if (bmp == null && key.isNotBlank()) {
            val loaded = withContext(Dispatchers.IO) {
                val candidates = buildList {
                    if (url.isNotBlank()) add(url)
                    if (fallbackVideoId.length == 11) {
                        val ytFallback = "https://i.ytimg.com/vi/$fallbackVideoId/hqdefault.jpg"
                        if (ytFallback != url) add(ytFallback)
                    }
                }
                for (candidate in candidates) {
                    val img = runCatching {
                        val req = Request.Builder()
                            .url(candidate)
                            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                            .build()
                        artworkHttp.newCall(req).execute().use { res ->
                            if (!res.isSuccessful) return@use null
                            val bytes = res.body?.bytes() ?: return@use null
                            SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
                        }
                    }.getOrNull()
                    if (img != null) return@withContext img
                }
                null
            }
            if (loaded != null) {
                artworkCache[key] = loaded
                bmp = loaded
            }
        }
    }
    return bmp
}

private enum class NavTab {
    HOME, SEARCH, LIBRARY, HISTORY, DOWNLOADS, PLAYLIST, CONNECT, STATS, SETTINGS
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "%d:%02d".format(m, s)
}

class DynamicIslandState {
    var enabled by mutableStateOf(true)
    var track by mutableStateOf<DesktopTrack?>(null)
    var isPlaying by mutableStateOf(false)
    var isBuffering by mutableStateOf(false)
    var posMs by mutableStateOf(0L)
    var durationMs by mutableStateOf(0L)
    var primaryColor by mutableStateOf(Color(0xFF2563EB))
    var onTogglePlay: () -> Unit = {}
    var onPrev: () -> Unit = {}
    var onNext: () -> Unit = {}
}

fun main() = application {
    val windowIcon = remember {
        runCatching { BitmapPainter(useResource("logo.png", ::loadImageBitmap)) }.getOrNull()
    }
    val windowState = rememberWindowState(width = 1240.dp, height = 780.dp)
    val trayState = rememberTrayState()
    val islandState = remember { DynamicIslandState() }

    if (windowIcon != null) {
        Tray(
            state = trayState,
            icon = windowIcon,
            tooltip = islandState.track?.let { "Swara - ${it.title}" } ?: "Swara Desktop",
            menu = {
                Item(if (islandState.isPlaying) "Pause" else "Play", onClick = { islandState.onTogglePlay() })
                Item("Next Track", onClick = { islandState.onNext() })
                Item("Previous Track", onClick = { islandState.onPrev() })
                Separator()
                Item(if (windowState.isMinimized) "Show Swara" else "Minimize Swara", onClick = { windowState.isMinimized = !windowState.isMinimized })
                Item("Quit Swara", onClick = ::exitApplication)
            }
        )
    }

    Window(
        onCloseRequest = ::exitApplication,
        title = "Swara",
        icon = windowIcon,
        undecorated = true,
        state = windowState,
    ) {
        var isCustomMaximized by remember { mutableStateOf(true) }
        var savedBounds by remember { mutableStateOf<Rectangle?>(null) }

        LaunchedEffect(Unit) {
            val maxBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
            savedBounds = Rectangle(
                maxBounds.x + (maxBounds.width - 1200).coerceAtLeast(0) / 2,
                maxBounds.y + (maxBounds.height - 760).coerceAtLeast(0) / 2,
                1200.coerceAtMost(maxBounds.width),
                760.coerceAtMost(maxBounds.height)
            )
            window.bounds = maxBounds
        }

        fun toggleMaximize() {
            val maxBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
            if (isCustomMaximized) {
                window.bounds = savedBounds ?: Rectangle(maxBounds.x + 80, maxBounds.y + 40, 1200, 760)
                isCustomMaximized = false
            } else {
                savedBounds = window.bounds
                window.bounds = maxBounds
                isCustomMaximized = true
            }
        }

        SwaraDesktopApp(
            isMaximized = isCustomMaximized,
            islandState = islandState,
            onMinimize = { windowState.isMinimized = true },
            onToggleMaximize = ::toggleMaximize,
            onClose = ::exitApplication,
            draggableBar = { content ->
                WindowDraggableArea(modifier = Modifier.fillMaxWidth()) { content() }
            }
        )
    }

    if (islandState.enabled && islandState.track != null) {
        var expanded by remember { mutableStateOf(false) }
        val pillWidth by animateDpAsState(if (expanded) 344.dp else 232.dp, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        val pillHeight by animateDpAsState(if (expanded) 92.dp else 40.dp, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        val islandWindowState = rememberWindowState(width = 360.dp, height = 108.dp)

        Window(
            onCloseRequest = { islandState.enabled = false },
            title = "Swara Dynamic Island",
            undecorated = true,
            transparent = true,
            alwaysOnTop = true,
            resizable = false,
            focusable = false,
            state = islandWindowState,
        ) {
            LaunchedEffect(islandState.enabled, islandState.track?.id) {
                val maxBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
                window.setLocation(maxBounds.x + (maxBounds.width - 360) / 2, maxBounds.y + 8)
                window.isAlwaysOnTop = true
                window.toFront()
            }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                val tr = islandState.track ?: return@Box
                val bmp = rememberArtwork(tr.artworkUrl)
                Surface(
                    shape = RoundedCornerShape(if (expanded) 22.dp else 999.dp),
                    color = Color(0xFF0A0E17),
                    shadowElevation = 12.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .size(pillWidth, pillHeight)
                        .clickable { expanded = !expanded }
                ) {
                    if (!expanded) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFF152033))) {
                                if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                            CenteredText(
                                tr.title,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            if (islandState.isBuffering) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                            } else if (islandState.isPlaying) {
                                AnimatedEqualizerBars(islandState.primaryColor)
                            } else {
                                Icon(Icons.Rounded.Pause, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF152033))) {
                                    if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    CenteredText(tr.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    CenteredText(tr.artist, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 1)
                                }
                                IconButton(onClick = { islandState.onPrev() }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(islandState.primaryColor)
                                        .clickable { islandState.onTogglePlay() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(if (islandState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(17.dp))
                                }
                                IconButton(onClick = { islandState.onNext() }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { islandState.enabled = false }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Rounded.Close, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(14.dp))
                                }
                            }
                            val frac = if (islandState.durationMs > 0L) (islandState.posMs.toFloat() / islandState.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                                color = islandState.primaryColor,
                                trackColor = Color.White.copy(alpha = 0.14f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwaraDesktopApp(
    isMaximized: Boolean,
    islandState: DynamicIslandState,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    draggableBar: @Composable (@Composable () -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val ytClient = remember { YouTubeMusicDesktopClient() }
    val initial = remember { DesktopStorage.load() }

    // Theme & Settings (Persisted)
    var themeMode by remember { mutableStateOf(initial.themeMode) }
    var accentId by remember { mutableStateOf(initial.accentId) }
    var audioQuality by remember { mutableStateOf(initial.audioQuality) }
    var country by remember { mutableStateOf(initial.country) }
    var language by remember { mutableStateOf(initial.language) }
    var romanizeLyrics by remember { mutableStateOf(initial.romanizeLyrics) }
    var showSidebar by remember { mutableStateOf(false) }

    val activeAccent = BUILTIN_ACCENTS.find { it.id == accentId } ?: BUILTIN_ACCENTS.first()
    val isLight = themeMode == "light"

    val discordRpc = remember { SwaraDiscordRpc() }
    var discordRpcEnabled by remember { mutableStateOf(true) }
    var crossfadeSec by remember { mutableStateOf(0) }
    var replayGainEnabled by remember { mutableStateOf(false) }
    var dynamicArtColorEnabled by remember { mutableStateOf(true) }
    var listenBrainzToken by remember { mutableStateOf(SwaraCredentialVault.loadAll()["listenbrainz_token"].orEmpty()) }
    var hideExplicit by remember { mutableStateOf(false) }
    var hideAiTracks by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var searchSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var showSuggestions by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    var audioOutputDevices by remember { mutableStateOf(listOf("System Default")) }
    var selectedAudioDevice by remember { mutableStateOf("System Default") }
    var sourceModules by remember { mutableStateOf(SwaraSourceModules.load()) }
    var bitPerfectEnabled by remember { mutableStateOf(true) }
    var skipSilenceEnabled by remember { mutableStateOf(false) }
    var stopAfterThisTrack by remember { mutableStateOf(false) }
    var showPipelineStatsDialog by remember { mutableStateOf(false) }
    var pipelineStats by remember { mutableStateOf(AudioPipelineStats()) }

    val bgColor by animateColorAsState(
        targetValue = when (themeMode) {
            "light" -> Color(0xFFF2F1E8)
            "amoled" -> Color(0xFF000000)
            else -> Color(0xFF0D1524)
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow)
    )
    val chromeColor by animateColorAsState(
        targetValue = when (themeMode) {
            "light" -> Color(0xFFE7E5DA)
            "amoled" -> Color(0xFF060910)
            else -> Color(0xFF09101C)
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow)
    )
    val cardColor by animateColorAsState(
        targetValue = when (themeMode) {
            "light" -> Color(0xFFFFFFFF)
            "amoled" -> Color(0xFF0D1524)
            else -> Color(0xFF152033)
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow)
    )
    val inkColor by animateColorAsState(
        targetValue = if (isLight) Color(0xFF0D1524) else Color(0xFFF2F1E8),
        animationSpec = spring(stiffness = Spring.StiffnessLow)
    )
    val primaryColor by animateColorAsState(activeAccent.primary, spring(stiffness = Spring.StiffnessLow))
    val glowColor by animateColorAsState(activeAccent.glow, spring(stiffness = Spring.StiffnessLow))

    // Library & Stats State (Persisted)
    var likedTracks by remember { mutableStateOf(initial.likedTracks) }
    var recentTracks by remember { mutableStateOf(initial.recentTracks) }
    var downloadedTracks by remember { mutableStateOf(initial.downloadedTracks) }
    var localTracks by remember { mutableStateOf(initial.localTracks) }
    var localPaths by remember { mutableStateOf(initial.localPaths) }
    var playlists by remember { mutableStateOf(initial.playlists) }
    var followedArtists by remember { mutableStateOf(initial.followedArtists) }
    var artistCounts by remember { mutableStateOf(initial.artistCounts) }
    var songCounts by remember { mutableStateOf(initial.songCounts) }
    var totalPlays by remember { mutableStateOf(initial.totalPlays) }
    var totalSeconds by remember { mutableStateOf(initial.totalSeconds) }
    var streakDays by remember { mutableStateOf(initial.streakDays) }
    var lastPlayDate by remember { mutableStateOf(initial.lastPlayDate) }

    fun persist() {
        DesktopStorage.save(
            PersistedDesktopState(
                likedTracks = likedTracks,
                recentTracks = recentTracks,
                downloadedTracks = downloadedTracks,
                localTracks = localTracks,
                localPaths = localPaths,
                playlists = playlists,
                followedArtists = followedArtists,
                artistCounts = artistCounts,
                songCounts = songCounts,
                totalPlays = totalPlays,
                totalSeconds = totalSeconds,
                streakDays = streakDays,
                lastPlayDate = lastPlayDate,
                themeMode = themeMode,
                accentId = accentId,
                audioQuality = audioQuality,
                country = country,
                language = language,
                romanizeLyrics = romanizeLyrics,
            )
        )
    }

    var activeTab by remember { mutableStateOf(NavTab.HOME) }
    var homeShelves by remember { mutableStateOf<List<DesktopShelf>>(emptyList()) }
    var homeLoading by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<DesktopTrack>>(emptyList()) }
    var searchLoading by remember { mutableStateOf(false) }

    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var showNewPlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showImportPlaylistDialog by remember { mutableStateOf(false) }
    var importUrlInput by remember { mutableStateOf("") }
    var importLoading by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }
    var playlistPickerTrack by remember { mutableStateOf<DesktopTrack?>(null) }

    var queue by remember { mutableStateOf<List<DesktopTrack>>(emptyList()) }
    var currentIndex by remember { mutableStateOf(-1) }
    var currentTrack by remember { mutableStateOf<DesktopTrack?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var shuffleEnabled by remember { mutableStateOf(false) }
    var repeatEnabled by remember { mutableStateOf(false) }
    var posMs by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(0L) }
    var volume by remember { mutableStateOf(0.85f) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    var showNowPlaying by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var showFullLyrics by remember { mutableStateOf(false) }
    var lyrics by remember { mutableStateOf<List<DesktopLyricLine>>(emptyList()) }

    // Audio Effects & Sleep Timer
    var showEqDialog by remember { mutableStateOf(false) }
    var eqPreset by remember { mutableStateOf("Flat") }
    var eqBands by remember { mutableStateOf(List(10) { 0f }) }
    var showSoundStyleDialog by remember { mutableStateOf(false) }
    var soundStyle by remember { mutableStateOf("Normal") }
    var playbackRate by remember { mutableStateOf(1.0f) }
    var sleepRemainingSec by remember { mutableStateOf(0) }

    // Listen Together
    var listenCode by remember { mutableStateOf<String?>(null) }
    var listenIsHost by remember { mutableStateOf(false) }
    var listenStatus by remember { mutableStateOf<String?>(null) }
    var joinInput by remember { mutableStateOf("") }
    val localIp = remember { ListenTogetherSync.localLanIp() }

    var showSplash by remember { mutableStateOf(true) }
    var logoReplayKey by remember { mutableStateOf(0) }

    lateinit var audioPlayer: DesktopAudioPlayer
    lateinit var listenSync: ListenTogetherSync

    fun playFromList(list: List<DesktopTrack>, index: Int, seekMs: Long = 0L) {
        val track = list.getOrNull(index) ?: return
        queue = list
        currentIndex = index
        currentTrack = track
        recentTracks = (listOf(track) + recentTracks.filterNot { it.id == track.id }).take(30)
        val (d, s) = DesktopStorage.updatedStreak(lastPlayDate, streakDays)
        lastPlayDate = d
        streakDays = s
        totalPlays += 1
        songCounts = songCounts.toMutableMap().apply { put(track.id, (get(track.id) ?: 0) + 1) }
        artistCounts = artistCounts.toMutableMap().apply { put(track.artist, (get(track.artist) ?: 0) + 1) }
        persist()

        isBuffering = true
        errorMsg = null
        posMs = seekMs
        durationMs = 0L
        lyrics = emptyList()

        scope.launch {
            launch { lyrics = ytClient.fetchLyrics(track.title, track.artist) }

            // Check local imported file or offline download first
            val localPath = localPaths[track.id]
            val dlFile = DesktopStorage.downloadedFileFor(track.id)
            if (localPath != null && File(localPath).exists()) {
                audioPlayer.playLocalFile(File(localPath), seekMs)
                return@launch
            }
            if (dlFile.exists() && dlFile.length() > 10_000L) {
                audioPlayer.playLocalFile(dlFile, seekMs)
                return@launch
            }

            if (audioQuality == "lossless" || sourceModules.any { it.enabled }) {
                val lossless = withContext(Dispatchers.IO) { SwaraSourceModules.tryResolveLossless(track, sourceModules) }
                if (currentTrack?.id != track.id) return@launch
                if (lossless != null) {
                    audioPlayer.playLosslessUrl(lossless)
                    if (listenIsHost) listenSync.broadcastState(track, seekMs, true)
                    return@launch
                }
            }

            val res = ytClient.resolveAudioUrl(track.id, audioQuality)
            if (currentTrack?.id != track.id) return@launch
            res.onSuccess { url ->
                audioPlayer.playUrl(url, seekMs, audioQuality)
                if (listenIsHost) listenSync.broadcastState(track, seekMs, true)
                // Prefetch next track stream URL for instant skip
                val nextTr = list.getOrNull((index + 1) % list.size)
                if (nextTr != null && nextTr.id != track.id && !nextTr.id.startsWith("loc_")) {
                    scope.launch { ytClient.resolveAudioUrl(nextTr.id, audioQuality) }
                }
            }.onFailure { err ->
                isBuffering = false
                isPlaying = false
                errorMsg = err.message ?: "Failed to load audio"
            }
        }
    }

    fun playNext() {
        if (queue.isEmpty()) return
        val nextIdx = when {
            repeatEnabled -> currentIndex.coerceAtLeast(0)
            shuffleEnabled -> queue.indices.random()
            else -> (currentIndex + 1) % queue.size
        }
        playFromList(queue, nextIdx)
    }

    SideEffect {
        islandState.track = currentTrack
        islandState.isPlaying = isPlaying
        islandState.isBuffering = isBuffering
        islandState.posMs = posMs
        islandState.durationMs = durationMs
        islandState.primaryColor = primaryColor
        islandState.onTogglePlay = { audioPlayer.togglePlayPause() }
        islandState.onPrev = { if (queue.isNotEmpty()) playFromList(queue, (currentIndex - 1 + queue.size) % queue.size) }
        islandState.onNext = { playNext() }
    }

    DisposableEffect(Unit) {
        val hotkeys = SwaraGlobalHotkeys(
            onPlayPause = { audioPlayer.togglePlayPause() },
            onNext = { playNext() },
            onPrev = { if (queue.isNotEmpty()) playFromList(queue, (currentIndex - 1 + queue.size) % queue.size) }
        )
        hotkeys.register()
        onDispose {
            hotkeys.unregister()
            discordRpc.close()
        }
    }

    LaunchedEffect(currentTrack?.id, isPlaying, discordRpcEnabled) {
        if (discordRpcEnabled) {
            scope.launch(Dispatchers.IO) {
                discordRpc.updatePresence(currentTrack, isPlaying, posMs, durationMs)
            }
        } else {
            scope.launch(Dispatchers.IO) { discordRpc.clearPresence() }
        }
    }

    LaunchedEffect(currentTrack?.id) {
        val tr = currentTrack ?: return@LaunchedEffect
        val token = listenBrainzToken
        if (token.isNotBlank()) {
            scope.launch(Dispatchers.IO) {
                SwaraScrobbler.submitListenBrainz(
                    ScrobbleEntry(tr.title, tr.artist, "", System.currentTimeMillis() / 1000L),
                    token
                )
            }
        }
    }

    audioPlayer = remember {
        DesktopAudioPlayer(
            onStateChanged = { playing, pos, dur ->
                val prevPlaying = isPlaying
                if (playing && pos > posMs) {
                    totalSeconds += ((pos - posMs) / 1000L).coerceIn(0L, 2L)
                }
                isPlaying = playing
                isBuffering = false
                posMs = pos
                pipelineStats = audioPlayer.currentPipelineStats
                if (dur > 0L) durationMs = dur
                if (prevPlaying != playing && listenIsHost) {
                    listenSync.broadcastState(currentTrack, pos, playing)
                }
            },
            onEnded = {
                if (stopAfterThisTrack) {
                    stopAfterThisTrack = false
                    isPlaying = false
                    statusBanner = "Stopped after track (Sleep Timer)"
                } else {
                    playNext()
                }
            },
            onError = { msg ->
                isBuffering = false
                isPlaying = false
                errorMsg = msg
            }
        )
    }

    // Sleep timer tick
    LaunchedEffect(sleepRemainingSec > 0) {
        while (sleepRemainingSec > 0) {
            delay(1000L)
            sleepRemainingSec -= 1
            if (sleepRemainingSec == 0) {
                audioPlayer.pause()
                statusBanner = "Sleep timer paused playback"
            }
        }
    }

    listenSync = remember {
        ListenTogetherSync(
            scope = scope,
            onStatus = { code, host, _, status ->
                scope.launch {
                    listenCode = code
                    listenIsHost = host
                    listenStatus = status
                }
            },
            onPeerJoined = {
                scope.launch { if (listenIsHost) listenSync.broadcastState(currentTrack, posMs, isPlaying) }
            },
            onRemoteTrack = { incoming, remotePos, remotePlaying ->
                scope.launch {
                    if (listenIsHost) return@launch
                    if (currentTrack?.id != incoming.id) {
                        playFromList(listOf(incoming), 0, remotePos)
                    } else {
                        if (abs(posMs - remotePos) > 3500L) audioPlayer.seekToMs(remotePos)
                        if (remotePlaying && !isPlaying) audioPlayer.resume()
                        else if (!remotePlaying && isPlaying) audioPlayer.pause()
                    }
                }
            }
        )
    }

    fun loadHome(region: String = country, lang: String = language) {
        if (homeLoading) return
        scope.launch {
            homeLoading = true
            errorMsg = null
            val shelves = runCatching { ytClient.fetchHomeShelves(hl = lang, gl = region) }
                .getOrNull()?.takeIf { it.isNotEmpty() }
                ?: runCatching { ytClient.fetchExploreShelves(hl = lang, gl = region) }
                    .getOrNull()?.takeIf { it.isNotEmpty() }
                ?: runCatching {
                    val hits = ytClient.searchTracks("Top Hits", hl = lang, gl = region)
                    if (hits.isNotEmpty()) listOf(DesktopShelf("Trending Picks", hits)) else emptyList()
                }.getOrDefault(emptyList())

            if (shelves.isEmpty()) errorMsg = "Failed to load home feed." else homeShelves = shelves
            homeLoading = false
        }
    }

    fun runSearch(q: String) {
        val trimmed = q.trim()
        searchQuery = q
        if (trimmed.isEmpty()) {
            searchResults = emptyList()
            if (activeTab == NavTab.SEARCH) activeTab = NavTab.HOME
            return
        }
        activeTab = NavTab.SEARCH
        scope.launch {
            searchLoading = true
            errorMsg = null
            runCatching { ytClient.searchTracks(trimmed, hl = "en", gl = country) }
                .onSuccess { searchResults = it }
                .onFailure { errorMsg = it.message }
            searchLoading = false
        }
    }

    fun toggleLike(track: DesktopTrack) {
        likedTracks = if (likedTracks.any { it.id == track.id }) {
            likedTracks.filterNot { it.id == track.id }
        } else {
            listOf(track) + likedTracks
        }
        persist()
    }

    fun downloadTrack(track: DesktopTrack) {
        scope.launch {
            statusBanner = "Downloading ${track.title}..."
            val res = ytClient.resolveAudioUrl(track.id, audioQuality)
            res.onSuccess { url ->
                val dl = withContext(Dispatchers.IO) { DesktopStorage.downloadTrack(track, url) }
                dl.onSuccess {
                    if (downloadedTracks.none { it.id == track.id }) {
                        downloadedTracks = listOf(track) + downloadedTracks
                        persist()
                    }
                    statusBanner = "Downloaded: ${track.title}"
                }.onFailure { err ->
                    errorMsg = "Download failed: ${err.message}"
                    statusBanner = null
                }
            }.onFailure { err ->
                errorMsg = "Download failed: ${err.message}"
                statusBanner = null
            }
        }
    }

    fun importLocalAudio() {
        scope.launch(Dispatchers.IO) {
            val fd = FileDialog(null as Frame?, "Import Audio Files", FileDialog.LOAD).apply {
                isMultipleMode = true
                setFilenameFilter { _, name ->
                    val low = name.lowercase()
                    low.endsWith(".mp3") || low.endsWith(".m4a") || low.endsWith(".wav") || low.endsWith(".flac") || low.endsWith(".ogg")
                }
                isVisible = true
            }
            val files = fd.files ?: emptyArray()
            if (files.isEmpty()) return@launch
            val newTracks = mutableListOf<DesktopTrack>()
            val updatedPaths = localPaths.toMutableMap()
            files.forEach { f ->
                val id = "loc_${f.absolutePath.hashCode().toUInt()}"
                val title = f.nameWithoutExtension
                updatedPaths[id] = f.absolutePath
                newTracks.add(DesktopTrack(id, title, "Local Audio", ""))
            }
            withContext(Dispatchers.Main) {
                localPaths = updatedPaths
                localTracks = (newTracks + localTracks).distinctBy { it.id }
                persist()
                statusBanner = "Imported ${newTracks.size} local audio file(s)"
            }
        }
    }

    fun scanLocalFolder() {
        scope.launch(Dispatchers.IO) {
            val chooser = javax.swing.JFileChooser().apply {
                fileSelectionMode = javax.swing.JFileChooser.DIRECTORIES_ONLY
                dialogTitle = "Select Music Folder to Scan"
            }
            if (chooser.showOpenDialog(null) != javax.swing.JFileChooser.APPROVE_OPTION) return@launch
            val dir = chooser.selectedFile ?: return@launch
            val scanned = SwaraLocalScanner.scanFolder(dir)
            if (scanned.isEmpty()) {
                withContext(Dispatchers.Main) { statusBanner = "No supported audio files found in ${dir.name}" }
                return@launch
            }
            val newTracks = scanned.map { it.first }
            val updatedPaths = localPaths.toMutableMap()
            scanned.forEach { (tr, path) -> updatedPaths[tr.id] = path }
            withContext(Dispatchers.Main) {
                localPaths = updatedPaths
                localTracks = (newTracks + localTracks).distinctBy { it.id }
                persist()
                statusBanner = "Scanned ${newTracks.size} local tracks from ${dir.name}"
            }
        }
    }

    fun exportBackupJson() {
        scope.launch(Dispatchers.IO) {
            val src = File(System.getProperty("user.home"), ".swara_desktop/state.json")
            if (!src.exists()) return@launch
            val fd = FileDialog(null as Frame?, "Export Swara Backup (.json)", FileDialog.SAVE).apply {
                file = "swara-backup.json"
                isVisible = true
            }
            val outDir = fd.directory ?: return@launch
            val outFile = fd.file ?: return@launch
            File(outDir, outFile).writeText(src.readText())
            withContext(Dispatchers.Main) { statusBanner = "Backup exported to $outFile" }
        }
    }

    fun restoreBackupJson() {
        scope.launch(Dispatchers.IO) {
            val fd = FileDialog(null as Frame?, "Restore Swara Backup (.json)", FileDialog.LOAD).apply {
                setFilenameFilter { _, n -> n.lowercase().endsWith(".json") }
                isVisible = true
            }
            val inDir = fd.directory ?: return@launch
            val inFile = fd.file ?: return@launch
            val src = File(inDir, inFile)
            if (!src.exists()) return@launch
            val dst = File(System.getProperty("user.home"), ".swara_desktop/state.json")
            dst.parentFile?.mkdirs()
            dst.writeText(src.readText())
            val reloaded = DesktopStorage.load()
            withContext(Dispatchers.Main) {
                likedTracks = reloaded.likedTracks
                recentTracks = reloaded.recentTracks
                downloadedTracks = reloaded.downloadedTracks
                localTracks = reloaded.localTracks
                localPaths = reloaded.localPaths
                playlists = reloaded.playlists
                followedArtists = reloaded.followedArtists
                statusBanner = "Restored backup from $inFile"
            }
        }
    }

    LaunchedEffect(Unit) {
        loadHome()
        audioOutputDevices = withContext(Dispatchers.IO) { audioPlayer.listAudioOutputDevices().ifEmpty { listOf("System Default") } }
        selectedAudioDevice = audioOutputDevices.firstOrNull() ?: "System Default"
        SwaraMobileLibrarySync.startLanServer(
            port = 48290,
            getPayload = { SwaraMobileLibrarySync.encodeLibraryPayload(likedTracks, playlists) },
            onReceiveSync = { mobLiked, mobPlaylists ->
                scope.launch(Dispatchers.Main) {
                    likedTracks = (mobLiked + likedTracks).distinctBy { it.id }
                    val mergedPlaylists = playlists.toMutableList()
                    mobPlaylists.forEach { mpl ->
                        val idx = mergedPlaylists.indexOfFirst {
                            it.id == mpl.id || it.name.equals(mpl.name, ignoreCase = true)
                        }
                        if (idx >= 0) {
                            val existing = mergedPlaylists[idx]
                            mergedPlaylists[idx] = existing.copy(
                                tracks = (existing.tracks + mpl.tracks).distinctBy { it.id }
                            )
                        } else {
                            mergedPlaylists.add(mpl)
                        }
                    }
                    playlists = mergedPlaylists
                    persist()
                    statusBanner = "Synced ${mobLiked.size} liked tracks & ${mobPlaylists.size} playlists from Swara Mobile"
                }
            }
        )
    }

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            searchSuggestions = emptyList()
            showSuggestions = false
        } else {
            val localMatches = (recentTracks + likedTracks + homeShelves.flatMap { it.tracks })
                .asSequence()
                .map { it.title }
                .filter { it.contains(q, ignoreCase = true) }
                .distinct()
                .take(4)
                .toList()
            if (localMatches.isNotEmpty()) {
                searchSuggestions = localMatches
                showSuggestions = true
            }
            delay(180L)
            val sug = ytClient.fetchSearchSuggestions(q, language, country)
            if (searchQuery.trim() == q) {
                val combined = (sug + localMatches).distinct().take(8)
                searchSuggestions = combined
                showSuggestions = combined.isNotEmpty()
            }
        }
    }

    MaterialTheme(
        colorScheme = if (isLight) {
            lightColorScheme(primary = primaryColor, background = bgColor, surface = cardColor, onBackground = inkColor, onSurface = inkColor)
        } else {
            darkColorScheme(primary = primaryColor, background = bgColor, surface = cardColor, onBackground = inkColor, onSurface = inkColor)
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .onPreviewKeyEvent { ev ->
                    if (ev.type == KeyEventType.KeyDown) {
                        when {
                            ev.key == Key.Escape -> when {
                                showImportPlaylistDialog -> { showImportPlaylistDialog = false; true }
                                showNewPlaylistDialog -> { showNewPlaylistDialog = false; true }
                                playlistPickerTrack != null -> { playlistPickerTrack = null; true }
                                showEqDialog -> { showEqDialog = false; true }
                                showSoundStyleDialog -> { showSoundStyleDialog = false; true }
                                showNowPlaying -> { showNowPlaying = false; true }
                                showFullLyrics -> { showFullLyrics = false; true }
                                showLyrics -> { showLyrics = false; true }
                                else -> false
                            }
                            ev.isCtrlPressed && ev.key == Key.K -> { searchFocusRequester.requestFocus(); true }
                            ev.isCtrlPressed && ev.key == Key.DirectionLeft -> {
                                if (queue.isNotEmpty()) playFromList(queue, (currentIndex - 1 + queue.size) % queue.size)
                                true
                            }
                            ev.isCtrlPressed && ev.key == Key.DirectionRight -> { playNext(); true }
                            ev.key == Key.F11 -> {
                                if (currentTrack != null) showNowPlaying = !showNowPlaying
                                true
                            }
                            else -> false
                        }
                    } else false
                }
        ) {
            Column(modifier = Modifier.fillMaxSize().background(chromeColor)) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    // Material 3 Navigation Rail (compact 84.dp) / Expandable Sidebar (220.dp)
                    val railWidth by animateDpAsState(if (showSidebar) 220.dp else 84.dp, spring(stiffness = Spring.StiffnessMediumLow))
                    Column(
                        modifier = Modifier
                            .width(railWidth)
                            .fillMaxHeight()
                            .background(chromeColor)
                            .padding(horizontal = if (showSidebar) 12.dp else 8.dp, vertical = 14.dp),
                        horizontalAlignment = if (showSidebar) Alignment.Start else Alignment.CenterHorizontally
                    ) {
                        if (!showSidebar) {
                            IconButton(
                                onClick = { showSidebar = true },
                                modifier = Modifier.size(36.dp).pointerHoverIcon(PointerIcon.Hand)
                            ) {
                                Icon(Icons.Rounded.Menu, "Expand Sidebar", tint = inkColor.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.height(10.dp))
                            RailNavItem(Icons.Rounded.Home, "Home", activeTab == NavTab.HOME, primaryColor, inkColor) { activeTab = NavTab.HOME }
                            RailNavItem(Icons.Rounded.Group, "Together", activeTab == NavTab.CONNECT, primaryColor, inkColor) { activeTab = NavTab.CONNECT }
                            HorizontalDivider(color = inkColor.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp))
                            RailNavItem(Icons.Rounded.LibraryMusic, "Library", activeTab == NavTab.LIBRARY, primaryColor, inkColor) { activeTab = NavTab.LIBRARY }
                            RailNavItem(Icons.Rounded.History, "History", activeTab == NavTab.HISTORY, primaryColor, inkColor) { activeTab = NavTab.HISTORY }
                            RailNavItem(Icons.Rounded.Download, "Downloads", activeTab == NavTab.DOWNLOADS, primaryColor, inkColor) { activeTab = NavTab.DOWNLOADS }
                            HorizontalDivider(color = inkColor.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp))
                            LazyColumn(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                items(playlists, key = { it.id }) { pl ->
                                    RailNavItem(
                                        Icons.AutoMirrored.Rounded.PlaylistPlay,
                                        pl.name.take(8),
                                        activeTab == NavTab.PLAYLIST && selectedPlaylistId == pl.id,
                                        primaryColor,
                                        inkColor
                                    ) {
                                        selectedPlaylistId = pl.id
                                        activeTab = NavTab.PLAYLIST
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            RailNavItem(Icons.Rounded.ShowChart, "Statistics", activeTab == NavTab.STATS, primaryColor, inkColor) { activeTab = NavTab.STATS }
                            RailNavItem(Icons.Rounded.Settings, "Settings", activeTab == NavTab.SETTINGS, primaryColor, inkColor) { activeTab = NavTab.SETTINGS }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { logoReplayKey++ }
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    SwaraAnimatedLogo(modifier = Modifier.size(32.dp), replayKey = logoReplayKey)
                                    Text("Swara", color = inkColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                }
                                IconButton(
                                    onClick = { showSidebar = false },
                                    modifier = Modifier.size(32.dp).pointerHoverIcon(PointerIcon.Hand)
                                ) {
                                    Icon(Icons.Rounded.MenuOpen, "Collapse Sidebar", tint = inkColor.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            SidebarNavItem(Icons.Rounded.Home, "Home", activeTab == NavTab.HOME, primaryColor, cardColor, inkColor) { activeTab = NavTab.HOME }
                            SidebarNavItem(Icons.Rounded.Group, "Listen Together", activeTab == NavTab.CONNECT, primaryColor, cardColor, inkColor, badge = listenCode) { activeTab = NavTab.CONNECT }

                            Spacer(Modifier.height(14.dp))
                            Text("Collection", color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            SidebarNavItem(Icons.Rounded.LibraryMusic, "Library", activeTab == NavTab.LIBRARY, primaryColor, cardColor, inkColor) { activeTab = NavTab.LIBRARY }
                            SidebarNavItem(Icons.Rounded.History, "History", activeTab == NavTab.HISTORY, primaryColor, cardColor, inkColor) { activeTab = NavTab.HISTORY }
                            SidebarNavItem(Icons.Rounded.Download, "Downloads", activeTab == NavTab.DOWNLOADS, primaryColor, cardColor, inkColor, badge = if (downloadedTracks.isNotEmpty()) "${downloadedTracks.size}" else null) { activeTab = NavTab.DOWNLOADS }

                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Playlists", color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                Icon(Icons.Rounded.Add, "Create Playlist", tint = inkColor.copy(alpha = 0.65f), modifier = Modifier.size(16.dp).clickable { showNewPlaylistDialog = true })
                            }
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(playlists, key = { it.id }) { pl ->
                                    SidebarNavItem(Icons.AutoMirrored.Rounded.PlaylistPlay, pl.name, activeTab == NavTab.PLAYLIST && selectedPlaylistId == pl.id, primaryColor, cardColor, inkColor, badge = "${pl.tracks.size}") {
                                        selectedPlaylistId = pl.id
                                        activeTab = NavTab.PLAYLIST
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            SidebarNavItem(Icons.Rounded.ShowChart, "Statistics", activeTab == NavTab.STATS, primaryColor, cardColor, inkColor) { activeTab = NavTab.STATS }
                            SidebarNavItem(Icons.Rounded.Settings, "Settings", activeTab == NavTab.SETTINGS, primaryColor, cardColor, inkColor) { activeTab = NavTab.SETTINGS }
                        }
                    }

                    // Main Content Area with Swara Mobile smooth vertical linear gradient (zero circles)
                    val currentArtBmp = rememberArtwork(currentTrack?.artworkUrl.orEmpty())
                    val dynamicGlow = remember(currentTrack?.id, currentArtBmp, dynamicArtColorEnabled) {
                        if (dynamicArtColorEnabled) extractArtworkAccent(currentArtBmp) ?: glowColor else glowColor
                    }
                    val animatedGlow by animateColorAsState(dynamicGlow, spring(stiffness = Spring.StiffnessVeryLow))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topStart = 20.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        animatedGlow.copy(alpha = if (isLight) 0.14f else 0.34f),
                                        bgColor,
                                        bgColor
                                    )
                                )
                            )
                    ) {

                        Column(modifier = Modifier.fillMaxSize()) {
                            draggableBar {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(56.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .width(380.dp)
                                                .height(38.dp)
                                                .clip(CircleShape)
                                                .background(cardColor)
                                                .border(1.dp, inkColor.copy(alpha = 0.09f), CircleShape)
                                                .padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Search, null, tint = inkColor.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
                                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                                if (searchQuery.isEmpty()) {
                                                    Text("Search songs, albums, or artists (Ctrl+K)", color = inkColor.copy(alpha = 0.64f), fontSize = 13.sp)
                                                }
                                                BasicTextField(
                                                    value = searchQuery,
                                                    onValueChange = {
                                                        searchQuery = it
                                                        if (it.isEmpty() && activeTab == NavTab.SEARCH) activeTab = NavTab.HOME
                                                    },
                                                    singleLine = true,
                                                    textStyle = TextStyle(color = inkColor, fontSize = 13.sp),
                                                    cursorBrush = SolidColor(primaryColor),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(searchFocusRequester)
                                                        .onPreviewKeyEvent { ev ->
                                                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.Enter && searchQuery.isNotBlank()) {
                                                                showSuggestions = false
                                                                runSearch(searchQuery)
                                                                true
                                                            } else false
                                                        }
                                                )
                                            }
                                            if (searchQuery.isNotEmpty()) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                                    "Search",
                                                    tint = inkColor,
                                                    modifier = Modifier.size(16.dp).clickable {
                                                        showSuggestions = false
                                                        runSearch(searchQuery)
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.align(Alignment.TopEnd),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (sleepRemainingSec > 0) {
                                            Text(
                                                "SLEEP ${sleepRemainingSec / 60}:${(sleepRemainingSec % 60).toString().padStart(2, '0')}",
                                                color = inkColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(end = 10.dp)
                                            )
                                        }
                                        WindowControlBtn(Icons.Rounded.Remove, inkColor, isClose = false, onClick = onMinimize)
                                        WindowControlBtn(
                                            if (isMaximized) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                                            inkColor,
                                            isClose = false,
                                            onClick = onToggleMaximize
                                        )
                                        WindowControlBtn(Icons.Rounded.Close, inkColor, isClose = true, onClick = onClose)
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp)) {
                                if (showSuggestions && searchSuggestions.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .zIndex(20f)
                                            .width(380.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(cardColor)
                                            .border(1.dp, inkColor.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                                            .padding(vertical = 4.dp)
                                    ) {
                                        searchSuggestions.forEach { sug ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .pointerHoverIcon(PointerIcon.Hand)
                                                    .clickable {
                                                        searchQuery = sug
                                                        showSuggestions = false
                                                        runSearch(sug)
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(Icons.Rounded.Search, null, tint = inkColor.copy(alpha = 0.65f), modifier = Modifier.size(16.dp))
                                                CenteredText(sug, inkColor, 13.sp, modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                                Column(modifier = Modifier.fillMaxSize()) {
                                    AnimatedVisibility(visible = statusBanner != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(10.dp))
                                                .background(primaryColor.copy(alpha = 0.18f)).padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(statusBanner.orEmpty(), color = inkColor, fontSize = 12.sp)
                                            Text("Dismiss", color = inkColor, fontSize = 12.sp, modifier = Modifier.clickable { statusBanner = null })
                                        }
                                    }

                                    AnimatedVisibility(visible = errorMsg != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF7F1D1D).copy(alpha = 0.4f)).padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(errorMsg.orEmpty(), color = Color(0xFFFCA5A5), fontSize = 12.sp, modifier = Modifier.weight(1f))
                                            Text("Dismiss", color = inkColor, fontSize = 12.sp, modifier = Modifier.clickable { errorMsg = null })
                                        }
                                    }

                                    AnimatedContent(
                                        targetState = activeTab,
                                        transitionSpec = {
                                            (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                                slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 20 })
                                                .togetherWith(fadeOut(tween(150)))
                                        },
                                        modifier = Modifier.weight(1f).fillMaxWidth()
                                    ) { tab ->
                                        when (tab) {
                                            NavTab.HOME -> HomeScreenView(
                                                shelves = homeShelves,
                                                recent = recentTracks,
                                                likedTracks = likedTracks,
                                                isLoading = homeLoading,
                                                currentTrack = currentTrack,
                                                isPlaying = isPlaying,
                                                primaryColor = primaryColor,
                                                cardColor = cardColor,
                                                inkColor = inkColor,
                                                onSelectGenre = { genre -> runSearch("$genre music") },
                                                onOpenHistory = { activeTab = NavTab.LIBRARY },
                                                onOpenListenTogether = { activeTab = NavTab.CONNECT },
                                                onRefresh = { loadHome() },
                                                onPlay = ::playFromList,
                                                onSaveToPlaylist = { playlistPickerTrack = it }
                                            )

                                            NavTab.SEARCH -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Search: \"$searchQuery\"", color = inkColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                                    TextButton(onClick = { searchQuery = ""; activeTab = NavTab.HOME }) { Text("Back", color = inkColor) }
                                                }
                                                if (searchLoading) {
                                                    ShimmerListSkeleton(cardColor)
                                                } else if (searchResults.isEmpty()) {
                                                    Text("No results found for \"$searchQuery\".", color = inkColor.copy(alpha = 0.6f), fontSize = 13.sp)
                                                } else {
                                                    TrackListView(
                                                        tracks = searchResults,
                                                        currentTrack = currentTrack,
                                                        isPlaying = isPlaying,
                                                        likedTracks = likedTracks,
                                                        downloadedIds = downloadedTracks.map { it.id }.toSet(),
                                                        primaryColor = primaryColor,
                                                        cardColor = cardColor,
                                                        inkColor = inkColor,
                                                        onPlay = ::playFromList,
                                                        onToggleLike = ::toggleLike,
                                                        onDownload = ::downloadTrack,
                                                        onSaveToPlaylist = { playlistPickerTrack = it }
                                                    )
                                                }
                                            }

                                            NavTab.LIBRARY -> LibraryScreenView(
                                                playlists = playlists,
                                                likedTracks = likedTracks,
                                                recentTracks = recentTracks,
                                                downloadedTracks = downloadedTracks,
                                                localTracks = localTracks,
                                                followedArtists = followedArtists,
                                                currentTrack = currentTrack,
                                                isPlaying = isPlaying,
                                                primaryColor = primaryColor,
                                                cardColor = cardColor,
                                                inkColor = inkColor,
                                                onOpenImportDialog = { importError = null; showImportPlaylistDialog = true },
                                                onOpenCreatePlaylist = { showNewPlaylistDialog = true },
                                                onOpenPlaylist = { id -> selectedPlaylistId = id; activeTab = NavTab.PLAYLIST },
                                                onOpenHistory = { activeTab = NavTab.HISTORY },
                                                onOpenDownloads = { activeTab = NavTab.DOWNLOADS },
                                                onDeletePlaylist = { id ->
                                                    playlists = playlists.filterNot { it.id == id }
                                                    persist()
                                                },
                                                onImportLocalAudio = ::importLocalAudio,
                                                onUnfollowArtist = { a -> followedArtists = followedArtists.filterNot { it == a }; persist() },
                                                onPlay = ::playFromList,
                                                onToggleLike = ::toggleLike,
                                                onDownloadTrack = ::downloadTrack,
                                                onSaveToPlaylist = { playlistPickerTrack = it }
                                            )

                                            NavTab.DOWNLOADS -> DownloadsScreenView(
                                                downloadedTracks = downloadedTracks,
                                                likedTracks = likedTracks,
                                                currentTrack = currentTrack,
                                                isPlaying = isPlaying,
                                                primaryColor = primaryColor,
                                                cardColor = cardColor,
                                                inkColor = inkColor,
                                                onPlay = ::playFromList,
                                                onToggleLike = ::toggleLike,
                                                onDownloadTrack = ::downloadTrack,
                                                onSaveToPlaylist = { playlistPickerTrack = it }
                                            )

                                            NavTab.HISTORY -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("History", color = inkColor, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        if (recentTracks.isNotEmpty()) {
                                                            SwaraButton("Play All", primaryColor, { playFromList(recentTracks, 0) }, Icons.Rounded.PlayArrow)
                                                            SwaraOutlinedButton("Clear", inkColor, { recentTracks = emptyList(); persist() })
                                                        }
                                                    }
                                                }
                                                if (recentTracks.isEmpty()) {
                                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                        CenteredText("No listening history yet. Play a track to start.", inkColor.copy(alpha = 0.65f), 13.sp)
                                                    }
                                                } else {
                                                    TrackListView(
                                                        tracks = recentTracks,
                                                        currentTrack = currentTrack,
                                                        isPlaying = isPlaying,
                                                        likedTracks = likedTracks,
                                                        downloadedIds = downloadedTracks.map { it.id }.toSet(),
                                                        primaryColor = primaryColor,
                                                        cardColor = cardColor,
                                                        inkColor = inkColor,
                                                        onPlay = ::playFromList,
                                                        onToggleLike = ::toggleLike,
                                                        onDownload = ::downloadTrack,
                                                        onSaveToPlaylist = { playlistPickerTrack = it }
                                                    )
                                                }
                                            }

                                            NavTab.PLAYLIST -> {
                                                val pl = playlists.firstOrNull { it.id == selectedPlaylistId }
                                                SwaraPlaylistDetailView(
                                                    playlist = pl,
                                                    currentTrack = currentTrack,
                                                    isPlaying = isPlaying,
                                                    likedTracks = likedTracks,
                                                    primaryColor = primaryColor,
                                                    cardColor = cardColor,
                                                    inkColor = inkColor,
                                                    onPlay = ::playFromList,
                                                    onToggleLike = ::toggleLike,
                                                    onDeletePlaylist = { id ->
                                                        playlists = playlists.filterNot { it.id == id }
                                                        persist()
                                                        activeTab = NavTab.LIBRARY
                                                    }
                                                )
                                            }

                                            NavTab.CONNECT -> ConnectAndroidView(
                                                listenCode = listenCode,
                                                listenStatus = listenStatus,
                                                joinInput = joinInput,
                                                localIp = localIp,
                                                primaryColor = primaryColor,
                                                cardColor = cardColor,
                                                inkColor = inkColor,
                                                onJoinInputChange = { joinInput = it.uppercase() },
                                                onCreateRoom = {
                                                    listenSync.createRoom()
                                                    listenSync.broadcastState(currentTrack, posMs, isPlaying)
                                                },
                                                onJoinRoom = { listenSync.joinRoom(joinInput) },
                                                onLeaveRoom = { listenSync.leaveRoom() },
                                                onPushMobileSync = { syncCode ->
                                                    scope.launch(Dispatchers.IO) {
                                                        val ok = SwaraMobileLibrarySync.pushRelay(
                                                            syncCode,
                                                            SwaraMobileLibrarySync.encodeLibraryPayload(likedTracks, playlists)
                                                        )
                                                        withContext(Dispatchers.Main) {
                                                            statusBanner = if (ok) "Pushed library & playlists to code $syncCode" else "Failed to push sync code $syncCode"
                                                        }
                                                    }
                                                },
                                                onPullMobileSync = { syncCode ->
                                                    scope.launch(Dispatchers.IO) {
                                                        val pulled = SwaraMobileLibrarySync.pullRelay(syncCode)
                                                        withContext(Dispatchers.Main) {
                                                            if (pulled != null) {
                                                                likedTracks = (pulled.first + likedTracks).distinctBy { it.id }
                                                                val existingIds = playlists.map { it.id }.toSet()
                                                                playlists = playlists + pulled.second.filterNot { it.id in existingIds }
                                                                persist()
                                                                statusBanner = "Imported ${pulled.first.size} liked songs & ${pulled.second.size} playlists from Mobile!"
                                                            } else {
                                                                statusBanner = "No sync payload found for code $syncCode"
                                                            }
                                                        }
                                                    }
                                                },
                                                onImportBackupFile = ::restoreBackupJson
                                            )

                                            NavTab.STATS -> SwaraStatsScreenView(
                                                streakDays = streakDays,
                                                totalPlays = totalPlays,
                                                totalSeconds = totalSeconds,
                                                likedCount = likedTracks.size,
                                                recentTracks = recentTracks,
                                                songCounts = songCounts,
                                                artistCounts = artistCounts,
                                                primaryColor = primaryColor,
                                                cardColor = cardColor,
                                                inkColor = inkColor,
                                                onPlay = ::playFromList
                                            )

                                            NavTab.SETTINGS -> SettingsView(
                                                themeMode = themeMode,
                                                accentId = accentId,
                                                audioQuality = audioQuality,
                                                country = country,
                                                language = language,
                                                soundStyle = soundStyle,
                                                eqPreset = eqPreset,
                                                sleepRemainingSec = sleepRemainingSec,
                                                dynamicIslandEnabled = islandState.enabled,
                                                dynamicArtColorEnabled = dynamicArtColorEnabled,
                                                romanizeLyrics = romanizeLyrics,
                                                discordRpcEnabled = discordRpcEnabled,
                                                listenBrainzToken = listenBrainzToken,
                                                hideExplicit = hideExplicit,
                                                hideAiTracks = hideAiTracks,
                                                audioOutputDevices = audioOutputDevices,
                                                selectedAudioDevice = selectedAudioDevice,
                                                bitPerfectEnabled = bitPerfectEnabled,
                                                skipSilenceEnabled = skipSilenceEnabled,
                                                stopAfterThisTrack = stopAfterThisTrack,
                                                sourceModules = sourceModules,
                                                downloadsBytes = DesktopStorage.downloadsTotalBytes(),
                                                primaryColor = primaryColor,
                                                cardColor = cardColor,
                                                inkColor = inkColor,
                                                onThemeChange = { themeMode = it; persist() },
                                                onAccentChange = { accentId = it; persist() },
                                                onQualityChange = { audioQuality = it; persist() },
                                                onCountryChange = { country = it; persist(); loadHome(it, language) },
                                                onLanguageChange = { language = it; persist(); loadHome(country, it) },
                                                onOpenEq = { showEqDialog = true },
                                                onOpenSoundStyle = { showSoundStyleDialog = true },
                                                onToggleDynamicIsland = { islandState.enabled = !islandState.enabled },
                                                onToggleDynamicArtColor = { dynamicArtColorEnabled = !dynamicArtColorEnabled },
                                                onToggleRomanize = { romanizeLyrics = !romanizeLyrics; persist() },
                                                onToggleDiscordRpc = { discordRpcEnabled = !discordRpcEnabled },
                                                onSaveListenBrainzToken = { tok ->
                                                    listenBrainzToken = tok.trim()
                                                    SwaraCredentialVault.saveEntry("listenbrainz_token", listenBrainzToken)
                                                    statusBanner = if (listenBrainzToken.isBlank()) "ListenBrainz token cleared" else "ListenBrainz token saved securely"
                                                },
                                                onFlushScrobbles = {
                                                    scope.launch(Dispatchers.IO) {
                                                        val n = SwaraScrobbler.flushOffline(listenBrainzToken)
                                                        withContext(Dispatchers.Main) { statusBanner = "Flushed $n offline scrobbles" }
                                                    }
                                                },
                                                onToggleHideExplicit = { hideExplicit = !hideExplicit },
                                                onToggleHideAi = { hideAiTracks = !hideAiTracks },
                                                onSelectAudioDevice = { dev ->
                                                    selectedAudioDevice = dev
                                                    audioPlayer.setPreferredOutputDevice(dev)
                                                    statusBanner = "Audio output device set to $dev"
                                                },
                                                onToggleBitPerfect = {
                                                    bitPerfectEnabled = !bitPerfectEnabled
                                                    audioPlayer.setBitPerfectEnabled(bitPerfectEnabled)
                                                },
                                                onToggleSkipSilence = {
                                                    skipSilenceEnabled = !skipSilenceEnabled
                                                    audioPlayer.setSkipSilenceEnabled(skipSilenceEnabled)
                                                },
                                                onToggleStopAfterTrack = { stopAfterThisTrack = !stopAfterThisTrack },
                                                onAddSourceModule = { name, url ->
                                                    val mod = LosslessSourceModule(
                                                        id = "src_${System.currentTimeMillis()}",
                                                        name = name.trim(),
                                                        endpointTemplate = url.trim(),
                                                        enabled = true
                                                    )
                                                    sourceModules = sourceModules + mod
                                                    SwaraSourceModules.save(sourceModules)
                                                },
                                                onToggleSourceModule = { id ->
                                                    sourceModules = sourceModules.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
                                                    SwaraSourceModules.save(sourceModules)
                                                },
                                                onTestSourceModule = { id ->
                                                    val mod = sourceModules.firstOrNull { it.id == id } ?: return@SettingsView
                                                    scope.launch(Dispatchers.IO) {
                                                        val st = SwaraSourceModules.healthCheck(mod)
                                                        withContext(Dispatchers.Main) {
                                                            sourceModules = sourceModules.map { if (it.id == id) it.copy(lastStatus = st) else it }
                                                            SwaraSourceModules.save(sourceModules)
                                                        }
                                                    }
                                                },
                                                onDeleteSourceModule = { id ->
                                                    sourceModules = sourceModules.filterNot { it.id == id }
                                                    SwaraSourceModules.save(sourceModules)
                                                },
                                                onScanLocalFolder = ::scanLocalFolder,
                                                onExportBackup = ::exportBackupJson,
                                                onRestoreBackup = ::restoreBackupJson,
                                                onCycleSleep = {
                                                    val mins = when {
                                                        sleepRemainingSec <= 0 -> 15
                                                        sleepRemainingSec <= 15 * 60 -> 30
                                                        sleepRemainingSec <= 30 * 60 -> 45
                                                        sleepRemainingSec <= 45 * 60 -> 60
                                                        else -> 0
                                                    }
                                                    sleepRemainingSec = mins * 60
                                                },
                                                onClearDownloads = {
                                                    DesktopStorage.clearDownloads()
                                                    downloadedTracks = emptyList()
                                                    persist()
                                                    statusBanner = "Cleared all offline downloads"
                                                },
                                                onClearHistory = {
                                                    recentTracks = emptyList()
                                                    persist()
                                                    statusBanner = "Cleared listening history"
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Optional Lyrics Side Panel
                    AnimatedVisibility(
                        visible = showLyrics,
                        enter = fadeIn(tween(220)) + slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 2 },
                        exit = fadeOut(tween(150)) + slideOutHorizontally(tween(200)) { it / 2 }
                    ) {
                        SwaraRightContextPanel(
                            queue = queue,
                            currentIndex = currentIndex,
                            recentTracks = recentTracks,
                            primaryColor = primaryColor,
                            chromeColor = chromeColor,
                            cardColor = cardColor,
                            inkColor = inkColor,
                            onClose = { showLyrics = false },
                            onPlayQueueIdx = { idx -> playFromList(queue, idx) },
                            onPlayRecent = ::playFromList,
                            onMoveQueueItem = { from, to ->
                                if (from in queue.indices && to in queue.indices) {
                                    val mutable = queue.toMutableList()
                                    val item = mutable.removeAt(from)
                                    mutable.add(to, item)
                                    queue = mutable
                                    if (currentIndex == from) currentIndex = to
                                    else if (currentIndex == to) currentIndex = from
                                }
                            },
                            onRemoveQueueItem = { idx ->
                                if (idx in queue.indices && idx != currentIndex) {
                                    val mutable = queue.toMutableList()
                                    mutable.removeAt(idx)
                                    queue = mutable
                                    if (idx < currentIndex) currentIndex -= 1
                                }
                            }
                        )
                    }
                }

                // Bottom Player Bar (clean, balanced layout matching user's reference)
                Column(modifier = Modifier.fillMaxWidth().background(chromeColor)) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(inkColor.copy(alpha = 0.08f)))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .width(270.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .pointerHoverIcon(if (currentTrack != null) PointerIcon.Hand else PointerIcon.Default)
                                .clickable(enabled = currentTrack != null) { showNowPlaying = true }
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val track = currentTrack
                            if (track != null) {
                                val bmp = rememberArtwork(track.artworkUrl, track.id)
                                Box(
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)).background(cardColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    else Icon(Icons.Rounded.MusicNote, null, tint = inkColor.copy(alpha = 0.45f), modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    CenteredText(track.title, color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    CenteredText(track.artist, color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 1)
                                }
                                val isLiked = likedTracks.any { it.id == track.id }
                                IconButton(onClick = { toggleLike(track) }, modifier = Modifier.size(28.dp)) {
                                    Icon(
                                        if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        null,
                                        tint = if (isLiked) Color(0xFFFF3B6B) else inkColor.copy(alpha = 0.65f),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(onClick = { playlistPickerTrack = track }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.AddCircleOutline, "Save to playlist", tint = inkColor.copy(alpha = 0.65f), modifier = Modifier.size(17.dp))
                                }
                            } else {
                                CenteredText("Select a song to start", color = inkColor.copy(alpha = 0.64f), fontSize = 12.sp)
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                IconButton(onClick = { shuffleEnabled = !shuffleEnabled }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Shuffle, null, tint = if (shuffleEnabled) primaryColor else inkColor.copy(alpha = 0.65f), modifier = Modifier.size(17.dp))
                                }
                                IconButton(onClick = { if (queue.isNotEmpty()) playFromList(queue, (currentIndex - 1 + queue.size) % queue.size) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.SkipPrevious, null, tint = inkColor, modifier = Modifier.size(20.dp))
                                }
                                val btnScale by animateFloatAsState(if (isPlaying) 1.06f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .scale(btnScale)
                                        .clip(CircleShape)
                                        .background(if (isLight) inkColor else Color.White)
                                        .pointerHoverIcon(if (currentTrack != null) PointerIcon.Hand else PointerIcon.Default)
                                        .clickable(enabled = currentTrack != null) { audioPlayer.togglePlayPause() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val playIconTint = if (isLight) Color.White else Color(0xFF0A0E17)
                                    if (isBuffering) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = playIconTint)
                                    } else {
                                        Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = playIconTint, modifier = Modifier.size(20.dp))
                                    }
                                }
                                IconButton(onClick = { playNext() }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.SkipNext, null, tint = inkColor, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { repeatEnabled = !repeatEnabled }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Repeat, null, tint = if (repeatEnabled) primaryColor else inkColor.copy(alpha = 0.65f), modifier = Modifier.size(17.dp))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CenteredText(formatMs(posMs), color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp)
                                SwaraWavySeekbar(
                                    progress = if (durationMs > 0L) (posMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                                    isPlaying = isPlaying,
                                    activeColor = if (isLight) primaryColor else Color.White,
                                    trackColor = inkColor.copy(alpha = 0.2f),
                                    onSeekFraction = { frac ->
                                        if (durationMs > 0L) {
                                            val target = (frac * durationMs).toLong()
                                            posMs = target
                                            audioPlayer.seekToMs(target)
                                            if (listenIsHost) listenSync.broadcastState(currentTrack, target, isPlaying)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                CenteredText(formatMs(durationMs), color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp)
                            }
                        }

                    Row(
                        modifier = Modifier.width(300.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SwaraTooltipIconButton("Lyrics (Lirik)", { if (currentTrack != null) showFullLyrics = !showFullLyrics }) {
                            Icon(Icons.Rounded.Mic, "Lyrics", tint = if (showFullLyrics) primaryColor else inkColor.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
                        }
                        SwaraTooltipIconButton("Queue & Riwayat", { showLyrics = !showLyrics }) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Queue & Recently Played", tint = if (showLyrics) primaryColor else inkColor.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
                        }
                        SwaraTooltipIconButton("Audio Pipeline & Output Device", { showPipelineStatsDialog = true }) {
                            Icon(Icons.Rounded.SpeakerGroup, "Audio Pipeline & Device", tint = if (pipelineStats.isLossless) primaryColor else inkColor.copy(alpha = 0.72f), modifier = Modifier.size(17.dp))
                        }
                        SwaraTooltipIconButton(if (isMuted || volume == 0f) "Unmute" else "Mute", {
                            isMuted = !isMuted
                            audioPlayer.setVolume(if (isMuted) 0.0 else volume.toDouble())
                        }, size = 26.dp) {
                            Icon(
                                if (isMuted || volume == 0f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                "Mute",
                                tint = inkColor.copy(alpha = 0.72f),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        SwaraThinSlider(
                            value = if (isMuted) 0f else volume,
                            activeColor = if (isLight) primaryColor else Color.White,
                            trackColor = inkColor.copy(alpha = 0.2f),
                            onValueChange = {
                                isMuted = false
                                volume = it
                                audioPlayer.setVolume(it.toDouble())
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SwaraTooltipIconButton("Dynamic Island (Floating Widget)", { islandState.enabled = !islandState.enabled }) {
                            Icon(Icons.Rounded.PictureInPictureAlt, "Dynamic Island", tint = if (islandState.enabled) primaryColor else inkColor.copy(alpha = 0.55f), modifier = Modifier.size(17.dp))
                        }
                        SwaraTooltipIconButton("Fullscreen Now Playing", { if (currentTrack != null) showNowPlaying = !showNowPlaying }) {
                            Icon(Icons.Rounded.Fullscreen, "Fullscreen Now Playing", tint = inkColor.copy(alpha = 0.72f), modifier = Modifier.size(19.dp))
                        }
                    }
                    }
                }
            }

            // Full-area Colored Synced Lyrics Overlay (Mic icon)
            AnimatedVisibility(
                visible = showFullLyrics && currentTrack != null,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(160))
            ) {
                currentTrack?.let { tr ->
                    SwaraFullLyricsView(
                        track = tr,
                        lyrics = lyrics,
                        posMs = posMs,
                        romanizeLyrics = romanizeLyrics,
                        primaryColor = primaryColor,
                        onClose = { showFullLyrics = false },
                        onSeekMs = { audioPlayer.seekToMs(it) }
                    )
                }
            }

            // Fullscreen Now Playing (Vinyl Mode, Lyrics, Queue)
            AnimatedVisibility(
                visible = showNowPlaying && currentTrack != null,
                enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 3 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 3 }
            ) {
                currentTrack?.let { tr ->
                    NowPlayingOverlay(
                        track = tr,
                        isPlaying = isPlaying,
                        posMs = posMs,
                        durationMs = durationMs,
                        queue = queue,
                        lyrics = lyrics,
                        primaryColor = primaryColor,
                        cardColor = cardColor,
                        inkColor = inkColor,
                        onClose = { showNowPlaying = false },
                        onTogglePlay = { audioPlayer.togglePlayPause() },
                        onPrev = { if (queue.isNotEmpty()) playFromList(queue, (currentIndex - 1 + queue.size) % queue.size) },
                        onNext = { playNext() },
                        onSeekMs = { audioPlayer.seekToMs(it) },
                        onPlayQueueIdx = { idx -> playFromList(queue, idx) },
                        onOpenEq = { showEqDialog = true },
                        onOpenSoundStyle = { showSoundStyleDialog = true }
                    )
                }
            }

            // Stats for Nerds / Audio Signal Pipeline Dialog
            if (showPipelineStatsDialog) {
                AlertDialog(
                    onDismissRequest = { showPipelineStatsDialog = false },
                    containerColor = cardColor,
                    title = { Text("Audio Signal Pipeline", color = inkColor, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(bgColor).padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CenteredText(pipelineStats.sourceLabel, inkColor, 11.sp, FontWeight.SemiBold)
                                CenteredText("->", inkColor.copy(alpha = 0.65f), 11.sp)
                                CenteredText(pipelineStats.codec, inkColor, 11.sp, FontWeight.SemiBold)
                                CenteredText("->", inkColor.copy(alpha = 0.65f), 11.sp)
                                CenteredText(pipelineStats.outputMode.take(16), inkColor, 11.sp, FontWeight.SemiBold)
                            }
                            val rows = listOf(
                                "Sample Rate" to if (pipelineStats.sampleRateHz > 0) "${pipelineStats.sampleRateHz} Hz" else "-",
                                "Bit Depth" to if (pipelineStats.bitDepth > 0) "${pipelineStats.bitDepth}-bit" else "-",
                                "Bitrate" to if (pipelineStats.bitrateKbps > 0) "${pipelineStats.bitrateKbps} kbps" else "-",
                                "Lossless" to if (pipelineStats.isLossless) "Yes (Bit-Exact)" else "No (Lossy Stream)",
                                "Output Device" to pipelineStats.outputDevice,
                                "Crossfade / ReplayGain" to "${crossfadeSec}s / ${if (replayGainEnabled) "On" else "Off"}",
                                "Skip Silence" to if (skipSilenceEnabled) "On" else "Off"
                            )
                            rows.forEach { (k, v) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    CenteredText(k, inkColor.copy(alpha = 0.65f), 12.sp)
                                    CenteredText(v, inkColor, 12.sp, FontWeight.SemiBold)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        SwaraButton("Close", primaryColor, { showPipelineStatsDialog = false })
                    }
                )
            }

            // Equalizer Dialog (10-band + Crossfade + ReplayGain)
            if (showEqDialog) {
                AlertDialog(
                    onDismissRequest = { showEqDialog = false },
                    containerColor = cardColor,
                    title = { Text("10-Band Equalizer & DSP", color = inkColor) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                DESKTOP_EQ_PRESETS.keys.take(4).forEach { name ->
                                    SwaraChip(name, eqPreset == name, primaryColor, bgColor, inkColor, onClick = {
                                        eqPreset = name
                                        eqBands = DESKTOP_EQ_PRESETS[name] ?: eqBands
                                        audioPlayer.setEqualizer(eqBands)
                                    })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                DESKTOP_EQ_PRESETS.keys.drop(4).forEach { name ->
                                    SwaraChip(name, eqPreset == name, primaryColor, bgColor, inkColor, onClick = {
                                        eqPreset = name
                                        eqBands = DESKTOP_EQ_PRESETS[name] ?: eqBands
                                        audioPlayer.setEqualizer(eqBands)
                                    })
                                }
                            }
                            val labels = listOf("32Hz", "64Hz", "125Hz", "250Hz", "500Hz", "1kHz", "2kHz", "4kHz", "8kHz", "16kHz")
                            eqBands.forEachIndexed { idx, db ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CenteredText(labels.getOrElse(idx) { "" }, color = inkColor, fontSize = 10.sp, modifier = Modifier.width(42.dp))
                                    Slider(
                                        value = db,
                                        valueRange = -12f..12f,
                                        onValueChange = { v ->
                                            eqPreset = "Custom"
                                            eqBands = eqBands.toMutableList().apply { set(idx, v) }
                                            audioPlayer.setEqualizer(eqBands)
                                        },
                                        modifier = Modifier.weight(1f).height(18.dp)
                                    )
                                    CenteredText("${db.toInt()}dB", color = inkColor, fontSize = 10.sp, modifier = Modifier.width(34.dp))
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CenteredText("Crossfade: ${crossfadeSec}s", color = inkColor, fontSize = 11.sp, modifier = Modifier.width(86.dp))
                                Slider(
                                    value = crossfadeSec.toFloat(),
                                    valueRange = 0f..12f,
                                    onValueChange = {
                                        crossfadeSec = it.toInt()
                                        audioPlayer.setCrossfadeSeconds(crossfadeSec)
                                    },
                                    modifier = Modifier.weight(1f).height(18.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                CenteredText("ReplayGain Normalization", color = inkColor, fontSize = 12.sp)
                                Switch(checked = replayGainEnabled, onCheckedChange = {
                                    replayGainEnabled = it
                                    audioPlayer.setReplayGainEnabled(it)
                                })
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { showEqDialog = false }) { Text("Done", color = inkColor) } }
                )
            }

            // Sound Style & Speed Dialog
            if (showSoundStyleDialog) {
                val styles = listOf(
                    "Normal" to 1.0f,
                    "Sped up" to 1.25f,
                    "Slowed" to 0.85f,
                    "Nightcore" to 1.35f,
                    "Lo-fi" to 0.94f,
                    "Vaporwave" to 0.78f,
                )
                AlertDialog(
                    onDismissRequest = { showSoundStyleDialog = false },
                    containerColor = cardColor,
                    title = { Text("Sound Style & Speed", color = inkColor) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            styles.chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { (name, rate) ->
                                        SwaraChip(name, soundStyle == name, primaryColor, bgColor, inkColor, onClick = {
                                            soundStyle = name
                                            playbackRate = rate
                                            audioPlayer.setRate(rate.toDouble())
                                        })
                                    }
                                }
                            }
                            Text("Speed: ${"%.2fx".format(playbackRate)}", color = inkColor, fontSize = 12.sp)
                            Slider(
                                value = playbackRate,
                                valueRange = 0.6f..1.6f,
                                onValueChange = { r ->
                                    soundStyle = "Custom"
                                    playbackRate = r
                                    audioPlayer.setRate(r.toDouble())
                                }
                            )
                        }
                    },
                    confirmButton = { TextButton(onClick = { showSoundStyleDialog = false }) { Text("Done", color = inkColor) } }
                )
            }

            // Save to Playlist Picker Dialog
            playlistPickerTrack?.let { tr ->
                AlertDialog(
                    onDismissRequest = { playlistPickerTrack = null },
                    containerColor = cardColor,
                    title = { Text("Save to Playlist", color = inkColor) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (playlists.isEmpty()) Text("No playlists yet.", color = inkColor.copy(alpha = 0.6f))
                            playlists.forEach { pl ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(bgColor).clickable {
                                        if (pl.tracks.none { it.id == tr.id }) {
                                            playlists = playlists.map { if (it.id == pl.id) it.copy(tracks = it.tracks + tr) else it }
                                            persist()
                                        }
                                        statusBanner = "Added to ${pl.name}"
                                        playlistPickerTrack = null
                                    }.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(pl.name, color = inkColor, fontWeight = FontWeight.Medium)
                                    Text("${pl.tracks.size} songs", color = inkColor.copy(alpha = 0.6f), fontSize = 12.sp)
                                }
                            }
                            OutlinedButton(
                                onClick = { playlistPickerTrack = null; showNewPlaylistDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("+ Create New Playlist", color = inkColor) }
                        }
                    },
                    confirmButton = { TextButton(onClick = { playlistPickerTrack = null }) { Text("Close", color = inkColor) } }
                )
            }

            if (showImportPlaylistDialog) {
                AlertDialog(
                    onDismissRequest = { if (!importLoading) showImportPlaylistDialog = false },
                    containerColor = cardColor,
                    title = { Text("Import Playlist", color = inkColor) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Paste a public Spotify or YouTube Music playlist URL:", color = inkColor.copy(alpha = 0.7f), fontSize = 12.sp)
                            OutlinedTextField(
                                value = importUrlInput,
                                onValueChange = { importUrlInput = it },
                                placeholder = { Text("https://open.spotify.com/playlist/...") },
                                singleLine = true,
                                enabled = !importLoading,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (importLoading) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = primaryColor)
                                    Text("Importing tracks...", color = inkColor.copy(alpha = 0.75f), fontSize = 12.sp)
                                }
                            }
                            if (importError != null) Text(importError.orEmpty(), color = Color(0xFFFCA5A5), fontSize = 12.sp)
                        }
                    },
                    confirmButton = {
                        Button(
                            enabled = !importLoading && importUrlInput.trim().isNotEmpty(),
                            onClick = {
                                val url = importUrlInput.trim()
                                scope.launch {
                                    importLoading = true
                                    importError = null
                                    val res = ytClient.importPlaylistFromUrl(url, hl = "en", gl = country)
                                    res.onSuccess { imp ->
                                        val newId = "imp_${System.currentTimeMillis()}"
                                        playlists = playlists + DesktopPlaylist(newId, imp.title, imp.tracks)
                                        persist()
                                        selectedPlaylistId = newId
                                        activeTab = NavTab.PLAYLIST
                                        importUrlInput = ""
                                        showImportPlaylistDialog = false
                                    }.onFailure { err ->
                                        importError = err.message ?: "Import failed"
                                    }
                                    importLoading = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = Color.White)
                        ) { Text("Import") }
                    },
                    dismissButton = {
                        TextButton(enabled = !importLoading, onClick = { showImportPlaylistDialog = false }) { Text("Cancel", color = inkColor.copy(alpha = 0.7f)) }
                    }
                )
            }

            if (showNewPlaylistDialog) {
                AlertDialog(
                    onDismissRequest = { showNewPlaylistDialog = false },
                    containerColor = cardColor,
                    title = { Text("Create New Playlist", color = inkColor) },
                    text = {
                        OutlinedTextField(value = newPlaylistName, onValueChange = { newPlaylistName = it }, placeholder = { Text("Playlist name") }, singleLine = true)
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val name = newPlaylistName.trim()
                                if (name.isNotEmpty()) {
                                    playlists = playlists + DesktopPlaylist("pl_${System.currentTimeMillis()}", name, emptyList())
                                    persist()
                                    newPlaylistName = ""
                                }
                                showNewPlaylistDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = Color.White)
                        ) { Text("Create") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showNewPlaylistDialog = false }) { Text("Cancel", color = inkColor.copy(alpha = 0.7f)) }
                    }
                )
            }

            // Logo-only animated splash screen (196.dp)
            AnimatedVisibility(
                visible = showSplash,
                exit = fadeOut(tween(450)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color(0xFF0D1524)),
                    contentAlignment = Alignment.Center
                ) {
                    SwaraAnimatedLogo(
                        modifier = Modifier.size(196.dp),
                        onAnimationFinished = { showSplash = false }
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedEqualizerBars(color: Color) {
    val inf = rememberInfiniteTransition()
    val h1 by inf.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse))
    val h2 by inf.animateFloat(0.35f, 1f, infiniteRepeatable(tween(340, delayMillis = 120), RepeatMode.Reverse))
    val h3 by inf.animateFloat(0.2f, 1f, infiniteRepeatable(tween(480, delayMillis = 200), RepeatMode.Reverse))
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.height(14.dp)) {
        listOf(h1, h2, h3).forEach { frac ->
            Box(Modifier.width(3.dp).fillMaxHeight(frac).clip(RoundedCornerShape(2.dp)).background(color))
        }
    }
}

@Composable
private fun ShimmerListSkeleton(cardColor: Color) {
    val inf = rememberInfiniteTransition()
    val alpha by inf.animateFloat(0.35f, 0.75f, infiniteRepeatable(tween(800), RepeatMode.Reverse))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(6) {
            Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(12.dp)).background(cardColor.copy(alpha = alpha)))
        }
    }
}

@Composable
private fun RailNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    primaryColor: Color,
    inkColor: Color,
    onClick: () -> Unit,
) {
    val pillBg by animateColorAsState(if (selected) primaryColor.copy(alpha = 0.24f) else Color.Transparent, tween(180))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(32.dp)
                .clip(CircleShape)
                .background(pillBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = if (selected) inkColor else inkColor.copy(alpha = 0.72f), modifier = Modifier.size(20.dp))
        }
        CenteredText(
            label,
            color = if (selected) inkColor else inkColor.copy(alpha = 0.72f),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun SidebarNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    badge: String? = null,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(if (selected) cardColor else Color.Transparent, tween(180))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, null, tint = if (selected) inkColor else inkColor.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
        CenteredText(
            label,
            color = if (selected) inkColor else inkColor.copy(alpha = 0.78f),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        if (!badge.isNullOrBlank()) {
            CenteredText(badge, color = inkColor.copy(alpha = 0.55f), fontSize = 11.sp)
        }
    }
}

@Composable
private fun WindowControlBtn(
    icon: ImageVector,
    inkColor: Color,
    isClose: Boolean = false,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bg = when {
        hovered && isClose -> Color(0xFFE81123)
        hovered -> inkColor.copy(alpha = 0.12f)
        else -> Color.Transparent
    }
    val tint = if (hovered && isClose) Color.White else inkColor.copy(alpha = 0.8f)

    Box(
        modifier = Modifier
            .size(width = 46.dp, height = 32.dp)
            .background(bg)
            .hoverable(interactionSource)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    cardColor: Color,
    inkColor: Color,
    primaryColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(primaryColor.copy(alpha = 0.14f), cardColor)))
            .border(1.dp, inkColor.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(value, color = inkColor, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(label, color = inkColor.copy(alpha = 0.65f), fontSize = 12.sp)
    }
}

@Composable
private fun ConnectAndroidView(
    listenCode: String?,
    listenStatus: String?,
    joinInput: String,
    localIp: String,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onJoinInputChange: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onLeaveRoom: () -> Unit,
    onPushMobileSync: (String) -> Unit,
    onPullMobileSync: (String) -> Unit,
    onImportBackupFile: () -> Unit,
) {
    var syncCodeInput by remember { mutableStateOf("SWARA6") }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Text("Connect & Sync with Swara Mobile", color = inkColor, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Sync playback in real-time OR transfer all Liked Songs & Playlists between Swara Mobile and Swara Desktop.", color = inkColor.copy(alpha = 0.68f), fontSize = 13.sp)
        }
        if (listenStatus != null) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(cardColor).border(1.dp, primaryColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)).padding(14.dp)
                ) {
                    Text(listenStatus, color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cardColor).padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SwaraQrCodeBox(
                        data = "swara://sync?lan=http://$localIp:48290&code=${syncCodeInput.ifBlank { "SWARA6" }}",
                        modifier = Modifier.size(156.dp)
                    )
                    Text("Scan dari Swara Android", color = inkColor.copy(alpha = 0.72f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Transfer Library & Playlists (Mobile <-> Desktop)", color = inkColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Scan QR code di samping dari Swara Android (Settings / Listen Together) untuk sync otomatis lewat Wi-Fi LAN (http://$localIp:48290) atau cloud relay.", color = inkColor.copy(alpha = 0.68f), fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = syncCodeInput,
                            onValueChange = { syncCodeInput = it.uppercase().take(12) },
                            placeholder = { Text("Sync Code", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.width(150.dp)
                        )
                        SwaraButton("Pull from Mobile", primaryColor, { onPullMobileSync(syncCodeInput) }, Icons.Rounded.Download)
                        SwaraOutlinedButton("Push to Mobile", inkColor, { onPushMobileSync(syncCodeInput) }, Icons.Rounded.Upload)
                        SwaraOutlinedButton("Import Backup (.json)", inkColor, onImportBackupFile)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(cardColor).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("1. Create Listen Together Room (Host)", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("Enter the generated code in Listen Together on Swara Android.", color = inkColor.copy(alpha = 0.65f), fontSize = 12.sp)
                    Button(onClick = onCreateRoom, colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                        Text("Create Host Room")
                    }
                }
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(cardColor).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("2. Join Android Room", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    OutlinedTextField(value = joinInput, onValueChange = onJoinInputChange, placeholder = { Text("10-char room code", fontSize = 12.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = onJoinRoom,
                        enabled = joinInput.trim().length >= 4,
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor.copy(alpha = 0.8f), contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Join Room") }
                }
            }
        }
        if (listenCode != null) {
            item {
                OutlinedButton(onClick = onLeaveRoom, colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFCA5A5))) { Text("Leave Room") }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(cardColor).padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Direct LAN Sync Server Active", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Listening on local Wi-Fi port 48290 (GET/POST JSON)", color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp)
                }
                Text("http://$localIp:48290", color = inkColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun SettingsView(
    themeMode: String,
    accentId: String,
    audioQuality: String,
    country: String,
    language: String,
    soundStyle: String,
    eqPreset: String,
    sleepRemainingSec: Int,
    dynamicIslandEnabled: Boolean,
    dynamicArtColorEnabled: Boolean,
    romanizeLyrics: Boolean,
    discordRpcEnabled: Boolean,
    listenBrainzToken: String,
    hideExplicit: Boolean,
    hideAiTracks: Boolean,
    audioOutputDevices: List<String>,
    selectedAudioDevice: String,
    bitPerfectEnabled: Boolean,
    skipSilenceEnabled: Boolean,
    stopAfterThisTrack: Boolean,
    sourceModules: List<LosslessSourceModule>,
    downloadsBytes: Long,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onThemeChange: (String) -> Unit,
    onAccentChange: (String) -> Unit,
    onQualityChange: (String) -> Unit,
    onCountryChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onOpenEq: () -> Unit,
    onOpenSoundStyle: () -> Unit,
    onToggleDynamicIsland: () -> Unit,
    onToggleDynamicArtColor: () -> Unit,
    onToggleRomanize: () -> Unit,
    onToggleDiscordRpc: () -> Unit,
    onSaveListenBrainzToken: (String) -> Unit,
    onFlushScrobbles: () -> Unit,
    onToggleHideExplicit: () -> Unit,
    onToggleHideAi: () -> Unit,
    onSelectAudioDevice: (String) -> Unit,
    onToggleBitPerfect: () -> Unit,
    onToggleSkipSilence: () -> Unit,
    onToggleStopAfterTrack: () -> Unit,
    onAddSourceModule: (String, String) -> Unit,
    onToggleSourceModule: (String) -> Unit,
    onTestSourceModule: (String) -> Unit,
    onDeleteSourceModule: (String) -> Unit,
    onScanLocalFolder: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onCycleSleep: () -> Unit,
    onClearDownloads: () -> Unit,
    onClearHistory: () -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.widthIn(max = 680.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Text("Settings", color = inkColor, fontSize = 26.sp, fontWeight = FontWeight.Bold) }

        item {
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cardColor).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Appearance", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("dark" to "Dark Ocean", "amoled" to "AMOLED", "light" to "Light Sand").forEach { (key, label) ->
                        SwaraChip(label, themeMode == key, primaryColor, Color.Transparent, inkColor, onClick = { onThemeChange(key) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BUILTIN_ACCENTS.forEach { acc ->
                        val selected = accentId == acc.id
                        Row(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(CircleShape)
                                .background(if (selected) acc.primary.copy(alpha = 0.2f) else Color.Transparent)
                                .border(1.5.dp, if (selected) acc.primary else inkColor.copy(alpha = 0.18f), CircleShape)
                                .clickable { onAccentChange(acc.id) }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(acc.primary))
                            CenteredText(acc.name, color = inkColor, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cardColor).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Audio & Playback", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("lossless" to "Lossless (FLAC)", "high" to "Best (256k)", "medium" to "Normal (128k)", "low" to "Data Saver").forEach { (key, label) ->
                        SwaraChip(label, audioQuality == key, primaryColor, Color.Transparent, inkColor, onClick = { onQualityChange(key) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwaraOutlinedButton("Equalizer: $eqPreset", inkColor, onOpenEq)
                    SwaraOutlinedButton("Sound Style: $soundStyle", inkColor, onOpenSoundStyle)
                    SwaraOutlinedButton(if (sleepRemainingSec > 0) "Sleep: ${sleepRemainingSec / 60}m" else "Sleep Timer: Off", inkColor, onCycleSleep)
                    SwaraOutlinedButton(if (dynamicIslandEnabled) "Dynamic Island: On" else "Dynamic Island: Off", inkColor, onToggleDynamicIsland)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwaraOutlinedButton(if (bitPerfectEnabled) "Bit-Perfect DAC: On" else "Bit-Perfect DAC: Off", inkColor, onToggleBitPerfect)
                    SwaraOutlinedButton(if (skipSilenceEnabled) "Skip Silence: On" else "Skip Silence: Off", inkColor, onToggleSkipSilence)
                    SwaraOutlinedButton(if (stopAfterThisTrack) "Stop After Track: On" else "Stop After Track: Off", inkColor, onToggleStopAfterTrack)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwaraOutlinedButton(if (dynamicArtColorEnabled) "Dynamic Art Glow: On" else "Dynamic Art Glow: Off", inkColor, onToggleDynamicArtColor)
                    SwaraOutlinedButton(if (romanizeLyrics) "Romanize Lyrics: On" else "Romanize Lyrics: Off", inkColor, onToggleRomanize)
                }
                Text("Output Audio Device", color = inkColor.copy(alpha = 0.65f), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    audioOutputDevices.take(4).forEach { dev ->
                        SwaraChip(dev.take(22), selectedAudioDevice == dev, primaryColor, Color.Transparent, inkColor, onClick = { onSelectAudioDevice(dev) })
                    }
                }
            }
        }

        item {
            var srcName by remember { mutableStateOf("") }
            var srcUrl by remember { mutableStateOf("") }
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cardColor).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Pluggable Lossless Source Modules", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text("Add JSON REST endpoints returning {\"url\":\"...\",\"codec\":\"FLAC\",\"sampleRate\":96000,\"bitDepth\":24}. Placeholders: {title}, {artist}, {id}.", color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = srcName, onValueChange = { srcName = it }, placeholder = { Text("Name", fontSize = 12.sp) }, singleLine = true, modifier = Modifier.width(130.dp))
                    OutlinedTextField(value = srcUrl, onValueChange = { srcUrl = it }, placeholder = { Text("https://host/stream?title={title}&artist={artist}", fontSize = 12.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                    SwaraButton("Add", primaryColor, enabled = srcName.isNotBlank() && srcUrl.startsWith("http"), onClick = {
                        onAddSourceModule(srcName, srcUrl)
                        srcName = ""
                        srcUrl = ""
                    })
                }
                sourceModules.forEach { mod ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(inkColor.copy(alpha = 0.05f)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            CenteredText("${mod.name} (${mod.lastStatus})", inkColor, 12.sp, FontWeight.SemiBold)
                            CenteredText(mod.endpointTemplate, inkColor.copy(alpha = 0.65f), 10.sp)
                        }
                        SwaraOutlinedButton(if (mod.enabled) "Enabled" else "Disabled", inkColor, { onToggleSourceModule(mod.id) })
                        SwaraOutlinedButton("Test", inkColor, { onTestSourceModule(mod.id) })
                        SwaraOutlinedButton("Delete", inkColor, { onDeleteSourceModule(mod.id) })
                    }
                }
            }
        }

        item {
            var tokenInput by remember(listenBrainzToken) { mutableStateOf(listenBrainzToken) }
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cardColor).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Integrations & Content Filter", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwaraOutlinedButton(if (discordRpcEnabled) "Discord RPC: On" else "Discord RPC: Off", inkColor, onToggleDiscordRpc)
                    SwaraOutlinedButton(if (hideExplicit) "Hide Explicit: On" else "Hide Explicit: Off", inkColor, onToggleHideExplicit)
                    SwaraOutlinedButton(if (hideAiTracks) "Hide AI Tracks: On" else "Hide AI Tracks: Off", inkColor, onToggleHideAi)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        placeholder = { Text("ListenBrainz User Token", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    SwaraButton("Save", primaryColor, onClick = { onSaveListenBrainzToken(tokenInput) })
                    SwaraOutlinedButton("Flush", inkColor, onFlushScrobbles)
                }
            }
        }

        item {
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cardColor).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Language & Home Region", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text("Language", color = inkColor.copy(alpha = 0.65f), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SUPPORTED_LANGUAGES.forEach { (code, name) ->
                        SwaraChip(name, language == code, primaryColor, Color.Transparent, inkColor, onClick = { onLanguageChange(code) })
                    }
                }
                Text("Country / Home Region", color = inkColor.copy(alpha = 0.65f), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SUPPORTED_REGIONS.forEach { (code, name) ->
                        SwaraChip(code, country == code, primaryColor, Color.Transparent, inkColor, onClick = { onCountryChange(code) })
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cardColor).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val mb = downloadsBytes / (1024.0 * 1024.0)
                Text("Storage (${"%.1f".format(mb)} MB downloaded)", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SwaraOutlinedButton("Scan Local Folder", inkColor, onScanLocalFolder)
                    SwaraOutlinedButton("Export Backup", inkColor, onExportBackup)
                    SwaraOutlinedButton("Restore Backup", inkColor, onRestoreBackup)
                    SwaraOutlinedButton("Clear Downloads", inkColor, onClearDownloads)
                    SwaraOutlinedButton("Clear History", inkColor, onClearHistory)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cardColor).padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("About Swara Desktop", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("v1.0.0 • Native Compose Desktop • GPL-3.0", color = inkColor.copy(alpha = 0.6f), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun TrackListView(
    tracks: List<DesktopTrack>,
    currentTrack: DesktopTrack?,
    isPlaying: Boolean,
    likedTracks: List<DesktopTrack>,
    downloadedIds: Set<String> = emptySet(),
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onPlay: (List<DesktopTrack>, Int) -> Unit,
    onToggleLike: (DesktopTrack) -> Unit,
    onDownload: (DesktopTrack) -> Unit = {},
    onSaveToPlaylist: (DesktopTrack) -> Unit = {},
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
            val isCurrent = currentTrack?.id == track.id
            val isLiked = likedTracks.any { it.id == track.id }
            val isDownloaded = downloadedIds.contains(track.id)
            val bmp = rememberArtwork(track.artworkUrl)

            ContextMenuArea(
                items = {
                    listOf(
                        ContextMenuItem("Play Now") { onPlay(tracks, idx) },
                        ContextMenuItem("Save to Playlist") { onSaveToPlaylist(track) },
                        ContextMenuItem(if (isLiked) "Remove from Liked" else "Add to Liked") { onToggleLike(track) },
                    ) + if (!track.id.startsWith("loc_")) listOf(ContextMenuItem("Download Offline") { onDownload(track) }) else emptyList()
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isCurrent) primaryColor.copy(alpha = 0.16f) else Color.Transparent)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onPlay(tracks, idx) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                Box(modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)).background(cardColor), contentAlignment = Alignment.Center) {
                    if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    if (isCurrent) {
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                            if (isPlaying) AnimatedEqualizerBars(primaryColor)
                            else Icon(Icons.Rounded.PlayArrow, null, tint = Color.White)
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    CenteredText(track.title, color = inkColor, fontSize = 14.sp, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                    CenteredText(track.artist, color = inkColor.copy(alpha = 0.62f), fontSize = 12.sp, maxLines = 1)
                }

                IconButton(onClick = { onSaveToPlaylist(track) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, "Save to playlist", tint = inkColor.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
                }
                if (!track.id.startsWith("loc_")) {
                    IconButton(onClick = { onDownload(track) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                            "Download",
                            tint = if (isDownloaded) inkColor else inkColor.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = { onToggleLike(track) }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        null,
                        tint = if (isLiked) Color(0xFFFF3B6B) else inkColor.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            }
        }
    }
}
