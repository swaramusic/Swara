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
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toComposeImageBitmap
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
                                        CenteredText(currentTrack.title, inkColor, 13.sp, FontWeight.Bold)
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
    lyricsTextSize: Int = 28,
    lyricsLineSpacing: Float = 1.3f,
    lyricsOffsetMs: Int = 0,
    autoScrollLyrics: Boolean = true,
    tapLyricsToSeek: Boolean = true,
    blurInactiveLines: Boolean = false,
    lyricsProgressiveBlur: Boolean = false,
    lyricsAlignment: String = "center",
    lyricsActiveAlignment: String = "center",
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
                val effectivePos = (posMs + lyricsOffsetMs).coerceAtLeast(0L)
                val activeIdx = lyrics.indexOfLast { it.timeMs in 1..effectivePos }
                val listState = androidx.compose.foundation.lazy.rememberLazyListState()
                LaunchedEffect(activeIdx, autoScrollLyrics) {
                    if (autoScrollLyrics && activeIdx >= 0) {
                        runCatching { listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) }
                    }
                }
                val activeSp = lyricsTextSize.sp
                val inactiveSp = (lyricsTextSize * 0.8f).coerceAtLeast(16f).sp
                val lineHeightSp = (lyricsTextSize * lyricsLineSpacing).sp
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy((14 * lyricsLineSpacing).dp),
                    contentPadding = PaddingValues(vertical = 24.dp)
                ) {
                    itemsIndexed(lyrics) { i, line ->
                        val active = i == activeIdx
                        val dist = if (activeIdx >= 0) kotlin.math.abs(i - activeIdx) else 1
                        val lineAlpha = when {
                            active -> 1f
                            lyricsProgressiveBlur -> (0.72f - dist * 0.14f).coerceIn(0.16f, 0.72f)
                            blurInactiveLines -> 0.26f
                            else -> 0.52f
                        }
                        val alignKey = if (active) lyricsActiveAlignment else lyricsAlignment
                        val colAlign = when (alignKey) {
                            "start" -> Alignment.Start
                            "end" -> Alignment.End
                            else -> Alignment.CenterHorizontally
                        }
                        val textAlign = when (alignKey) {
                            "start" -> androidx.compose.ui.text.style.TextAlign.Start
                            "end" -> androidx.compose.ui.text.style.TextAlign.End
                            else -> androidx.compose.ui.text.style.TextAlign.Center
                        }
                        val rom = remember(line.text, romanizeLyrics) {
                            if (romanizeLyrics) SwaraLyricsParser.romanizeText(line.text) else ""
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .pointerHoverIcon(if (tapLyricsToSeek) PointerIcon.Hand else PointerIcon.Default)
                                .clickable(enabled = tapLyricsToSeek && line.timeMs > 0L) { onSeekMs(line.timeMs) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = colAlign,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                line.text,
                                color = Color.White.copy(alpha = lineAlpha),
                                fontSize = if (active) activeSp else inactiveSp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = lineHeightSp,
                                textAlign = textAlign,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (rom.isNotEmpty()) {
                                Text(
                                    rom,
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 15.sp,
                                    textAlign = textAlign,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (line.translated.isNotBlank()) {
                                Text(
                                    line.translated,
                                    color = Color(0xFF93C5FD).copy(alpha = 0.85f),
                                    fontSize = 14.sp,
                                    textAlign = textAlign,
                                    modifier = Modifier.fillMaxWidth()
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
    artistImages: Map<String, String> = emptyMap(),
    dailyPlayCounts: Map<String, Int> = emptyMap(),
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onPlay: (List<DesktopTrack>, Int) -> Unit,
    onOpenArtist: (String) -> Unit = {},
) {
    var rangeTab by remember { mutableStateOf(1) } // 0 = 7 days, 1 = 30 days, 2 = All
    var showRecapOverlay by remember { mutableStateOf(false) }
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
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable { showRecapOverlay = true }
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
                    val today = java.time.LocalDate.now()
                    val last14 = (13 downTo 0).map { offset ->
                        dailyPlayCounts[today.minusDays(offset.toLong()).toString()] ?: 0
                    }
                    val maxBar = (last14.maxOrNull() ?: 1).coerceAtLeast(1)
                    last14.forEachIndexed { idx, cnt ->
                        val barFrac = if (cnt > 0) (cnt.toFloat() / maxBar.toFloat()).coerceIn(0.14f, 1f) else 0.08f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(barFrac)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(if (cnt > 0 || idx == 13) primaryColor else inkColor.copy(alpha = 0.2f))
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
                val artistPhotoUrl = artistImages[artist].orEmpty()
                val bmp = if (artistPhotoUrl.isNotBlank()) rememberArtwork(artistPhotoUrl, "artist_$artist") else null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onOpenArtist(artist) }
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

    if (showRecapOverlay) {
        DesktopRecapFullScreenOverlay(
            totalMinutes = (totalSeconds / 60L).toInt().coerceAtLeast(1),
            recentTracks = recentTracks,
            topSongs = topSongs,
            topArtists = topArtists.map { it.key to it.value },
            artistImages = artistImages,
            primaryColor = primaryColor,
            cardColor = cardColor,
            inkColor = inkColor,
            onClose = { showRecapOverlay = false }
        )
    }
}

@Composable
private fun DesktopRecapFullScreenOverlay(
    totalMinutes: Int,
    recentTracks: List<DesktopTrack>,
    topSongs: List<Pair<DesktopTrack, Int>>,
    topArtists: List<Pair<String, Int>>,
    artistImages: Map<String, String>,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onClose: () -> Unit,
) {
    var slide by remember { mutableStateOf(0) }
    val totalSlides = 6
    val rankedSongs = if (topSongs.isNotEmpty()) topSongs else recentTracks.map { it to 1 }
    val bgTop = primaryColor.copy(alpha = when (slide) { 0 -> 0.85f; 1 -> 0.72f; 2 -> 0.62f; 3 -> 0.80f; 4 -> 0.56f; else -> 0.85f })

    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Box(
            modifier = Modifier
                .width(520.dp)
                .height(640.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(bgTop, Color(0xFF0A0E17))))
                .padding(24.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(totalSlides) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(if (idx <= slide) Color.White else Color.White.copy(alpha = 0.25f))
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { slide = idx }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("Your 2026 Swara Recap", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))) {
                        Icon(Icons.Rounded.Close, "Close", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    when (slide) {
                        0 -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("You listened for", color = Color.White.copy(alpha = 0.8f), fontSize = 18.sp)
                            Text("$totalMinutes", color = Color.White, fontSize = 68.sp, fontWeight = FontWeight.ExtraBold)
                            Text("minutes of music", color = Color(0xFFF7B538), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        }
                        1 -> {
                            val top = rankedSongs.firstOrNull()
                            val bmp = top?.first?.let { rememberArtwork(it.artworkUrl, it.id) }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text("Your #1 top song", color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp)
                                Box(Modifier.size(190.dp).clip(RoundedCornerShape(18.dp)).background(cardColor), contentAlignment = Alignment.Center) {
                                    if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    else Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(56.dp))
                                }
                                Text(top?.first?.title ?: "No plays yet", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${top?.first?.artist ?: ""} • ${top?.second ?: 0} plays", color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp)
                            }
                        }
                        2 -> {
                            val topArt = topArtists.firstOrNull()
                            val artUrl = topArt?.first?.let { artistImages[it] }.orEmpty()
                            val bmp = if (artUrl.isNotBlank()) rememberArtwork(artUrl, "artist_${topArt?.first}") else null
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text("Your #1 top artist", color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp)
                                Box(Modifier.size(180.dp).clip(CircleShape).background(cardColor), contentAlignment = Alignment.Center) {
                                    if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    else Icon(Icons.Rounded.Person, null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(64.dp))
                                }
                                Text(topArt?.first ?: "No plays yet", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Text("${topArt?.second ?: 0} plays", color = Color(0xFFF7B538), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        3 -> Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Your Top 5 Songs", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            rankedSongs.take(5).forEachIndexed { i, (tr, cnt) ->
                                val bmp = rememberArtwork(tr.artworkUrl, tr.id)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text("${i + 1}", color = Color(0xFFF7B538), fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.width(20.dp))
                                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(cardColor)) {
                                        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(tr.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(tr.artist, color = Color.White.copy(alpha = 0.68f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text("${cnt}x", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
                                }
                            }
                        }
                        4 -> Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Your Top 5 Artists", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            topArtists.take(5).forEachIndexed { i, (name, cnt) ->
                                val artUrl = artistImages[name].orEmpty()
                                val bmp = if (artUrl.isNotBlank()) rememberArtwork(artUrl, "artist_$name") else null
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text("${i + 1}", color = Color(0xFFF7B538), fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.width(20.dp))
                                    Box(Modifier.size(44.dp).clip(CircleShape).background(cardColor), contentAlignment = Alignment.Center) {
                                        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        else Icon(Icons.Rounded.Person, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                                    }
                                    Text(name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text("$cnt plays", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
                                }
                            }
                        }
                        else -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("That's your 2026 Recap", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                            Text("$totalMinutes minutes • ${rankedSongs.size} top songs • ${topArtists.size} top artists", color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp)
                            rankedSongs.firstOrNull()?.let { (tr, _) ->
                                Text("#1 Song: ${tr.title} — ${tr.artist}", color = Color(0xFFF7B538), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                            topArtists.firstOrNull()?.let { (art, _) ->
                                Text("#1 Artist: $art", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SwaraOutlinedButton("Previous", Color.White, onClick = { if (slide > 0) slide-- })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (slide == totalSlides - 1) {
                            SwaraOutlinedButton("Export PNG", Color.White, onClick = {
                                exportDesktopRecapPng(totalMinutes, rankedSongs.firstOrNull(), topArtists)
                            })
                        }
                        SwaraButton(if (slide < totalSlides - 1) "Next" else "Done", primaryColor, onClick = {
                            if (slide < totalSlides - 1) slide++ else onClose()
                        })
                    }
                }
            }
        }
    }
}

private fun exportDesktopRecapPng(
    totalMinutes: Int,
    topSong: Pair<DesktopTrack, Int>?,
    topArtists: List<Pair<String, Int>>,
) {
    runCatching {
        val w = 1080
        val h = 1920
        val img = java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON)
        g.paint = java.awt.GradientPaint(0f, 0f, java.awt.Color(15, 23, 42), 0f, h.toFloat(), java.awt.Color(29, 78, 216))
        g.fillRect(0, 0, w, h)
        g.color = java.awt.Color(247, 181, 56)
        g.font = java.awt.Font("SansSerif", java.awt.Font.BOLD, 34)
        g.drawString("SWARA RECAP", 88, 190)
        g.color = java.awt.Color.WHITE
        g.font = java.awt.Font("Serif", java.awt.Font.BOLD, 78)
        g.drawString("Your Recap 2026", 88, 305)
        g.font = java.awt.Font("SansSerif", java.awt.Font.BOLD, 120)
        g.drawString("$totalMinutes min", 88, 520)
        topSong?.let { (tr, cnt) ->
            g.font = java.awt.Font("SansSerif", java.awt.Font.BOLD, 38)
            g.drawString("#1 Song: ${tr.title.take(30)}", 88, 760)
            g.color = java.awt.Color(203, 213, 225)
            g.font = java.awt.Font("SansSerif", java.awt.Font.PLAIN, 30)
            g.drawString("${tr.artist} • $cnt plays", 88, 820)
        }
        g.color = java.awt.Color.WHITE
        g.font = java.awt.Font("SansSerif", java.awt.Font.BOLD, 42)
        g.drawString("Top Artists", 88, 980)
        topArtists.take(5).forEachIndexed { idx, (art, cnt) ->
            g.font = java.awt.Font("SansSerif", java.awt.Font.PLAIN, 34)
            g.drawString("${idx + 1}. $art ($cnt plays)", 88, 1060 + idx * 70)
        }
        g.dispose()
        val fd = java.awt.FileDialog(null as java.awt.Frame?, "Save Swara Recap PNG", java.awt.FileDialog.SAVE).apply {
            file = "swara_recap_2026.png"
            isVisible = true
        }
        val dir = fd.directory ?: return@runCatching
        val name = fd.file ?: "swara_recap_2026.png"
        javax.imageio.ImageIO.write(img, "png", java.io.File(dir, name))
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
    onAddToQueue: (List<DesktopTrack>) -> Unit = {},
    onDownloadAll: (List<DesktopTrack>) -> Unit = {},
    onEditCover: (String) -> Unit = {},
    onResetCover: (String) -> Unit = {},
    onRenamePlaylist: (String, String) -> Unit = { _, _ -> },
    onSortPlaylist: (String, String) -> Unit = { _, _ -> },
    onRemoveTrack: (String, String) -> Unit = { _, _ -> },
    onMoveTrack: (String, Int, Int) -> Unit = { _, _, _ -> },
    onExportM3u: (DesktopPlaylist) -> Unit = {},
    onDeletePlaylist: (String) -> Unit,
) {
    if (playlist == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CenteredText("Select a playlist from the sidebar.", inkColor.copy(alpha = 0.65f), 14.sp)
        }
        return
    }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(playlist.id, playlist.name) { mutableStateOf(playlist.name) }
    var sortIndex by remember { mutableStateOf(0) }
    val customCoverBmp = remember(playlist.customCoverPath) {
        if (playlist.customCoverPath.isBlank()) null
        else runCatching {
            val f = java.io.File(playlist.customCoverPath)
            if (f.exists()) org.jetbrains.skia.Image.makeFromEncoded(f.readBytes()).toComposeImageBitmap() else null
        }.getOrNull()
    }
    val coverTrack = playlist.tracks.firstOrNull()
    val coverBmp = customCoverBmp ?: rememberArtwork(coverTrack?.artworkUrl.orEmpty(), coverTrack?.id.orEmpty())
    val artAccent = remember(coverTrack?.id, coverBmp) { extractArtworkAccent(coverBmp) ?: primaryColor }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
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
                    modifier = Modifier
                        .size(168.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardColor)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onEditCover(playlist.id) },
                    contentAlignment = Alignment.Center
                ) {
                    if (coverBmp != null) {
                        Image(coverBmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null, tint = inkColor.copy(alpha = 0.45f), modifier = Modifier.size(54.dp))
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xAA000000))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Edit, null, tint = Color.White, modifier = Modifier.size(12.dp))
                            CenteredText("Cover", Color.White, 10.sp, FontWeight.SemiBold)
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CenteredText("My Playlist", inkColor.copy(alpha = 0.75f), 12.sp, FontWeight.SemiBold)
                    Text(playlist.name, color = inkColor, fontSize = 34.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                    CenteredText("${playlist.tracks.size} songs", inkColor.copy(alpha = 0.72f), 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (playlist.tracks.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor)
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable { onPlay(playlist.tracks, 0) }
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    CenteredText("Play", Color.White, 13.sp, FontWeight.Bold)
                                }
                            }
                            SwaraOutlinedButton("Shuffle", inkColor, { onPlay(playlist.tracks.shuffled(), 0) }, Icons.Rounded.Shuffle)
                            SwaraOutlinedButton("Queue", inkColor, { onAddToQueue(playlist.tracks) }, Icons.AutoMirrored.Rounded.QueueMusic)
                            SwaraOutlinedButton("Download", inkColor, { onDownloadAll(playlist.tracks) }, Icons.Rounded.Download)
                            SwaraOutlinedButton("Export .m3u", inkColor, { onExportM3u(playlist) }, Icons.Rounded.IosShare)
                        }
                        SwaraOutlinedButton("Edit Cover", inkColor, { onEditCover(playlist.id) }, Icons.Rounded.Image)
                        if (playlist.customCoverPath.isNotBlank()) {
                            SwaraOutlinedButton("Reset Cover", inkColor, { onResetCover(playlist.id) })
                        }
                        IconButton(onClick = { showRenameDialog = true }, modifier = Modifier.size(34.dp).pointerHoverIcon(PointerIcon.Hand)) {
                            Icon(Icons.Rounded.Edit, "Rename Playlist", tint = inkColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                        }
                        if (playlist.tracks.size > 1) {
                            IconButton(
                                onClick = {
                                    sortIndex = (sortIndex + 1) % 2
                                    onSortPlaylist(playlist.id, if (sortIndex == 0) "title" else "artist")
                                },
                                modifier = Modifier.size(34.dp).pointerHoverIcon(PointerIcon.Hand)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, "Sort Tracks", tint = inkColor.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                            }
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
                    CenteredText("${idx + 1}", if (isCur) inkColor else inkColor.copy(alpha = 0.65f), 13.sp, modifier = Modifier.width(34.dp))
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(6.dp)).background(cardColor), contentAlignment = Alignment.Center) {
                            if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            if (isCur && isPlaying) AnimatedEqualizerBars(primaryColor)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            CenteredText(tr.title, inkColor, 13.sp, FontWeight.SemiBold)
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
                    if (sortIndex == 0) {
                        IconButton(onClick = { if (idx > 0) onMoveTrack(playlist.id, idx, idx - 1) }, enabled = idx > 0, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.KeyboardArrowUp, "Move up", tint = inkColor.copy(alpha = if (idx > 0) 0.7f else 0.25f), modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { if (idx < playlist.tracks.lastIndex) onMoveTrack(playlist.id, idx, idx + 1) }, enabled = idx < playlist.tracks.lastIndex, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.KeyboardArrowDown, "Move down", tint = inkColor.copy(alpha = if (idx < playlist.tracks.lastIndex) 0.7f else 0.25f), modifier = Modifier.size(16.dp))
                        }
                    }
                    IconButton(onClick = { onRemoveTrack(playlist.id, tr.id) }, modifier = Modifier.size(32.dp).pointerHoverIcon(PointerIcon.Hand)) {
                        Icon(
                            Icons.Rounded.Close,
                            "Remove from playlist",
                            tint = inkColor.copy(alpha = 0.55f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = cardColor,
            title = { Text("Rename Playlist", color = inkColor, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    placeholder = { Text("Playlist name") }
                )
            },
            confirmButton = {
                SwaraButton("Save", primaryColor, onClick = {
                    onRenamePlaylist(playlist.id, renameText)
                    showRenameDialog = false
                })
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel", color = inkColor) }
            }
        )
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
fun SwaraColorWheelPicker(
    selectedColor: Color,
    inkColor: Color,
    onColorSelected: (Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hueColors = remember {
        listOf(
            Color.Red,
            Color.Yellow,
            Color.Green,
            Color.Cyan,
            Color.Blue,
            Color.Magenta,
            Color.Red
        )
    }
    var knobFrac by remember { mutableStateOf(Offset(0.5f, 0.5f)) }

    fun pickAt(pos: Offset, width: Float, height: Float) {
        val cx = width * 0.5f
        val cy = height * 0.5f
        val radius = (minOf(width, height) * 0.5f).coerceAtLeast(1f)
        val dx = pos.x - cx
        val dy = pos.y - cy
        val dist = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtMost(radius)
        val sat = (dist / radius).coerceIn(0f, 1f)
        var angleDeg = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
        if (angleDeg < 0f) angleDeg += 360f
        val awtColor = java.awt.Color.getHSBColor(angleDeg / 360f, sat, 0.96f)
        knobFrac = Offset(
            (cx + kotlin.math.cos(Math.toRadians(angleDeg.toDouble())).toFloat() * dist) / width,
            (cy + kotlin.math.sin(Math.toRadians(angleDeg.toDouble())).toFloat() * dist) / height
        )
        onColorSelected(Color(awtColor.red, awtColor.green, awtColor.blue))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(132.dp)
                .clip(CircleShape)
                .pointerHoverIcon(PointerIcon.Hand)
                .pointerInput(Unit) {
                    detectTapGestures { offset -> pickAt(offset, size.width.toFloat(), size.height.toFloat()) }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        pickAt(change.position, size.width.toFloat(), size.height.toFloat())
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(brush = Brush.sweepGradient(hueColors))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color.White.copy(alpha = 0f)),
                        center = center,
                        radius = size.minDimension * 0.5f
                    )
                )
                val kx = knobFrac.x * size.width
                val ky = knobFrac.y * size.height
                drawCircle(color = Color.White, radius = 7.dp.toPx(), center = Offset(kx, ky), style = Stroke(width = 2.5.dp.toPx()))
                drawCircle(color = selectedColor, radius = 5.dp.toPx(), center = Offset(kx, ky))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(selectedColor).border(1.dp, inkColor.copy(alpha = 0.25f), CircleShape))
                Text("Custom Color", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Text("Drag or tap anywhere on the color wheel to customize your accent.", color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp)
        }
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
