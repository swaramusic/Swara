package com.swara.desktop

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swara.core.lyrics.SwaraLyricsParser
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Slim custom seekbar (3dp track) with an animated flowing sine-wave on the active progress when playing.
 */
@Composable
fun SwaraWavySeekbar(
    progress: Float,
    isPlaying: Boolean,
    activeColor: Color,
    trackColor: Color,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition()
    val wavePhase by if (isPlaying) {
        inf.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(1200, easing = LinearEasing)))
    } else {
        remember { mutableStateOf(0f) }
    }
    val waveAmp by animateFloatAsState(if (isPlaying) 2.6f else 0f, tween(250))

    Canvas(
        modifier = modifier
            .height(20.dp)
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            }
    ) {
        val w = size.width
        val midY = size.height * 0.5f
        val clamped = progress.coerceIn(0f, 1f)
        val activeX = w * clamped

        // Inactive straight thin track
        drawLine(
            color = trackColor,
            start = Offset(activeX, midY),
            end = Offset(w, midY),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Active wavy line when playing, straight thin line when paused
        if (activeX > 1f) {
            if (waveAmp > 0.1f) {
                val path = Path()
                val steps = (activeX / 4f).toInt().coerceIn(8, 120)
                val ampPx = waveAmp.dp.toPx()
                for (i in 0..steps) {
                    val x = (i.toFloat() / steps) * activeX
                    val y = midY + sin((x / 10.dp.toPx()) + wavePhase) * ampPx
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color = activeColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            } else {
                drawLine(
                    color = activeColor,
                    start = Offset(0f, midY),
                    end = Offset(activeX, midY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Crisp small thumb dot
        drawCircle(color = activeColor, radius = 5.dp.toPx(), center = Offset(activeX, midY))
    }
}

/**
 * Sleek 3.5dp thin slider for Volume control.
 */
@Composable
fun SwaraThinSlider(
    value: Float,
    activeColor: Color,
    trackColor: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    Canvas(
        modifier = modifier
            .height(18.dp)
            .hoverable(hoverSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onValueChange((offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    onValueChange((change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f))
                }
            }
    ) {
        val w = size.width
        val midY = size.height * 0.5f
        val activeX = w * value.coerceIn(0f, 1f)
        drawLine(trackColor, Offset(0f, midY), Offset(w, midY), strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
        if (activeX > 1f) {
            drawLine(activeColor, Offset(0f, midY), Offset(activeX, midY), strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
        }
        if (hovered) {
            drawCircle(activeColor, radius = 4.5.dp.toPx(), center = Offset(activeX, midY))
        }
    }
}

/**
 * Lenis-style smooth inertial wheel scrolling for LazyColumn/LazyRow in Compose Desktop.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun Modifier.lenisSmoothScroll(state: LazyListState, horizontal: Boolean = false): Modifier {
    val scope = rememberCoroutineScope()
    return this.onPointerEvent(PointerEventType.Scroll) { ev ->
        val delta = ev.changes.firstOrNull()?.scrollDelta ?: Offset.Zero
        val raw = if (horizontal) (if (delta.x != 0f) delta.x else delta.y) else delta.y
        if (raw != 0f) {
            ev.changes.forEach { it.consume() }
            scope.launch {
                state.animateScrollBy(
                    value = raw * 72f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }
    }
}

/**
 * GSAP/Motion-style staggered spring entrance for cards and shelves.
 */
@Composable
fun Modifier.motionStaggerEntrance(index: Int): Modifier {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay((index.coerceAtMost(8) * 28L))
        shown = true
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(260, easing = FastOutSlowInEasing))
    val offsetY by animateFloatAsState(if (shown) 0f else 14f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
    return this.graphicsLayer {
        this.alpha = alpha
        this.translationY = offsetY
    }
}

/**
 * Extracts a vibrant Material 3 Expressive accent color from the playing album artwork.
 */
fun extractArtworkAccent(bmp: ImageBitmap?): Color? {
    if (bmp == null) return null
    return runCatching {
        val map = bmp.toPixelMap()
        val stepX = (map.width / 12).coerceAtLeast(1)
        val stepY = (map.height / 12).coerceAtLeast(1)
        var bestScore = -1f
        var bestColor: Color? = null
        var y = 0
        while (y < map.height) {
            var x = 0
            while (x < map.width) {
                val c = map[x, y]
                val maxC = maxOf(c.red, c.green, c.blue)
                val minC = minOf(c.red, c.green, c.blue)
                val sat = if (maxC > 0.05f) (maxC - minC) / maxC else 0f
                val lum = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue
                val score = sat * 2f + (if (lum in 0.2f..0.78f) 1f else 0.2f)
                if (score > bestScore && sat > 0.22f) {
                    bestScore = score
                    bestColor = c
                }
                x += stepX
            }
            y += stepY
        }
        bestColor
    }.getOrNull()
}

/**
 * Native Skia Canvas harmonic waveform + particle visualizer driven by playback state & EQ bands.
 */
@Composable
fun SwaraVisualizerCanvas(
    isPlaying: Boolean,
    primaryColor: Color,
    eqBands: List<Float>,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition()
    val phase by if (isPlaying) {
        inf.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(2600, easing = LinearEasing)))
    } else {
        remember { mutableStateOf(0f) }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val midY = h * 0.5f
        val energy = if (isPlaying) {
            val boost = eqBands.map { (it + 12f) / 24f }.average().toFloat().coerceIn(0.3f, 1f)
            boost
        } else {
            0.12f
        }

        for (layer in 0..2) {
            val path = Path()
            val amp = h * (0.28f - layer * 0.06f) * energy
            val freq = 2.2f + layer * 1.1f
            val shift = phase + layer * 1.4f
            val steps = 48
            for (i in 0..steps) {
                val frac = i.toFloat() / steps
                val x = frac * w
                val envelope = sin(frac * PI).toFloat()
                val y = midY + sin(frac * freq * PI.toFloat() * 2f + shift) * amp * envelope
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, primaryColor.copy(alpha = 0.7f - layer * 0.2f), Color.Transparent)
                ),
                style = Stroke(width = (2.6f - layer * 0.6f).dp.toPx(), cap = StrokeCap.Round)
            )
        }

        if (isPlaying) {
            for (p in 0 until 10) {
                val t = (phase + p * 0.63f) % (2f * PI).toFloat()
                val px = ((p + 0.5f) / 10f) * w + cos(t) * 10f
                val py = midY + sin(t * 1.5f + p) * (h * 0.34f)
                drawCircle(primaryColor.copy(alpha = 0.45f), radius = 2.4f.dp.toPx(), center = Offset(px, py))
            }
        }
    }
}

/**
 * Right contextual panel (3rd pane) with Queue & Recently played underline tabs matching reference.
 */
@Composable
fun SwaraRightContextPanel(
    queue: List<DesktopTrack>,
    currentIndex: Int,
    recentTracks: List<DesktopTrack>,
    primaryColor: Color,
    chromeColor: Color,
    cardColor: Color,
    inkColor: Color,
    onClose: () -> Unit,
    onPlayQueueIdx: (Int) -> Unit,
    onPlayRecent: (List<DesktopTrack>, Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
) {
    var tab by remember { mutableStateOf(0) } // 0 = Queue, 1 = Recently played
    val currentTrack = queue.getOrNull(currentIndex)

    Column(
        modifier = Modifier
            .width(310.dp)
            .fillMaxHeight()
            .background(chromeColor)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                listOf(0 to "Queue", 1 to "Recently played").forEach { (idx, label) ->
                    val selected = tab == idx
                    Column(
                        modifier = Modifier
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { tab = idx },
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CenteredText(
                            label,
                            if (selected) inkColor else inkColor.copy(alpha = 0.65f),
                            13.sp,
                            if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                        Box(
                            Modifier
                                .width(32.dp)
                                .height(2.5.dp)
                                .background(if (selected) primaryColor else Color.Transparent)
                        )
                    }
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp).pointerHoverIcon(PointerIcon.Hand)) {
                Icon(Icons.Rounded.Close, "Close panel", tint = inkColor, modifier = Modifier.size(18.dp))
            }
        }

        if (tab == 0) {
            if (queue.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CenteredText("Queue is empty. Play a song to populate Queue.", inkColor.copy(alpha = 0.65f), 12.sp, maxLines = 2)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (currentTrack != null) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CenteredText("Now playing", inkColor, 13.sp, FontWeight.Bold)
                                val bmp = rememberArtwork(currentTrack.artworkUrl, currentTrack.id)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)).background(cardColor)) {
                                        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        CenteredText(currentTrack.title, primaryColor, 13.sp, FontWeight.Bold)
                                        CenteredText(currentTrack.artist, inkColor.copy(alpha = 0.65f), 11.sp)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                CenteredText("Next in queue", inkColor, 13.sp, FontWeight.Bold)
                            }
                        }
                    }
                    itemsIndexed(queue) { idx, item ->
                        if (idx == currentIndex) return@itemsIndexed
                        val bmp = rememberArtwork(item.artworkUrl, item.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { onPlayQueueIdx(idx) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(6.dp)).background(cardColor)) {
                                if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                CenteredText(item.title, inkColor, 13.sp, FontWeight.Medium)
                                CenteredText(item.artist, inkColor.copy(alpha = 0.65f), 11.sp)
                            }
                            if (idx > 0) {
                                IconButton(onClick = { onMoveQueueItem(idx, idx - 1) }, modifier = Modifier.size(22.dp)) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, "Move Up", tint = inkColor.copy(alpha = 0.65f), modifier = Modifier.size(15.dp))
                                }
                            }
                            IconButton(onClick = { onRemoveQueueItem(idx) }, modifier = Modifier.size(22.dp)) {
                                Icon(Icons.Rounded.Close, "Remove", tint = inkColor.copy(alpha = 0.65f), modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        } else {
            if (recentTracks.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CenteredText("No recently played tracks yet.", inkColor.copy(alpha = 0.65f), 12.sp)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(recentTracks) { idx, tr ->
                        val bmp = rememberArtwork(tr.artworkUrl, tr.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { onPlayRecent(recentTracks, idx) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(6.dp)).background(cardColor)) {
                                if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                CenteredText(tr.title, inkColor, 13.sp, FontWeight.Medium)
                                CenteredText(tr.artist, inkColor.copy(alpha = 0.65f), 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-area colored Live Synced Lyrics view triggered by clicking the Mic icon in the Player Bar.
 */
@Composable
fun SwaraFullLyricsView(
    track: DesktopTrack,
    lyrics: List<DesktopLyricLine>,
    posMs: Long,
    romanizeLyrics: Boolean,
    primaryColor: Color,
    onClose: () -> Unit,
    onSeekMs: (Long) -> Unit,
) {
    val bmp = rememberArtwork(track.artworkUrl, track.id)
    val artAccent = remember(track.id, bmp) { extractArtworkAccent(bmp) ?: primaryColor }
    val bgTop = remember(artAccent) {
        Color(
            red = (artAccent.red * 0.45f).coerceIn(0.06f, 0.35f),
            green = (artAccent.green * 0.45f).coerceIn(0.06f, 0.35f),
            blue = (artAccent.blue * 0.55f).coerceIn(0.12f, 0.48f),
            alpha = 1f
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, Color(0xFF0A0F1A))))
            .padding(horizontal = 48.dp, vertical = 24.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.3f))) {
                        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Column {
                        CenteredText(track.title, Color.White, 15.sp, FontWeight.Bold)
                        CenteredText(track.artist, Color.White.copy(alpha = 0.72f), 12.sp)
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(34.dp).pointerHoverIcon(PointerIcon.Hand)) {
                    Icon(Icons.Rounded.Close, "Close Lyrics", tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }

            if (lyrics.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CenteredText("No synced lyrics available for this track.", Color.White.copy(alpha = 0.72f), 18.sp, FontWeight.SemiBold)
                }
            } else {
                val activeIdx = lyrics.indexOfLast { it.timeMs in 1..posMs }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(vertical = 24.dp)
                ) {
                    itemsIndexed(lyrics) { i, line ->
                        val active = i == activeIdx
                        val rom = remember(line.text, romanizeLyrics) {
                            if (romanizeLyrics) SwaraLyricsParser.romanizeText(line.text) else ""
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { if (line.timeMs > 0L) onSeekMs(line.timeMs) }
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                line.text,
                                color = if (active) Color.White else Color.White.copy(alpha = 0.48f),
                                fontSize = if (active) 30.sp else 24.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = if (active) 38.sp else 32.sp
                            )
                            if (rom.isNotEmpty()) {
                                Text(
                                    rom,
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-width Statistics screen matching the user's reference (Recap, Streak Hero, 4 Cards, 14-day bars, Top Songs, Top Artists).
 */
@Composable
fun SwaraStatsScreenView(
    streakDays: Int,
    totalPlays: Int,
    totalSeconds: Long,
    likedCount: Int,
    recentTracks: List<DesktopTrack>,
    songCounts: Map<String, Int>,
    artistCounts: Map<String, Int>,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onPlay: (List<DesktopTrack>, Int) -> Unit,
) {
    var rangeTab by remember { mutableStateOf(1) } // 0 = 7 days, 1 = 30 days, 2 = All
    val topSongs = remember(songCounts, recentTracks) {
        val byId = recentTracks.associateBy { it.id }
        songCounts.entries
            .sortedByDescending { it.value }
            .mapNotNull { (id, cnt) -> byId[id]?.let { it to cnt } }
            .take(8)
    }
    val topArtists = remember(artistCounts, recentTracks) {
        artistCounts.entries.sortedByDescending { it.value }.take(8)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp)
    ) {
        item {
            Text("Statistics", color = inkColor, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }

        // Recap Banner
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardColor)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(primaryColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = inkColor, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    CenteredText("Your 2026 Swara Recap", inkColor, 15.sp, FontWeight.Bold)
                    CenteredText("Top songs, artists, and listening minutes", inkColor.copy(alpha = 0.65f), 12.sp)
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = inkColor.copy(alpha = 0.65f))
            }
        }

        // Streak Hero Card (Full Width)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardColor)
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.Rounded.LocalFireDepartment, null, tint = if (streakDays > 0) primaryColor else inkColor.copy(alpha = 0.45f), modifier = Modifier.size(54.dp))
                    Column {
                        CenteredText(if (streakDays > 0) "Active" else "Quiet", inkColor.copy(alpha = 0.65f), 11.sp)
                        Text("$streakDays", color = inkColor, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                        CenteredText("day streak", inkColor.copy(alpha = 0.65f), 12.sp)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CenteredText("Play a track daily to grow your listening streak", inkColor.copy(alpha = 0.72f), 12.sp)
                    LinearProgressIndicator(
                        progress = { (streakDays.coerceAtMost(7) / 7f).coerceAtLeast(0.08f) },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                        color = primaryColor,
                        trackColor = inkColor.copy(alpha = 0.14f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(inkColor.copy(alpha = 0.05f))
                            .padding(vertical = 10.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CenteredText("${streakDays.coerceAtLeast(1)}", inkColor, 15.sp, FontWeight.Bold)
                            CenteredText("Longest", inkColor.copy(alpha = 0.65f), 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CenteredText("$totalPlays", inkColor, 15.sp, FontWeight.Bold)
                            CenteredText("Total Plays", inkColor.copy(alpha = 0.65f), 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CenteredText("${songCounts.size}", inkColor, 15.sp, FontWeight.Bold)
                            CenteredText("Unique Songs", inkColor.copy(alpha = 0.65f), 11.sp)
                        }
                    }
                }
            }
        }

        // Range Chips + 4 Full-Width Metric Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "7 days", 1 to "30 days", 2 to "All time").forEach { (idx, label) ->
                        SwaraChip(label, rangeTab == idx, primaryColor, cardColor, inkColor, onClick = { rangeTab = idx })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val h = totalSeconds / 3600L
                    val m = (totalSeconds % 3600L) / 60L
                    val timeStr = if (h > 0) "${h}h ${m}m" else "${m}m"
                    listOf(
                        Triple("Listening Time", timeStr, "total"),
                        Triple("Plays", "$totalPlays", "tracks played"),
                        Triple("Unique Songs", "${songCounts.size}", "songs"),
                        Triple("Liked", "$likedCount", "favorites"),
                    ).forEach { (title, valStr, sub) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(cardColor)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CenteredText(title, inkColor.copy(alpha = 0.68f), 12.sp)
                            Text(valStr, color = inkColor, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                            CenteredText(sub, inkColor.copy(alpha = 0.65f), 11.sp)
                        }
                    }
                }
            }
        }

        // 14-Day Activity Bar Chart (Full Width)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Last 14 days", color = inkColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardColor)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    val baseBars = listOf(0.15f, 0.25f, 0.1f, 0.35f, 0.2f, 0.45f, 0.3f, 0.55f, 0.2f, 0.4f, 0.65f, 0.5f, 0.75f, if (totalPlays > 0) 0.9f else 0.12f)
                    baseBars.forEachIndexed { idx, frac ->
                        val barFrac = if (totalPlays == 0) 0.08f else frac
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(barFrac)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(if (idx == 13) primaryColor else inkColor.copy(alpha = 0.24f))
                        )
                    }
                }
            }
        }

        // Top Songs (Full Width)
        if (topSongs.isNotEmpty()) {
            item { Text("Top Songs", color = inkColor, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            itemsIndexed(topSongs) { idx, (tr, cnt) ->
                val bmp = rememberArtwork(tr.artworkUrl, tr.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onPlay(topSongs.map { it.first }, idx) }
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CenteredText("${idx + 1}", inkColor.copy(alpha = 0.65f), 13.sp, FontWeight.SemiBold, modifier = Modifier.width(24.dp))
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)).background(cardColor)) {
                        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        CenteredText(tr.title, inkColor, 14.sp, FontWeight.SemiBold)
                        CenteredText(tr.artist, inkColor.copy(alpha = 0.65f), 12.sp)
                    }
                    CenteredText("${cnt}x", inkColor.copy(alpha = 0.7f), 12.sp, FontWeight.Medium)
                }
            }
        }

        // Top Artists (Full Width)
        if (topArtists.isNotEmpty()) {
            item { Text("Top Artists", color = inkColor, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            itemsIndexed(topArtists) { idx, (artist, cnt) ->
                val sampleTrack = recentTracks.firstOrNull { it.artist.equals(artist, ignoreCase = true) }
                val bmp = rememberArtwork(sampleTrack?.artworkUrl.orEmpty(), sampleTrack?.id.orEmpty())
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CenteredText("${idx + 1}", inkColor.copy(alpha = 0.65f), 13.sp, FontWeight.SemiBold, modifier = Modifier.width(24.dp))
                    Box(Modifier.size(44.dp).clip(CircleShape).background(cardColor), contentAlignment = Alignment.Center) {
                        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else Icon(Icons.Rounded.Person, null, tint = inkColor.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        CenteredText(artist, inkColor, 14.sp, FontWeight.SemiBold)
                        CenteredText("$cnt plays", inkColor.copy(alpha = 0.65f), 12.sp)
                    }
                    CenteredText("${cnt}x", inkColor.copy(alpha = 0.7f), 12.sp, FontWeight.Medium)
                }
            }
        }
    }
}


/**
 * Playlist detail screen with Hero artwork header, Play/Shuffle/Delete controls, and numbered track table.
 */
@Composable
fun SwaraPlaylistDetailView(
    playlist: DesktopPlaylist?,
    currentTrack: DesktopTrack?,
    isPlaying: Boolean,
    likedTracks: List<DesktopTrack>,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onPlay: (List<DesktopTrack>, Int) -> Unit,
    onToggleLike: (DesktopTrack) -> Unit,
    onDeletePlaylist: (String) -> Unit,
) {
    if (playlist == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CenteredText("Select a playlist from the sidebar.", inkColor.copy(alpha = 0.65f), 14.sp)
        }
        return
    }
    val coverTrack = playlist.tracks.firstOrNull()
    val coverBmp = rememberArtwork(coverTrack?.artworkUrl.orEmpty(), coverTrack?.id.orEmpty())
    val artAccent = remember(coverTrack?.id, coverBmp) { extractArtworkAccent(coverBmp) ?: primaryColor }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
        // Header matching reference
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(artAccent.copy(alpha = 0.28f), Color.Transparent)))
                    .padding(20.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                Box(
                    modifier = Modifier.size(168.dp).clip(RoundedCornerShape(12.dp)).background(cardColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverBmp != null) {
                        Image(coverBmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null, tint = inkColor.copy(alpha = 0.45f), modifier = Modifier.size(54.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CenteredText("My Playlist", inkColor.copy(alpha = 0.75f), 12.sp, FontWeight.SemiBold)
                    Text(playlist.name, color = inkColor, fontSize = 34.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                    CenteredText("${playlist.tracks.size} songs", inkColor.copy(alpha = 0.72f), 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (playlist.tracks.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable { onPlay(playlist.tracks, 0) }
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF0A0E17), modifier = Modifier.size(18.dp))
                                    CenteredText("Play", Color(0xFF0A0E17), 13.sp, FontWeight.Bold)
                                }
                            }
                            SwaraOutlinedButton("Shuffle", inkColor, { onPlay(playlist.tracks.shuffled(), 0) }, Icons.Rounded.Shuffle)
                        }
                        IconButton(onClick = { onDeletePlaylist(playlist.id) }, modifier = Modifier.size(34.dp).pointerHoverIcon(PointerIcon.Hand)) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete Playlist", tint = Color(0xFFF87171), modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        if (playlist.tracks.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CenteredText("Playlist is empty. Right-click any song to add it here.", inkColor.copy(alpha = 0.65f), 13.sp)
                }
            }
        } else {
            // Table Header
            item {
                Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CenteredText("#", inkColor.copy(alpha = 0.65f), 12.sp, modifier = Modifier.width(34.dp))
                        CenteredText("Title", inkColor.copy(alpha = 0.65f), 12.sp, modifier = Modifier.weight(1f))
                        CenteredText("Artist", inkColor.copy(alpha = 0.65f), 12.sp, modifier = Modifier.width(180.dp))
                        Spacer(Modifier.width(42.dp))
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(inkColor.copy(alpha = 0.08f)))
                }
            }
            itemsIndexed(playlist.tracks) { idx, tr ->
                val isCur = currentTrack?.id == tr.id
                val isLiked = likedTracks.any { it.id == tr.id }
                val bmp = rememberArtwork(tr.artworkUrl, tr.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isCur) primaryColor.copy(alpha = 0.16f) else Color.Transparent)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onPlay(playlist.tracks, idx) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CenteredText("${idx + 1}", if (isCur) primaryColor else inkColor.copy(alpha = 0.65f), 13.sp, modifier = Modifier.width(34.dp))
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(6.dp)).background(cardColor), contentAlignment = Alignment.Center) {
                            if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            if (isCur && isPlaying) AnimatedEqualizerBars(primaryColor)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            CenteredText(tr.title, if (isCur) primaryColor else inkColor, 13.sp, FontWeight.SemiBold)
                            CenteredText(tr.artist, inkColor.copy(alpha = 0.65f), 11.sp)
                        }
                    }
                    CenteredText(tr.artist, inkColor.copy(alpha = 0.65f), 12.sp, modifier = Modifier.width(180.dp))
                    IconButton(onClick = { onToggleLike(tr) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            null,
                            tint = if (isLiked) Color(0xFFFF3B6B) else inkColor.copy(alpha = 0.65f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwaraTooltipIconButton(
    tooltipText: String,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp = 28.dp,
    content: @Composable () -> Unit
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip(
                containerColor = Color(0xFF1A1E2E),
                contentColor = Color.White,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(tooltipText, fontSize = 11.sp)
            }
        },
        state = rememberTooltipState()
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(size).pointerHoverIcon(PointerIcon.Hand),
            content = content
        )
    }
}

@Composable
fun SwaraQrCodeBox(data: String, modifier: Modifier = Modifier) {
    val matrix = remember(data) {
        runCatching {
            QRCodeWriter().encode(
                data,
                BarcodeFormat.QR_CODE,
                1,
                1,
                mapOf(EncodeHintType.MARGIN to 1)
            )
        }.getOrNull()
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        if (matrix != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellW = size.width / matrix.width.coerceAtLeast(1)
                val cellH = size.height / matrix.height.coerceAtLeast(1)
                for (y in 0 until matrix.height) {
                    for (x in 0 until matrix.width) {
                        if (matrix.get(x, y)) {
                            drawRect(
                                color = Color(0xFF0A0A0C),
                                topLeft = Offset(x * cellW, y * cellH),
                                size = androidx.compose.ui.geometry.Size(cellW + 0.5f, cellH + 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}
