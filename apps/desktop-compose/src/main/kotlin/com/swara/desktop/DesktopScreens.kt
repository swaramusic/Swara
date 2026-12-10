package com.swara.desktop

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * Vertically centered Text helper that trims Windows font top/bottom leading so text never sits too low.
 */
@Composable
fun CenteredText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.Normal,
    maxLines: Int = 1,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            lineHeight = fontSize,
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both
            )
        ),
        modifier = modifier.offset(y = (-0.5).dp)
    )
}

@Composable
fun SwaraChip(
    label: String,
    selected: Boolean,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(if (selected) primaryColor else cardColor, tween(160))
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, if (selected) Color.Transparent else inkColor.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        CenteredText(
            text = label,
            color = if (selected) Color.White else inkColor,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun SwaraButton(
    label: String,
    primaryColor: Color,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (enabled) primaryColor else primaryColor.copy(alpha = 0.4f))
            .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (icon != null) Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
            CenteredText(label, Color.White, 12.sp, FontWeight.SemiBold)
        }
    }
}

@Composable
fun SwaraOutlinedButton(
    label: String,
    inkColor: Color,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    shape: Shape = RoundedCornerShape(18.dp),
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(shape)
            .border(1.dp, inkColor.copy(alpha = 0.24f), shape)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (icon != null) Icon(icon, null, tint = inkColor, modifier = Modifier.size(15.dp))
            CenteredText(label, inkColor, 12.sp, FontWeight.Medium)
        }
    }
}

private val MOOD_GENRE_ITEMS = listOf(
    "Chill" to Color(0xFF38BDF8),
    "Commute" to Color(0xFFA78BFA),
    "Energize" to Color(0xFFF59E0B),
    "Feel good" to Color(0xFF10B981),
    "Focus" to Color(0xFF60A5FA),
    "Gaming" to Color(0xFFEC4899),
    "Party" to Color(0xFFF43F5E),
    "Romance" to Color(0xFFFB7185),
    "Sad" to Color(0xFF64748B),
    "Sleep" to Color(0xFF818CF8),
    "Workout" to Color(0xFFEF4444),
    "African" to Color(0xFF16A34A),
    "Arabic" to Color(0xFF0EA5E9),
    "Blues" to Color(0xFF3B82F6),
    "Bollywood & Indian" to Color(0xFFF59E0B),
    "Classical" to Color(0xFF8B5CF6),
    "Country & Americana" to Color(0xFFD97706),
    "Dance & electronic" to Color(0xFF06B6D4),
    "Dangdut" to Color(0xFFF97316),
    "Decades" to Color(0xFFEAB308),
    "Family" to Color(0xFF22C55E),
    "Folk & acoustic" to Color(0xFF14B8A6),
    "Hip-Hop" to Color(0xFFFACC15),
    "Indie & alternative" to Color(0xFF2DD4BF),
    "J-Pop" to Color(0xFFF472B6),
    "Jazz" to Color(0xFFD97706),
    "K-Pop" to Color(0xFFC084FC),
    "Latin" to Color(0xFFFB923C),
    "Pop" to Color(0xFF2563EB),
    "R&B & soul" to Color(0xFFA855F7),
    "Rock" to Color(0xFFDC2626),
    "Acoustic" to Color(0xFF34D399),
)

@Composable
fun HomeScreenView(
    shelves: List<DesktopShelf>,
    recent: List<DesktopTrack>,
    likedTracks: List<DesktopTrack>,
    isLoading: Boolean,
    showGreeting: Boolean = true,
    showRecent: Boolean = true,
    language: String = "en",
    artistImages: Map<String, String> = emptyMap(),
    currentTrack: DesktopTrack?,
    isPlaying: Boolean,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onSelectGenre: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenListenTogether: () -> Unit,
    onRefresh: () -> Unit,
    onPlay: (List<DesktopTrack>, Int) -> Unit,
    onSaveToPlaylist: (DesktopTrack) -> Unit,
) {
    val allPool = remember(shelves, recent, likedTracks) {
        (shelves.flatMap { it.tracks } + recent + likedTracks).distinctBy { it.id }
    }
    fun fillShelf(base: List<DesktopTrack>, offset: Int, minSize: Int): List<DesktopTrack> {
        if (base.size >= minSize || allPool.isEmpty()) return base.take(minSize)
        val rotated = allPool.drop(offset % allPool.size) + allPool.take(offset % allPool.size)
        return (base + rotated).distinctBy { it.id }.take(minSize)
    }

    val quickPicks = remember(recent, likedTracks, allPool) {
        fillShelf((recent + likedTracks).distinctBy { it.id }, 0, 20)
    }
    val quickIds = remember(quickPicks) { quickPicks.map { it.id }.toSet() }
    val songMixes = remember(shelves, allPool, quickIds) {
        val fromShelf = shelves.firstOrNull { it.title.contains("mix", ignoreCase = true) }?.tracks.orEmpty()
        fillShelf((fromShelf + allPool.filterNot { it.id in quickIds }).distinctBy { it.id }, 5, 24)
    }
    val trendingShelf = remember(shelves) {
        shelves.firstOrNull { it.title.contains("Trend", ignoreCase = true) || it.title.contains("Chart", ignoreCase = true) }
    }
    val excludedTitles = setOf("quick picks", "song mixes", "trending", "moods & genres")
    val distinctShelves = remember(shelves, trendingShelf) {
        shelves
            .filter { s ->
                s != trendingShelf &&
                    s.title.lowercase() !in excludedTitles &&
                    !s.title.contains("mix", ignoreCase = true)
            }
            .distinctBy { it.title.lowercase() }
    }
    val todayHits = remember(distinctShelves, allPool) {
        fillShelf(distinctShelves.getOrNull(0)?.tracks.orEmpty(), 10, 14)
    }
    val newReleases = remember(distinctShelves, allPool) {
        val base = distinctShelves.firstOrNull { it.title.contains("release", ignoreCase = true) || it.title.contains("new", ignoreCase = true) }?.tracks
            ?: distinctShelves.getOrNull(1)?.tracks.orEmpty()
        fillShelf(base, 16, 14)
    }
    val intlHits = remember(distinctShelves, allPool) {
        fillShelf(distinctShelves.getOrNull(2)?.tracks.orEmpty(), 22, 14)
    }
    val coversRemixes = remember(distinctShelves, allPool) {
        fillShelf(distinctShelves.getOrNull(3)?.tracks.orEmpty(), 7, 14)
    }
    val basedOnRecent = remember(recent, allPool, showRecent) {
        if (!showRecent) emptyList() else fillShelf(recent.drop(2), 13, 14)
    }
    val popularAlbums = remember(distinctShelves, allPool) {
        fillShelf(distinctShelves.getOrNull(4)?.tracks.orEmpty(), 19, 14)
    }
    val popularArtists = remember(allPool) {
        allPool.distinctBy { it.artist.lowercase() }.filter { it.artist.isNotBlank() }.take(14)
    }
    val favoriteArtists = remember(recent, likedTracks, popularArtists) {
        val fav = (recent + likedTracks).distinctBy { it.artist.lowercase() }.filter { it.artist.isNotBlank() }
        (fav + popularArtists).distinctBy { it.artist.lowercase() }.take(12)
    }

    val homeListState = rememberLazyListState()
    LazyColumn(
        state = homeListState,
        modifier = Modifier.fillMaxSize().lenisSmoothScroll(homeListState),
        verticalArrangement = Arrangement.spacedBy(26.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp)
    ) {
        if (showGreeting) {
            item {
                val hr = remember { java.time.LocalTime.now().hour }
                val greet = when {
                    hr < 12 -> SwaraI18n.t("greet_morning", language)
                    hr < 17 -> SwaraI18n.t("greet_afternoon", language)
                    else -> SwaraI18n.t("greet_evening", language)
                }
                Text(greet, color = inkColor, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            val heroTrack = currentTrack ?: recent.firstOrNull() ?: allPool.firstOrNull()
            if (heroTrack != null) {
                val heroBmp = rememberArtwork(heroTrack.artworkUrl, heroTrack.id)
                val heroAccent = remember(heroTrack.id, heroBmp) { extractArtworkAccent(heroBmp) ?: primaryColor }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(184.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.horizontalGradient(listOf(heroAccent.copy(alpha = 0.34f), cardColor, primaryColor.copy(alpha = 0.22f))))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(144.dp).clip(RoundedCornerShape(14.dp)).background(cardColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (heroBmp != null) Image(heroBmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            else Icon(Icons.Rounded.Album, null, tint = inkColor.copy(alpha = 0.4f), modifier = Modifier.size(44.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CenteredText(
                                if (currentTrack != null) "NOW PLAYING" else "FEATURED SPOTLIGHT",
                                inkColor.copy(alpha = 0.72f),
                                10.sp,
                                FontWeight.Bold
                            )
                            Text(heroTrack.title, color = inkColor, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            CenteredText(heroTrack.artist, inkColor.copy(alpha = 0.78f), 14.sp, FontWeight.Medium)
                            Spacer(Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                SwaraButton(
                                    label = if (currentTrack?.id == heroTrack.id && isPlaying) "Playing" else "Play Now",
                                    primaryColor = primaryColor,
                                    icon = Icons.Rounded.PlayArrow,
                                    onClick = { onPlay(listOf(heroTrack) + allPool.filterNot { it.id == heroTrack.id }.take(15), 0) }
                                )
                                SwaraOutlinedButton("Listen Together", inkColor, onOpenListenTogether, Icons.Rounded.Group)
                                SwaraOutlinedButton("History", inkColor, onOpenHistory, Icons.Rounded.History)
                            }
                        }
                        SwaraVisualizerCanvas(
                            isPlaying = isPlaying,
                            primaryColor = heroAccent,
                            eqBands = listOf(3f, 5f, 4f, 2f, 4f, 5f, 3f, 2f, 4f, 2f),
                            modifier = Modifier.width(180.dp).height(90.dp)
                        )
                    }
                }
            }
        }

        if (isLoading && shelves.isEmpty()) {
            item {
                val inf = rememberInfiniteTransition()
                val alpha by inf.animateFloat(0.35f, 0.75f, infiniteRepeatable(tween(800), RepeatMode.Reverse))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(6) {
                        Box(Modifier.size(144.dp).clip(RoundedCornerShape(12.dp)).background(cardColor.copy(alpha = alpha)))
                    }
                }
            }
        } else {
            // 1. Quick picks (4-row x 3-col compact grid matching screenshot)
            if (quickPicks.isNotEmpty()) {
                item {
                    CompactGridShelf(
                        title = "Quick picks",
                        tracks = quickPicks,
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        primaryColor = primaryColor,
                        cardColor = cardColor,
                        inkColor = inkColor,
                        onPlay = onPlay,
                        onSaveToPlaylist = onSaveToPlaylist
                    )
                }
            }

            // 2. Song mixes (4-row x 3-col compact grid matching screenshot)
            if (songMixes.isNotEmpty()) {
                item {
                    CompactGridShelf(
                        title = "Song mixes",
                        tracks = songMixes,
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        primaryColor = primaryColor,
                        cardColor = cardColor,
                        inkColor = inkColor,
                        onPlay = onPlay,
                        onSaveToPlaylist = onSaveToPlaylist
                    )
                }
            }

            // 3. Today's Hits (TOP TUNES RIGHT NOW - single unique shelf, never duplicated as Song mixes)
            if (todayHits.isNotEmpty()) {
                item {
                    SquareCardShelf(
                        subtitle = "TOP TUNES RIGHT NOW",
                        title = "Today's Hits",
                        tracks = todayHits,
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        primaryColor = primaryColor,
                        cardColor = cardColor,
                        inkColor = inkColor,
                        isWidescreen = false,
                        onPlay = onPlay
                    )
                }
            }

            // 4. Trending (4-row x N-col full-width compact grid)
            val trendingTracks = fillShelf(trendingShelf?.tracks.orEmpty(), 12, 24)
            if (trendingTracks.isNotEmpty()) {
                item {
                    CompactGridShelf(
                        title = "Trending",
                        tracks = trendingTracks,
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        primaryColor = primaryColor,
                        cardColor = cardColor,
                        inkColor = inkColor,
                        onPlay = onPlay,
                        onSaveToPlaylist = onSaveToPlaylist
                    )
                }
            }

            // 5. Trending community playlists (2x2 collage cards)
            if (allPool.size >= 8) {
                item {
                    Collage2x2CardShelf(
                        title = "Trending community playlists",
                        tracks = allPool,
                        primaryColor = primaryColor,
                        cardColor = cardColor,
                        inkColor = inkColor,
                        onPlay = onPlay
                    )
                }
            }

            // 6. New releases
            if (newReleases.isNotEmpty()) {
                item {
                    SquareCardShelf(
                        subtitle = null,
                        title = "New releases",
                        tracks = newReleases,
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        primaryColor = primaryColor,
                        cardColor = cardColor,
                        inkColor = inkColor,
                        isWidescreen = false,
                        onPlay = onPlay
                    )
                }
            }

            // 7. Featured playlists for you (Swara original editorial gradient cards)
            if (allPool.isNotEmpty()) {
                item {
                    EditorialTallCardShelf(
                        title = "Featured playlists for you",
                        tracks = allPool.take(10),
                        primaryColor = primaryColor,
                        cardColor = cardColor,
                        inkColor = inkColor,
                        onPlay = onPlay
                    )
                }
            }

            // 8. All Time Hits (2-row horizontal wide banner cards - 6 columns full width)
            if (allPool.size >= 4) {
                item {
                    WideBannerGridShelf(
                        title = "All Time Hits",
                        tracks = fillShelf(allPool.drop(4), 4, 12),
                        cardColor = cardColor,
                        inkColor = inkColor,
                        onPlay = onPlay
                    )
                }
            }

            // 9. Today's International hits
            if (intlHits.isNotEmpty()) {
                item {
                    SquareCardShelf(
                        subtitle = null,
                        title = "Today's International hits",
                        tracks = intlHits,
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        primaryColor = primaryColor,
                        cardColor = cardColor,
                        inkColor = inkColor,
                        isWidescreen = false,
                        onPlay = onPlay
                    )
                }
            }

            // 10. Covers and remixes
            if (coversRemixes.isNotEmpty()) {
                item {
                    SquareCardShelf(
                        subtitle = null,
                        title = "Covers and remixes",
                        tracks = coversRemixes,
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        primaryColor = primaryColor,
                        cardColor = cardColor,
                        inkColor = inkColor,
                        isWidescreen = false,
                        onPlay = onPlay
                    )
                }
            }

            // 11. Based on your recent listening
            if (basedOnRecent.isNotEmpty()) {
                item {
                    SquareCardShelf(
                        subtitle = "INSPIRED BY YOUR RECENT ACTIVITY",
                        title = SwaraI18n.t("home_based_recent", language),
                        tracks = basedOnRecent,
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        primaryColor = primaryColor,
                        cardColor = cardColor,
                        inkColor = inkColor,
                        isWidescreen = false,
                        onPlay = onPlay
                    )
                }
            }

            // 12. Popular albums and singles
            if (popularAlbums.isNotEmpty()) {
                item {
                    SquareCardShelf(
                        subtitle = null,
                        title = "Popular albums and singles",
                        tracks = popularAlbums,
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        primaryColor = primaryColor,
                        cardColor = cardColor,
                        inkColor = inkColor,
                        isWidescreen = false,
                        onPlay = onPlay
                    )
                }
            }

            // 13. Popular artists (circular avatars)
            if (popularArtists.isNotEmpty()) {
                item {
                    CircularArtistShelf(
                        title = "Popular artists",
                        artists = popularArtists,
                        artistImages = artistImages,
                        cardColor = cardColor,
                        primaryColor = primaryColor,
                        inkColor = inkColor,
                        onSelectArtist = onSelectGenre
                    )
                }
            }

            // 14. Your favorite artists (circular avatars)
            if (favoriteArtists.isNotEmpty()) {
                item {
                    CircularArtistShelf(
                        title = "Your favorite artists",
                        artists = favoriteArtists,
                        artistImages = artistImages,
                        cardColor = cardColor,
                        primaryColor = primaryColor,
                        inkColor = inkColor,
                        onSelectArtist = onSelectGenre
                    )
                }
            }

            // 15. Best of artists (Swara original Spotlight cards - zero copyright)
            if (popularArtists.isNotEmpty()) {
                item {
                    SpotlightArtistCardShelf(
                        title = "Best of artists",
                        artists = popularArtists.take(8),
                        artistImages = artistImages,
                        cardColor = cardColor,
                        primaryColor = primaryColor,
                        inkColor = inkColor,
                        onSelectArtist = onSelectGenre
                    )
                }
            }
        }

        // 5. Moods & genres (4-row grid filling screen width with colored left accent bar)
        item {
            val moodRowState = rememberLazyListState()
            val moodScope = rememberCoroutineScope()
            val cols = remember { MOOD_GENRE_ITEMS.chunked(4) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Moods & genres", color = inkColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShelfArrowButton(Icons.Rounded.ChevronLeft, cardColor, primaryColor, inkColor) {
                            moodScope.launch { moodRowState.animateScrollToItem((moodRowState.firstVisibleItemIndex - 2).coerceAtLeast(0)) }
                        }
                        ShelfArrowButton(Icons.Rounded.ChevronRight, cardColor, primaryColor, inkColor) {
                            moodScope.launch { moodRowState.animateScrollToItem((moodRowState.firstVisibleItemIndex + 2).coerceAtMost((cols.size - 1).coerceAtLeast(0))) }
                        }
                    }
                }
                LazyRow(state = moodRowState, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(cols) { colItems ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            colItems.forEach { (genre, accent) ->
                                Row(
                                    modifier = Modifier
                                        .width(196.dp)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(cardColor)
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .clickable { onSelectGenre(genre) },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(Modifier.width(5.dp).fillMaxHeight().background(accent))
                                    Spacer(Modifier.width(12.dp))
                                    CenteredText(genre, inkColor, 13.sp, FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4-row multi-column compact track grid (Quick picks, Song mixes, Trending) matching user's screenshots.
 */
@Composable
fun CompactGridShelf(
    title: String,
    tracks: List<DesktopTrack>,
    currentTrack: DesktopTrack?,
    isPlaying: Boolean,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onPlay: (List<DesktopTrack>, Int) -> Unit,
    onSaveToPlaylist: (DesktopTrack) -> Unit,
) {
    val rowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val columns = remember(tracks) { tracks.chunked(4) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = inkColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShelfArrowButton(Icons.Rounded.ChevronLeft, cardColor, primaryColor, inkColor) {
                    scope.launch { rowState.animateScrollToItem((rowState.firstVisibleItemIndex - 1).coerceAtLeast(0)) }
                }
                ShelfArrowButton(Icons.Rounded.ChevronRight, cardColor, primaryColor, inkColor) {
                    scope.launch { rowState.animateScrollToItem((rowState.firstVisibleItemIndex + 1).coerceAtMost((columns.size - 1).coerceAtLeast(0))) }
                }
            }
        }

        LazyRow(state = rowState, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            items(columns) { colTracks ->
                Column(modifier = Modifier.width(320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    colTracks.forEach { track ->
                        val globalIdx = tracks.indexOf(track).coerceAtLeast(0)
                        val active = currentTrack?.id == track.id
                        val bmp = rememberArtwork(track.artworkUrl, track.id)
                        val rowHoverSource = remember { MutableInteractionSource() }
                        val rowHovered by rowHoverSource.collectIsHoveredAsState()
                        val rowScale by animateFloatAsState(if (rowHovered) 1.015f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(rowScale)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        active -> primaryColor.copy(alpha = 0.2f)
                                        rowHovered -> inkColor.copy(alpha = 0.08f)
                                        else -> Color.Transparent
                                    }
                                )
                                .pointerHoverIcon(PointerIcon.Hand)
                                .hoverable(rowHoverSource)
                                .clickable { onPlay(tracks, globalIdx) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)).background(cardColor),
                                contentAlignment = Alignment.Center
                            ) {
                                if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                else Icon(Icons.Rounded.MusicNote, null, tint = inkColor.copy(alpha = 0.45f), modifier = Modifier.size(18.dp))
                                if (active || rowHovered) {
                                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                                        if (active && isPlaying) AnimatedEqualizerBars(primaryColor)
                                        else Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                CenteredText(track.title, inkColor, 13.sp, if (active) FontWeight.Bold else FontWeight.Medium)
                                CenteredText(track.artist, inkColor.copy(alpha = 0.6f), 11.sp)
                            }
                            IconButton(onClick = { onSaveToPlaylist(track) }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.MoreVert, "Options", tint = inkColor.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Square or Widescreen card shelf with Title & Artist BELOW artwork (matching user's screenshots).
 */
@Composable
fun SquareCardShelf(
    subtitle: String?,
    title: String,
    tracks: List<DesktopTrack>,
    currentTrack: DesktopTrack?,
    isPlaying: Boolean,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    isWidescreen: Boolean = false,
    onPlay: (List<DesktopTrack>, Int) -> Unit,
) {
    val rowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val cardW = if (isWidescreen) 224.dp else 142.dp
    val cardH = if (isWidescreen) 126.dp else 142.dp

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                if (subtitle != null) {
                    Text(subtitle, color = inkColor.copy(alpha = 0.65f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                }
                Text(title, color = inkColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShelfArrowButton(Icons.Rounded.ChevronLeft, cardColor, primaryColor, inkColor) {
                    scope.launch { rowState.animateScrollToItem((rowState.firstVisibleItemIndex - 2).coerceAtLeast(0)) }
                }
                ShelfArrowButton(Icons.Rounded.ChevronRight, cardColor, primaryColor, inkColor) {
                    scope.launch { rowState.animateScrollToItem((rowState.firstVisibleItemIndex + 2).coerceAtMost((tracks.size - 1).coerceAtLeast(0))) }
                }
            }
        }

        LazyRow(state = rowState, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            itemsIndexed(tracks) { idx, track ->
                val bmp = rememberArtwork(track.artworkUrl, track.id)
                val active = currentTrack?.id == track.id
                val cardHover = remember { MutableInteractionSource() }
                val hovered by cardHover.collectIsHoveredAsState()
                val scale by animateFloatAsState(if (hovered) 1.035f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                Column(
                    modifier = Modifier
                        .width(cardW)
                        .motionStaggerEntrance(idx)
                        .scale(scale)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .hoverable(cardHover)
                        .clickable { onPlay(tracks, idx) },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(cardW)
                            .height(cardH)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cardColor)
                            .then(if (active) Modifier.border(2.dp, primaryColor, RoundedCornerShape(12.dp)) else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else Icon(Icons.Rounded.Album, null, tint = inkColor.copy(alpha = 0.35f), modifier = Modifier.size(38.dp))
                        if (hovered || (active && isPlaying)) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor),
                                contentAlignment = Alignment.Center
                            ) {
                                if (active && isPlaying) AnimatedEqualizerBars(Color.White)
                                else Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    CenteredText(track.title, inkColor, 13.sp, FontWeight.SemiBold)
                    CenteredText(track.artist, inkColor.copy(alpha = 0.65f), 11.sp)
                }
            }
        }
    }
}

enum class LibTab { PLAYLISTS, SONGS, ARTISTS, DOWNLOADS }
enum class LibSongSubTab { LIKED, RECENT, DOWNLOADS, LOCAL }

@Composable
fun LibraryScreenView(
    playlists: List<DesktopPlaylist>,
    likedTracks: List<DesktopTrack>,
    recentTracks: List<DesktopTrack>,
    downloadedTracks: List<DesktopTrack>,
    localTracks: List<DesktopTrack>,
    followedArtists: List<String>,
    gridColumns: Int = 4,
    currentTrack: DesktopTrack?,
    isPlaying: Boolean,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onOpenImportDialog: () -> Unit,
    onOpenCreatePlaylist: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenHistory: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onDeletePlaylist: (String) -> Unit,
    onImportLocalAudio: () -> Unit,
    onUnfollowArtist: (String) -> Unit,
    onOpenArtist: (String) -> Unit = {},
    onPlay: (List<DesktopTrack>, Int) -> Unit,
    onToggleLike: (DesktopTrack) -> Unit,
    onDownloadTrack: (DesktopTrack) -> Unit,
    onSaveToPlaylist: (DesktopTrack) -> Unit,
    compactDensity: Boolean = false,
    cardCornerStyle: String = "medium",
    uiEnhancements: Boolean = true,
    language: String = "en",
    artistImages: Map<String, String> = emptyMap(),
    onBlockTrack: (DesktopTrack) -> Unit = {},
    onBlockArtist: (String) -> Unit = {},
) {
    val cardCornerRadius = if (!uiEnhancements) 6 else when (cardCornerStyle) {
        "sharp" -> 4
        "round" -> 22
        else -> 12
    }
    var libTab by remember { mutableStateOf(LibTab.PLAYLISTS) }
    var songSubTab by remember { mutableStateOf(LibSongSubTab.LIKED) }
    var filterQuery by remember { mutableStateOf("") }
    var showFilter by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(SwaraI18n.t("nav_library", language), color = inkColor, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(
                onClick = { showFilter = !showFilter; if (!showFilter) filterQuery = "" },
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
            ) {
                Icon(Icons.Rounded.Search, "Filter library", tint = inkColor.copy(alpha = 0.8f))
            }
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(cardColor)
                    .border(1.dp, inkColor.copy(alpha = 0.14f), CircleShape)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(onClick = onOpenImportDialog)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                CenteredText("Import playlist", inkColor, 12.sp, FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(primaryColor)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(onClick = onOpenCreatePlaylist)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    CenteredText("New playlist", Color.White, 12.sp, FontWeight.Bold)
                }
            }
        }

        if (showFilter) {
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("Filter in library...", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                listOf(
                    LibTab.PLAYLISTS to "Playlists",
                    LibTab.SONGS to "Songs",
                    LibTab.ARTISTS to "Artists"
                ).forEach { (tab, label) ->
                    val active = libTab == tab
                    Column(
                        modifier = Modifier
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { libTab = tab },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            label,
                            color = if (active) inkColor else inkColor.copy(alpha = 0.62f),
                            fontSize = 14.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(2.5.dp)
                                .background(if (active) inkColor else Color.Transparent, CircleShape)
                        )
                    }
                }
            }
            HorizontalDivider(color = inkColor.copy(alpha = 0.1f))
        }

        val q = filterQuery.trim().lowercase()

        when (libTab) {
            LibTab.PLAYLISTS -> {
                val filteredPlaylists = playlists.filter { q.isEmpty() || it.name.lowercase().contains(q) }
                val cards = buildList<@Composable (Modifier) -> Unit> {
                    add { m ->
                        LibrarySquareCard(
                            title = "Liked Songs",
                            subtitle = "${likedTracks.size} tracks",
                            artworkUrl = likedTracks.firstOrNull()?.artworkUrl,
                            fallbackTrackId = likedTracks.firstOrNull()?.id.orEmpty(),
                            fallbackIcon = Icons.Rounded.Favorite,
                            primaryColor = primaryColor,
                            cardColor = cardColor,
                            inkColor = inkColor,
                            cornerRadiusDp = cardCornerRadius,
                            modifier = m,
                            onClick = { songSubTab = LibSongSubTab.LIKED; libTab = LibTab.SONGS }
                        )
                    }
                    if (recentTracks.isNotEmpty() && (q.isEmpty() || "recently played".contains(q))) {
                        add { m ->
                            LibrarySquareCard(
                                title = "Recently Played",
                                subtitle = "${recentTracks.size} tracks • Smart Playlist",
                                artworkUrl = recentTracks.firstOrNull()?.artworkUrl,
                                fallbackTrackId = recentTracks.firstOrNull()?.id.orEmpty(),
                                fallbackIcon = Icons.Rounded.History,
                                primaryColor = primaryColor,
                                cardColor = cardColor,
                                inkColor = inkColor,
                                cornerRadiusDp = cardCornerRadius,
                                modifier = m,
                                onClick = { onPlay(recentTracks, 0) }
                            )
                        }
                    }
                    if (downloadedTracks.isNotEmpty() && (q.isEmpty() || "offline ready".contains(q))) {
                        add { m ->
                            LibrarySquareCard(
                                title = "Offline Ready",
                                subtitle = "${downloadedTracks.size} tracks • Smart Playlist",
                                artworkUrl = downloadedTracks.firstOrNull()?.artworkUrl,
                                fallbackTrackId = downloadedTracks.firstOrNull()?.id.orEmpty(),
                                fallbackIcon = Icons.Rounded.DownloadDone,
                                primaryColor = primaryColor,
                                cardColor = cardColor,
                                inkColor = inkColor,
                                cornerRadiusDp = cardCornerRadius,
                                modifier = m,
                                onClick = { onPlay(downloadedTracks, 0) }
                            )
                        }
                    }
                    if (localTracks.isNotEmpty() && (q.isEmpty() || "local audio".contains(q))) {
                        add { m ->
                            LibrarySquareCard(
                                title = "Local Audio",
                                subtitle = "${localTracks.size} files • Smart Playlist",
                                artworkUrl = null,
                                fallbackTrackId = localTracks.firstOrNull()?.id.orEmpty(),
                                fallbackIcon = Icons.Rounded.Folder,
                                primaryColor = primaryColor,
                                cardColor = cardColor,
                                inkColor = inkColor,
                                cornerRadiusDp = cardCornerRadius,
                                modifier = m,
                                onClick = { onPlay(localTracks, 0) }
                            )
                        }
                    }
                    filteredPlaylists.forEach { pl ->
                        add { m ->
                            LibrarySquareCard(
                                title = pl.name,
                                subtitle = "${pl.tracks.size} tracks",
                                artworkUrl = pl.tracks.firstOrNull()?.artworkUrl,
                                fallbackTrackId = pl.tracks.firstOrNull()?.id.orEmpty(),
                                fallbackIcon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                primaryColor = primaryColor,
                                cardColor = cardColor,
                                inkColor = inkColor,
                                cornerRadiusDp = cardCornerRadius,
                                modifier = m,
                                onClick = { onOpenPlaylist(pl.id) }
                            )
                        }
                    }
                    add { m ->
                        LibrarySquareCard(
                            title = "Local Audio",
                            subtitle = "${localTracks.size} files",
                            artworkUrl = localTracks.firstOrNull()?.artworkUrl,
                            fallbackTrackId = localTracks.firstOrNull()?.id.orEmpty(),
                            fallbackIcon = Icons.Rounded.FolderOpen,
                            primaryColor = primaryColor,
                            cardColor = cardColor,
                            inkColor = inkColor,
                            cornerRadiusDp = cardCornerRadius,
                            modifier = m,
                            onClick = {
                                if (localTracks.isEmpty()) onImportLocalAudio()
                                else { songSubTab = LibSongSubTab.LOCAL; libTab = LibTab.SONGS }
                            }
                        )
                    }
                }
                val cols = gridColumns.coerceIn(3, 7)
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
                ) {
                    items(cards.chunked(cols)) { rowCards ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowCards.forEach { renderCard ->
                                renderCard(Modifier.weight(1f))
                            }
                            repeat(cols - rowCards.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            LibTab.DOWNLOADS -> {
                DownloadsScreenView(
                    downloadedTracks = downloadedTracks,
                    likedTracks = likedTracks,
                    currentTrack = currentTrack,
                    isPlaying = isPlaying,
                    primaryColor = primaryColor,
                    cardColor = cardColor,
                    inkColor = inkColor,
                    onPlay = onPlay,
                    onToggleLike = onToggleLike,
                    onDownloadTrack = onDownloadTrack,
                    onSaveToPlaylist = onSaveToPlaylist,
                    showTitle = false
                )
            }

            LibTab.SONGS -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            LibSongSubTab.LIKED to "Liked",
                            LibSongSubTab.RECENT to "Recent",
                            LibSongSubTab.DOWNLOADS to "Downloaded",
                            LibSongSubTab.LOCAL to "On This Device"
                        ).forEach { (st, lbl) ->
                            SwaraChip(lbl, songSubTab == st, primaryColor, cardColor, inkColor, onClick = { songSubTab = st })
                        }
                    }
                    val baseList = when (songSubTab) {
                        LibSongSubTab.LIKED -> likedTracks
                        LibSongSubTab.RECENT -> recentTracks
                        LibSongSubTab.DOWNLOADS -> downloadedTracks
                        LibSongSubTab.LOCAL -> localTracks
                    }.filter { q.isEmpty() || it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) }

                    if (baseList.isNotEmpty()) {
                        SwaraButton("Play All", primaryColor, onClick = { onPlay(baseList, 0) })
                    }
                }

                val list = when (songSubTab) {
                    LibSongSubTab.LIKED -> likedTracks
                    LibSongSubTab.RECENT -> recentTracks
                    LibSongSubTab.DOWNLOADS -> downloadedTracks
                    LibSongSubTab.LOCAL -> localTracks
                }.filter { q.isEmpty() || it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) }

                if (list.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CenteredText("No songs here yet. Play or like a track to add it here.", color = inkColor.copy(alpha = 0.66f), fontSize = 13.sp)
                    }
                } else {
                    TrackListView(
                        tracks = list,
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        likedTracks = likedTracks,
                        downloadedIds = downloadedTracks.map { it.id }.toSet(),
                        primaryColor = primaryColor,
                        cardColor = cardColor,
                        inkColor = inkColor,
                        onPlay = onPlay,
                        onToggleLike = onToggleLike,
                        onDownload = onDownloadTrack,
                        onSaveToPlaylist = onSaveToPlaylist,
                        onBlockTrack = onBlockTrack,
                        onBlockArtist = onBlockArtist,
                        compactDensity = compactDensity,
                    )
                }
            }

            LibTab.ARTISTS -> {
                if (followedArtists.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CenteredText("No followed artists yet. Open an artist or play tracks to follow them.", color = inkColor.copy(alpha = 0.66f), fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(followedArtists) { artist ->
                            val photoUrl = artistImages[artist].orEmpty()
                            val bmp = if (photoUrl.isNotBlank()) rememberArtwork(photoUrl, "artist_$artist") else null
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cardColor)
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable { onOpenArtist(artist) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(Modifier.size(40.dp).clip(CircleShape).background(inkColor.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
                                    if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    else Icon(Icons.Rounded.Person, null, tint = inkColor.copy(alpha = 0.55f), modifier = Modifier.size(20.dp))
                                }
                                CenteredText(artist, inkColor, 14.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                SwaraOutlinedButton("Following", inkColor, { onUnfollowArtist(artist) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistListRow(
    pl: DesktopPlaylist,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val bmp = pl.tracks.firstOrNull()?.let { rememberArtwork(it.artworkUrl) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(cardColor)
            .clickable(onClick = onOpen)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(primaryColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null, tint = inkColor)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            CenteredText(pl.name, inkColor, 14.sp, FontWeight.SemiBold)
            CenteredText("${pl.tracks.size} songs", inkColor.copy(alpha = 0.6f), 12.sp)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = inkColor.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun CollectionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(cardColor)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(primaryColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = inkColor, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            CenteredText(title, inkColor, 14.sp, FontWeight.SemiBold)
            CenteredText(subtitle, inkColor.copy(alpha = 0.6f), 12.sp)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = inkColor.copy(alpha = 0.64f))
    }
}

@Composable
fun NowPlayingOverlay(
    track: DesktopTrack,
    isPlaying: Boolean,
    posMs: Long,
    durationMs: Long,
    queue: List<DesktopTrack>,
    lyrics: List<DesktopLyricLine>,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onPlayQueueIdx: (Int) -> Unit,
    onOpenEq: () -> Unit,
    onOpenSoundStyle: () -> Unit,
    isLiked: Boolean = false,
    isDownloaded: Boolean = false,
    shuffleEnabled: Boolean = false,
    repeatMode: Int = 0,
    lyricsOffsetMs: Int = 0,
    romanizeLyrics: Boolean = false,
    translateLyrics: Boolean = false,
    onToggleLike: () -> Unit = {},
    onDownload: () -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onCopyLink: () -> Unit = {},
    onOpenDlna: () -> Unit = {},
    onRemoveQueueIdx: (Int) -> Unit = {},
    onAdjustLyricsOffset: (Int) -> Unit = {},
    onToggleRomanize: () -> Unit = {},
    onToggleTranslate: () -> Unit = {},
) {
    var tab by remember { mutableStateOf(0) }
    var isVinyl by remember { mutableStateOf(false) }
    var calmMode by remember { mutableStateOf(false) }

    val inf = rememberInfiniteTransition()
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(primaryColor.copy(alpha = 0.25f), Color(0xFF0D1524))))
            .padding(24.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Song", "Lyrics", "Queue (${queue.size})").forEachIndexed { idx, lbl ->
                    SwaraChip(lbl, tab == idx, primaryColor, cardColor, inkColor, onClick = { tab = idx })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!calmMode) {
                    SwaraOutlinedButton("Equalizer", inkColor, onClick = onOpenEq)
                    SwaraOutlinedButton("Sound Style", inkColor, onClick = onOpenSoundStyle)
                    SwaraOutlinedButton("Cast", inkColor, onClick = onOpenDlna)
                }
                SwaraChip(if (calmMode) "Calm" else "Calm Mode", calmMode, primaryColor, cardColor, inkColor, onClick = { calmMode = !calmMode })
                IconButton(onClick = onClose) { Icon(Icons.Rounded.KeyboardArrowDown, "Close", tint = inkColor) }
            }
        }

        Spacer(Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when (tab) {
                0 -> {
                    val bmp = rememberArtwork(track.artworkUrl)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            modifier = Modifier
                                .size(250.dp)
                                .clip(if (isVinyl) CircleShape else RoundedCornerShape(20.dp))
                                .background(Color(0xFF111827))
                                .then(if (isVinyl && isPlaying) Modifier.rotate(spin) else Modifier)
                                .clickable { isVinyl = !isVinyl },
                            contentAlignment = Alignment.Center
                        ) {
                            if (bmp != null) {
                                Image(
                                    bmp,
                                    null,
                                    contentScale = ContentScale.Crop,
                                    modifier = if (isVinyl) Modifier.size(120.dp).clip(CircleShape) else Modifier.fillMaxSize()
                                )
                            }
                            if (isVinyl) {
                                Box(Modifier.size(22.dp).clip(CircleShape).background(Color(0xFF0D1524)))
                            }
                        }
                        Text("Click cover to toggle Vinyl Mode", color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp)
                        Text(track.title, color = inkColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(track.artist, color = inkColor.copy(alpha = 0.7f), fontSize = 14.sp)
                        if (!calmMode) {
                            SwaraVisualizerCanvas(
                                isPlaying = isPlaying,
                                primaryColor = primaryColor,
                                eqBands = listOf(2f, 4f, 3f, 1f, 2f, 3f, 2f, 1f, 2f, 1f),
                                modifier = Modifier.width(260.dp).height(34.dp)
                            )
                            val maxMs = durationMs.coerceAtLeast(1L)
                            Column(Modifier.width(420.dp)) {
                                SwaraSlider(
                                    value = posMs.coerceIn(0L, maxMs).toFloat(),
                                    onValueChange = { onSeekMs(it.toLong()) },
                                    valueRange = 0f..maxMs.toFloat(),
                                    primaryColor = primaryColor,
                                    inkColor = inkColor
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    val pm = (posMs / 60_000L); val ps = (posMs / 1000L) % 60L
                                    val dm = (durationMs / 60_000L); val ds = (durationMs / 1000L) % 60L
                                    Text("%d:%02d".format(pm, ps), color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp)
                                    Text("%d:%02d".format(dm, ds), color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp)
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            IconButton(onClick = onToggleShuffle) {
                                Icon(Icons.Rounded.Shuffle, "Shuffle", tint = if (shuffleEnabled) primaryColor else inkColor.copy(alpha = 0.65f))
                            }
                            IconButton(onClick = onPrev) { Icon(Icons.Rounded.SkipPrevious, null, tint = inkColor, modifier = Modifier.size(32.dp)) }
                            Box(
                                modifier = Modifier.size(56.dp).clip(CircleShape).background(primaryColor).clickable(onClick = onTogglePlay),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                            IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, null, tint = inkColor, modifier = Modifier.size(32.dp)) }
                            IconButton(onClick = onCycleRepeat) {
                                Icon(
                                    if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                    "Repeat",
                                    tint = if (repeatMode > 0) primaryColor else inkColor.copy(alpha = 0.65f)
                                )
                            }
                        }
                        if (!calmMode) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                SwaraOutlinedButton(if (isLiked) "Liked" else "Like", if (isLiked) primaryColor else inkColor, onClick = onToggleLike, icon = Icons.Rounded.Favorite)
                                SwaraOutlinedButton(if (isDownloaded) "Downloaded" else "Download", if (isDownloaded) primaryColor else inkColor, onClick = onDownload, icon = Icons.Rounded.Download)
                                SwaraOutlinedButton("Share Link", inkColor, onClick = onCopyLink, icon = Icons.Rounded.Share)
                            }
                        }
                    }
                }
                1 -> {
                    Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            SwaraChip("Romanize", romanizeLyrics, primaryColor, cardColor, inkColor, onClick = onToggleRomanize)
                            SwaraChip("Translate", translateLyrics, primaryColor, cardColor, inkColor, onClick = onToggleTranslate)
                            SwaraOutlinedButton("-0.5s", inkColor, onClick = { onAdjustLyricsOffset(lyricsOffsetMs - 500) })
                            Text("${lyricsOffsetMs}ms", color = inkColor.copy(alpha = 0.7f), fontSize = 11.sp)
                            SwaraOutlinedButton("+0.5s", inkColor, onClick = { onAdjustLyricsOffset(lyricsOffsetMs + 500) })
                        }
                        if (lyrics.isEmpty()) {
                            Text("Lyrics not available for this track.", color = inkColor.copy(alpha = 0.6f))
                        } else {
                            val adjPos = (posMs + lyricsOffsetMs).coerceAtLeast(0L)
                            val activeIdx = lyrics.indexOfLast { it.timeMs in 1..adjPos }
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                itemsIndexed(lyrics) { i, line ->
                                    val active = i == activeIdx
                                    Column(modifier = Modifier.fillMaxWidth().clickable { if (line.timeMs > 0L) onSeekMs(line.timeMs) }) {
                                        Text(
                                            line.text,
                                            color = if (active) inkColor else inkColor.copy(alpha = 0.64f),
                                            fontSize = if (active) 20.sp else 16.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                        )
                                        if (romanizeLyrics) {
                                            val rom = com.swara.core.lyrics.SwaraLyricsParser.romanizeText(line.text)
                                            if (rom != line.text && rom.isNotBlank()) {
                                                Text(rom, color = primaryColor.copy(alpha = 0.85f), fontSize = 13.sp)
                                            }
                                        }
                                        if (translateLyrics && line.translated.isNotBlank()) {
                                            Text(line.translated, color = Color(0xFF93C5FD).copy(alpha = 0.85f), fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyColumn(modifier = Modifier.widthIn(max = 640.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(queue) { idx, qTrack ->
                            val isCur = qTrack.id == track.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCur) primaryColor.copy(alpha = 0.2f) else cardColor)
                                    .clickable { onPlayQueueIdx(idx) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CenteredText("${idx + 1}", inkColor.copy(alpha = 0.64f), 12.sp)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    CenteredText(qTrack.title, inkColor, 14.sp, if (isCur) FontWeight.Bold else FontWeight.Medium)
                                    CenteredText(qTrack.artist, inkColor.copy(alpha = 0.6f), 12.sp)
                                }
                                IconButton(onClick = { onRemoveQueueIdx(idx) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Close, "Remove from queue", tint = inkColor.copy(alpha = 0.65f), modifier = Modifier.size(16.dp))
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
private fun ShelfArrowButton(
    icon: ImageVector,
    cardColor: Color,
    primaryColor: Color,
    inkColor: Color,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bg by animateColorAsState(if (hovered) primaryColor.copy(alpha = 0.28f) else cardColor, tween(140))
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(bg)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interactionSource)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = inkColor, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun Collage2x2CardShelf(
    title: String,
    tracks: List<DesktopTrack>,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onPlay: (List<DesktopTrack>, Int) -> Unit,
) {
    val rowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val groups = remember(tracks) {
        if (tracks.size < 4) emptyList()
        else (0 until 10).map { i ->
            (0 until 4).map { j -> tracks[(i * 2 + j) % tracks.size] }
        }
    }
    val mixNames = listOf("Indo 2000an", "Top 40 Mix", "Chill Vibes", "Late Night Drive", "Acoustic Picks", "Weekend Mix", "Focus Flow", "Daily Mix", "Sing Along", "Fresh Finds")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = inkColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShelfArrowButton(Icons.Rounded.ChevronLeft, cardColor, primaryColor, inkColor) {
                    scope.launch { rowState.animateScrollToItem((rowState.firstVisibleItemIndex - 2).coerceAtLeast(0)) }
                }
                ShelfArrowButton(Icons.Rounded.ChevronRight, cardColor, primaryColor, inkColor) {
                    scope.launch { rowState.animateScrollToItem((rowState.firstVisibleItemIndex + 2).coerceAtMost((groups.size - 1).coerceAtLeast(0))) }
                }
            }
        }
        LazyRow(state = rowState, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            itemsIndexed(groups) { idx, grp ->
                Column(
                    modifier = Modifier.width(142.dp).pointerHoverIcon(PointerIcon.Hand).clickable { onPlay(grp, 0) },
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(modifier = Modifier.size(142.dp).clip(RoundedCornerShape(10.dp)).background(cardColor)) {
                        for (r in 0..1) {
                            Row(Modifier.weight(1f)) {
                                for (c in 0..1) {
                                    val cellTrack = grp[r * 2 + c]
                                    val bmp = rememberArtwork(cellTrack.artworkUrl, cellTrack.id)
                                    Box(Modifier.weight(1f).fillMaxHeight().background(cardColor)) {
                                        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                }
                            }
                        }
                    }
                    CenteredText(mixNames.getOrElse(idx) { "Community Mix ${idx + 1}" }, inkColor, 13.sp, FontWeight.SemiBold)
                    CenteredText("${grp.first().artist} & more", inkColor.copy(alpha = 0.65f), 11.sp)
                }
            }
        }
    }
}

@Composable
private fun EditorialTallCardShelf(
    title: String,
    tracks: List<DesktopTrack>,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onPlay: (List<DesktopTrack>, Int) -> Unit,
) {
    val rowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val palette = listOf(Color(0xFF9D174D), Color(0xFF4338CA), Color(0xFF0F766E), Color(0xFFB45309), Color(0xFF1D4ED8))
    val titles = listOf("Trending 20", "Top 100 Hits", "Daily Viral", "Global Charts", "Editors' Picks", "Night Session", "Rising Stars", "Pure Acoustic")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = inkColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShelfArrowButton(Icons.Rounded.ChevronLeft, cardColor, primaryColor, inkColor) {
                    scope.launch { rowState.animateScrollToItem((rowState.firstVisibleItemIndex - 2).coerceAtLeast(0)) }
                }
                ShelfArrowButton(Icons.Rounded.ChevronRight, cardColor, primaryColor, inkColor) {
                    scope.launch { rowState.animateScrollToItem((rowState.firstVisibleItemIndex + 2).coerceAtMost((tracks.size - 1).coerceAtLeast(0))) }
                }
            }
        }
        LazyRow(state = rowState, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            itemsIndexed(tracks) { idx, tr ->
                val bmp = rememberArtwork(tr.artworkUrl, tr.id)
                val accent = palette[idx % palette.size]
                val label = titles.getOrElse(idx) { tr.title }
                Box(
                    modifier = Modifier
                        .width(168.dp)
                        .height(216.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(accent, Color(0xFF0D1524))))
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onPlay(tracks, idx) }
                        .padding(12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        CenteredText("SWARA CHARTS", Color.White.copy(alpha = 0.8f), 10.sp, FontWeight.Bold)
                        Box(Modifier.size(96.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.3f))) {
                            if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            CenteredText(label, Color.White, 14.sp, FontWeight.Bold)
                            CenteredText("Playlist • ${tr.artist}", Color.White.copy(alpha = 0.78f), 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WideBannerGridShelf(
    title: String,
    tracks: List<DesktopTrack>,
    cardColor: Color,
    inkColor: Color,
    onPlay: (List<DesktopTrack>, Int) -> Unit,
) {
    val cols = remember(tracks) { tracks.chunked(2) }
    val tints = listOf(Color(0xFF3E3019), Color(0xFF1E3242), Color(0xFF381E3E), Color(0xFF283A1C), Color(0xFF1A3A3A), Color(0xFF3E1E1E))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = inkColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(cols) { cIdx, pair ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEachIndexed { rIdx, tr ->
                        val bmp = rememberArtwork(tr.artworkUrl, tr.id)
                        val globalIdx = tracks.indexOf(tr).coerceAtLeast(0)
                        val bg = tints[(cIdx * 2 + rIdx) % tints.size]
                        Row(
                            modifier = Modifier
                                .width(276.dp)
                                .height(66.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { onPlay(tracks, globalIdx) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(66.dp).background(cardColor)) {
                                if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                CenteredText(tr.title, Color.White, 13.sp, FontWeight.Bold)
                                CenteredText("Playlist • ${tr.artist}", Color.White.copy(alpha = 0.78f), 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularArtistShelf(
    title: String,
    artists: List<DesktopTrack>,
    artistImages: Map<String, String> = emptyMap(),
    cardColor: Color,
    primaryColor: Color,
    inkColor: Color,
    onSelectArtist: (String) -> Unit,
) {
    val rowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = inkColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShelfArrowButton(Icons.Rounded.ChevronLeft, cardColor, primaryColor, inkColor) {
                    scope.launch { rowState.animateScrollToItem((rowState.firstVisibleItemIndex - 2).coerceAtLeast(0)) }
                }
                ShelfArrowButton(Icons.Rounded.ChevronRight, cardColor, primaryColor, inkColor) {
                    scope.launch { rowState.animateScrollToItem((rowState.firstVisibleItemIndex + 2).coerceAtMost((artists.size - 1).coerceAtLeast(0))) }
                }
            }
        }
        LazyRow(state = rowState, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            itemsIndexed(artists) { _, tr ->
                val photoUrl = artistImages[tr.artist].orEmpty()
                val bmp = if (photoUrl.isNotBlank()) rememberArtwork(photoUrl, "artist_${tr.artist}") else null
                Column(
                    modifier = Modifier.width(136.dp).pointerHoverIcon(PointerIcon.Hand).clickable { onSelectArtist(tr.artist) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.size(136.dp).clip(CircleShape).background(cardColor), contentAlignment = Alignment.Center) {
                        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else Icon(Icons.Rounded.Person, null, tint = inkColor.copy(alpha = 0.45f), modifier = Modifier.size(44.dp))
                    }
                    CenteredText(tr.artist, inkColor, 13.sp, FontWeight.SemiBold)
                    CenteredText("Artist", inkColor.copy(alpha = 0.65f), 11.sp)
                }
            }
        }
    }
}

@Composable
private fun SpotlightArtistCardShelf(
    title: String,
    artists: List<DesktopTrack>,
    artistImages: Map<String, String> = emptyMap(),
    cardColor: Color,
    primaryColor: Color,
    inkColor: Color,
    onSelectArtist: (String) -> Unit,
) {
    val accents = listOf(Color(0xFFF97316), Color(0xFFEAB308), Color(0xFF10B981), Color(0xFF3B82F6), Color(0xFFEC4899))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            Text("ESSENTIAL TRACKS FROM AN ARTIST", color = inkColor.copy(alpha = 0.65f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            Text(title, color = inkColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            itemsIndexed(artists) { idx, tr ->
                val photoUrl = artistImages[tr.artist].orEmpty()
                val bmp = if (photoUrl.isNotBlank()) rememberArtwork(photoUrl, "artist_${tr.artist}") else null
                val accent = accents[idx % accents.size]
                Column(
                    modifier = Modifier.width(152.dp).pointerHoverIcon(PointerIcon.Hand).clickable { onSelectArtist(tr.artist) },
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(152.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.verticalGradient(listOf(cardColor, accent.copy(alpha = 0.85f))))
                            .padding(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            CenteredText("SWARA ESSENTIALS", inkColor.copy(alpha = 0.78f), 9.sp, FontWeight.Bold)
                            Box(Modifier.size(82.dp).clip(CircleShape).background(cardColor), contentAlignment = Alignment.Center) {
                                if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                else Icon(Icons.Rounded.Person, null, tint = inkColor.copy(alpha = 0.5f), modifier = Modifier.size(34.dp))
                            }
                            CenteredText(tr.artist, Color.White, 13.sp, FontWeight.Bold)
                        }
                    }
                    CenteredText("The essential tracks of ${tr.artist}", inkColor.copy(alpha = 0.7f), 11.sp)
                }
            }
        }
    }
}

@Composable
private fun LibrarySquareCard(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    fallbackTrackId: String = "",
    fallbackIcon: ImageVector,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    cornerRadiusDp: Int = 12,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bmp = if (!artworkUrl.isNullOrBlank() || fallbackTrackId.isNotBlank()) rememberArtwork(artworkUrl.orEmpty(), fallbackTrackId) else null
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    Column(
        modifier = modifier
            .widthIn(min = 120.dp)
            .clip(shape)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .background(cardColor)
                .border(1.dp, inkColor.copy(alpha = 0.08f), shape),
            contentAlignment = Alignment.Center
        ) {
            if (bmp != null) {
                Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(fallbackIcon, null, tint = inkColor.copy(alpha = 0.72f), modifier = Modifier.size(44.dp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun DownloadsScreenView(
    downloadedTracks: List<DesktopTrack>,
    likedTracks: List<DesktopTrack>,
    currentTrack: DesktopTrack?,
    isPlaying: Boolean,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onPlay: (List<DesktopTrack>, Int) -> Unit,
    onToggleLike: (DesktopTrack) -> Unit,
    onDownloadTrack: (DesktopTrack) -> Unit,
    onSaveToPlaylist: (DesktopTrack) -> Unit,
    showTitle: Boolean = true,
    compactDensity: Boolean = false,
    language: String = "en",
    artistImages: Map<String, String> = emptyMap(),
    onBlockTrack: (DesktopTrack) -> Unit = {},
    onBlockArtist: (String) -> Unit = {},
) {
    val totalMb = remember(downloadedTracks.size) {
        (DesktopStorage.downloadsTotalBytes() / (1024L * 1024L)).toInt()
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (showTitle) {
            Text(SwaraI18n.t("nav_downloads", language), color = inkColor, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(if (downloadedTracks.isNotEmpty()) primaryColor else cardColor)
                    .pointerHoverIcon(if (downloadedTracks.isNotEmpty()) PointerIcon.Hand else PointerIcon.Default)
                    .clickable(enabled = downloadedTracks.isNotEmpty()) { onPlay(downloadedTracks, 0) }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        null,
                        tint = if (downloadedTracks.isNotEmpty()) Color.White else inkColor.copy(alpha = 0.45f),
                        modifier = Modifier.size(18.dp)
                    )
                    CenteredText("Play", if (downloadedTracks.isNotEmpty()) Color.White else inkColor.copy(alpha = 0.45f), 13.sp, FontWeight.Bold)
                }
            }
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(cardColor)
                    .border(1.dp, inkColor.copy(alpha = 0.14f), CircleShape)
                    .pointerHoverIcon(if (downloadedTracks.isNotEmpty()) PointerIcon.Hand else PointerIcon.Default)
                    .clickable(enabled = downloadedTracks.isNotEmpty()) { onPlay(downloadedTracks.shuffled(), 0) }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Shuffle, null, tint = inkColor.copy(alpha = if (downloadedTracks.isNotEmpty()) 0.9f else 0.45f), modifier = Modifier.size(16.dp))
                    CenteredText("Shuffle", inkColor.copy(alpha = if (downloadedTracks.isNotEmpty()) 0.9f else 0.45f), 13.sp, FontWeight.SemiBold)
                }
            }
            Text(
                "${downloadedTracks.size} tracks  •  $totalMb MB on this computer",
                color = inkColor.copy(alpha = 0.68f),
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
        if (downloadedTracks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SwaraAnimatedLogo(modifier = Modifier.size(64.dp), replayKey = 1)
                    Text("No downloads yet", color = inkColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Click the download button on any track to play it offline on this computer.",
                        color = inkColor.copy(alpha = 0.65f),
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            TrackListView(
                tracks = downloadedTracks,
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                likedTracks = likedTracks,
                downloadedIds = downloadedTracks.map { it.id }.toSet(),
                primaryColor = primaryColor,
                cardColor = cardColor,
                inkColor = inkColor,
                onPlay = onPlay,
                onToggleLike = onToggleLike,
                onDownload = onDownloadTrack,
                onSaveToPlaylist = onSaveToPlaylist,
                onBlockTrack = onBlockTrack,
                onBlockArtist = onBlockArtist,
                compactDensity = compactDensity,
            )
        }
    }
}

private enum class SettingsTab(
    val label: String,
    val subtitle: String,
    val group: String,
    val icon: ImageVector,
    val labelKey: String,
    val subKey: String,
    val groupKey: String,
) {
    APPEARANCE("Appearance", "Theme, zoom and player style", "Interface", Icons.Rounded.Palette, "tab_appearance", "sub_appearance", "grp_interface"),
    CONTENT("Content", "Language, feed, filtering", "Interface", Icons.Rounded.Public, "tab_content", "sub_content", "grp_interface"),
    PLAYER("Player and audio", "Audio, speed, queue", "Playback", Icons.Rounded.PlayArrow, "tab_player", "sub_player", "grp_playback"),
    LYRICS("Lyrics", "Preview, offset, font size", "Playback", Icons.Rounded.Lyrics, "tab_lyrics", "sub_lyrics", "grp_playback"),
    PRIVACY("Privacy", "History, window & Discord", "Privacy & security", Icons.Rounded.Security, "tab_privacy", "sub_privacy", "grp_privacy"),
    STORAGE("Storage", "Downloads & local files", "Storage & data", Icons.Rounded.Storage, "tab_storage", "sub_storage", "grp_storage"),
    BACKUP("Backup & import", "QR sync, export & import", "Storage & data", Icons.Rounded.Backup, "tab_backup", "sub_backup", "grp_storage"),
    SYSTEM("System", "Window & keyboard shortcuts", "System & extras", Icons.Rounded.Computer, "tab_system", "sub_system", "grp_app"),
    DYNAMIC_ISLAND("Dynamic Island", "Floating pill & elements", "System & extras", Icons.Rounded.PictureInPictureAlt, "tab_island", "sub_island", "grp_app"),
    UPDATES("Updates", "Version check & release notes", "Application & about", Icons.Rounded.Update, "tab_updates", "sub_updates", "grp_app"),
    ABOUT("About Swara", "Developer, links & license", "Application & about", Icons.Rounded.Info, "tab_about", "sub_about", "grp_app"),
}

@Composable
fun DesktopSettingsView(
    state: PersistedDesktopState,
    soundStyle: String,
    eqPreset: String,
    sleepRemainingSec: Int,
    dynamicIslandEnabled: Boolean,
    dynamicArtColorEnabled: Boolean,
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
    recentSearchCount: Int,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onUpdateState: ((PersistedDesktopState) -> PersistedDesktopState) -> Unit,
    onCountryChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit = {},
    onOpenEq: () -> Unit,
    onOpenSoundStyle: () -> Unit,
    onToggleDynamicIsland: () -> Unit,
    onToggleDynamicArtColor: () -> Unit,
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
    onOpenQrSync: () -> Unit,
    onCycleSleep: () -> Unit,
    onClearDownloads: () -> Unit,
    onClearHistory: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onClearImageCache: () -> Unit = {},
    imageCacheMb: Double = 0.0,
    onImportPlaylistUrl: () -> Unit = {},
    onImportPlaylistFile: () -> Unit = {},
    onCheckUpdates: () -> Unit = {},
    updateStatusText: String = "Swara Desktop 1.0.0 (Up to date)",
    automixEnabled: Boolean = false,
    onToggleAutomix: () -> Unit = {},
    webDavConfig: WebDavConfig = WebDavConfig(),
    onSaveWebDav: (WebDavConfig) -> Unit = {},
    dlnaDevices: List<DesktopDlnaDevice> = emptyList(),
    onScanDlna: () -> Unit = {},
    onCastToDlna: (DesktopDlnaDevice) -> Unit = {},
) {
    var activeTab by remember { mutableStateOf(SettingsTab.APPEARANCE) }
    var settingsSearch by remember { mutableStateOf("") }
    var showDevDialog by remember { mutableStateOf(false) }
    var showLogsDialog by remember { mutableStateOf(false) }
    var showBlocklistDialog by remember { mutableStateOf(false) }
    var showAddSourceDialog by remember { mutableStateOf(false) }
    var showWebDavDialog by remember { mutableStateOf(false) }

    val lang = state.language
    val sq = settingsSearch.trim().lowercase()
    val filteredTabs = remember(sq, lang) {
        if (sq.isEmpty()) SettingsTab.entries
        else SettingsTab.entries.filter {
            it.label.lowercase().contains(sq) || it.subtitle.lowercase().contains(sq) || it.group.lowercase().contains(sq) ||
                SwaraI18n.t(it.labelKey, lang).lowercase().contains(sq) ||
                SwaraI18n.t(it.subKey, lang).lowercase().contains(sq)
        }.ifEmpty { SettingsTab.entries }
    }
    LaunchedEffect(filteredTabs) {
        if (activeTab !in filteredTabs) activeTab = filteredTabs.first()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val showRail = maxWidth >= 760.dp
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            if (showRail) {
                Column(
                    modifier = Modifier
                        .width(248.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(cardColor)
                        .border(1.dp, inkColor.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = settingsSearch,
                        onValueChange = { settingsSearch = it },
                        placeholder = { Text(SwaraI18n.t("search_settings", lang), fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = inkColor.copy(alpha = 0.65f), modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val grouped = filteredTabs.groupBy { SwaraI18n.t(it.groupKey, lang) }
                        grouped.forEach { (groupName, tabs) ->
                            item {
                                Text(
                                    groupName,
                                    color = primaryColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 4.dp)
                                )
                            }
                            items(tabs, key = { it.name }) { tab ->
                                val selected = activeTab == tab
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) primaryColor.copy(alpha = 0.18f) else Color.Transparent)
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .clickable { activeTab = tab }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        tab.icon,
                                        null,
                                        tint = if (selected) primaryColor else inkColor.copy(alpha = 0.7f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            SwaraI18n.t(tab.labelKey, lang),
                                            color = if (selected) inkColor else inkColor.copy(alpha = 0.86f),
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            SwaraI18n.t(tab.subKey, lang),
                                            color = inkColor.copy(alpha = 0.58f),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(SwaraI18n.t(activeTab.labelKey, lang), color = inkColor, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                if (!showRail) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filteredTabs.forEach { tab ->
                            SwaraChip(SwaraI18n.t(tab.labelKey, lang), activeTab == tab, primaryColor, cardColor, inkColor, onClick = { activeTab = tab })
                        }
                    }
                }

                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val twoCols = maxWidth >= 780.dp
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        when (activeTab) {
                            SettingsTab.APPEARANCE -> {
                                item {
                                    SettingsTwoColumn(
                                        twoColumns = twoCols,
                                        left = {
                                            SettingsGroupCard(SwaraI18n.t("sec_theme_colors", lang), cardColor, inkColor) {
                                                SettingsSegmentRow("Theme mode", listOf("auto" to "Auto", "dark" to "Dark", "amoled" to "AMOLED", "light" to "Light"), state.themeMode, primaryColor, inkColor) { m ->
                                                    onUpdateState { it.copy(themeMode = m) }
                                                }
                                                SettingsToggleRow("Colors from song artwork", "Tint theme glow with current track artwork", dynamicArtColorEnabled, primaryColor, inkColor) {
                                                    onToggleDynamicArtColor()
                                                }
                                                SettingsSegmentRow("Palette style", listOf("tonal" to "Tonal", "vibrant" to "Vibrant", "expressive" to "Expressive", "mono" to "Mono"), state.paletteStyle, primaryColor, inkColor) { p ->
                                                    onUpdateState { it.copy(paletteStyle = p) }
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                                    BUILTIN_ACCENTS.forEach { acc ->
                                                        val sel = state.customAccentArgb == 0L && state.accentId == acc.id
                                                        Row(
                                                            modifier = Modifier
                                                                .height(30.dp)
                                                                .clip(CircleShape)
                                                                .background(if (sel) acc.primary.copy(alpha = 0.22f) else Color.Transparent)
                                                                .border(1.2.dp, if (sel) acc.primary else inkColor.copy(alpha = 0.18f), CircleShape)
                                                                .pointerHoverIcon(PointerIcon.Hand)
                                                                .clickable { onUpdateState { it.copy(accentId = acc.id, customAccentArgb = 0L) } }
                                                                .padding(horizontal = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Box(Modifier.size(9.dp).clip(CircleShape).background(acc.primary))
                                                            CenteredText(acc.name, inkColor, 11.sp)
                                                        }
                                                    }
                                                }
                                                SwaraColorWheelPicker(
                                                    selectedColor = primaryColor,
                                                    inkColor = inkColor,
                                                    onColorSelected = { col ->
                                                        val argb = col.toArgb().toLong() and 0xFFFFFFFFL
                                                        onUpdateState { it.copy(customAccentArgb = argb) }
                                                    }
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Font / Text Color", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                    if (state.customInkArgb != 0L) {
                                                        SwaraOutlinedButton("Reset", inkColor, onClick = {
                                                            onUpdateState { it.copy(customInkArgb = 0L) }
                                                        })
                                                    }
                                                }
                                                SwaraColorWheelPicker(
                                                    selectedColor = inkColor,
                                                    inkColor = inkColor,
                                                    onColorSelected = { col ->
                                                        val argb = col.toArgb().toLong() and 0xFFFFFFFFL
                                                        onUpdateState { it.copy(customInkArgb = argb) }
                                                    }
                                                )
                                                SettingsToggleRow("UI enhancements", "Rounder artwork & animated playing indicators", state.uiEnhancements, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(uiEnhancements = v) }
                                                }
                                            }
                                            SettingsGroupCard(SwaraI18n.t("sec_home_nav", lang), cardColor, inkColor) {
                                                SettingsSegmentRow("Start page", listOf("home" to "Home", "library" to "Library", "history" to "History"), state.startPage, primaryColor, inkColor) { p ->
                                                    onUpdateState { it.copy(startPage = p) }
                                                }
                                                SettingsToggleRow("Show greeting on Home", "Displays time-based welcome header", state.showGreetingOnHome, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(showGreetingOnHome = v) }
                                                }
                                                SettingsToggleRow("Show Recently Played shelf", "Quick access row on Home screen", state.showRecentOnHome, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(showRecentOnHome = v) }
                                                }
                                            }
                                        },
                                        right = {
                                            SettingsGroupCard(SwaraI18n.t("sec_display_layout", lang), cardColor, inkColor) {
                                                SettingsSegmentRow(
                                                    "Display density (Ctrl +/-/0)",
                                                    listOf(0.8f to "80%", 0.9f to "90%", 1.0f to "100%", 1.1f to "110%", 1.2f to "120%"),
                                                    listOf(0.8f, 0.9f, 1.0f, 1.1f, 1.2f).minByOrNull { kotlin.math.abs(it - state.uiZoomScale) } ?: 1.0f,
                                                    primaryColor,
                                                    inkColor
                                                ) { z -> onUpdateState { it.copy(uiZoomScale = z) } }
                                                SettingsSegmentRow("Library grid columns", listOf(3 to "3", 4 to "4", 5 to "5", 6 to "6"), state.libraryGridColumns, primaryColor, inkColor) { c ->
                                                    onUpdateState { it.copy(libraryGridColumns = c) }
                                                }
                                                SettingsSegmentRow("List density", listOf(false to "Cozy", true to "Compact"), state.listDensityCompact, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(listDensityCompact = v) }
                                                }
                                                SettingsSegmentRow("Card corner radius", listOf("sharp" to "Sharp", "medium" to "Medium", "round" to "Round"), state.cardCornerStyle, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(cardCornerStyle = v) }
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            SettingsTab.PLAYER -> {
                                item {
                                    SettingsTwoColumn(
                                        twoColumns = twoCols,
                                        left = {
                                            SettingsGroupCard("General & Speed", cardColor, inkColor) {
                                                SettingsSegmentRow("Audio quality", listOf("lossless" to "Max / Hi-Res", "high" to "256k", "medium" to "128k", "low" to "Saver"), state.audioQuality, primaryColor, inkColor) { q ->
                                                    onUpdateState { it.copy(audioQuality = q) }
                                                }
                                                SettingsSegmentRow("Seek duration", listOf(5 to "5s", 10 to "10s", 15 to "15s", 30 to "30s"), state.seekDurationSec, primaryColor, inkColor) { s ->
                                                    onUpdateState { it.copy(seekDurationSec = s) }
                                                }
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text("Playback speed", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                        Text("${"%.2f".format(state.playbackSpeed)}x", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    SwaraSlider(
                                                        value = state.playbackSpeed,
                                                        onValueChange = { sp ->
                                                            val snapped = (kotlin.math.round(sp * 20f) / 20f).coerceIn(0.5f, 2.0f)
                                                            onUpdateState { it.copy(playbackSpeed = snapped) }
                                                            onPlaybackSpeedChange(snapped)
                                                        },
                                                        valueRange = 0.5f..2.0f,
                                                        primaryColor = primaryColor,
                                                        inkColor = inkColor,
                                                    )
                                                }
                                                SettingsToggleRow("Skip silence", "Fast forward through silent parts of songs", skipSilenceEnabled, primaryColor, inkColor) {
                                                    onToggleSkipSilence()
                                                }
                                                SettingsToggleRow("Automix (S-Curve Crossfade)", "Smooth beat-aware transitions between songs", automixEnabled, primaryColor, inkColor) {
                                                    onToggleAutomix()
                                                }
                                                SettingsToggleRow("Skip to next song on error", "Continue playback when a song fails to play", state.skipOnError, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(skipOnError = v) }
                                                }
                                                SettingsToggleRow("Keep paused when changing songs", "Stay paused when selecting another track", state.keepPausedOnTrackChange, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(keepPausedOnTrackChange = v) }
                                                }
                                                SettingsToggleRow("SponsorBlock", "Auto-skip non-music segments (intro, outro, sponsor)", state.sponsorBlockEnabled, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(sponsorBlockEnabled = v) }
                                                }
                                                SettingsToggleRow("Direct source stream", "Stream directly from addon/NAS source when available", state.directSourceStream, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(directSourceStream = v) }
                                                }
                                            }
                                            SettingsGroupCard("Controls & Queue", cardColor, inkColor) {
                                                SettingsToggleRow("Autoplay similar tracks", "Continue with related songs when queue ends", state.autoplaySimilar, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(autoplaySimilar = v) }
                                                }
                                                SettingsToggleRow("Stop after current track", "Pause automatically when track finishes", stopAfterThisTrack, primaryColor, inkColor) {
                                                    onToggleStopAfterTrack()
                                                }
                                                SettingsSegmentRow(
                                                    "Volume on startup",
                                                    listOf(-1f to "Last", 0.3f to "30%", 0.5f to "50%", 0.7f to "70%", 1.0f to "100%"),
                                                    state.startupVolume,
                                                    primaryColor,
                                                    inkColor
                                                ) { v -> onUpdateState { it.copy(startupVolume = v) } }
                                                SettingsSegmentRow(
                                                    "Previous restarts track",
                                                    listOf(0 to "Never", 3 to "3s", 5 to "5s", 10 to "10s"),
                                                    state.prevRestartsAfterSec,
                                                    primaryColor,
                                                    inkColor
                                                ) { s -> onUpdateState { it.copy(prevRestartsAfterSec = s) } }
                                                SettingsToggleRow("Squiggly progress bar", "Animated wave seekbar while playing", state.squigglySeekbar, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(squigglySeekbar = v) }
                                                }
                                            }
                                        },
                                        right = {
                                            SettingsGroupCard("Sound & Output", cardColor, inkColor) {
                                                SettingsActionRow("Sound style", soundStyle, "Choose", cardColor, inkColor, onOpenSoundStyle)
                                                SettingsActionRow("SwaraEQ", eqPreset, "Open", cardColor, inkColor, onOpenEq)
                                                SettingsActionRow("Sleep timer", if (sleepRemainingSec > 0) "${sleepRemainingSec / 60}m left" else "Off", "Cycle", cardColor, inkColor, onCycleSleep)
                                                SettingsToggleRow("Bit-Perfect DAC mode", "Bypass software resampling when available", bitPerfectEnabled, primaryColor, inkColor) {
                                                    onToggleBitPerfect()
                                                }
                                                if (audioOutputDevices.isNotEmpty()) {
                                                    Text("Output audio device", color = inkColor.copy(alpha = 0.68f), fontSize = 11.sp)
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                                        audioOutputDevices.take(5).forEach { dev ->
                                                            SwaraChip(dev.take(24), selectedAudioDevice == dev, primaryColor, Color.Transparent, inkColor, onClick = { onSelectAudioDevice(dev) })
                                                        }
                                                    }
                                                }
                                                SettingsActionRow(
                                                    "DLNA / UPnP Network Cast",
                                                    if (dlnaDevices.isEmpty()) "Scan Wi-Fi/LAN for speakers & TVs" else "${dlnaDevices.size} device(s) found — tap below to cast",
                                                    "Scan LAN",
                                                    cardColor,
                                                    inkColor,
                                                    onScanDlna
                                                )
                                                if (dlnaDevices.isNotEmpty()) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                                        dlnaDevices.forEach { dev ->
                                                            SwaraChip(dev.name.take(24), false, primaryColor, Color.Transparent, inkColor, onClick = { onCastToDlna(dev) })
                                                        }
                                                    }
                                                }
                                            }
                                            SettingsGroupCard("WebDAV / NAS Music Server", cardColor, inkColor) {
                                                SettingsToggleRow("Enable WebDAV source", "Stream FLAC/WAV/DSD from your own WebDAV/NAS folder", webDavConfig.enabled, primaryColor, inkColor) { v ->
                                                    onSaveWebDav(webDavConfig.copy(enabled = v))
                                                }
                                                SettingsActionRow(
                                                    "Server configuration",
                                                    webDavConfig.baseUrl.ifBlank { "Not configured" },
                                                    "Configure",
                                                    cardColor,
                                                    inkColor
                                                ) { showWebDavDialog = true }
                                            }
                                            SettingsGroupCard("Lossless Audio Sources (BitChord Addon)", cardColor, inkColor) {
                                                SettingsToggleRow("JioSaavn 320kbps source", "Try JioSaavn high-bitrate stream before YouTube fallback", state.jioSaavnEnabled, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(jioSaavnEnabled = v) }
                                                }
                                                SettingsActionRow(
                                                    "External FLAC / Hi-Res Server",
                                                    if (sourceModules.isEmpty()) "Optional: add a HiFi/BitChord addon URL for FLAC streaming" else "${sourceModules.size} source(s) configured",
                                                    "Add URL",
                                                    cardColor,
                                                    inkColor
                                                ) { showAddSourceDialog = true }
                                                sourceModules.forEach { mod ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(inkColor.copy(alpha = 0.05f))
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(mod.name, color = inkColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            Text("${mod.lastStatus} • ${mod.endpointTemplate}", color = inkColor.copy(alpha = 0.58f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        }
                                                        SwaraOutlinedButton("Test", inkColor, onClick = { onTestSourceModule(mod.id) })
                                                        Switch(checked = mod.enabled, onCheckedChange = { onToggleSourceModule(mod.id) })
                                                        IconButton(onClick = { onDeleteSourceModule(mod.id) }, modifier = Modifier.size(28.dp)) {
                                                            Icon(Icons.Rounded.Delete, "Delete", tint = inkColor.copy(alpha = 0.65f), modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            SettingsTab.LYRICS -> {
                                item {
                                    SettingsGroupCard("Live Lyrics Preview", cardColor, inkColor) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Brush.verticalGradient(listOf(primaryColor.copy(alpha = 0.16f), cardColor)))
                                                .padding(18.dp)
                                        ) {
                                            val prevAlign = when (state.lyricsAlignment) {
                                                "start" -> androidx.compose.ui.text.style.TextAlign.Start
                                                "end" -> androidx.compose.ui.text.style.TextAlign.End
                                                else -> androidx.compose.ui.text.style.TextAlign.Center
                                            }
                                            val activePrevAlign = when (state.lyricsActiveAlignment) {
                                                "start" -> androidx.compose.ui.text.style.TextAlign.Start
                                                "end" -> androidx.compose.ui.text.style.TextAlign.End
                                                else -> androidx.compose.ui.text.style.TextAlign.Center
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy((6 * state.lyricsLineSpacing).dp), modifier = Modifier.fillMaxWidth()) {
                                                Text(
                                                    "We're no strangers to love",
                                                    color = inkColor.copy(alpha = if (state.lyricsProgressiveBlur) 0.35f else if (state.lyricsBlurInactive) 0.28f else 0.55f),
                                                    fontSize = (state.lyricsTextSize * 0.72f).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = prevAlign,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Text(
                                                    "You know the rules and so do I",
                                                    color = primaryColor,
                                                    fontSize = (state.lyricsTextSize * 0.85f).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = activePrevAlign,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Text(
                                                    "A full commitment's what I'm thinkin' of",
                                                    color = inkColor.copy(alpha = if (state.lyricsProgressiveBlur) 0.22f else if (state.lyricsBlurInactive) 0.28f else 0.55f),
                                                    fontSize = (state.lyricsTextSize * 0.72f).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = prevAlign,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                                item {
                                    SettingsTwoColumn(
                                        twoColumns = twoCols,
                                        left = {
                                            SettingsGroupCard("Lyrics Behavior", cardColor, inkColor) {
                                                SettingsToggleRow("Auto-scroll lyrics", "Scroll synced lyrics automatically with playback", state.autoScrollLyrics, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(autoScrollLyrics = v) }
                                                }
                                                SettingsToggleRow("Tap lyrics to seek", "Click any lyric line to jump to that timestamp", state.tapLyricsToSeek, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(tapLyricsToSeek = v) }
                                                }
                                                SettingsToggleRow("Romanize lyrics", "Show Latin transliteration for CJK / non-Latin scripts", state.romanizeLyrics, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(romanizeLyrics = v) }
                                                }
                                                SettingsToggleRow("Translate lyrics", "Auto-translate lyrics into app language (${state.language})", state.translateLyrics, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(translateLyrics = v) }
                                                }
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text("Global lyrics offset", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                        Text("${state.lyricsOffsetMs} ms", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    SwaraSlider(
                                                        value = state.lyricsOffsetMs.toFloat(),
                                                        onValueChange = { ms -> onUpdateState { it.copy(lyricsOffsetMs = (ms.toInt() / 50) * 50) } },
                                                        valueRange = -2000f..2000f,
                                                        primaryColor = primaryColor,
                                                        inkColor = inkColor,
                                                    )
                                                }
                                            }
                                        },
                                        right = {
                                            SettingsGroupCard("Lyrics Display", cardColor, inkColor) {
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text("Lyrics text size", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                        Text("${state.lyricsTextSize} sp", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    SwaraSlider(
                                                        value = state.lyricsTextSize.toFloat(),
                                                        onValueChange = { sz -> onUpdateState { it.copy(lyricsTextSize = sz.toInt()) } },
                                                        valueRange = 20f..40f,
                                                        primaryColor = primaryColor,
                                                        inkColor = inkColor,
                                                    )
                                                }
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text("Lyrics line spacing", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                        Text("${"%.1f".format(state.lyricsLineSpacing)}x", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    SwaraSlider(
                                                        value = state.lyricsLineSpacing,
                                                        onValueChange = { ls -> onUpdateState { it.copy(lyricsLineSpacing = (kotlin.math.round(ls * 10f) / 10f)) } },
                                                        valueRange = 1.0f..2.0f,
                                                        primaryColor = primaryColor,
                                                        inkColor = inkColor,
                                                    )
                                                }
                                                SettingsToggleRow("Progressive lyrics blur", "Gradually fade lines farther from the active lyric", state.lyricsProgressiveBlur, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(lyricsProgressiveBlur = v) }
                                                }
                                                SettingsToggleRow("Dim inactive lines", "Softly fade non-active lyrics lines", state.lyricsBlurInactive, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(lyricsBlurInactive = v) }
                                                }
                                                SettingsSegmentRow("Lyrics alignment", listOf("start" to "Left", "center" to "Center", "end" to "Right"), state.lyricsAlignment, primaryColor, inkColor) { a ->
                                                    onUpdateState { it.copy(lyricsAlignment = a) }
                                                }
                                                SettingsSegmentRow("Active line alignment", listOf("start" to "Left", "center" to "Center", "end" to "Right"), state.lyricsActiveAlignment, primaryColor, inkColor) { a ->
                                                    onUpdateState { it.copy(lyricsActiveAlignment = a) }
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            SettingsTab.CONTENT -> {
                                item {
                                    SettingsTwoColumn(
                                        twoColumns = twoCols,
                                        left = {
                                            SettingsGroupCard(SwaraI18n.t("sec_region_lang", lang), cardColor, inkColor) {
                                                var countryMenuExpanded by remember { mutableStateOf(false) }
                                                var languageMenuExpanded by remember { mutableStateOf(false) }
                                                val currentCountryName = SUPPORTED_REGIONS.firstOrNull { it.first == state.country }?.second ?: state.country
                                                val currentLanguageName = SUPPORTED_LANGUAGES.firstOrNull { it.first == state.language }?.second ?: state.language

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(SwaraI18n.t("lbl_country", lang), color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                    Box {
                                                        Row(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(inkColor.copy(alpha = 0.08f))
                                                                .border(1.dp, inkColor.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                                                .pointerHoverIcon(PointerIcon.Hand)
                                                                .clickable { countryMenuExpanded = true }
                                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(currentCountryName, color = inkColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = inkColor.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                                        }
                                                        DropdownMenu(
                                                            expanded = countryMenuExpanded,
                                                            onDismissRequest = { countryMenuExpanded = false }
                                                        ) {
                                                            SUPPORTED_REGIONS.forEach { (code, name) ->
                                                                DropdownMenuItem(
                                                                    text = { Text("$name ($code)", fontWeight = if (state.country == code) FontWeight.Bold else FontWeight.Normal) },
                                                                    onClick = {
                                                                        countryMenuExpanded = false
                                                                        onCountryChange(code)
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(SwaraI18n.t("lbl_language", lang), color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                    Box {
                                                        Row(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(inkColor.copy(alpha = 0.08f))
                                                                .border(1.dp, inkColor.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                                                .pointerHoverIcon(PointerIcon.Hand)
                                                                .clickable { languageMenuExpanded = true }
                                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(currentLanguageName, color = inkColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = inkColor.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                                        }
                                                        DropdownMenu(
                                                            expanded = languageMenuExpanded,
                                                            onDismissRequest = { languageMenuExpanded = false }
                                                        ) {
                                                            SUPPORTED_LANGUAGES.forEach { (code, name) ->
                                                                DropdownMenuItem(
                                                                    text = { Text(name, fontWeight = if (state.language == code) FontWeight.Bold else FontWeight.Normal) },
                                                                    onClick = {
                                                                        languageMenuExpanded = false
                                                                        onLanguageChange(code)
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        right = {
                                            SettingsGroupCard(SwaraI18n.t("sec_filtering", lang), cardColor, inkColor) {
                                                SettingsToggleRow("Hide explicit content", "Filter explicit songs from browsing, search & playback", hideExplicit, primaryColor, inkColor) {
                                                    onToggleHideExplicit()
                                                }
                                                SettingsToggleRow("Hide video songs", "Hide official video / MV versions in search results", state.hideVideoSongs, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(hideVideoSongs = v) }
                                                }
                                                SettingsToggleRow("Block known AI-generated artists", "Reduce synthetic tracks in recommendations", hideAiTracks, primaryColor, inkColor) {
                                                    onToggleHideAi()
                                                }
                                                SettingsToggleRow("Hide short songs", "Skip previews & short clips under min duration", state.hideShortSongs, primaryColor, inkColor) { v ->
                                                    onUpdateState { it.copy(hideShortSongs = v) }
                                                }
                                                if (state.hideShortSongs) {
                                                    SettingsSegmentRow("Minimum song duration", listOf(15 to "15s", 30 to "30s", 60 to "60s"), state.minSongDurationSec, primaryColor, inkColor) { s ->
                                                        onUpdateState { it.copy(minSongDurationSec = s) }
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                    SettingsTab.STORAGE -> {
                        item {
                            val mb = downloadsBytes / (1024.0 * 1024.0)
                            var cacheRev by remember { mutableStateOf(0) }
                            val songCacheMb = remember(cacheRev) { DesktopStorage.songCacheBytes() / (1024.0 * 1024.0) }
                            val freeGb = remember { DesktopStorage.baseDir.usableSpace / (1024.0 * 1024.0 * 1024.0) }
                            val totalUsedMb = mb + imageCacheMb + songCacheMb
                            SettingsGroupCard("Storage Overview (${"%.1f".format(totalUsedMb)} MB used • ${"%.1f".format(freeGb)} GB free)", cardColor, inkColor) {
                                val dlFrac = (mb / state.maxSongCacheMb.coerceAtLeast(128)).toFloat().coerceIn(0f, 1f)
                                val scFrac = (songCacheMb / state.maxSongCacheMb.coerceAtLeast(128)).toFloat().coerceIn(0f, 1f)
                                val imgFrac = (imageCacheMb / state.maxImageCacheMb.coerceAtLeast(64)).toFloat().coerceIn(0f, 1f)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Downloads (${state.downloadedTracks.size} tracks)", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text("${"%.1f".format(mb)} MB", color = inkColor.copy(alpha = 0.62f), fontSize = 11.sp)
                                    }
                                    SwaraOutlinedButton("Clear", inkColor, onClick = onClearDownloads)
                                }
                                LinearProgressIndicator(progress = { dlFrac }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = primaryColor, trackColor = inkColor.copy(alpha = 0.12f))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Song streaming cache", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text("${"%.1f".format(songCacheMb)} MB / ${state.maxSongCacheMb} MB", color = inkColor.copy(alpha = 0.62f), fontSize = 11.sp)
                                    }
                                    SwaraOutlinedButton("Clear", inkColor, onClick = { DesktopStorage.clearSongCache(); cacheRev += 1 })
                                }
                                LinearProgressIndicator(progress = { scFrac }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = primaryColor, trackColor = inkColor.copy(alpha = 0.12f))
                                SettingsToggleRow("Enable song streaming cache", "Cache streamed audio locally for instant replay", state.songCacheEnabled, primaryColor, inkColor) { v ->
                                    onUpdateState { it.copy(songCacheEnabled = v) }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Image artwork cache", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text("${"%.1f".format(imageCacheMb)} MB / ${state.maxImageCacheMb} MB", color = inkColor.copy(alpha = 0.62f), fontSize = 11.sp)
                                    }
                                    SwaraOutlinedButton("Clear", inkColor, onClick = onClearImageCache)
                                }
                                LinearProgressIndicator(progress = { imgFrac }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = primaryColor, trackColor = inkColor.copy(alpha = 0.12f))
                            }
                        }
                        item {
                            val mb = downloadsBytes / (1024.0 * 1024.0)
                            SettingsTwoColumn(
                                twoColumns = twoCols,
                                left = {
                                    SettingsGroupCard("Downloads & Folder", cardColor, inkColor) {
                                        SettingsToggleRow("Auto-download liked songs", "Save offline copy when you like a track", state.autoDownloadLiked, primaryColor, inkColor) { v ->
                                            onUpdateState { it.copy(autoDownloadLiked = v) }
                                        }
                                        SettingsActionRow(
                                            "Download location",
                                            DesktopStorage.downloadsDir.absolutePath,
                                            "Open",
                                            cardColor,
                                            inkColor
                                        ) {
                                            runCatching {
                                                if (java.awt.Desktop.isDesktopSupported()) java.awt.Desktop.getDesktop().open(DesktopStorage.downloadsDir)
                                            }
                                        }
                                        SettingsActionRow("Local audio files", "${state.localTracks.size} indexed files (FLAC, MP3, WAV, M4A, OGG)", "Scan Folder", cardColor, inkColor, onScanLocalFolder)
                                    }
                                },
                                right = {
                                    SettingsGroupCard("Cache Limits", cardColor, inkColor) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Max song cache size", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                Text("${state.maxSongCacheMb} MB", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            SwaraSlider(
                                                value = state.maxSongCacheMb.toFloat(),
                                                onValueChange = { s -> onUpdateState { it.copy(maxSongCacheMb = (s.toInt() / 128) * 128) } },
                                                valueRange = 128f..2048f,
                                                primaryColor = primaryColor,
                                                inkColor = inkColor,
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Max image cache size", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                Text("${state.maxImageCacheMb} MB", color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            SwaraSlider(
                                                value = state.maxImageCacheMb.toFloat(),
                                                onValueChange = { s -> onUpdateState { it.copy(maxImageCacheMb = (s.toInt() / 64) * 64) } },
                                                valueRange = 64f..1024f,
                                                primaryColor = primaryColor,
                                                inkColor = inkColor,
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }

                    SettingsTab.PRIVACY -> {
                        item {
                            SettingsTwoColumn(
                                twoColumns = twoCols,
                                left = {
                                    SettingsGroupCard("Listening & Search History", cardColor, inkColor) {
                                        SettingsToggleRow("Pause listening history", "Stop recording new plays to History & Stats", !state.saveListenHistory, primaryColor, inkColor) { paused ->
                                            onUpdateState { it.copy(saveListenHistory = !paused) }
                                        }
                                        SettingsToggleRow("Pause search history", "Stop remembering recent search queries", !state.saveSearchHistory, primaryColor, inkColor) { paused ->
                                            onUpdateState { it.copy(saveSearchHistory = !paused) }
                                        }
                                        SettingsToggleRow("Listening history playlists", "Auto-create Weekly Replay playlist from recent plays", state.autoHistoryPlaylists, primaryColor, inkColor) { v ->
                                            onUpdateState { it.copy(autoHistoryPlaylists = v) }
                                        }
                                        SettingsSegmentRow("History duration", listOf(5 to "5s", 15 to "15s", 30 to "30s", 60 to "60s"), state.historyDurationSec, primaryColor, inkColor) { s ->
                                            onUpdateState { it.copy(historyDurationSec = s) }
                                        }
                                        SettingsActionRow("Clear listening history", "${state.recentTracks.size} tracks recorded", "Clear", cardColor, inkColor, onClearHistory)
                                        SettingsActionRow("Clear search history", "$recentSearchCount recent searches", "Clear", cardColor, inkColor, onClearSearchHistory)
                                        SettingsToggleRow("Hide song title in window", "Keep taskbar/window title as Swara", state.hideTitleInWindow, primaryColor, inkColor) { v ->
                                            onUpdateState { it.copy(hideTitleInWindow = v) }
                                        }
                                    }
                                },
                                right = {
                                    SettingsGroupCard("Blocklists & Diagnostics", cardColor, inkColor) {
                                        SettingsActionRow("Blocked songs & artists", "${state.blockedTrackIds.size} songs • ${state.blockedArtists.size} artists blocked", "Manage", cardColor, inkColor) {
                                            showBlocklistDialog = true
                                        }
                                        SettingsToggleRow("Diagnostic logging", "Save playback & sync diagnostics to local swara.log", state.diagnosticLogging, primaryColor, inkColor) { v ->
                                            onUpdateState { it.copy(diagnosticLogging = v) }
                                        }
                                        SettingsActionRow("Application logs", DesktopStorage.logFile.name, "View Logs", cardColor, inkColor) {
                                            showLogsDialog = true
                                        }
                                        SettingsActionRow("Log folder", DesktopStorage.baseDir.absolutePath, "Open", cardColor, inkColor) {
                                            runCatching {
                                                if (java.awt.Desktop.isDesktopSupported()) java.awt.Desktop.getDesktop().open(DesktopStorage.baseDir)
                                            }
                                        }
                                        SettingsToggleRow("Discord Rich Presence", "Show currently playing track on Discord automatically", discordRpcEnabled, primaryColor, inkColor) {
                                            onToggleDiscordRpc()
                                        }
                                        if (discordRpcEnabled) {
                                            SettingsSegmentRow(
                                                "Discord status format",
                                                listOf("song" to "Song", "artist" to "Artist", "name" to "Swara"),
                                                state.discordStatusFormat,
                                                primaryColor,
                                                inkColor
                                            ) { fmt -> onUpdateState { it.copy(discordStatusFormat = fmt) } }
                                            val previewHeader = when (state.discordStatusFormat) {
                                                "artist" -> "LISTENING TO THE WEEKND"
                                                "name" -> "LISTENING TO SWARA"
                                                else -> "LISTENING TO BLINDING LIGHTS"
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(inkColor.copy(alpha = 0.06f))
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(previewHeader, color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                Text("Blinding Lights", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                Text("by The Weeknd • Swara Desktop", color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp)
                                            }
                                        }
                                    }
                                    SettingsGroupCard("Scrobbling (ListenBrainz & Last.fm)", cardColor, inkColor) {
                                        var lbDraft by remember(listenBrainzToken) { mutableStateOf(listenBrainzToken) }
                                        OutlinedTextField(
                                            value = lbDraft,
                                            onValueChange = { lbDraft = it },
                                            label = { Text("ListenBrainz User Token") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            SwaraOutlinedButton("Save Token", primaryColor, onClick = { onSaveListenBrainzToken(lbDraft) })
                                            SwaraOutlinedButton("Flush Offline", inkColor, onClick = { onFlushScrobbles() })
                                        }
                                        SettingsToggleRow("Last.fm Scrobbling", "Submit plays to Last.fm after 30s / 50%", state.lastFmEnabled, primaryColor, inkColor) { v ->
                                            onUpdateState { it.copy(lastFmEnabled = v) }
                                        }
                                        if (state.lastFmEnabled) {
                                            OutlinedTextField(
                                                value = state.lastFmApiKey,
                                                onValueChange = { v -> onUpdateState { it.copy(lastFmApiKey = v.trim()) } },
                                                label = { Text("Last.fm API Key") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            OutlinedTextField(
                                                value = state.lastFmApiSecret,
                                                onValueChange = { v -> onUpdateState { it.copy(lastFmApiSecret = v.trim()) } },
                                                label = { Text("Last.fm API Secret") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            OutlinedTextField(
                                                value = state.lastFmSessionKey,
                                                onValueChange = { v -> onUpdateState { it.copy(lastFmSessionKey = v.trim()) } },
                                                label = { Text("Last.fm Session Key (sk)") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }

                    SettingsTab.BACKUP -> {
                        item {
                            SettingsTwoColumn(
                                twoColumns = twoCols,
                                left = {
                                    SettingsGroupCard("Backup & Mobile Sync", cardColor, inkColor) {
                                        SettingsActionRow(
                                            "QR Code Sync",
                                            "Transfer Liked Songs & Playlists between Swara Android & Desktop",
                                            "Open QR",
                                            cardColor,
                                            inkColor,
                                            onOpenQrSync
                                        )
                                        SettingsActionRow("Create backup", "Export playlists, liked songs, history & settings (.json)", "Export", cardColor, inkColor, onExportBackup)
                                        SettingsActionRow("Restore backup", "Import Swara JSON backup and merge library", "Import", cardColor, inkColor, onRestoreBackup)
                                    }
                                },
                                right = {
                                    SettingsGroupCard("Playlist Imports", cardColor, inkColor) {
                                        SettingsActionRow("Import from URL", "YouTube, YouTube Music, or Spotify public playlist link", "Import URL", cardColor, inkColor, onImportPlaylistUrl)
                                        SettingsActionRow("Import from file", "Import .m3u, .m3u8, .csv, or .json playlist files", "Choose File", cardColor, inkColor, onImportPlaylistFile)
                                    }
                                }
                            )
                        }
                    }

                    SettingsTab.SYSTEM -> {
                        item {
                            SettingsTwoColumn(
                                twoColumns = twoCols,
                                left = {
                                    SettingsGroupCard("Window & Tray", cardColor, inkColor) {
                                        SettingsToggleRow("Always on top", "Keep Swara Desktop above other windows", state.alwaysOnTop, primaryColor, inkColor) { v ->
                                            onUpdateState { it.copy(alwaysOnTop = v) }
                                        }
                                    }
                                },
                                right = {
                                    SettingsGroupCard("Keyboard Shortcuts", cardColor, inkColor) {
                                        Text("Ctrl + K : Focus Search bar", color = inkColor.copy(alpha = 0.8f), fontSize = 12.sp)
                                        Text("Ctrl + + / - / 0 : Zoom In, Zoom Out, Reset 100%", color = inkColor.copy(alpha = 0.8f), fontSize = 12.sp)
                                        Text("Ctrl + Left / Right : Previous / Next track", color = inkColor.copy(alpha = 0.8f), fontSize = 12.sp)
                                        Text("F11 : Toggle Fullscreen Now Playing", color = inkColor.copy(alpha = 0.8f), fontSize = 12.sp)
                                    }
                                }
                            )
                        }
                    }

                    SettingsTab.DYNAMIC_ISLAND -> {
                        item {
                            SettingsTwoColumn(
                                twoColumns = twoCols,
                                left = {
                                    SettingsGroupCard("Dynamic Island", cardColor, inkColor) {
                                        SettingsToggleRow("Enable Dynamic Island", "Floating compact pill at the top of your screen", dynamicIslandEnabled, primaryColor, inkColor) {
                                            onToggleDynamicIsland()
                                        }
                                        SettingsSegmentRow("Theme", listOf("dark" to "Dark", "light" to "Light", "app" to "App", "artwork" to "Artwork"), state.islandTheme, primaryColor, inkColor) { t ->
                                            onUpdateState { it.copy(islandTheme = t) }
                                        }
                                        SettingsSegmentRow("Artwork shape", listOf("square" to "Square", "circle" to "Circle", "vinyl" to "Vinyl"), state.islandShape, primaryColor, inkColor) { s ->
                                            onUpdateState { it.copy(islandShape = s) }
                                        }
                                        SettingsSegmentRow("Size", listOf("small" to "Small", "medium" to "Medium", "large" to "Large"), state.islandSize, primaryColor, inkColor) { sz ->
                                            onUpdateState { it.copy(islandSize = sz) }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Opacity", color = inkColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                                Text("${(state.islandOpacity * 100).toInt()}%", color = inkColor.copy(alpha = 0.7f), fontSize = 12.sp)
                                            }
                                            SwaraSlider(
                                                value = state.islandOpacity,
                                                onValueChange = { op -> onUpdateState { it.copy(islandOpacity = op) } },
                                                valueRange = 0.4f..1.0f,
                                                primaryColor = primaryColor,
                                                inkColor = inkColor,
                                            )
                                        }
                                    }
                                },
                                right = {
                                    SettingsGroupCard("Visible Elements", cardColor, inkColor) {
                                        SettingsToggleRow("Show artist name", null, state.islandShowArtist, primaryColor, inkColor) { v ->
                                            onUpdateState { it.copy(islandShowArtist = v) }
                                        }
                                        SettingsToggleRow("Show live lyrics line", null, state.islandShowLyrics, primaryColor, inkColor) { v ->
                                            onUpdateState { it.copy(islandShowLyrics = v) }
                                        }
                                        SettingsToggleRow("Show heart / like button", null, state.islandShowHeart, primaryColor, inkColor) { v ->
                                            onUpdateState { it.copy(islandShowHeart = v) }
                                        }
                                        SettingsToggleRow("Show progress bar", null, state.islandShowProgress, primaryColor, inkColor) { v ->
                                            onUpdateState { it.copy(islandShowProgress = v) }
                                        }
                                        SettingsToggleRow("Show equalizer bars", null, state.islandShowEqualizer, primaryColor, inkColor) { v ->
                                            onUpdateState { it.copy(islandShowEqualizer = v) }
                                        }
                                        SettingsActionRow("Reset Dynamic Island", "Restore default appearance & element toggles", "Reset", cardColor, inkColor) {
                                            onUpdateState {
                                                it.copy(
                                                    islandTheme = "artwork",
                                                    islandShape = "square",
                                                    islandSize = "medium",
                                                    islandOpacity = 1.0f,
                                                    islandShowArtist = true,
                                                    islandShowLyrics = true,
                                                    islandShowHeart = true,
                                                    islandShowProgress = true,
                                                    islandShowEqualizer = true,
                                                )
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }

                    SettingsTab.UPDATES -> {
                        item {
                            SettingsTwoColumn(
                                twoColumns = twoCols,
                                left = {
                                    SettingsGroupCard("Swara Updates", cardColor, inkColor) {
                                        SettingsActionRow("Check for updates", updateStatusText, "Check", cardColor, inkColor, onCheckUpdates)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(primaryColor.copy(alpha = 0.16f))
                                                .padding(14.dp)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text("Swara Desktop version", color = inkColor.copy(alpha = 0.72f), fontSize = 11.sp)
                                                Text("1.0.0", color = inkColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        SettingsToggleRow("Automatically check for updates", "Check on startup without interrupting playback", state.autoCheckUpdates, primaryColor, inkColor) { v ->
                                            onUpdateState { it.copy(autoCheckUpdates = v) }
                                        }
                                        SettingsToggleRow("Update notifications", "Show banner when a newer release is found", state.updateNotifications, primaryColor, inkColor) { v ->
                                            onUpdateState { it.copy(updateNotifications = v) }
                                        }
                                    }
                                },
                                right = {
                                    SettingsGroupCard("Changelogs", cardColor, inkColor) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("1.0.0 • Swara Desktop Release", color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            Text("• QR Code bidirectional Sync with Swara Android (LAN + Cloud Relay)", color = inkColor.copy(alpha = 0.72f), fontSize = 12.sp)
                                            Text("• Dynamic Island floating widget with animated wave, Shuffle & Repeat", color = inkColor.copy(alpha = 0.72f), fontSize = 12.sp)
                                            Text("• Custom Playlist Cover, Rename, Sort, Queue & M3U/CSV Import", color = inkColor.copy(alpha = 0.72f), fontSize = 12.sp)
                                            Text("• Responsive Searchable Settings, Live Lyrics Preview & Zoom Ctrl +/-", color = inkColor.copy(alpha = 0.72f), fontSize = 12.sp)
                                        }
                                    }
                                }
                            )
                        }
                    }

                    SettingsTab.ABOUT -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Brush.verticalGradient(listOf(primaryColor.copy(alpha = 0.28f), cardColor)))
                                        .border(1.dp, inkColor.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    SwaraAnimatedLogo(modifier = Modifier.size(68.dp), replayKey = 1)
                                    Text("Swara", color = inkColor, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("v1.0.0", System.getProperty("os.arch") ?: "AMD64", "GPL-3.0").forEach { tag ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(primaryColor.copy(alpha = 0.22f))
                                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                            ) {
                                                CenteredText(tag, inkColor, 11.sp, FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(
                                        Triple("GitHub", Icons.Rounded.Code, "https://github.com/swaramusic/Swara"),
                                        Triple("Website", Icons.Rounded.Public, "https://swaramusic.github.io/Swara/")
                                    ).forEach { (label, icon, url) ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(cardColor)
                                                .pointerHoverIcon(PointerIcon.Hand)
                                                .clickable { openSwaraUrl(url) }
                                                .padding(vertical = 14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(icon, null, tint = inkColor, modifier = Modifier.size(20.dp))
                                            CenteredText(label, inkColor, 12.sp, FontWeight.Medium)
                                        }
                                    }
                                }

                                Text("Developer", color = inkColor.copy(alpha = 0.72f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                val devAvatar = rememberArtwork("https://github.com/tirtadhi.png")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(cardColor)
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .clickable { showDevDialog = true }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(50.dp).clip(CircleShape).background(primaryColor.copy(alpha = 0.24f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (devAvatar != null) {
                                            Image(devAvatar, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            Icon(Icons.Rounded.Person, null, tint = inkColor)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("tirtadhi", color = inkColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text("Creator & Lead Developer of Swara", color = inkColor.copy(alpha = 0.65f), fontSize = 12.sp)
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = inkColor.copy(alpha = 0.55f))
                                }

                                CenteredText(
                                    "Swara is licensed under GNU GPL-3.0",
                                    inkColor.copy(alpha = 0.55f),
                                    12.sp,
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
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

    if (showWebDavDialog) {
        var davUrl by remember { mutableStateOf(webDavConfig.baseUrl) }
        var davUser by remember { mutableStateOf(webDavConfig.username) }
        var davPass by remember { mutableStateOf(webDavConfig.password) }
        AlertDialog(
            onDismissRequest = { showWebDavDialog = false },
            containerColor = cardColor,
            title = { Text("WebDAV / NAS Server", color = inkColor, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = davUrl, onValueChange = { davUrl = it }, label = { Text("WebDAV URL (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = davUser, onValueChange = { davUser = it }, label = { Text("Username (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = davPass, onValueChange = { davPass = it }, label = { Text("Password (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                SwaraButton("Save", primaryColor, onClick = {
                    onSaveWebDav(webDavConfig.copy(baseUrl = davUrl.trim(), username = davUser.trim(), password = davPass, enabled = davUrl.isNotBlank()))
                    showWebDavDialog = false
                })
            },
            dismissButton = { TextButton(onClick = { showWebDavDialog = false }) { Text("Cancel", color = inkColor) } }
        )
    }

    if (showAddSourceDialog) {
        var modName by remember { mutableStateOf("") }
        var modUrl by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSourceDialog = false },
            containerColor = cardColor,
            title = { Text("Add Lossless Source URL", color = inkColor, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter a HiFi/BitChord addon base URL (e.g. https://host) or template URL with {title}, {artist}, {id}.",
                        color = inkColor.copy(alpha = 0.72f),
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = modName,
                        onValueChange = { modName = it },
                        label = { Text("Source Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = modUrl,
                        onValueChange = { modUrl = it },
                        label = { Text("Server / Endpoint URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                SwaraButton("Add", primaryColor, onClick = {
                    if (modUrl.isNotBlank()) {
                        onAddSourceModule(modName.ifBlank { "Custom HiFi" }, modUrl)
                        showAddSourceDialog = false
                    }
                })
            },
            dismissButton = {
                TextButton(onClick = { showAddSourceDialog = false }) { Text("Cancel", color = inkColor) }
            }
        )
    }

    if (showLogsDialog) {
        val logText = remember(showLogsDialog) {
            runCatching {
                if (DesktopStorage.logFile.exists()) DesktopStorage.logFile.readLines().takeLast(60).joinToString("\n")
                else "No diagnostic logs recorded yet. Enable Diagnostic logging to record events."
            }.getOrDefault("Unable to read log file.")
        }
        AlertDialog(
            onDismissRequest = { showLogsDialog = false },
            containerColor = cardColor,
            title = { Text("Application Diagnostic Logs", color = inkColor, fontWeight = FontWeight.Bold) },
            text = {
                Box(Modifier.fillMaxWidth().heightIn(max = 280.dp).clip(RoundedCornerShape(10.dp)).background(inkColor.copy(alpha = 0.06f)).padding(10.dp)) {
                    LazyColumn {
                        item {
                            Text(logText, color = inkColor.copy(alpha = 0.85f), fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLogsDialog = false }) { Text("Close", color = inkColor) }
            }
        )
    }

    if (showBlocklistDialog) {
        AlertDialog(
            onDismissRequest = { showBlocklistDialog = false },
            containerColor = cardColor,
            title = { Text("Blocked Songs & Artists", color = inkColor, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.blockedTrackIds.isEmpty() && state.blockedArtists.isEmpty()) {
                        Text("No blocked songs or artists.", color = inkColor.copy(alpha = 0.7f), fontSize = 12.sp)
                    } else {
                        state.blockedArtists.forEach { art ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Artist: $art", color = inkColor, fontSize = 12.sp)
                                SwaraOutlinedButton("Unblock", inkColor, onClick = {
                                    onUpdateState { it.copy(blockedArtists = it.blockedArtists - art) }
                                })
                            }
                        }
                        if (state.blockedTrackIds.isNotEmpty()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${state.blockedTrackIds.size} blocked songs", color = inkColor, fontSize = 12.sp)
                                SwaraOutlinedButton("Clear All", inkColor, onClick = {
                                    onUpdateState { it.copy(blockedTrackIds = emptyList()) }
                                })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBlocklistDialog = false }) { Text("Close", color = inkColor) }
            }
        )
    }

    if (showDevDialog) {
        val devAvatar = rememberArtwork("https://github.com/tirtadhi.png")
        AlertDialog(
            onDismissRequest = { showDevDialog = false },
            containerColor = cardColor,
            titleContentColor = inkColor,
            textContentColor = inkColor,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(primaryColor.copy(alpha = 0.24f)), contentAlignment = Alignment.Center) {
                        if (devAvatar != null) Image(devAvatar, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Column {
                        Text("tirtadhi", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Creator & Lead Developer of Swara", fontSize = 12.sp, color = inkColor.copy(alpha = 0.68f))
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    SwaraButton("Open GitHub Profile", primaryColor, { openSwaraUrl("https://github.com/tirtadhi") }, Icons.Rounded.Code)
                    SwaraOutlinedButton("Sponsor Developer", inkColor, { openSwaraUrl("https://github.com/sponsors/tirtadhi") }, Icons.Rounded.Favorite)
                }
            },
            confirmButton = {
                TextButton(onClick = { showDevDialog = false }) { Text("Close", color = inkColor) }
            }
        )
    }
}

@Composable
private fun SwaraSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    primaryColor: Color,
    inkColor: Color,
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val f = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + f * span)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val f = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + f * span)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
            val midY = size.height * 0.5f
            val r = 6.dp.toPx()
            val usableW = (size.width - r * 2f).coerceAtLeast(1f)
            val cx = r + usableW * frac
            drawLine(
                color = inkColor.copy(alpha = 0.16f),
                start = androidx.compose.ui.geometry.Offset(r, midY),
                end = androidx.compose.ui.geometry.Offset(size.width - r, midY),
                strokeWidth = 3.5.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            drawLine(
                color = primaryColor,
                start = androidx.compose.ui.geometry.Offset(r, midY),
                end = androidx.compose.ui.geometry.Offset(cx, midY),
                strokeWidth = 3.5.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            drawCircle(
                color = primaryColor.copy(alpha = 0.25f),
                radius = 9.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(cx, midY)
            )
            drawCircle(
                color = Color.White,
                radius = r,
                center = androidx.compose.ui.geometry.Offset(cx, midY)
            )
        }
    }
}

@Composable
private fun SettingsTwoColumn(
    twoColumns: Boolean,
    left: @Composable ColumnScope.() -> Unit,
    right: @Composable ColumnScope.() -> Unit,
) {
    if (twoColumns) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), content = left)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), content = right)
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            left()
            right()
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    cardColor: Color,
    inkColor: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Text(title, color = inkColor.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 4.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(cardColor)
                .border(1.dp, inkColor.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    primaryColor: Color,
    inkColor: Color,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable { onToggle(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = inkColor.copy(alpha = 0.62f), fontSize = 11.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = primaryColor,
                uncheckedThumbColor = inkColor.copy(alpha = 0.7f),
                uncheckedTrackColor = inkColor.copy(alpha = 0.14f)
            )
        )
    }
}

@Composable
private fun <T> SettingsSegmentRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    primaryColor: Color,
    inkColor: Color,
    onSelect: (T) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(end = 10.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(inkColor.copy(alpha = 0.06f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            options.forEach { (value, label) ->
                val active = value == selected
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (active) primaryColor.copy(alpha = 0.85f) else Color.Transparent)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onSelect(value) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CenteredText(label, if (active) Color.White else inkColor.copy(alpha = 0.75f), 11.sp, FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    buttonLabel: String,
    cardColor: Color,
    inkColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = inkColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = inkColor.copy(alpha = 0.62f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SwaraOutlinedButton(buttonLabel, inkColor, onClick)
    }
}

internal fun openSwaraUrl(url: String) {
    runCatching {
        if (java.awt.Desktop.isDesktopSupported()) {
            java.awt.Desktop.getDesktop().browse(java.net.URI(url))
        }
    }
}
