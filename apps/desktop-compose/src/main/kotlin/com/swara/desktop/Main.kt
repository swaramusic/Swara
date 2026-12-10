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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage as Coil3AsyncImage
import com.materialkolor.rememberDynamicColorScheme
import com.swara.core.domain.ScrobbleEntry
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import io.github.alexzhirkevich.compottie.Compottie
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.animateLottieCompositionAsState
import io.github.alexzhirkevich.compottie.rememberLottieComposition
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jetbrains.skia.Image as SkiaImage
import java.awt.FileDialog
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

// Exact Swara Android Accent Presets (Track.kt)
internal data class DesktopAccent(val id: String, val name: String, val primary: Color, val glow: Color)

internal val BUILTIN_ACCENTS = listOf(
    DesktopAccent("cobalt", "Cobalt", Color(0xFF2563EB), Color(0xFF102042)),
    DesktopAccent("violet", "Iris Violet", Color(0xFF7C3AED), Color(0xFF231342)),
    DesktopAccent("sakura", "Sakura", Color(0xFFE11D48), Color(0xFF311120)),
    DesktopAccent("matcha", "Emerald", Color(0xFF059669), Color(0xFF0D2820)),
    DesktopAccent("tangerine", "Amber", Color(0xFFEA580C), Color(0xFF2E170B)),
)

internal val SUPPORTED_REGIONS = listOf(
    "ID" to "Indonesia",
    "US" to "United States",
    "GB" to "United Kingdom",
    "JP" to "Japan",
    "KR" to "South Korea",
    "MY" to "Malaysia",
    "SG" to "Singapore",
    "PH" to "Philippines",
    "TH" to "Thailand",
    "VN" to "Vietnam",
    "AU" to "Australia",
    "NZ" to "New Zealand",
    "CA" to "Canada",
    "DE" to "Germany",
    "FR" to "France",
    "NL" to "Netherlands",
    "IT" to "Italy",
    "ES" to "Spain",
    "PT" to "Portugal",
    "PL" to "Poland",
    "SE" to "Sweden",
    "TR" to "Turkey",
    "RU" to "Russia",
    "IN" to "India",
    "AE" to "UAE",
    "SA" to "Saudi Arabia",
    "BR" to "Brazil",
    "MX" to "Mexico",
    "AR" to "Argentina",
    "CL" to "Chile",
    "CO" to "Colombia",
    "ZA" to "South Africa",
)
internal val SUPPORTED_LANGUAGES = listOf(
    "en" to "English",
    "id" to "Indonesia",
    "ja" to "日本語",
    "ko" to "한국어",
    "zh" to "中文",
    "es" to "Español",
    "fr" to "Français",
    "de" to "Deutsch",
    "pt" to "Português",
    "ar" to "العربية",
    "hi" to "हिन्दी",
    "th" to "ไทย",
    "vi" to "Tiếng Việt",
    "ms" to "Melayu",
    "tl" to "Tagalog",
)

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
    HOME, EXPLORE, SEARCH, LIBRARY, HISTORY, DOWNLOADS, PLAYLIST, CONNECT, STATS, SETTINGS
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
    var shuffleEnabled by mutableStateOf(false)
    var repeatMode by mutableStateOf(0)
    var primaryColor by mutableStateOf(Color(0xFF2563EB))
    var appBgColor by mutableStateOf(Color(0xFF0B111E))
    var theme by mutableStateOf("artwork")
    var shape by mutableStateOf("square")
    var sizeMode by mutableStateOf("medium")
    var opacity by mutableStateOf(1.0f)
    var showArtist by mutableStateOf(true)
    var showLyrics by mutableStateOf(true)
    var showHeart by mutableStateOf(true)
    var showProgress by mutableStateOf(true)
    var showEqualizer by mutableStateOf(true)
    var liveLyricText by mutableStateOf("")
    var isLiked by mutableStateOf(false)
    var onTogglePlay: () -> Unit = {}
    var onPrev: () -> Unit = {}
    var onNext: () -> Unit = {}
    var onToggleShuffle: () -> Unit = {}
    var onToggleRepeat: () -> Unit = {}
    var onToggleLike: () -> Unit = {}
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

    var windowTitle by remember { mutableStateOf("Swara") }
    var windowAlwaysOnTop by remember { mutableStateOf(DesktopStorage.load().alwaysOnTop) }

    Window(
        onCloseRequest = ::exitApplication,
        title = windowTitle,
        icon = windowIcon,
        undecorated = true,
        alwaysOnTop = windowAlwaysOnTop,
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
            onWindowMetaChange = { title, onTop ->
                windowTitle = title
                windowAlwaysOnTop = onTop
            },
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
        val baseW = when (islandState.sizeMode) {
            "small" -> 276.dp
            "large" -> 356.dp
            else -> 316.dp
        }
        val baseH = when (islandState.sizeMode) {
            "small" -> 110.dp
            "large" -> 136.dp
            else -> 122.dp
        }
        val pillWidth by animateDpAsState(if (expanded) baseW else 242.dp, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        val pillHeight by animateDpAsState(if (expanded) baseH else 40.dp, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        val islandWindowState = rememberWindowState(width = 376.dp, height = 152.dp)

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
                window.setLocation(maxBounds.x + (maxBounds.width - 376) / 2, maxBounds.y + 8)
                window.isAlwaysOnTop = true
                window.toFront()
            }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                val tr = islandState.track ?: return@Box
                val bmp = rememberArtwork(tr.artworkUrl, tr.id)
                val islandAccent = remember(tr.id, bmp, islandState.primaryColor) { extractArtworkAccent(bmp) ?: islandState.primaryColor }
                val islandLight = islandState.theme == "light"
                val islandBg = when (islandState.theme) {
                    "light" -> Color(0xFFF6F8FC)
                    "app" -> islandState.appBgColor
                    "artwork" -> Color(
                        red = (islandAccent.red * 0.24f).coerceIn(0.04f, 0.22f),
                        green = (islandAccent.green * 0.24f).coerceIn(0.04f, 0.22f),
                        blue = (islandAccent.blue * 0.30f).coerceIn(0.06f, 0.28f),
                        alpha = 1f
                    )
                    else -> Color(0xFF0A0E17)
                }
                val islandInk = if (islandLight) Color(0xFF0F172A) else Color.White
                var wavePhase by remember { mutableStateOf(0f) }
                LaunchedEffect(islandState.isPlaying) {
                    while (islandState.isPlaying) {
                        wavePhase = (wavePhase + 0.22f) % (2f * kotlin.math.PI.toFloat())
                        delay(40L)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(if (expanded) 22.dp else 999.dp),
                    color = islandBg,
                    shadowElevation = 12.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, islandInk.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .size(pillWidth, pillHeight)
                        .graphicsLayer { alpha = islandState.opacity.coerceIn(0.4f, 1f) }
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
                                val artShape = if (islandState.shape == "circle" || islandState.shape == "vinyl") CircleShape else RoundedCornerShape(10.dp)
                                val vinylAngle = if (islandState.shape == "vinyl" && islandState.isPlaying) (wavePhase * 18f) % 360f else 0f
                                Box(Modifier.size(38.dp).clip(artShape).graphicsLayer { rotationZ = vinylAngle }.background(Color(0xFF152033))) {
                                    if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CenteredText(tr.title, color = islandInk, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                                        if (islandState.isPlaying && islandState.showEqualizer) {
                                            AnimatedEqualizerBars(islandState.primaryColor)
                                        }
                                    }
                                    if (islandState.showLyrics && islandState.liveLyricText.isNotBlank()) {
                                        CenteredText(islandState.liveLyricText, color = Color.White, fontSize = 10.sp, maxLines = 1)
                                    } else if (islandState.showArtist) {
                                        CenteredText(tr.artist, color = islandInk.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 1)
                                    }
                                }
                                if (islandState.showHeart) {
                                    IconButton(onClick = { islandState.onToggleLike() }, modifier = Modifier.size(22.dp)) {
                                        Icon(
                                            if (islandState.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            null,
                                            tint = if (islandState.isLiked) Color(0xFFFF3B6B) else islandInk.copy(alpha = 0.6f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = { islandState.enabled = false }, modifier = Modifier.size(22.dp)) {
                                    Icon(Icons.Rounded.Close, null, tint = islandInk.copy(alpha = 0.6f), modifier = Modifier.size(14.dp))
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                IconButton(onClick = { islandState.onToggleShuffle() }, modifier = Modifier.size(26.dp)) {
                                    Icon(
                                        Icons.Rounded.Shuffle,
                                        "Shuffle",
                                        tint = if (islandState.shuffleEnabled) islandState.primaryColor else islandInk.copy(alpha = 0.65f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(onClick = { islandState.onPrev() }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.SkipPrevious, null, tint = islandInk, modifier = Modifier.size(20.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(islandState.primaryColor)
                                        .clickable { islandState.onTogglePlay() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(if (islandState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { islandState.onNext() }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.SkipNext, null, tint = islandInk, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { islandState.onToggleRepeat() }, modifier = Modifier.size(26.dp)) {
                                    Icon(
                                        if (islandState.repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                        "Repeat",
                                        tint = if (islandState.repeatMode > 0) islandState.primaryColor else islandInk.copy(alpha = 0.65f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (islandState.showProgress) {
                                val rawFrac = if (islandState.durationMs > 0L) (islandState.posMs.toFloat() / islandState.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                                val smoothFrac by animateFloatAsState(rawFrac, tween(180))
                                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                                    val w = size.width
                                    val midY = size.height * 0.5f
                                    val activeW = (w * smoothFrac).coerceIn(0f, w)
                                    drawLine(
                                        color = islandInk.copy(alpha = 0.16f),
                                        start = androidx.compose.ui.geometry.Offset(0f, midY),
                                        end = androidx.compose.ui.geometry.Offset(w, midY),
                                        strokeWidth = 3.dp.toPx(),
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                                    )
                                    if (activeW > 0.5f) {
                                        drawLine(
                                            color = islandState.primaryColor,
                                            start = androidx.compose.ui.geometry.Offset(0f, midY),
                                            end = androidx.compose.ui.geometry.Offset(activeW, midY),
                                            strokeWidth = 3.dp.toPx(),
                                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                                        )
                                        drawCircle(
                                            color = islandState.primaryColor.copy(alpha = 0.28f),
                                            radius = 6.dp.toPx(),
                                            center = androidx.compose.ui.geometry.Offset(activeW, midY)
                                        )
                                        drawCircle(
                                            color = Color.White,
                                            radius = 3.2.dp.toPx(),
                                            center = androidx.compose.ui.geometry.Offset(activeW, midY)
                                        )
                                    }
                                }
                            }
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
    onWindowMetaChange: (title: String, alwaysOnTop: Boolean) -> Unit = { _, _ -> },
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    draggableBar: @Composable (@Composable () -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val ytClient = remember { YouTubeMusicDesktopClient() }
    val initial = remember { DesktopStorage.load() }

    // Theme & Settings (Persisted)
    var extraPrefs by remember { mutableStateOf(initial) }
    var updateStatusText by remember { mutableStateOf("Swara Desktop 1.0.0 (Latest release)") }
    var availableUpdate by remember { mutableStateOf<DesktopUpdateInfo?>(null) }
    var updateDownloadPct by remember { mutableStateOf<Int?>(null) }
    var themeMode by remember { mutableStateOf(initial.themeMode) }
    var accentId by remember { mutableStateOf(initial.accentId) }
    var audioQuality by remember { mutableStateOf(initial.audioQuality) }
    var country by remember { mutableStateOf(initial.country) }
    var language by remember { mutableStateOf(initial.language) }
    var romanizeLyrics by remember { mutableStateOf(initial.romanizeLyrics) }
    var showSidebar by remember { mutableStateOf(false) }

    val activeAccent = BUILTIN_ACCENTS.find { it.id == accentId } ?: BUILTIN_ACCENTS.first()
    val systemIsLight = remember(themeMode) {
        if (themeMode != "auto") false
        else runCatching {
            val proc = ProcessBuilder("reg", "query", "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize", "/v", "AppsUseLightTheme")
                .redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().readText()
            proc.waitFor()
            out.contains("0x1")
        }.getOrDefault(false)
    }
    val effectiveTheme = if (themeMode == "auto") (if (systemIsLight) "light" else "dark") else themeMode
    val isLight = effectiveTheme == "light"

    val discordRpc = remember { SwaraDiscordRpc() }
    var discordRpcEnabled by remember { mutableStateOf(initial.discordRpcEnabled) }
    var crossfadeSec by remember { mutableStateOf(initial.crossfadeSec) }
    var replayGainEnabled by remember { mutableStateOf(initial.replayGainEnabled) }
    var dynamicArtColorEnabled by remember { mutableStateOf(initial.dynamicArtColorEnabled) }
    var listenBrainzToken by remember { mutableStateOf(SwaraCredentialVault.loadAll()["listenbrainz_token"].orEmpty()) }
    var hideExplicit by remember { mutableStateOf(initial.hideExplicit) }
    var hideAiTracks by remember { mutableStateOf(initial.hideAiTracks) }
    var isMuted by remember { mutableStateOf(false) }
    var searchSuggestions by remember { mutableStateOf(initial.searchHistory) }
    var searchTrackSuggestions by remember { mutableStateOf<List<DesktopTrack>>(emptyList()) }
    var showSuggestions by remember { mutableStateOf(false) }
    var lastSubmittedQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }
    var audioOutputDevices by remember { mutableStateOf(listOf("System Default")) }
    var selectedAudioDevice by remember { mutableStateOf("System Default") }
    var sourceModules by remember { mutableStateOf(SwaraSourceModules.load()) }
    var webDavConfig by remember { mutableStateOf(SwaraWebDavSource.loadConfig()) }
    var dlnaDevices by remember { mutableStateOf<List<DesktopDlnaDevice>>(emptyList()) }
    var automixEnabled by remember { mutableStateOf(initial.automixEnabled) }
    var bitPerfectEnabled by remember { mutableStateOf(initial.bitPerfectEnabled) }
    var skipSilenceEnabled by remember { mutableStateOf(initial.skipSilenceEnabled) }
    var stopAfterThisTrack by remember { mutableStateOf(false) }
    var showPipelineStatsDialog by remember { mutableStateOf(false) }
    var showDlnaDialog by remember { mutableStateOf(false) }
    var showIdentifyDialog by remember { mutableStateOf(false) }
    var searchFilter by remember { mutableStateOf("All") }
    var reverbPct by remember { mutableStateOf(initial.reverbPct) }
    var soundStyle by remember { mutableStateOf(initial.soundStyle) }
    var playbackRate by remember { mutableStateOf(initial.playbackSpeed) }
    var pipelineStats by remember { mutableStateOf(AudioPipelineStats()) }

    val bgColor by animateColorAsState(
        targetValue = when (effectiveTheme) {
            "light" -> Color(0xFFF6F8FC)
            "amoled" -> Color(0xFF000000)
            else -> Color(0xFF0B111E)
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow)
    )
    val chromeColor by animateColorAsState(
        targetValue = when (effectiveTheme) {
            "light" -> Color(0xFFEDF2F8)
            "amoled" -> Color(0xFF05070B)
            else -> Color(0xFF080D17)
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow)
    )
    val cardColor by animateColorAsState(
        targetValue = when (effectiveTheme) {
            "light" -> Color(0xFFFFFFFF)
            "amoled" -> Color(0xFF11151E)
            else -> Color(0xFF141D2F)
        },
        animationSpec = spring(stiffness = Spring.StiffnessLow)
    )
    val targetInk = if (extraPrefs.customInkArgb != 0L) Color(extraPrefs.customInkArgb.toInt())
        else if (isLight) Color(0xFF0F172A) else Color(0xFFF1F5F9)
    val inkColor by animateColorAsState(
        targetValue = targetInk,
        animationSpec = spring(stiffness = Spring.StiffnessLow)
    )
    val resolvedPrimary = if (extraPrefs.customAccentArgb != 0L) {
        Color(extraPrefs.customAccentArgb.toInt())
    } else {
        activeAccent.primary
    }
    val styledPrimary = if (extraPrefs.customAccentArgb != 0L) {
        resolvedPrimary
    } else when (extraPrefs.paletteStyle) {
        "mono" -> Color(0xFF64748B)
        "vibrant" -> resolvedPrimary.copy(
            red = (resolvedPrimary.red * 1.08f).coerceIn(0f, 1f),
            green = (resolvedPrimary.green * 1.08f).coerceIn(0f, 1f),
            blue = (resolvedPrimary.blue * 1.08f).coerceIn(0f, 1f),
        )
        "expressive" -> Color(
            red = (resolvedPrimary.red * 0.94f).coerceIn(0f, 1f),
            green = (resolvedPrimary.green * 0.94f).coerceIn(0f, 1f),
            blue = (resolvedPrimary.blue * 1.08f).coerceIn(0f, 1f),
        )
        else -> resolvedPrimary
    }
    val primaryColor by animateColorAsState(styledPrimary, spring(stiffness = Spring.StiffnessLow))
    val glowColor by animateColorAsState(
        if (extraPrefs.customAccentArgb != 0L) styledPrimary.copy(alpha = 0.4f) else activeAccent.glow,
        spring(stiffness = Spring.StiffnessLow)
    )

    // Library & Stats State (Persisted)
    var likedTracks by remember { mutableStateOf(initial.likedTracks) }
    var recentTracks by remember { mutableStateOf(initial.recentTracks) }
    var downloadedTracks by remember { mutableStateOf(initial.downloadedTracks) }
    var localTracks by remember { mutableStateOf(initial.localTracks) }
    var localPaths by remember { mutableStateOf(initial.localPaths) }
    var playlists by remember { mutableStateOf(initial.playlists) }
    var followedArtists by remember { mutableStateOf(initial.followedArtists) }
    var artistCounts by remember { mutableStateOf(initial.artistCounts) }
    var artistImages by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var songCounts by remember { mutableStateOf(initial.songCounts) }
    var totalPlays by remember { mutableStateOf(initial.totalPlays) }
    var totalSeconds by remember { mutableStateOf(initial.totalSeconds) }
    var streakDays by remember { mutableStateOf(initial.streakDays) }
    var lastPlayDate by remember { mutableStateOf(initial.lastPlayDate) }

    fun persist() {
        DesktopStorage.save(
            extraPrefs.copy(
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
                dynamicArtColorEnabled = dynamicArtColorEnabled,
                hideExplicit = hideExplicit,
                hideAiTracks = hideAiTracks,
                bitPerfectEnabled = bitPerfectEnabled,
                skipSilenceEnabled = skipSilenceEnabled,
                discordRpcEnabled = discordRpcEnabled,
                crossfadeSec = crossfadeSec,
                replayGainEnabled = replayGainEnabled,
                automixEnabled = automixEnabled,
                soundStyle = soundStyle,
                playbackSpeed = playbackRate,
                reverbPct = reverbPct,
                searchHistory = searchSuggestions,
            )
        )
    }

    var activeTab by remember {
        mutableStateOf(
            when (initial.startPage) {
                "library" -> NavTab.LIBRARY
                "history" -> NavTab.HISTORY
                else -> NavTab.HOME
            }
        )
    }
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
    var repeatMode by remember { mutableStateOf(0) } // 0 = Off, 1 = All, 2 = One
    var selectedArtistName by remember { mutableStateOf<String?>(null) }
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
        val prevTrack = currentTrack
        if (prevTrack != null && durationMs >= 300_000L && posMs > 5_000L && posMs < durationMs - 10_000L) {
            val nextResume = extraPrefs.resumePositions.toMutableMap().apply { put(prevTrack.id, posMs) }
            extraPrefs = extraPrefs.copy(resumePositions = nextResume)
        }
        val track = list.getOrNull(index) ?: return
        val effectiveSeekMs = if (seekMs > 0L) seekMs else (extraPrefs.resumePositions[track.id] ?: 0L)
        queue = list
        currentIndex = index
        currentTrack = track
        DesktopStorage.appendLog("Play track: ${track.title} - ${track.artist}", extraPrefs.diagnosticLogging)
        if (!extraPrefs.saveListenHistory) {
            // Listen history paused by Privacy settings
        }
        val (d, s) = DesktopStorage.updatedStreak(lastPlayDate, streakDays)
        lastPlayDate = d
        streakDays = s
        totalPlays += 1
        val todayKey = java.time.LocalDate.now().toString()
        val updatedDaily = extraPrefs.dailyPlayCounts.toMutableMap().apply {
            put(todayKey, (get(todayKey) ?: 0) + 1)
        }
        extraPrefs = extraPrefs.copy(dailyPlayCounts = updatedDaily)
        songCounts = songCounts.toMutableMap().apply { put(track.id, (get(track.id) ?: 0) + 1) }
        artistCounts = artistCounts.toMutableMap().apply { put(track.artist, (get(track.artist) ?: 0) + 1) }
        persist()

        isBuffering = true
        errorMsg = null
        posMs = effectiveSeekMs
        durationMs = 0L
        lyrics = emptyList()

        scope.launch {
            launch {
                val fetched = ytClient.fetchLyrics(track.title, track.artist)
                lyrics = if (extraPrefs.translateLyrics && fetched.isNotEmpty()) {
                    val tr = SwaraScrobbler.translateLines(fetched.map { it.text }, language)
                    fetched.mapIndexed { idx, line -> line.copy(translated = tr.getOrElse(idx) { "" }) }
                } else {
                    fetched
                }
            }

            // Check local imported file, offline download, or song streaming cache first
            val localPath = localPaths[track.id]
            val dlFile = DesktopStorage.downloadedFileFor(track.id)
            val cacheFile = DesktopStorage.songCacheFileFor(track.id)
            if (localPath != null && File(localPath).exists()) {
                audioPlayer.playLocalFile(File(localPath), effectiveSeekMs)
                return@launch
            }
            if (dlFile.exists() && dlFile.length() > 10_000L) {
                audioPlayer.playLocalFile(dlFile, effectiveSeekMs)
                return@launch
            }
            if (!extraPrefs.directSourceStream && extraPrefs.songCacheEnabled && cacheFile.exists() && cacheFile.length() > 10_000L) {
                audioPlayer.playLocalFile(cacheFile, effectiveSeekMs)
                return@launch
            }

            if (webDavConfig.enabled && webDavConfig.baseUrl.isNotBlank()) {
                val dav = withContext(Dispatchers.IO) { SwaraWebDavSource.resolveAudioUrl(webDavConfig, track.title, track.artist) }
                if (currentTrack?.id != track.id) return@launch
                if (dav != null) {
                    val (davUrl, _) = dav
                    audioPlayer.playUrl(davUrl, seekMs, "lossless", actualBitrateKbps = 1411, sourceLabel = "WebDAV NAS", codec = davUrl.substringAfterLast('.').uppercase().take(4))
                    if (listenIsHost) listenSync.broadcastState(track, seekMs, true)
                    return@launch
                }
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

            if (extraPrefs.jioSaavnEnabled && (audioQuality == "lossless" || audioQuality == "high")) {
                val saavn = withContext(Dispatchers.IO) { SwaraJioSaavnSource.tryResolve(track) }
                if (currentTrack?.id != track.id) return@launch
                if (saavn != null) {
                    audioPlayer.playUrl(
                        url = saavn.url,
                        seekMs = seekMs,
                        qualityLabel = audioQuality,
                        actualBitrateKbps = saavn.bitrateKbps,
                        actualSampleRateHz = saavn.sampleRateHz,
                        sourceLabel = "JioSaavn (BitChord-tier 320k)",
                        codec = saavn.codec,
                    )
                    if (listenIsHost) listenSync.broadcastState(track, seekMs, true)
                    return@launch
                }
            }

            val res = ytClient.resolveAudioUrl(track.id, audioQuality)
            if (currentTrack?.id != track.id) return@launch
            res.onSuccess { url ->
                audioPlayer.playUrl(
                    url = url,
                    seekMs = seekMs,
                    qualityLabel = audioQuality,
                    actualBitrateKbps = ytClient.resolvedBitrateKbps[url] ?: 0,
                    actualSampleRateHz = ytClient.resolvedSampleRateHz[url] ?: 44100
                )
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

    fun playNext(forceNext: Boolean = false) {
        if (queue.isEmpty()) return
        if (repeatMode == 2 && !forceNext) {
            playFromList(queue, currentIndex.coerceAtLeast(0))
            return
        }
        val isLast = currentIndex >= queue.lastIndex
        if (isLast && repeatMode == 0 && !forceNext && extraPrefs.autoplaySimilar) {
            val cur = currentTrack
            if (cur != null) {
                scope.launch {
                    val rel = ytClient.fetchRelatedTracks(cur.id, cur.title, cur.artist, language, country)
                        .filter { r -> r.id !in extraPrefs.blockedTrackIds && queue.none { it.id == r.id } }
                    if (rel.isNotEmpty()) {
                        val nextIdx = queue.size
                        queue = queue + rel
                        playFromList(queue, nextIdx)
                        return@launch
                    }
                    playFromList(queue, 0)
                }
                return
            }
        }
        val nextIdx = if (shuffleEnabled) queue.indices.random() else (currentIndex + 1) % queue.size
        playFromList(queue, nextIdx)
    }

    SideEffect {
        islandState.track = currentTrack
        islandState.isPlaying = isPlaying
        islandState.isBuffering = isBuffering
        islandState.posMs = posMs
        islandState.durationMs = durationMs
        islandState.shuffleEnabled = shuffleEnabled
        islandState.repeatMode = repeatMode
        islandState.primaryColor = primaryColor
        islandState.appBgColor = bgColor
        audioPlayer.startPausedOnLoad = extraPrefs.keepPausedOnTrackChange
        islandState.theme = extraPrefs.islandTheme
        islandState.shape = extraPrefs.islandShape
        islandState.sizeMode = extraPrefs.islandSize
        islandState.opacity = extraPrefs.islandOpacity
        islandState.showArtist = extraPrefs.islandShowArtist
        islandState.showLyrics = extraPrefs.islandShowLyrics
        islandState.showHeart = extraPrefs.islandShowHeart
        islandState.showProgress = extraPrefs.islandShowProgress
        islandState.showEqualizer = extraPrefs.islandShowEqualizer
        val curLyric = lyrics.lastOrNull { it.timeMs in 1..(posMs + extraPrefs.lyricsOffsetMs).coerceAtLeast(0L) }?.text.orEmpty()
        islandState.liveLyricText = curLyric
        islandState.isLiked = currentTrack?.let { ct -> likedTracks.any { it.id == ct.id } } ?: false
        islandState.onTogglePlay = { audioPlayer.togglePlayPause() }
        islandState.onPrev = { if (queue.isNotEmpty()) playFromList(queue, (currentIndex - 1 + queue.size) % queue.size) }
        islandState.onNext = { playNext(forceNext = true) }
        islandState.onToggleShuffle = { shuffleEnabled = !shuffleEnabled }
        islandState.onToggleRepeat = { repeatMode = (repeatMode + 1) % 3 }
    }

    LaunchedEffect(extraPrefs.alwaysOnTop, extraPrefs.hideTitleInWindow, currentTrack?.id) {
        val winTitle = if (extraPrefs.hideTitleInWindow || currentTrack == null) "Swara"
        else "Swara — ${currentTrack!!.title} • ${currentTrack!!.artist}"
        onWindowMetaChange(winTitle, extraPrefs.alwaysOnTop)
    }

    LaunchedEffect(currentTrack?.id, isPlaying, extraPrefs.saveListenHistory, extraPrefs.historyDurationSec) {
        val tr = currentTrack ?: return@LaunchedEffect
        if (!isPlaying || !extraPrefs.saveListenHistory) return@LaunchedEffect
        delay((extraPrefs.historyDurationSec * 1000L).coerceAtLeast(3000L))
        if (currentTrack?.id == tr.id && isPlaying && extraPrefs.saveListenHistory) {
            recentTracks = (listOf(tr) + recentTracks.filterNot { it.id == tr.id }).take(30)
            if (extraPrefs.autoHistoryPlaylists) {
                val weeklyId = "pl_weekly_replay"
                val existingWeekly = playlists.firstOrNull { it.id == weeklyId }
                val updatedWeekly = DesktopPlaylist(weeklyId, "Weekly Replay", recentTracks.take(25))
                playlists = if (existingWeekly != null) {
                    playlists.map { if (it.id == weeklyId) updatedWeekly else it }
                } else {
                    listOf(updatedWeekly) + playlists
                }
            }
            persist()
        }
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
                discordRpc.updatePresence(currentTrack, isPlaying, posMs, durationMs, extraPrefs.discordStatusFormat)
            }
        } else {
            scope.launch(Dispatchers.IO) { discordRpc.clearPresence() }
        }
    }

    var scrobbledTrackId by remember { mutableStateOf("") }
    var sponsorSegments by remember { mutableStateOf<List<Pair<Long, Long>>>(emptyList()) }
    LaunchedEffect(currentTrack?.id) {
        val tr = currentTrack ?: return@LaunchedEffect
        scrobbledTrackId = ""
        sponsorSegments = emptyList()
        if (extraPrefs.sponsorBlockEnabled && !tr.id.startsWith("loc_")) {
            scope.launch(Dispatchers.IO) {
                sponsorSegments = SwaraScrobbler.fetchSponsorSegments(tr.id)
            }
        }
    }
    LaunchedEffect(currentTrack?.id, posMs, isPlaying) {
        val tr = currentTrack ?: return@LaunchedEffect
        if (!isPlaying) return@LaunchedEffect
        if (extraPrefs.sponsorBlockEnabled && sponsorSegments.isNotEmpty()) {
            val seg = sponsorSegments.firstOrNull { (s, e) -> posMs in s until e }
            if (seg != null) audioPlayer.seekToMs(seg.second)
        }
        val thresholdMs = if (durationMs > 0L) minOf(30_000L, durationMs / 2L) else 30_000L
        if (posMs >= thresholdMs && scrobbledTrackId != tr.id) {
            scrobbledTrackId = tr.id
            val ts = System.currentTimeMillis() / 1000L
            val lbToken = listenBrainzToken
            val lfmEn = extraPrefs.lastFmEnabled
            val lfmKey = extraPrefs.lastFmApiKey
            val lfmSec = extraPrefs.lastFmApiSecret
            val lfmSk = extraPrefs.lastFmSessionKey
            scope.launch(Dispatchers.IO) {
                if (lbToken.isNotBlank()) {
                    SwaraScrobbler.submitListenBrainz(ScrobbleEntry(tr.title, tr.artist, "", ts), lbToken)
                }
                if (lfmEn && lfmKey.isNotBlank() && lfmSec.isNotBlank() && lfmSk.isNotBlank()) {
                    SwaraScrobbler.submitLastFm(lfmKey, lfmSec, lfmSk, tr.title, tr.artist, false, ts)
                }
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
                if (dur > 0L) {
                    val isNewDuration = durationMs != dur
                    durationMs = dur
                    if (isNewDuration && extraPrefs.hideShortSongs && dur < extraPrefs.minSongDurationSec * 1000L && queue.size > 1) {
                        statusBanner = "Skipped short track (< ${extraPrefs.minSongDurationSec}s)"
                        playNext()
                    }
                }
                if (prevPlaying != playing && listenIsHost) {
                    listenSync.broadcastState(currentTrack, pos, playing)
                }
            },
            onEnded = {
                if (stopAfterThisTrack || extraPrefs.sleepAtEndOfTrack) {
                    stopAfterThisTrack = false
                    extraPrefs = extraPrefs.copy(sleepAtEndOfTrack = false)
                    persist()
                    isPlaying = false
                    statusBanner = "Stopped after track (Sleep Timer)"
                } else if (repeatMode == 0 && currentIndex >= queue.lastIndex && !extraPrefs.autoplaySimilar) {
                    isPlaying = false
                } else {
                    playNext()
                }
            },
            onError = { msg ->
                isBuffering = false
                isPlaying = false
                errorMsg = msg
                DesktopStorage.appendLog("Playback error: $msg", extraPrefs.diagnosticLogging)
                if (extraPrefs.skipOnError && queue.size > 1) {
                    playNext()
                }
            }
        )
    }

    LaunchedEffect(Unit) {
        if (extraPrefs.startupVolume >= 0f) {
            volume = extraPrefs.startupVolume.coerceIn(0f, 1f)
            audioPlayer.setVolume(volume.toDouble())
        }
        audioPlayer.setRate(playbackRate.toDouble())
        audioPlayer.setCrossfadeSeconds(if (automixEnabled) 5.coerceAtLeast(crossfadeSec) else crossfadeSec)
        audioPlayer.setAutomixEnabled(automixEnabled)
        audioPlayer.setReplayGainEnabled(replayGainEnabled)
        audioPlayer.setReverbPct(extraPrefs.reverbPct.toFloat())
        audioPlayer.setSpatial8D(soundStyle == "8D")
        audioPlayer.setBitPerfectEnabled(bitPerfectEnabled)
        audioPlayer.setSkipSilenceEnabled(skipSilenceEnabled)
        audioPlayer.startPausedOnLoad = extraPrefs.keepPausedOnTrackChange
        if (extraPrefs.autoCheckUpdates) {
            scope.launch(Dispatchers.IO) {
                val upd = SwaraDesktopUpdater.checkLatestUpdate("1.0.0")
                withContext(Dispatchers.Main) {
                    if (upd != null) {
                        updateStatusText = "Update available: Swara v${upd.version}"
                        if (extraPrefs.updateNotifications) availableUpdate = upd
                    } else {
                        updateStatusText = "Swara Desktop 1.0.0 (Up to date)"
                    }
                }
            }
        }
    }

    LaunchedEffect(artistCounts, followedArtists, homeShelves, recentTracks, likedTracks) {
        val homeArtists = (homeShelves.flatMap { it.tracks } + recentTracks + likedTracks)
            .map { it.artist }
            .distinct()
            .take(18)
        val needed = (artistCounts.entries.sortedByDescending { it.value }.take(12).map { it.key } + followedArtists + homeArtists)
            .distinct()
            .filter { it.isNotBlank() && artistImages[it].isNullOrBlank() }
        if (needed.isNotEmpty()) {
            val fetched = mutableMapOf<String, String>()
            for (name in needed) {
                val url = runCatching { ytClient.fetchArtistPhotoUrl(name, language, country) }.getOrNull()
                if (!url.isNullOrBlank()) fetched[name] = url
            }
            if (fetched.isNotEmpty()) {
                artistImages = artistImages + fetched
            }
        }
    }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(3200L)
            statusBanner = null
        }
    }

    LaunchedEffect(extraPrefs.maxSongCacheMb) {
        val maxBytes = extraPrefs.maxSongCacheMb.toLong() * 1024L * 1024L
        val files = DesktopStorage.songCacheDir.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() }.orEmpty()
        var total = files.sumOf { it.length() }
        if (total > maxBytes) {
            for (f in files) {
                if (total <= maxBytes) break
                val len = f.length()
                if (f.delete()) total -= len
            }
        }
    }

    LaunchedEffect(artworkCache.size, extraPrefs.maxImageCacheMb) {
        val maxEntries = ((extraPrefs.maxImageCacheMb / 0.18).toInt()).coerceAtLeast(16)
        if (artworkCache.size > maxEntries) {
            val toRemove = artworkCache.keys.take(artworkCache.size - maxEntries)
            toRemove.forEach { artworkCache.remove(it) }
        }
    }

    // Sleep timer tick with 10s smooth fade-out
    LaunchedEffect(sleepRemainingSec > 0) {
        if (sleepRemainingSec <= 0) {
            audioPlayer.setFadeMultiplier(1.0)
        }
        while (sleepRemainingSec > 0) {
            delay(1000L)
            sleepRemainingSec -= 1
            if (sleepRemainingSec in 1..10) {
                audioPlayer.setFadeMultiplier((sleepRemainingSec / 10.0).coerceIn(0.05, 1.0))
            }
            if (sleepRemainingSec == 0) {
                audioPlayer.pause()
                audioPlayer.setFadeMultiplier(1.0)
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

    fun filterTracksByPrefs(list: List<DesktopTrack>): List<DesktopTrack> {
        return list.filter { t ->
            if (t.id in extraPrefs.blockedTrackIds) return@filter false
            if (extraPrefs.blockedArtists.any { a -> t.artist.contains(a, ignoreCase = true) }) return@filter false
            val lowTitle = t.title.lowercase()
            if (hideExplicit && (lowTitle.contains("(explicit)") || lowTitle.contains("[explicit]"))) return@filter false
            if (hideAiTracks && (lowTitle.contains("ai cover") || lowTitle.contains("(ai)") || lowTitle.contains("suno") || lowTitle.contains("udio"))) return@filter false
            if (extraPrefs.hideVideoSongs && (lowTitle.contains("official video") || lowTitle.contains("music video") || lowTitle.contains("(mv)"))) return@filter false
            if (extraPrefs.hideShortSongs && (lowTitle.contains("snippet") || lowTitle.contains("teaser") || lowTitle.contains("#shorts"))) return@filter false
            true
        }
    }

    fun loadHome(region: String = country, lang: String = language, force: Boolean = false) {
        if (homeLoading && !force) return
        scope.launch {
            homeLoading = true
            if (force) homeShelves = emptyList()
            errorMsg = null
            val shelves = runCatching { ytClient.fetchHomeShelves(hl = lang, gl = region) }
                .getOrNull()?.takeIf { it.isNotEmpty() }
                ?: runCatching { ytClient.fetchExploreShelves(hl = lang, gl = region) }
                    .getOrNull()?.takeIf { it.isNotEmpty() }
                ?: runCatching {
                    val hits = ytClient.searchTracks("Top Hits", hl = lang, gl = region)
                    if (hits.isNotEmpty()) listOf(DesktopShelf("Trending Picks", hits)) else emptyList()
                }.getOrDefault(emptyList())

            if (shelves.isEmpty()) errorMsg = "Failed to load home feed."
            else homeShelves = shelves.map { sh -> sh.copy(tracks = filterTracksByPrefs(sh.tracks)) }.filter { it.tracks.isNotEmpty() }
            homeLoading = false
        }
    }

    fun runSearch(q: String) {
        val trimmed = q.trim()
        searchQuery = q
        lastSubmittedQuery = trimmed
        showSuggestions = false
        searchTrackSuggestions = emptyList()
        if (trimmed.isEmpty()) {
            searchResults = emptyList()
            if (activeTab == NavTab.SEARCH) activeTab = NavTab.HOME
            return
        }
        if (extraPrefs.saveSearchHistory) {
            searchSuggestions = (listOf(trimmed) + searchSuggestions.filterNot { it.equals(trimmed, ignoreCase = true) }).take(15)
            persist()
        }
        activeTab = NavTab.SEARCH
        scope.launch {
            searchLoading = true
            errorMsg = null
            runCatching { ytClient.searchTracks(trimmed, hl = language, gl = country) }
                .onSuccess { searchResults = filterTracksByPrefs(it) }
                .onFailure { errorMsg = it.message }
            searchLoading = false
        }
    }

    fun downloadTrack(track: DesktopTrack) {
        val existing = DesktopStorage.downloadedFileFor(track.id)
        if (downloadedTracks.any { it.id == track.id } && existing.exists()) {
            runCatching { existing.delete() }
            downloadedTracks = downloadedTracks.filterNot { it.id == track.id }
            persist()
            statusBanner = "Removed offline download: ${track.title}"
            return
        }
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

    fun toggleLike(track: DesktopTrack) {
        val wasLiked = likedTracks.any { it.id == track.id }
        likedTracks = if (wasLiked) {
            likedTracks.filterNot { it.id == track.id }
        } else {
            listOf(track) + likedTracks
        }
        if (!wasLiked && extraPrefs.autoDownloadLiked && downloadedTracks.none { it.id == track.id }) {
            downloadTrack(track)
        }
        persist()
    }

    SideEffect {
        islandState.onToggleLike = { currentTrack?.let(::toggleLike) }
    }

    fun importLocalAudio() {
        scope.launch(Dispatchers.IO) {
            val fd = FileDialog(null as Frame?, "Import Audio Files", FileDialog.LOAD).apply {
                isMultipleMode = true
                setFilenameFilter { _, name ->
                    val low = name.lowercase()
                    low.endsWith(".mp3") || low.endsWith(".m4a") || low.endsWith(".wav") || low.endsWith(".flac") || low.endsWith(".ogg") || low.endsWith(".dsf") || low.endsWith(".dff")
                }
                isVisible = true
            }
            val files = fd.files ?: emptyArray()
            if (files.isEmpty()) return@launch
            val newTracks = mutableListOf<DesktopTrack>()
            val updatedPaths = localPaths.toMutableMap()
            files.forEach { f ->
                val id = "loc_${f.absolutePath.hashCode().toUInt()}"
                var title = f.nameWithoutExtension
                var artist = "Local Audio"
                runCatching {
                    val audioFile = AudioFileIO.read(f)
                    val tag = audioFile.tag
                    tag?.getFirst(FieldKey.TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
                    tag?.getFirst(FieldKey.ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
                }
                updatedPaths[id] = f.absolutePath
                newTracks.add(DesktopTrack(id, title, artist, ""))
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
            val newTracks = scanned.map { (tr, path) ->
                var title = tr.title
                var artist = tr.artist
                runCatching {
                    val audioFile = AudioFileIO.read(File(path))
                    val tag = audioFile.tag
                    tag?.getFirst(FieldKey.TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
                    tag?.getFirst(FieldKey.ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
                }
                tr.copy(title = title, artist = artist)
            }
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
            lastSubmittedQuery = ""
            searchSuggestions = emptyList()
            searchTrackSuggestions = emptyList()
            showSuggestions = false
        } else if (q == lastSubmittedQuery) {
            showSuggestions = false
        } else {
            val localPool = (recentTracks + likedTracks + homeShelves.flatMap { it.tracks }).distinctBy { it.id }
            val localTracksMatch = localPool
                .filter { it.title.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true) }
                .take(4)
            val localTextMatch = localTracksMatch.map { it.title }.distinct()
            if (localTracksMatch.isNotEmpty()) {
                searchSuggestions = localTextMatch
                searchTrackSuggestions = localTracksMatch
                showSuggestions = true
            }
            delay(180L)
            val sug = runCatching { ytClient.fetchSearchSuggestions(q, language, country) }.getOrDefault(emptyList())
            if (searchQuery.trim() == q && q != lastSubmittedQuery) {
                val combinedText = (sug + localTextMatch).distinct().take(5)
                searchSuggestions = combinedText
                if (combinedText.isNotEmpty()) showSuggestions = true
            }
            delay(160L)
            val trks = runCatching { filterTracksByPrefs(ytClient.searchTracks(q, language, country)) }.getOrDefault(emptyList())
            if (searchQuery.trim() == q && q != lastSubmittedQuery) {
                val combinedTracks = (trks + localTracksMatch).distinctBy { it.id }.take(5)
                searchTrackSuggestions = combinedTracks
                showSuggestions = searchSuggestions.isNotEmpty() || combinedTracks.isNotEmpty()
            }
        }
    }

    val baseDensity = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(baseDensity.density * extraPrefs.uiZoomScale, baseDensity.fontScale)) {
    val baseDynamicScheme = rememberDynamicColorScheme(
        seedColor = primaryColor,
        isDark = !isLight,
        isAmoled = bgColor == Color.Black
    )
    MaterialTheme(
        colorScheme = baseDynamicScheme.copy(
            primary = primaryColor,
            background = bgColor,
            surface = cardColor,
            onBackground = inkColor,
            onSurface = inkColor
        )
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
                            ev.isCtrlPressed && (ev.key == Key.Equals || ev.key == Key.NumPadAdd) -> {
                                val nextZ = (extraPrefs.uiZoomScale + 0.1f).coerceAtMost(1.3f)
                                extraPrefs = extraPrefs.copy(uiZoomScale = nextZ)
                                persist()
                                true
                            }
                            ev.isCtrlPressed && (ev.key == Key.Minus || ev.key == Key.NumPadSubtract) -> {
                                val nextZ = (extraPrefs.uiZoomScale - 0.1f).coerceAtLeast(0.75f)
                                extraPrefs = extraPrefs.copy(uiZoomScale = nextZ)
                                persist()
                                true
                            }
                            ev.isCtrlPressed && (ev.key == Key.Zero || ev.key == Key.NumPad0) -> {
                                extraPrefs = extraPrefs.copy(uiZoomScale = 1.0f)
                                persist()
                                true
                            }
                            ev.isCtrlPressed && ev.key == Key.DirectionLeft -> {
                                if (queue.isNotEmpty()) playFromList(queue, (currentIndex - 1 + queue.size) % queue.size)
                                true
                            }
                            ev.isCtrlPressed && ev.key == Key.DirectionRight -> { playNext(); true }
                            !ev.isCtrlPressed && ev.key == Key.DirectionLeft && durationMs > 0L -> {
                                audioPlayer.seekToMs((posMs - extraPrefs.seekDurationSec * 1000L).coerceAtLeast(0L))
                                true
                            }
                            !ev.isCtrlPressed && ev.key == Key.DirectionRight && durationMs > 0L -> {
                                audioPlayer.seekToMs((posMs + extraPrefs.seekDurationSec * 1000L).coerceAtMost(durationMs))
                                true
                            }
                            ev.key == Key.F11 -> {
                                if (currentTrack != null) showNowPlaying = !showNowPlaying
                                true
                            }
                            else -> false
                        }
                    } else false
                }
        ) {
            val desktopHazeState = remember { HazeState() }
            val desktopHazeStyle = HazeStyle(
                backgroundColor = chromeColor,
                tint = HazeTint(chromeColor.copy(alpha = 0.78f)),
                blurRadius = 18.dp
            )
            Column(modifier = Modifier.fillMaxSize().background(chromeColor)) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    // Material 3 Navigation Rail (compact 84.dp) / Expandable Sidebar (220.dp)
                    val railWidth by animateDpAsState(
                        targetValue = if (showSidebar) 220.dp else 84.dp,
                        animationSpec = tween(240, easing = FastOutSlowInEasing)
                    )
                    androidx.compose.animation.Crossfade(
                        targetState = showSidebar,
                        animationSpec = tween(180),
                        modifier = Modifier
                            .width(railWidth)
                            .fillMaxHeight()
                            .clip(androidx.compose.ui.graphics.RectangleShape)
                            .hazeChild(state = desktopHazeState, style = desktopHazeStyle)
                    ) { expanded ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = if (expanded) 12.dp else 8.dp, vertical = 14.dp),
                        horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally
                    ) {
                        if (!expanded) {
                            IconButton(
                                onClick = { showSidebar = true },
                                modifier = Modifier.size(36.dp).pointerHoverIcon(PointerIcon.Hand)
                            ) {
                                Icon(Icons.Rounded.Menu, "Expand Sidebar", tint = inkColor.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.height(10.dp))
                            RailNavItem(Icons.Rounded.Home, SwaraI18n.t("nav_home", language), activeTab == NavTab.HOME, primaryColor, inkColor) { activeTab = NavTab.HOME }
                            RailNavItem(Icons.Rounded.Explore, "Explore", activeTab == NavTab.EXPLORE, primaryColor, inkColor) { activeTab = NavTab.EXPLORE }
                            RailNavItem(Icons.Rounded.Group, SwaraI18n.t("nav_together", language), activeTab == NavTab.CONNECT, primaryColor, inkColor) { activeTab = NavTab.CONNECT }
                            HorizontalDivider(color = inkColor.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp))
                            RailNavItem(Icons.Rounded.LibraryMusic, SwaraI18n.t("nav_library", language), activeTab == NavTab.LIBRARY, primaryColor, inkColor) { activeTab = NavTab.LIBRARY }
                            RailNavItem(Icons.Rounded.History, SwaraI18n.t("nav_history", language), activeTab == NavTab.HISTORY, primaryColor, inkColor) { activeTab = NavTab.HISTORY }
                            RailNavItem(Icons.Rounded.Download, SwaraI18n.t("nav_downloads", language), activeTab == NavTab.DOWNLOADS, primaryColor, inkColor) { activeTab = NavTab.DOWNLOADS }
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
                            RailNavItem(Icons.Rounded.ShowChart, SwaraI18n.t("nav_stats", language), activeTab == NavTab.STATS, primaryColor, inkColor) { activeTab = NavTab.STATS }
                            RailNavItem(Icons.Rounded.Settings, SwaraI18n.t("nav_settings", language), activeTab == NavTab.SETTINGS, primaryColor, inkColor) { activeTab = NavTab.SETTINGS }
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
                            SidebarNavItem(Icons.Rounded.Home, SwaraI18n.t("nav_home", language), activeTab == NavTab.HOME, primaryColor, cardColor, inkColor) { activeTab = NavTab.HOME }
                            SidebarNavItem(Icons.Rounded.Explore, "Explore", activeTab == NavTab.EXPLORE, primaryColor, cardColor, inkColor) { activeTab = NavTab.EXPLORE }
                            SidebarNavItem(Icons.Rounded.Group, SwaraI18n.t("nav_together", language), activeTab == NavTab.CONNECT, primaryColor, cardColor, inkColor, badge = listenCode) { activeTab = NavTab.CONNECT }

                            Spacer(Modifier.height(14.dp))
                            Text("Collection", color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            SidebarNavItem(Icons.Rounded.LibraryMusic, SwaraI18n.t("nav_library", language), activeTab == NavTab.LIBRARY, primaryColor, cardColor, inkColor) { activeTab = NavTab.LIBRARY }
                            SidebarNavItem(Icons.Rounded.History, SwaraI18n.t("nav_history", language), activeTab == NavTab.HISTORY, primaryColor, cardColor, inkColor) { activeTab = NavTab.HISTORY }
                            SidebarNavItem(Icons.Rounded.Download, SwaraI18n.t("nav_downloads", language), activeTab == NavTab.DOWNLOADS, primaryColor, cardColor, inkColor, badge = if (downloadedTracks.isNotEmpty()) "${downloadedTracks.size}" else null) { activeTab = NavTab.DOWNLOADS }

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
                            SidebarNavItem(Icons.Rounded.ShowChart, SwaraI18n.t("nav_stats", language), activeTab == NavTab.STATS, primaryColor, cardColor, inkColor) { activeTab = NavTab.STATS }
                            SidebarNavItem(Icons.Rounded.Settings, SwaraI18n.t("nav_settings", language), activeTab == NavTab.SETTINGS, primaryColor, cardColor, inkColor) { activeTab = NavTab.SETTINGS }
                        }
                    }
                    }

                    // Main Content Area with cohesive vertical linear gradient across Light, Dark, and AMOLED
                    val currentArtBmp = rememberArtwork(currentTrack?.artworkUrl.orEmpty())
                    val dynamicGlow = remember(currentTrack?.id, currentArtBmp, dynamicArtColorEnabled, isLight, primaryColor, glowColor) {
                        val fallback = if (isLight) primaryColor else glowColor
                        if (dynamicArtColorEnabled) extractArtworkAccent(currentArtBmp) ?: fallback else fallback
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
                                        animatedGlow.copy(alpha = if (isLight) 0.10f else if (themeMode == "amoled") 0.22f else 0.34f),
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
                                                    Text(SwaraI18n.t("search_placeholder", language), color = inkColor.copy(alpha = 0.64f), fontSize = 13.sp)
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

                            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp).haze(state = desktopHazeState)) {
                                if (showSuggestions && (searchSuggestions.isNotEmpty() || searchTrackSuggestions.isNotEmpty())) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = cardColor,
                                        shadowElevation = 14.dp,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, inkColor.copy(alpha = 0.14f)),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .zIndex(25f)
                                            .widthIn(min = 380.dp, max = 500.dp)
                                            .heightIn(max = 460.dp)
                                    ) {
                                        LazyColumn(modifier = Modifier.padding(vertical = 6.dp)) {
                                            items(searchSuggestions) { sug ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .pointerHoverIcon(PointerIcon.Hand)
                                                        .clickable {
                                                            searchQuery = sug
                                                            showSuggestions = false
                                                            runSearch(sug)
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Search, null, tint = inkColor.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                                                    CenteredText(sug, inkColor, 13.sp, modifier = Modifier.weight(1f))
                                                }
                                            }
                                            if (searchTrackSuggestions.isNotEmpty()) {
                                                item {
                                                    HorizontalDivider(color = inkColor.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 4.dp, horizontal = 12.dp))
                                                }
                                                itemsIndexed(searchTrackSuggestions, key = { _, tr -> "sug_${tr.id}" }) { idx, tr ->
                                                    val art = rememberArtwork(tr.artworkUrl, tr.id)
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .pointerHoverIcon(PointerIcon.Hand)
                                                            .clickable {
                                                                showSuggestions = false
                                                                playFromList(searchTrackSuggestions, idx)
                                                            }
                                                            .padding(horizontal = 14.dp, vertical = 7.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(inkColor.copy(alpha = 0.08f)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            if (art != null) Image(art, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                            else Icon(Icons.Rounded.MusicNote, null, tint = inkColor.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(tr.title, color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            Text(tr.artist, color = inkColor.copy(alpha = 0.62f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        }
                                                        Icon(Icons.Rounded.PlayArrow, "Play", tint = primaryColor, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = availableUpdate != null,
                                    modifier = Modifier.align(Alignment.BottomCenter).zIndex(32f).padding(bottom = 60.dp)
                                ) {
                                    availableUpdate?.let { upd ->
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = cardColor,
                                            shadowElevation = 14.dp,
                                            border = androidx.compose.foundation.BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f)),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.SystemUpdate, null, tint = primaryColor, modifier = Modifier.size(20.dp))
                                                Column {
                                                    Text("Update Swara v${upd.version} tersedia", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                    Text("Klik Update untuk pasang langsung tanpa uninstall", color = inkColor.copy(alpha = 0.68f), fontSize = 11.sp)
                                                }
                                                SwaraButton(
                                                    label = updateDownloadPct?.let { "Updating $it%" } ?: "Update",
                                                    primaryColor = primaryColor,
                                                    enabled = updateDownloadPct == null,
                                                    onClick = {
                                                        if (upd.installerUrl == null) {
                                                            runCatching {
                                                                if (java.awt.Desktop.isDesktopSupported()) {
                                                                    java.awt.Desktop.getDesktop().browse(java.net.URI(upd.htmlUrl))
                                                                }
                                                            }
                                                        } else {
                                                            scope.launch {
                                                                updateDownloadPct = 0
                                                                val res = SwaraDesktopUpdater.downloadAndInstallUpdate(upd) { pct ->
                                                                    scope.launch(Dispatchers.Main) { updateDownloadPct = pct }
                                                                }
                                                                updateDownloadPct = null
                                                                res.onSuccess {
                                                                    kotlin.system.exitProcess(0)
                                                                }.onFailure { err ->
                                                                    statusBanner = "Update failed: ${err.message}"
                                                                }
                                                            }
                                                        }
                                                    }
                                                )
                                                IconButton(onClick = { availableUpdate = null }, modifier = Modifier.size(26.dp)) {
                                                    Icon(Icons.Rounded.Close, "Dismiss", tint = inkColor.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = statusBanner != null,
                                    modifier = Modifier.align(Alignment.BottomCenter).zIndex(30f).padding(bottom = 14.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = cardColor,
                                        shadowElevation = 10.dp,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f)),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(Modifier.size(8.dp).clip(CircleShape).background(primaryColor))
                                            Text(statusBanner.orEmpty(), color = inkColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                            Icon(
                                                Icons.Rounded.Close,
                                                "Dismiss",
                                                tint = inkColor.copy(alpha = 0.6f),
                                                modifier = Modifier.size(15.dp).pointerHoverIcon(PointerIcon.Hand).clickable { statusBanner = null }
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.fillMaxSize()) {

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
                                                recent = if (extraPrefs.showRecentOnHome) recentTracks else emptyList(),
                                                likedTracks = likedTracks,
                                                isLoading = homeLoading,
                                                showGreeting = extraPrefs.showGreetingOnHome,
                                                showRecent = extraPrefs.showRecentOnHome,
                                                language = language,
                                                artistImages = artistImages,
                                                currentTrack = currentTrack,
                                                isPlaying = isPlaying,
                                                primaryColor = primaryColor,
                                                cardColor = cardColor,
                                                inkColor = inkColor,
                                                onSelectGenre = { artistOrGenre ->
                                                    if (artistImages.containsKey(artistOrGenre) || homeShelves.flatMap { it.tracks }.any { it.artist.equals(artistOrGenre, true) }) {
                                                        selectedArtistName = artistOrGenre
                                                    } else {
                                                        runSearch("$artistOrGenre music")
                                                    }
                                                },
                                                onOpenHistory = { activeTab = NavTab.HISTORY },
                                                onOpenListenTogether = { activeTab = NavTab.CONNECT },
                                                onRefresh = { loadHome() },
                                                onPlay = ::playFromList,
                                                onSaveToPlaylist = { playlistPickerTrack = it }
                                            )

                                            NavTab.EXPLORE -> {
                                                val genres = listOf(
                                                    "Pop", "Lo-Fi", "Indie", "Hip-Hop", "Rock", "Jazz",
                                                    "Electronic", "R&B", "Classical", "Focus", "Workout", "Chill",
                                                    "Anime", "K-Pop", "Acoustic", "Sleep"
                                                )
                                                val chartTracks = remember(homeShelves, recentTracks) {
                                                    (homeShelves.flatMap { it.tracks } + recentTracks).distinctBy { it.id }.take(20)
                                                }
                                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                        Text("Explore, Charts & Moods", color = inkColor, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                                                        SwaraOutlinedButton("Identify Song", primaryColor, onClick = { showIdentifyDialog = true }, icon = Icons.Rounded.GraphicEq)
                                                    }
                                                    Text("Moods & Genres", color = inkColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                                    genres.chunked(8).forEach { rowGenres ->
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                                            rowGenres.forEach { g ->
                                                                SwaraChip(g, false, primaryColor, cardColor, inkColor, onClick = { runSearch("$g music") })
                                                            }
                                                        }
                                                    }
                                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                        Text("Top Charts & Trending", color = inkColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                                        if (chartTracks.isNotEmpty()) {
                                                            SwaraOutlinedButton("Play Charts", primaryColor, onClick = { playFromList(chartTracks, 0) }, icon = Icons.Rounded.PlayArrow)
                                                        }
                                                    }
                                                    if (chartTracks.isEmpty()) {
                                                        Text("Loading charts feed...", color = inkColor.copy(alpha = 0.6f), fontSize = 13.sp)
                                                    } else {
                                                        Box(Modifier.weight(1f)) {
                                                            TrackListView(
                                                                tracks = chartTracks,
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
                                                                onSaveToPlaylist = { playlistPickerTrack = it },
                                                                compactDensity = extraPrefs.listDensityCompact,
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            NavTab.SEARCH -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Search: \"$searchQuery\"", color = inkColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        SwaraOutlinedButton("Identify Song", primaryColor, onClick = { showIdentifyDialog = true }, icon = Icons.Rounded.GraphicEq)
                                                        TextButton(onClick = { searchQuery = ""; activeTab = NavTab.HOME }) { Text("Back", color = inkColor) }
                                                    }
                                                }
                                                if (searchSuggestions.isNotEmpty()) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                                        Text("Recent:", color = inkColor.copy(alpha = 0.6f), fontSize = 11.sp)
                                                        searchSuggestions.forEach { hist ->
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                modifier = Modifier
                                                                    .clip(CircleShape)
                                                                    .background(cardColor)
                                                                    .clickable { runSearch(hist) }
                                                                    .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                                                            ) {
                                                                Text(hist, color = inkColor, fontSize = 11.sp)
                                                                Spacer(Modifier.width(4.dp))
                                                                Icon(
                                                                    Icons.Rounded.Close,
                                                                    "Remove",
                                                                    tint = inkColor.copy(alpha = 0.55f),
                                                                    modifier = Modifier.size(13.dp).clickable {
                                                                        searchSuggestions = searchSuggestions.filterNot { it == hist }
                                                                        persist()
                                                                    }
                                                                )
                                                            }
                                                        }
                                                        TextButton(onClick = { searchSuggestions = emptyList(); persist() }) {
                                                            Text("Clear", color = inkColor, fontSize = 11.sp)
                                                        }
                                                    }
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    listOf("All", "Songs", "Live", "Remix", "Acoustic").forEach { f ->
                                                        SwaraChip(f, searchFilter == f, primaryColor, cardColor, inkColor, onClick = { searchFilter = f })
                                                    }
                                                }
                                                val filteredSearch = remember(searchResults, searchFilter) {
                                                    when (searchFilter) {
                                                        "Songs" -> searchResults.filterNot { it.title.contains("live", true) || it.title.contains("remix", true) }
                                                        "Live" -> searchResults.filter { it.title.contains("live", true) }
                                                        "Remix" -> searchResults.filter { it.title.contains("remix", true) }
                                                        "Acoustic" -> searchResults.filter { it.title.contains("acoustic", true) }
                                                        else -> searchResults
                                                    }
                                                }
                                                if (searchLoading) {
                                                    ShimmerListSkeleton(cardColor)
                                                } else if (filteredSearch.isEmpty()) {
                                                    Text("No results found for \"$searchQuery\".", color = inkColor.copy(alpha = 0.6f), fontSize = 13.sp)
                                                } else {
                                                    TrackListView(
                                                        tracks = filteredSearch,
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
                                                        onSaveToPlaylist = { playlistPickerTrack = it },
                                                        onBlockTrack = { tr ->
                                                            extraPrefs = extraPrefs.copy(blockedTrackIds = (extraPrefs.blockedTrackIds + tr.id).distinct())
                                                            persist()
                                                            statusBanner = "Blocked song: ${tr.title}"
                                                        },
                                                        onBlockArtist = { artist ->
                                                            extraPrefs = extraPrefs.copy(blockedArtists = (extraPrefs.blockedArtists + artist).distinct())
                                                            persist()
                                                            statusBanner = "Blocked artist: $artist"
                                                        },
                                                        onPlayNext = { tr ->
                                                            if (queue.isEmpty()) playFromList(listOf(tr), 0)
                                                            else {
                                                                val insertAt = (currentIndex + 1).coerceIn(0, queue.size)
                                                                queue = queue.toMutableList().apply { add(insertAt, tr) }
                                                                statusBanner = "Playing next: ${tr.title}"
                                                            }
                                                        },
                                                        onAddToQueue = { tr ->
                                                            queue = queue + tr
                                                            statusBanner = "Added to queue: ${tr.title}"
                                                        },
                                                        onStartRadio = { tr ->
                                                            scope.launch {
                                                                statusBanner = "Starting radio from ${tr.title}..."
                                                                val rel = runCatching { filterTracksByPrefs(ytClient.searchTracks("${tr.title} ${tr.artist} mix", language, country)) }.getOrDefault(emptyList())
                                                                val radioQueue = (listOf(tr) + rel.filterNot { it.id == tr.id }).distinctBy { it.id }
                                                                playFromList(radioQueue, 0)
                                                            }
                                                        },
                                                        onViewArtist = { art -> selectedArtistName = art },
                                                        onCopyLink = { tr ->
                                                            runCatching {
                                                                val sel = java.awt.datatransfer.StringSelection("https://music.youtube.com/watch?v=${tr.id}")
                                                                java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(sel, null)
                                                                statusBanner = "Copied link: ${tr.title}"
                                                            }
                                                        },
                                                        compactDensity = extraPrefs.listDensityCompact,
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
                                                gridColumns = extraPrefs.libraryGridColumns,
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
                                                onOpenArtist = { art -> selectedArtistName = art },
                                                onPlay = ::playFromList,
                                                onToggleLike = ::toggleLike,
                                                onDownloadTrack = ::downloadTrack,
                                                onSaveToPlaylist = { playlistPickerTrack = it },
                                                compactDensity = extraPrefs.listDensityCompact,
                                                cardCornerStyle = extraPrefs.cardCornerStyle,
                                                uiEnhancements = extraPrefs.uiEnhancements,
                                                language = language,
                                                artistImages = artistImages,
                                                onBlockTrack = { tr ->
                                                    extraPrefs = extraPrefs.copy(blockedTrackIds = (extraPrefs.blockedTrackIds + tr.id).distinct())
                                                    persist()
                                                    statusBanner = "Blocked song: ${tr.title}"
                                                },
                                                onBlockArtist = { artist ->
                                                    extraPrefs = extraPrefs.copy(blockedArtists = (extraPrefs.blockedArtists + artist).distinct())
                                                    persist()
                                                    statusBanner = "Blocked artist: $artist"
                                                },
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
                                                onSaveToPlaylist = { playlistPickerTrack = it },
                                                compactDensity = extraPrefs.listDensityCompact,
                                                language = language,
                                                artistImages = artistImages,
                                                onBlockTrack = { tr ->
                                                    extraPrefs = extraPrefs.copy(blockedTrackIds = (extraPrefs.blockedTrackIds + tr.id).distinct())
                                                    persist()
                                                    statusBanner = "Blocked song: ${tr.title}"
                                                },
                                                onBlockArtist = { artist ->
                                                    extraPrefs = extraPrefs.copy(blockedArtists = (extraPrefs.blockedArtists + artist).distinct())
                                                    persist()
                                                    statusBanner = "Blocked artist: $artist"
                                                },
                                            )

                                            NavTab.HISTORY -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                                Text(SwaraI18n.t("nav_history", language), color = inkColor, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                        Box(
                                                            modifier = Modifier
                                                                .height(36.dp)
                                                                .clip(CircleShape)
                                                                .background(if (recentTracks.isNotEmpty()) primaryColor else cardColor)
                                                                .pointerHoverIcon(if (recentTracks.isNotEmpty()) PointerIcon.Hand else PointerIcon.Default)
                                                                .clickable(enabled = recentTracks.isNotEmpty()) { playFromList(recentTracks, 0) }
                                                                .padding(horizontal = 18.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                Icon(Icons.Rounded.PlayArrow, null, tint = if (recentTracks.isNotEmpty()) Color.White else inkColor.copy(alpha = 0.45f), modifier = Modifier.size(18.dp))
                                                                CenteredText("Play", if (recentTracks.isNotEmpty()) Color.White else inkColor.copy(alpha = 0.45f), 13.sp, FontWeight.Bold)
                                                            }
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .height(36.dp)
                                                                .clip(CircleShape)
                                                                .background(cardColor)
                                                                .border(1.dp, inkColor.copy(alpha = 0.14f), CircleShape)
                                                                .pointerHoverIcon(if (recentTracks.isNotEmpty()) PointerIcon.Hand else PointerIcon.Default)
                                                                .clickable(enabled = recentTracks.isNotEmpty()) { playFromList(recentTracks.shuffled(), 0) }
                                                                .padding(horizontal = 18.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                Icon(Icons.Rounded.Shuffle, null, tint = inkColor.copy(alpha = if (recentTracks.isNotEmpty()) 0.9f else 0.45f), modifier = Modifier.size(16.dp))
                                                                CenteredText("Shuffle", inkColor.copy(alpha = if (recentTracks.isNotEmpty()) 0.9f else 0.45f), 13.sp, FontWeight.SemiBold)
                                                            }
                                                        }
                                                        Text(
                                                            "${recentTracks.size} tracks  •  newest first",
                                                            color = inkColor.copy(alpha = 0.68f),
                                                            fontSize = 12.sp,
                                                            modifier = Modifier.padding(start = 6.dp)
                                                        )
                                                    }
                                                    if (recentTracks.isNotEmpty()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .height(34.dp)
                                                                .clip(CircleShape)
                                                                .background(cardColor)
                                                                .border(1.dp, Color(0xFFE55365).copy(alpha = 0.4f), CircleShape)
                                                                .pointerHoverIcon(PointerIcon.Hand)
                                                                .clickable { recentTracks = emptyList(); persist() }
                                                                .padding(horizontal = 16.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            CenteredText("Clear history", Color(0xFFE55365), 12.sp, FontWeight.SemiBold)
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
                                                        onSaveToPlaylist = { playlistPickerTrack = it },
                                                        onBlockTrack = { tr ->
                                                            extraPrefs = extraPrefs.copy(blockedTrackIds = (extraPrefs.blockedTrackIds + tr.id).distinct())
                                                            persist()
                                                            statusBanner = "Blocked song: ${tr.title}"
                                                        },
                                                        onBlockArtist = { artist ->
                                                            extraPrefs = extraPrefs.copy(blockedArtists = (extraPrefs.blockedArtists + artist).distinct())
                                                            persist()
                                                            statusBanner = "Blocked artist: $artist"
                                                        },
                                                        onPlayNext = { tr ->
                                                            if (queue.isEmpty()) playFromList(listOf(tr), 0)
                                                            else {
                                                                val insertAt = (currentIndex + 1).coerceIn(0, queue.size)
                                                                queue = queue.toMutableList().apply { add(insertAt, tr) }
                                                                statusBanner = "Playing next: ${tr.title}"
                                                            }
                                                        },
                                                        onAddToQueue = { tr ->
                                                            queue = queue + tr
                                                            statusBanner = "Added to queue: ${tr.title}"
                                                        },
                                                        onStartRadio = { tr ->
                                                            scope.launch {
                                                                statusBanner = "Starting radio from ${tr.title}..."
                                                                val rel = runCatching { filterTracksByPrefs(ytClient.searchTracks("${tr.title} ${tr.artist} mix", language, country)) }.getOrDefault(emptyList())
                                                                val radioQueue = (listOf(tr) + rel.filterNot { it.id == tr.id }).distinctBy { it.id }
                                                                playFromList(radioQueue, 0)
                                                            }
                                                        },
                                                        onViewArtist = { art -> selectedArtistName = art },
                                                        onCopyLink = { tr ->
                                                            runCatching {
                                                                val sel = java.awt.datatransfer.StringSelection("https://music.youtube.com/watch?v=${tr.id}")
                                                                java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(sel, null)
                                                                statusBanner = "Copied link: ${tr.title}"
                                                            }
                                                        },
                                                        compactDensity = extraPrefs.listDensityCompact,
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
                                                    onAddToQueue = { tracks ->
                                                        queue = queue + tracks.filter { t -> queue.none { it.id == t.id } }
                                                        statusBanner = "Added ${tracks.size} tracks to Queue"
                                                    },
                                                    onDownloadAll = { tracks ->
                                                        tracks.filter { t -> downloadedTracks.none { it.id == t.id } }.forEach(::downloadTrack)
                                                    },
                                                    onEditCover = { id ->
                                                        val fd = FileDialog(null as Frame?, "Choose Playlist Cover Image", FileDialog.LOAD)
                                                        fd.setFilenameFilter { _, name ->
                                                            val low = name.lowercase()
                                                            low.endsWith(".png") || low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".webp")
                                                        }
                                                        fd.isVisible = true
                                                        val dir = fd.directory
                                                        val file = fd.file
                                                        if (dir != null && file != null) {
                                                            val path = File(dir, file).absolutePath
                                                            playlists = playlists.map { if (it.id == id) it.copy(customCoverPath = path) else it }
                                                            persist()
                                                            statusBanner = "Playlist cover updated"
                                                        }
                                                    },
                                                    onResetCover = { id ->
                                                        playlists = playlists.map { if (it.id == id) it.copy(customCoverPath = "") else it }
                                                        persist()
                                                        statusBanner = "Playlist cover reset"
                                                    },
                                                    onRenamePlaylist = { id, newName ->
                                                        val clean = newName.trim()
                                                        if (clean.isNotEmpty()) {
                                                            playlists = playlists.map { if (it.id == id) it.copy(name = clean) else it }
                                                            persist()
                                                        }
                                                    },
                                                    onSortPlaylist = { id, mode ->
                                                        playlists = playlists.map { p ->
                                                            if (p.id != id) p else {
                                                                val sorted = when (mode) {
                                                                    "title" -> p.tracks.sortedBy { it.title.lowercase() }
                                                                    "artist" -> p.tracks.sortedBy { it.artist.lowercase() }
                                                                    else -> p.tracks
                                                                }
                                                                p.copy(tracks = sorted)
                                                            }
                                                        }
                                                        persist()
                                                    },
                                                    onRemoveTrack = { id, trackId ->
                                                        playlists = playlists.map { p -> if (p.id == id) p.copy(tracks = p.tracks.filterNot { it.id == trackId }) else p }
                                                        persist()
                                                    },
                                                    onMoveTrack = { plId, fromIdx, toIdx ->
                                                        playlists = playlists.map {
                                                            if (it.id == plId && fromIdx in it.tracks.indices && toIdx in it.tracks.indices) {
                                                                val mutable = it.tracks.toMutableList()
                                                                val item = mutable.removeAt(fromIdx)
                                                                mutable.add(toIdx, item)
                                                                it.copy(tracks = mutable)
                                                            } else it
                                                        }
                                                        persist()
                                                    },
                                                    onExportM3u = { expPl ->
                                                        val fd = FileDialog(null as Frame?, "Export Playlist (.m3u)", FileDialog.SAVE)
                                                        fd.file = "${expPl.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.m3u"
                                                        fd.isVisible = true
                                                        val dir = fd.directory
                                                        val fName = fd.file
                                                        if (dir != null && fName != null) {
                                                            runCatching {
                                                                File(dir, fName).writeText(SwaraScrobbler.buildM3uPlaylist(expPl.tracks))
                                                                statusBanner = "Exported ${expPl.name} to $fName"
                                                            }.onFailure { err ->
                                                                errorMsg = "Export failed: ${err.message}"
                                                            }
                                                        }
                                                    },
                                                    onDeletePlaylist = { id ->
                                                        playlists = playlists.filterNot { it.id == id }
                                                        persist()
                                                        activeTab = NavTab.LIBRARY
                                                    }
                                                )
                                            }

                                            NavTab.CONNECT -> ConnectAndroidView(
                                                syncCode = extraPrefs.syncCode.ifBlank { DesktopStorage.generateSyncCode() },
                                                listenCode = listenCode,
                                                listenStatus = listenStatus,
                                                joinInput = joinInput,
                                                localIp = localIp,
                                                primaryColor = primaryColor,
                                                cardColor = cardColor,
                                                inkColor = inkColor,
                                                onRegenerateSyncCode = {
                                                    val nextCode = DesktopStorage.generateSyncCode()
                                                    extraPrefs = extraPrefs.copy(syncCode = nextCode)
                                                    persist()
                                                    statusBanner = "Generated new private Sync QR: $nextCode"
                                                },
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
                                                artistImages = artistImages,
                                                dailyPlayCounts = extraPrefs.dailyPlayCounts,
                                                primaryColor = primaryColor,
                                                cardColor = cardColor,
                                                inkColor = inkColor,
                                                onPlay = ::playFromList,
                                                onOpenArtist = { art -> selectedArtistName = art }
                                            )

                                            NavTab.SETTINGS -> DesktopSettingsView(
                                                state = extraPrefs.copy(
                                                    likedTracks = likedTracks,
                                                    recentTracks = recentTracks,
                                                    downloadedTracks = downloadedTracks,
                                                    localTracks = localTracks,
                                                    themeMode = themeMode,
                                                    accentId = accentId,
                                                    audioQuality = audioQuality,
                                                    country = country,
                                                    language = language,
                                                    romanizeLyrics = romanizeLyrics,
                                                ),
                                                soundStyle = soundStyle,
                                                eqPreset = eqPreset,
                                                sleepRemainingSec = sleepRemainingSec,
                                                dynamicIslandEnabled = islandState.enabled,
                                                dynamicArtColorEnabled = dynamicArtColorEnabled,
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
                                                recentSearchCount = searchSuggestions.size,
                                                primaryColor = primaryColor,
                                                cardColor = cardColor,
                                                inkColor = inkColor,
                                                onUpdateState = { transform ->
                                                    val next = transform(
                                                        extraPrefs.copy(
                                                            themeMode = themeMode,
                                                            accentId = accentId,
                                                            audioQuality = audioQuality,
                                                            country = country,
                                                            language = language,
                                                            romanizeLyrics = romanizeLyrics,
                                                        )
                                                    )
                                                    extraPrefs = next
                                                    themeMode = next.themeMode
                                                    accentId = next.accentId
                                                    audioQuality = next.audioQuality
                                                    country = next.country
                                                    language = next.language
                                                    romanizeLyrics = next.romanizeLyrics
                                                    persist()
                                                },
                                                onCountryChange = { country = it; persist(); loadHome(it, language, force = true) },
                                                onLanguageChange = { language = it; persist(); loadHome(country, it, force = true) },
                                                onPlaybackSpeedChange = { sp -> audioPlayer.setRate(sp.toDouble()) },
                                                onOpenEq = { showEqDialog = true },
                                                onOpenSoundStyle = { showSoundStyleDialog = true },
                                                onToggleDynamicIsland = { islandState.enabled = !islandState.enabled },
                                                onToggleDynamicArtColor = { dynamicArtColorEnabled = !dynamicArtColorEnabled; persist() },
                                                onToggleDiscordRpc = { discordRpcEnabled = !discordRpcEnabled; persist() },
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
                                                onToggleHideExplicit = { hideExplicit = !hideExplicit; persist() },
                                                onToggleHideAi = { hideAiTracks = !hideAiTracks; persist() },
                                                onSelectAudioDevice = { dev ->
                                                    selectedAudioDevice = dev
                                                    audioPlayer.setPreferredOutputDevice(dev)
                                                    statusBanner = "Audio output device set to $dev"
                                                },
                                                onToggleBitPerfect = {
                                                    bitPerfectEnabled = !bitPerfectEnabled
                                                    audioPlayer.setBitPerfectEnabled(bitPerfectEnabled)
                                                    persist()
                                                },
                                                onToggleSkipSilence = {
                                                    skipSilenceEnabled = !skipSilenceEnabled
                                                    audioPlayer.setSkipSilenceEnabled(skipSilenceEnabled)
                                                    persist()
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
                                                    val mod = sourceModules.firstOrNull { it.id == id } ?: return@DesktopSettingsView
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
                                                onOpenQrSync = { activeTab = NavTab.CONNECT },
                                                onCycleSleep = {
                                                    if (extraPrefs.sleepAtEndOfTrack) {
                                                        extraPrefs = extraPrefs.copy(sleepAtEndOfTrack = false)
                                                        sleepRemainingSec = 0
                                                        persist()
                                                        statusBanner = "Sleep timer off"
                                                    } else if (sleepRemainingSec >= 60 * 60) {
                                                        sleepRemainingSec = 0
                                                        extraPrefs = extraPrefs.copy(sleepAtEndOfTrack = true)
                                                        persist()
                                                        statusBanner = "Sleep timer: End of track"
                                                    } else {
                                                        val mins = when {
                                                            sleepRemainingSec <= 0 -> 15
                                                            sleepRemainingSec <= 15 * 60 -> 30
                                                            sleepRemainingSec <= 30 * 60 -> 45
                                                            else -> 60
                                                        }
                                                        sleepRemainingSec = mins * 60
                                                        statusBanner = "Sleep timer: ${mins}m"
                                                    }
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
                                                },
                                                onClearSearchHistory = {
                                                    searchSuggestions = emptyList()
                                                    persist()
                                                    statusBanner = "Search history cleared"
                                                },
                                                onClearImageCache = {
                                                    artworkCache.clear()
                                                    statusBanner = "Image artwork cache cleared"
                                                },
                                                imageCacheMb = artworkCache.size * 0.18,
                                                onImportPlaylistUrl = {
                                                    importError = null
                                                    showImportPlaylistDialog = true
                                                },
                                                onImportPlaylistFile = {
                                                    val fd = FileDialog(null as Frame?, "Import Playlist File (.m3u, .csv, .json)", FileDialog.LOAD)
                                                    fd.isVisible = true
                                                    val dir = fd.directory
                                                    val file = fd.file
                                                    if (dir != null && file != null) {
                                                        val f = File(dir, file)
                                                        scope.launch(Dispatchers.IO) {
                                                            runCatching {
                                                                val lines = f.readLines().filter { it.isNotBlank() && !it.startsWith("#") }
                                                                val queries = lines.mapNotNull { ln ->
                                                                    val parts = ln.split(",", " - ", limit = 2)
                                                                    val q = parts.joinToString(" ").trim()
                                                                    q.takeIf { it.isNotBlank() }
                                                                }
                                                                val resolved = ytClient.resolveQueriesToTracks(queries, language, country)
                                                                withContext(Dispatchers.Main) {
                                                                    if (resolved.isNotEmpty()) {
                                                                        val newPl = DesktopPlaylist("pl_${System.currentTimeMillis()}", f.nameWithoutExtension, resolved)
                                                                        playlists = playlists + newPl
                                                                        persist()
                                                                        statusBanner = "Imported playlist '${newPl.name}' (${resolved.size} tracks)"
                                                                        DesktopStorage.appendLog("Imported playlist file ${f.name}: ${resolved.size} tracks", extraPrefs.diagnosticLogging)
                                                                    } else {
                                                                        statusBanner = "No matching tracks found in ${f.name}"
                                                                    }
                                                                }
                                                            }.onFailure { err ->
                                                                withContext(Dispatchers.Main) { statusBanner = "Import failed: ${err.message}" }
                                                            }
                                                        }
                                                    }
                                                },
                                                onCheckUpdates = {
                                                    scope.launch(Dispatchers.IO) {
                                                        val upd = SwaraDesktopUpdater.checkLatestUpdate("1.0.0")
                                                        withContext(Dispatchers.Main) {
                                                            if (upd != null) {
                                                                updateStatusText = "Update available: Swara v${upd.version}"
                                                                availableUpdate = upd
                                                            } else {
                                                                updateStatusText = "Swara Desktop 1.0.0 (Up to date)"
                                                                if (extraPrefs.updateNotifications) statusBanner = updateStatusText
                                                            }
                                                            DesktopStorage.appendLog("Update check: $updateStatusText", extraPrefs.diagnosticLogging)
                                                        }
                                                    }
                                                },
                                                updateStatusText = updateStatusText,
                                                automixEnabled = automixEnabled,
                                                onToggleAutomix = {
                                                    automixEnabled = !automixEnabled
                                                    audioPlayer.setAutomixEnabled(automixEnabled)
                                                    audioPlayer.setCrossfadeSeconds(if (automixEnabled) 5.coerceAtLeast(crossfadeSec) else crossfadeSec)
                                                    persist()
                                                },
                                                webDavConfig = webDavConfig,
                                                onSaveWebDav = { cfg ->
                                                    webDavConfig = cfg
                                                    SwaraWebDavSource.saveConfig(cfg)
                                                    statusBanner = if (cfg.enabled) "WebDAV server saved" else "WebDAV disabled"
                                                },
                                                dlnaDevices = dlnaDevices,
                                                onScanDlna = {
                                                    scope.launch {
                                                        statusBanner = "Scanning Wi-Fi/LAN for DLNA devices..."
                                                        dlnaDevices = SwaraDesktopCastManager.discoverDlnaRenderers()
                                                        statusBanner = if (dlnaDevices.isEmpty()) "No DLNA/UPnP devices found" else "Found ${dlnaDevices.size} DLNA device(s)"
                                                    }
                                                },
                                                onCastToDlna = { dev ->
                                                    val tr = currentTrack
                                                    if (tr == null) {
                                                        statusBanner = "Play a track first to cast"
                                                    } else {
                                                        scope.launch {
                                                            val res = ytClient.resolveAudioUrl(tr.id, audioQuality)
                                                            res.onSuccess { u ->
                                                                val castRes = SwaraDesktopCastManager.castStreamToDlna(dev, u, tr.title, tr.artist)
                                                                statusBanner = castRes.getOrElse { "Cast failed: ${it.message}" }
                                                            }.onFailure {
                                                                statusBanner = "Cast failed: ${it.message}"
                                                            }
                                                        }
                                                    }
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
                                val resolvedArt = track.artworkUrl.ifBlank { "https://i.ytimg.com/vi/${track.id}/hqdefault.jpg" }
                                Box(
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)).background(cardColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Coil3AsyncImage(
                                        model = resolvedArt,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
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
                                IconButton(onClick = {
                                    if (extraPrefs.prevRestartsAfterSec > 0 && posMs > extraPrefs.prevRestartsAfterSec * 1000L) {
                                        audioPlayer.seekToMs(0L)
                                    } else if (queue.isNotEmpty()) {
                                        playFromList(queue, (currentIndex - 1 + queue.size) % queue.size)
                                    }
                                }, modifier = Modifier.size(28.dp)) {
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
                                IconButton(onClick = { playNext(forceNext = true) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.SkipNext, null, tint = inkColor, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { repeatMode = (repeatMode + 1) % 3 }, modifier = Modifier.size(28.dp)) {
                                    Icon(
                                        if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                        null,
                                        tint = if (repeatMode > 0) primaryColor else inkColor.copy(alpha = 0.65f),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CenteredText(formatMs(posMs), color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp)
                                if (extraPrefs.squigglySeekbar) {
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
                                } else {
                                    SwaraThinSlider(
                                        value = if (durationMs > 0L) (posMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                                        activeColor = if (isLight) primaryColor else Color.White,
                                        trackColor = inkColor.copy(alpha = 0.2f),
                                        onValueChange = { frac ->
                                            if (durationMs > 0L) {
                                                val target = (frac * durationMs).toLong()
                                                posMs = target
                                                audioPlayer.seekToMs(target)
                                                if (listenIsHost) listenSync.broadcastState(currentTrack, target, isPlaying)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                CenteredText(formatMs(durationMs), color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp)
                            }
                        }

                    Row(
                        modifier = Modifier.width(260.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        var showMoreMenu by remember { mutableStateOf(false) }
                        SwaraTooltipIconButton("Lyrics (Lirik)", { if (currentTrack != null) showFullLyrics = !showFullLyrics }) {
                            Icon(Icons.Rounded.Mic, "Lyrics", tint = if (showFullLyrics) primaryColor else inkColor.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
                        }
                        SwaraTooltipIconButton("Queue & Riwayat", { showLyrics = !showLyrics }) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Queue & Recently Played", tint = if (showLyrics) primaryColor else inkColor.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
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
                        Box {
                            IconButton(
                                onClick = { showMoreMenu = true },
                                modifier = Modifier.size(28.dp).pointerHoverIcon(PointerIcon.Hand)
                            ) {
                                Icon(Icons.Rounded.MoreVert, "More Options", tint = inkColor.copy(alpha = 0.78f), modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                containerColor = cardColor
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Device Connect", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Rounded.Devices, null, tint = inkColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp)) },
                                    onClick = { showMoreMenu = false; activeTab = NavTab.CONNECT }
                                )
                                DropdownMenuItem(
                                    text = { Text("Play on TVs and speakers", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Rounded.Cast, null, tint = inkColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showMoreMenu = false
                                        showDlnaDialog = true
                                        scope.launch { dlnaDevices = SwaraDesktopCastManager.discoverDlnaRenderers(2500) }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Audio Signal Pipeline", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Rounded.GraphicEq, null, tint = inkColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp)) },
                                    onClick = { showMoreMenu = false; showPipelineStatsDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("Video viewer", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = inkColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp)) },
                                    onClick = { showMoreMenu = false; if (currentTrack != null) showNowPlaying = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (islandState.enabled) "Hide miniplayer" else "Open miniplayer", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Rounded.PictureInPictureAlt, null, tint = if (islandState.enabled) primaryColor else inkColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp)) },
                                    onClick = { showMoreMenu = false; islandState.enabled = !islandState.enabled }
                                )
                                DropdownMenuItem(
                                    text = { Text("Fullscreen", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Rounded.Fullscreen, null, tint = inkColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp)) },
                                    onClick = { showMoreMenu = false; onToggleMaximize() }
                                )
                            }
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
                        lyricsTextSize = extraPrefs.lyricsTextSize,
                        lyricsLineSpacing = extraPrefs.lyricsLineSpacing,
                        lyricsOffsetMs = extraPrefs.lyricsOffsetMs,
                        autoScrollLyrics = extraPrefs.autoScrollLyrics,
                        tapLyricsToSeek = extraPrefs.tapLyricsToSeek,
                        blurInactiveLines = extraPrefs.lyricsBlurInactive,
                        lyricsProgressiveBlur = extraPrefs.lyricsProgressiveBlur,
                        lyricsAlignment = extraPrefs.lyricsAlignment,
                        lyricsActiveAlignment = extraPrefs.lyricsActiveAlignment,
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
                        onOpenSoundStyle = { showSoundStyleDialog = true },
                        isLiked = likedTracks.any { it.id == tr.id },
                        isDownloaded = downloadedTracks.any { it.id == tr.id },
                        shuffleEnabled = shuffleEnabled,
                        repeatMode = repeatMode,
                        lyricsOffsetMs = extraPrefs.lyricsOffsetMs,
                        romanizeLyrics = romanizeLyrics,
                        translateLyrics = extraPrefs.translateLyrics,
                        onToggleLike = { toggleLike(tr) },
                        onDownload = { downloadTrack(tr) },
                        onToggleShuffle = { shuffleEnabled = !shuffleEnabled },
                        onCycleRepeat = { repeatMode = (repeatMode + 1) % 3 },
                        onCopyLink = {
                            runCatching {
                                val sel = java.awt.datatransfer.StringSelection("https://music.youtube.com/watch?v=${tr.id}")
                                java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(sel, null)
                                statusBanner = "Copied link: ${tr.title}"
                            }
                        },
                        onOpenDlna = {
                            showDlnaDialog = true
                            scope.launch { dlnaDevices = SwaraDesktopCastManager.discoverDlnaRenderers(2500) }
                        },
                        onRemoveQueueIdx = { idx ->
                            if (idx in queue.indices && queue.size > 1) {
                                val mutable = queue.toMutableList()
                                mutable.removeAt(idx)
                                queue = mutable
                                if (currentIndex >= queue.size) currentIndex = queue.lastIndex
                            }
                        },
                        onAdjustLyricsOffset = { nextOff ->
                            extraPrefs = extraPrefs.copy(lyricsOffsetMs = nextOff.coerceIn(-5000, 5000))
                            persist()
                        },
                        onToggleRomanize = {
                            romanizeLyrics = !romanizeLyrics
                            persist()
                        },
                        onToggleTranslate = {
                            extraPrefs = extraPrefs.copy(translateLyrics = !extraPrefs.translateLyrics)
                            persist()
                        },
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

            selectedArtistName?.let { artistName ->
                var artistTracks by remember(artistName) { mutableStateOf<List<DesktopTrack>>(emptyList()) }
                var artistLoading by remember(artistName) { mutableStateOf(true) }
                LaunchedEffect(artistName) {
                    artistLoading = true
                    artistTracks = runCatching { filterTracksByPrefs(ytClient.searchTracks(artistName, language, country)) }.getOrDefault(emptyList())
                    artistLoading = false
                }
                val isFollowed = followedArtists.any { it.equals(artistName, ignoreCase = true) }
                val artPhoto = artistImages[artistName].orEmpty()
                val artBmp = if (artPhoto.isNotBlank()) rememberArtwork(artPhoto, "artist_$artistName") else null
                AlertDialog(
                    onDismissRequest = { selectedArtistName = null },
                    containerColor = cardColor,
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(52.dp).clip(CircleShape).background(primaryColor.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                                if (artBmp != null) Image(artBmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                else Icon(Icons.Rounded.Person, null, tint = inkColor, modifier = Modifier.size(26.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(artistName, color = inkColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text("${artistTracks.size} tracks", color = inkColor.copy(alpha = 0.65f), fontSize = 12.sp)
                            }
                            SwaraOutlinedButton(if (isFollowed) "Following" else "Follow", if (isFollowed) primaryColor else inkColor, onClick = {
                                followedArtists = if (isFollowed) followedArtists.filterNot { it.equals(artistName, ignoreCase = true) } else (followedArtists + artistName).distinct()
                                persist()
                            })
                        }
                    },
                    text = {
                        Column(Modifier.width(520.dp).heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SwaraButton("Play All", primaryColor, onClick = { if (artistTracks.isNotEmpty()) playFromList(artistTracks, 0) }, icon = Icons.Rounded.PlayArrow)
                                SwaraOutlinedButton("Shuffle", inkColor, onClick = { if (artistTracks.isNotEmpty()) playFromList(artistTracks.shuffled(), 0) }, icon = Icons.Rounded.Shuffle)
                            }
                            if (artistLoading) {
                                Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = primaryColor) }
                            } else {
                                TrackListView(
                                    tracks = artistTracks,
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
                                    onSaveToPlaylist = { playlistPickerTrack = it },
                                    compactDensity = true,
                                )
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { selectedArtistName = null }) { Text("Close", color = inkColor) } }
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
                                DESKTOP_EQ_PRESETS.keys.take(5).forEach { name ->
                                    SwaraChip(name, eqPreset == name, primaryColor, bgColor, inkColor, onClick = {
                                        eqPreset = name
                                        eqBands = DESKTOP_EQ_PRESETS[name] ?: eqBands
                                        audioPlayer.setEqualizer(eqBands)
                                    })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                DESKTOP_EQ_PRESETS.keys.drop(5).forEach { name ->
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
                                        persist()
                                    },
                                    modifier = Modifier.weight(1f).height(18.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                CenteredText("ReplayGain Normalization", color = inkColor, fontSize = 12.sp)
                                Switch(checked = replayGainEnabled, onCheckedChange = {
                                    replayGainEnabled = it
                                    audioPlayer.setReplayGainEnabled(it)
                                    persist()
                                })
                            }
                            var newPresetName by remember { mutableStateOf("") }
                            val customPresets = remember(extraPrefs.customEqPresetsJson) {
                                runCatching {
                                    val obj = org.json.JSONObject(extraPrefs.customEqPresetsJson)
                                    buildMap {
                                        obj.keys().forEach { k ->
                                            val arr = obj.optJSONArray(k)
                                            if (arr != null) put(k, (0 until arr.length()).map { arr.optDouble(it, 0.0).toFloat() })
                                        }
                                    }
                                }.getOrDefault(emptyMap())
                            }
                            if (customPresets.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    customPresets.forEach { (cName, cBands) ->
                                        SwaraChip("$cName ×", eqPreset == cName, primaryColor, bgColor, inkColor, onClick = {
                                            if (eqPreset == cName) {
                                                val next = customPresets - cName
                                                val obj = org.json.JSONObject()
                                                next.forEach { (k, v) -> obj.put(k, org.json.JSONArray(v)) }
                                                extraPrefs = extraPrefs.copy(customEqPresetsJson = obj.toString())
                                                persist()
                                            } else {
                                                eqPreset = cName
                                                eqBands = cBands
                                                audioPlayer.setEqualizer(eqBands)
                                            }
                                        })
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = newPresetName,
                                    onValueChange = { newPresetName = it },
                                    placeholder = { Text("Custom preset name...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                SwaraOutlinedButton("Save", primaryColor, onClick = {
                                    val clean = newPresetName.trim()
                                    if (clean.isNotEmpty()) {
                                        val next = customPresets + (clean to eqBands)
                                        val obj = org.json.JSONObject()
                                        next.forEach { (k, v) -> obj.put(k, org.json.JSONArray(v)) }
                                        eqPreset = clean
                                        extraPrefs = extraPrefs.copy(customEqPresetsJson = obj.toString())
                                        newPresetName = ""
                                        persist()
                                    }
                                })
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { showEqDialog = false }) { Text("Done", color = inkColor) } }
                )
            }

            // Sound Style & Speed Dialog (all 10 Android presets + 8D spatial + Room Reverb)
            if (showSoundStyleDialog) {
                val styles = listOf(
                    "Normal" to 1.0f,
                    "Sped up" to 1.25f,
                    "Slowed + reverb" to 0.85f,
                    "Nightcore" to 1.35f,
                    "Lo-fi" to 0.94f,
                    "8D" to 1.0f,
                    "Konser" to 1.0f,
                    "Bass Heavy" to 1.0f,
                    "Vaporwave" to 0.78f,
                    "Vokal / Podcast" to 1.05f,
                )
                AlertDialog(
                    onDismissRequest = { showSoundStyleDialog = false },
                    containerColor = cardColor,
                    title = { Text("Sound Style, Reverb & Speed", color = inkColor) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            styles.chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { (name, rate) ->
                                        SwaraChip(name, soundStyle == name, primaryColor, bgColor, inkColor, onClick = {
                                            soundStyle = name
                                            playbackRate = rate
                                            audioPlayer.setRate(rate.toDouble())
                                            audioPlayer.setSpatial8D(name == "8D")
                                            when (name) {
                                                "Bass Heavy" -> audioPlayer.setEqualizer(listOf(8f, 7f, 5f, 2f, 0f, 0f, 0f, 0f, 1f, 2f))
                                                "Lo-fi" -> audioPlayer.setEqualizer(listOf(2f, 3f, 2f, 1f, 0f, -2f, -4f, -6f, -7f, -8f))
                                                "Konser" -> { reverbPct = 45; audioPlayer.setReverbPct(45f); audioPlayer.setEqualizer(listOf(4f, 3f, 1f, 0f, 1f, 2f, 3f, 4f, 5f, 4f)) }
                                                "Slowed + reverb" -> { reverbPct = 55; audioPlayer.setReverbPct(55f) }
                                                "Vokal / Podcast" -> audioPlayer.setEqualizer(listOf(-3f, -2f, 0f, 2f, 5f, 6f, 4f, 2f, 0f, -2f))
                                                "Normal" -> { reverbPct = 0; audioPlayer.setReverbPct(0f); audioPlayer.setEqualizer(eqBands) }
                                            }
                                            persist()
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
                                    persist()
                                }
                            )
                            Text("Room Reverb: $reverbPct%", color = inkColor, fontSize = 12.sp)
                            Slider(
                                value = reverbPct.toFloat(),
                                valueRange = 0f..100f,
                                onValueChange = { rv ->
                                    reverbPct = rv.toInt()
                                    audioPlayer.setReverbPct(rv)
                                    persist()
                                }
                            )
                        }
                    },
                    confirmButton = { TextButton(onClick = { showSoundStyleDialog = false }) { Text("Done", color = inkColor) } }
                )
            }

            if (showDlnaDialog) {
                AlertDialog(
                    onDismissRequest = { showDlnaDialog = false },
                    containerColor = cardColor,
                    title = { Text("DLNA / UPnP Network Cast", color = inkColor) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Speakers & Smart TVs on LAN", color = inkColor.copy(alpha = 0.7f), fontSize = 12.sp)
                                SwaraOutlinedButton("Rescan", primaryColor, onClick = {
                                    scope.launch { dlnaDevices = SwaraDesktopCastManager.discoverDlnaRenderers(2500) }
                                })
                            }
                            if (dlnaDevices.isEmpty()) {
                                Text("No DLNA devices found yet. Make sure your speaker/TV is on the same Wi-Fi.", color = inkColor.copy(alpha = 0.6f), fontSize = 12.sp)
                            } else {
                                dlnaDevices.forEach { dev ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(bgColor).clickable {
                                            val tr = currentTrack
                                            if (tr != null) {
                                                scope.launch {
                                                    val url = ytClient.resolveAudioUrl(tr.id, audioQuality).getOrNull()
                                                    if (url != null) {
                                                        val ok = SwaraDesktopCastManager.castStreamToDlna(dev, url, tr.title, tr.artist).isSuccess
                                                        statusBanner = if (ok) "Casting ${tr.title} to ${dev.name}" else "Failed to cast to ${dev.name}"
                                                    }
                                                }
                                                showDlnaDialog = false
                                            } else {
                                                statusBanner = "Play a song first to cast to ${dev.name}"
                                            }
                                        }.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(dev.name, color = inkColor, fontWeight = FontWeight.Medium)
                                        Text("Cast", color = inkColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { showDlnaDialog = false }) { Text("Close", color = inkColor) } }
                )
            }

            if (showIdentifyDialog) {
                var snippetInput by remember { mutableStateOf("") }
                var snippetResults by remember { mutableStateOf<List<DesktopTrack>>(emptyList()) }
                var snippetLoading by remember { mutableStateOf(false) }
                AlertDialog(
                    onDismissRequest = { showIdentifyDialog = false },
                    containerColor = cardColor,
                    title = { Text("Identify Song by Lyrics / Snippet", color = inkColor) },
                    text = {
                        Column(Modifier.width(460.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = snippetInput,
                                onValueChange = { snippetInput = it },
                                label = { Text("Type lyrics, chorus phrase, or melody keywords...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            SwaraButton(if (snippetLoading) "Searching..." else "Identify", primaryColor, {
                                val q = snippetInput.trim()
                                if (q.isNotEmpty() && !snippetLoading) {
                                    snippetLoading = true
                                    scope.launch {
                                        snippetResults = runCatching { ytClient.identifyBySnippet(q, language, country) }.getOrDefault(emptyList())
                                        snippetLoading = false
                                    }
                                }
                            })
                            snippetResults.take(5).forEach { match ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(bgColor).clickable {
                                        playFromList(snippetResults, snippetResults.indexOf(match))
                                        showIdentifyDialog = false
                                    }.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(match.title, color = inkColor, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        Text(match.artist, color = inkColor.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1)
                                    }
                                    Icon(Icons.Rounded.PlayArrow, null, tint = primaryColor)
                                }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { showIdentifyDialog = false }) { Text("Close", color = inkColor) } }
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
    syncCode: String,
    listenCode: String?,
    listenStatus: String?,
    joinInput: String,
    localIp: String,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onRegenerateSyncCode: () -> Unit,
    onJoinInputChange: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onLeaveRoom: () -> Unit,
    onPushMobileSync: (String) -> Unit,
    onPullMobileSync: (String) -> Unit,
    onImportBackupFile: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Together & Mobile Sync", color = inkColor, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Scan QR from Swara Android to sync Liked Songs & Playlists, or listen together in real-time.",
                    color = inkColor.copy(alpha = 0.68f),
                    fontSize = 13.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(primaryColor.copy(alpha = 0.14f))
                    .border(1.dp, primaryColor.copy(alpha = 0.32f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                CenteredText("Wi-Fi LAN  •  $localIp:48290", inkColor, 11.sp, FontWeight.SemiBold)
            }
        }

        if (listenStatus != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardColor)
                    .border(1.dp, primaryColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(listenStatus, color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val wide = maxWidth >= 820.dp
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    val leftCard: @Composable (Modifier) -> Unit = { mod ->
                        Column(
                            modifier = mod
                                .clip(RoundedCornerShape(18.dp))
                                .background(cardColor)
                                .border(1.dp, inkColor.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Mobile Library Sync", color = inkColor, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    Text("Automatic bidirectional sync via QR code", color = inkColor.copy(alpha = 0.65f), fontSize = 12.sp)
                                }
                                Icon(Icons.Rounded.QrCodeScanner, null, tint = primaryColor, modifier = Modifier.size(22.dp))
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SwaraQrCodeBox(
                                        data = "swara://sync?lan=http://$localIp:48290&code=$syncCode",
                                        modifier = Modifier.size(168.dp).border(1.dp, inkColor.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(inkColor.copy(alpha = 0.07f))
                                            .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                                    ) {
                                        CenteredText(syncCode, inkColor, 12.sp, FontWeight.Bold)
                                        IconButton(
                                            onClick = onRegenerateSyncCode,
                                            modifier = Modifier.size(24.dp).pointerHoverIcon(PointerIcon.Hand)
                                        ) {
                                            Icon(Icons.Rounded.Refresh, "New Sync Code", tint = primaryColor, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "1. Open Swara Android\n2. Go to Settings or Listen Together\n3. Tap Scan QR Sync Desktop",
                                        color = inkColor.copy(alpha = 0.8f),
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SwaraButton("Pull from Mobile", primaryColor, { onPullMobileSync(syncCode) }, Icons.Rounded.Download)
                                        SwaraOutlinedButton("Push to Mobile", inkColor, { onPushMobileSync(syncCode) }, Icons.Rounded.Upload)
                                        SwaraOutlinedButton("Import Backup (.json)", inkColor, onImportBackupFile)
                                    }
                                }
                            }
                        }
                    }

                    val rightCard: @Composable (Modifier) -> Unit = { mod ->
                        Column(
                            modifier = mod
                                .clip(RoundedCornerShape(18.dp))
                                .background(cardColor)
                                .border(1.dp, inkColor.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Listen Together", color = inkColor, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    Text("Real-time synchronized playback session", color = inkColor.copy(alpha = 0.65f), fontSize = 12.sp)
                                }
                                Icon(Icons.Rounded.Group, null, tint = primaryColor, modifier = Modifier.size(22.dp))
                            }

                            if (listenCode != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(primaryColor.copy(alpha = 0.14f))
                                        .border(1.dp, primaryColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                        .padding(16.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("ACTIVE ROOM CODE", color = primaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text(listenCode, color = inkColor, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                                        Text("Share this code with friends or your Swara Android device.", color = inkColor.copy(alpha = 0.72f), fontSize = 12.sp)
                                    }
                                }
                                OutlinedButton(
                                    onClick = onLeaveRoom,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE55365)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE55365).copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth().pointerHoverIcon(PointerIcon.Hand)
                                ) {
                                    Text("Leave Room", fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Host a Session", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("Start a room and control playback for everyone connected.", color = inkColor.copy(alpha = 0.65f), fontSize = 12.sp)
                                    Button(
                                        onClick = onCreateRoom,
                                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = Color.White),
                                        shape = CircleShape,
                                        modifier = Modifier.fillMaxWidth().height(40.dp).pointerHoverIcon(PointerIcon.Hand)
                                    ) {
                                        Text("Create Host Room", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                HorizontalDivider(color = inkColor.copy(alpha = 0.08f))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Join a Friend's Room", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    OutlinedTextField(
                                        value = joinInput,
                                        onValueChange = onJoinInputChange,
                                        placeholder = { Text("Enter room code", fontSize = 12.sp) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = onJoinRoom,
                                        enabled = joinInput.trim().length >= 4,
                                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor.copy(alpha = 0.85f), contentColor = Color.White),
                                        shape = CircleShape,
                                        modifier = Modifier.fillMaxWidth().height(40.dp).pointerHoverIcon(PointerIcon.Hand)
                                    ) {
                                        Text("Join Room", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    if (wide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            leftCard(Modifier.weight(1.15f))
                            rightCard(Modifier.weight(0.85f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                            leftCard(Modifier.fillMaxWidth())
                            rightCard(Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

private const val DESKTOP_EQ_LOTTIE_JSON = """{"v":"5.7.4","fr":30,"ip":0,"op":60,"w":48,"h":48,"nm":"Eq","ddd":0,"assets":[],"layers":[{"ddd":0,"ind":1,"ty":4,"nm":"B1","sr":1,"ks":{"o":{"a":0,"k":100},"r":{"a":0,"k":0},"p":{"a":0,"k":[12,40,0]},"a":{"a":0,"k":[0,14,0]},"s":{"a":1,"k":[{"i":{"x":[0.42],"y":[1]},"o":{"x":[0.58],"y":[0]},"t":0,"s":[100,35,100]},{"i":{"x":[0.42],"y":[1]},"o":{"x":[0.58],"y":[0]},"t":20,"s":[100,95,100]},{"i":{"x":[0.42],"y":[1]},"o":{"x":[0.58],"y":[0]},"t":40,"s":[100,50,100]},{"t":60,"s":[100,35,100]}]}},"ao":0,"shapes":[{"ty":"rc","d":1,"s":{"a":0,"k":[6,28]},"p":{"a":0,"k":[0,0]},"r":{"a":0,"k":3}},{"ty":"fl","c":{"a":0,"k":[0.38,0.65,0.98,1]},"o":{"a":0,"k":100},"r":1}],"ip":0,"op":60,"st":0,"bm":0},{"ddd":0,"ind":2,"ty":4,"nm":"B2","sr":1,"ks":{"o":{"a":0,"k":100},"r":{"a":0,"k":0},"p":{"a":0,"k":[24,40,0]},"a":{"a":0,"k":[0,14,0]},"s":{"a":1,"k":[{"i":{"x":[0.42],"y":[1]},"o":{"x":[0.58],"y":[0]},"t":0,"s":[100,95,100]},{"i":{"x":[0.42],"y":[1]},"o":{"x":[0.58],"y":[0]},"t":20,"s":[100,40,100]},{"i":{"x":[0.42],"y":[1]},"o":{"x":[0.58],"y":[0]},"t":40,"s":[100,100,100]},{"t":60,"s":[100,95,100]}]}},"ao":0,"shapes":[{"ty":"rc","d":1,"s":{"a":0,"k":[6,28]},"p":{"a":0,"k":[0,0]},"r":{"a":0,"k":3}},{"ty":"fl","c":{"a":0,"k":[0.15,0.39,0.92,1]},"o":{"a":0,"k":100},"r":1}],"ip":0,"op":60,"st":0,"bm":0},{"ddd":0,"ind":3,"ty":4,"nm":"B3","sr":1,"ks":{"o":{"a":0,"k":100},"r":{"a":0,"k":0},"p":{"a":0,"k":[36,40,0]},"a":{"a":0,"k":[0,14,0]},"s":{"a":1,"k":[{"i":{"x":[0.42],"y":[1]},"o":{"x":[0.58],"y":[0]},"t":0,"s":[100,55,100]},{"i":{"x":[0.42],"y":[1]},"o":{"x":[0.58],"y":[0]},"t":20,"s":[100,100,100]},{"i":{"x":[0.42],"y":[1]},"o":{"x":[0.58],"y":[0]},"t":40,"s":[100,35,100]},{"t":60,"s":[100,55,100]}]}},"ao":0,"shapes":[{"ty":"rc","d":1,"s":{"a":0,"k":[6,28]},"p":{"a":0,"k":[0,0]},"r":{"a":0,"k":3}},{"ty":"fl","c":{"a":0,"k":[0.11,0.61,0.56,1]},"o":{"a":0,"k":100},"r":1}],"ip":0,"op":60,"st":0,"bm":0}]}"""

@Composable
fun SwaraDesktopEqualizerLottie(isPlaying: Boolean, modifier: Modifier = Modifier) {
    val composition by rememberLottieComposition {
        LottieCompositionSpec.JsonString(DESKTOP_EQ_LOTTIE_JSON)
    }
    val progress by animateLottieCompositionAsState(
        composition = composition,
        isPlaying = isPlaying,
        iterations = Compottie.IterateForever
    )
    Image(
        painter = rememberLottiePainter(composition = composition, progress = { progress }),
        contentDescription = null,
        modifier = modifier
    )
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
    onBlockTrack: (DesktopTrack) -> Unit = {},
    onBlockArtist: (String) -> Unit = {},
    onPlayNext: (DesktopTrack) -> Unit = {},
    onAddToQueue: (DesktopTrack) -> Unit = {},
    onStartRadio: (DesktopTrack) -> Unit = {},
    onViewArtist: (String) -> Unit = {},
    onCopyLink: (DesktopTrack) -> Unit = {},
    compactDensity: Boolean = false,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(if (compactDensity) 2.dp else 4.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
            val isCurrent = currentTrack?.id == track.id
            val isLiked = likedTracks.any { it.id == track.id }
            val isDownloaded = downloadedIds.contains(track.id)
            val bmp = rememberArtwork(track.artworkUrl, track.id)

            ContextMenuArea(
                items = {
                    listOf(
                        ContextMenuItem("Play Now") { onPlay(tracks, idx) },
                        ContextMenuItem("Play Next") { onPlayNext(track) },
                        ContextMenuItem("Add to Queue") { onAddToQueue(track) },
                        ContextMenuItem("Start Radio") { onStartRadio(track) },
                        ContextMenuItem("View Artist (${track.artist})") { onViewArtist(track.artist) },
                        ContextMenuItem("Save to Playlist") { onSaveToPlaylist(track) },
                        ContextMenuItem(if (isLiked) "Remove from Liked" else "Add to Liked") { onToggleLike(track) },
                        ContextMenuItem("Copy Song Link") { onCopyLink(track) },
                        ContextMenuItem("Block Song") { onBlockTrack(track) },
                        ContextMenuItem("Block Artist (${track.artist})") { onBlockArtist(track.artist) },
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
                        .padding(horizontal = 12.dp, vertical = if (compactDensity) 4.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                Box(modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)).background(cardColor), contentAlignment = Alignment.Center) {
                    if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    if (isCurrent) {
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                            if (isPlaying) SwaraDesktopEqualizerLottie(isPlaying = true, modifier = Modifier.size(22.dp))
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
