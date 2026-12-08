package com.swara.desktop

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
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
    val basedOnRecent = remember(recent, allPool) {
        fillShelf(recent.drop(2), 13, 14)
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
                        title = "Based on your recent listening",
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
    onPlay: (List<DesktopTrack>, Int) -> Unit,
    onToggleLike: (DesktopTrack) -> Unit,
    onDownloadTrack: (DesktopTrack) -> Unit,
    onSaveToPlaylist: (DesktopTrack) -> Unit,
) {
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
            Text("Library", color = inkColor, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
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
                    .background(Color.White)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(onClick = onOpenCreatePlaylist)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Add, null, tint = Color(0xFF0A0A0C), modifier = Modifier.size(16.dp))
                    CenteredText("New playlist", Color(0xFF0A0A0C), 12.sp, FontWeight.Bold)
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
                    LibTab.ARTISTS to "Artists",
                    LibTab.DOWNLOADS to "Downloads"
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
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
                ) {
                    item {
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LibrarySquareCard(
                                title = "Liked Songs",
                                subtitle = "${likedTracks.size} tracks",
                                artworkUrl = likedTracks.firstOrNull()?.artworkUrl,
                                fallbackIcon = Icons.Rounded.Favorite,
                                primaryColor = primaryColor,
                                cardColor = cardColor,
                                inkColor = inkColor,
                                onClick = { songSubTab = LibSongSubTab.LIKED; libTab = LibTab.SONGS }
                            )
                            LibrarySquareCard(
                                title = "Recently Played",
                                subtitle = "${recentTracks.size} tracks",
                                artworkUrl = recentTracks.firstOrNull()?.artworkUrl,
                                fallbackIcon = Icons.Rounded.History,
                                primaryColor = primaryColor,
                                cardColor = cardColor,
                                inkColor = inkColor,
                                onClick = onOpenHistory
                            )
                            LibrarySquareCard(
                                title = "Downloads",
                                subtitle = "${downloadedTracks.size} tracks",
                                artworkUrl = null,
                                fallbackIcon = Icons.Rounded.Download,
                                primaryColor = primaryColor,
                                cardColor = cardColor,
                                inkColor = inkColor,
                                onClick = onOpenDownloads
                            )
                            filteredPlaylists.forEach { pl ->
                                LibrarySquareCard(
                                    title = pl.name,
                                    subtitle = "${pl.tracks.size} tracks",
                                    artworkUrl = pl.tracks.firstOrNull()?.artworkUrl,
                                    fallbackIcon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                    primaryColor = primaryColor,
                                    cardColor = cardColor,
                                    inkColor = inkColor,
                                    onClick = { onOpenPlaylist(pl.id) }
                                )
                            }
                            LibrarySquareCard(
                                title = "Local Audio",
                                subtitle = "${localTracks.size} files",
                                artworkUrl = localTracks.firstOrNull()?.artworkUrl,
                                fallbackIcon = Icons.Rounded.FolderOpen,
                                primaryColor = primaryColor,
                                cardColor = cardColor,
                                inkColor = inkColor,
                                onClick = {
                                    if (localTracks.isEmpty()) onImportLocalAudio()
                                    else { songSubTab = LibSongSubTab.LOCAL; libTab = LibTab.SONGS }
                                }
                            )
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
                        onSaveToPlaylist = onSaveToPlaylist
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
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(cardColor).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                CenteredText(artist, inkColor, 14.sp, FontWeight.SemiBold)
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
) {
    var tab by remember { mutableStateOf(0) }
    var isVinyl by remember { mutableStateOf(false) }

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
                SwaraOutlinedButton("Equalizer", inkColor, onOpenEq)
                SwaraOutlinedButton("Sound Style", inkColor, onOpenSoundStyle)
                IconButton(onClick = onClose) { Icon(Icons.Rounded.KeyboardArrowDown, "Close", tint = inkColor) }
            }
        }

        Spacer(Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when (tab) {
                0 -> {
                    val bmp = rememberArtwork(track.artworkUrl)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Box(
                            modifier = Modifier
                                .size(270.dp)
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
                                    modifier = if (isVinyl) Modifier.size(130.dp).clip(CircleShape) else Modifier.fillMaxSize()
                                )
                            }
                            if (isVinyl) {
                                Box(Modifier.size(22.dp).clip(CircleShape).background(Color(0xFF0D1524)))
                            }
                        }
                        Text("Click cover to toggle Vinyl Mode", color = inkColor.copy(alpha = 0.65f), fontSize = 11.sp)
                        Text(track.title, color = inkColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(track.artist, color = inkColor.copy(alpha = 0.7f), fontSize = 14.sp)
                        SwaraVisualizerCanvas(
                            isPlaying = isPlaying,
                            primaryColor = primaryColor,
                            eqBands = listOf(2f, 4f, 3f, 1f, 2f, 3f, 2f, 1f, 2f, 1f),
                            modifier = Modifier.width(260.dp).height(38.dp)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            IconButton(onClick = onPrev) { Icon(Icons.Rounded.SkipPrevious, null, tint = inkColor, modifier = Modifier.size(32.dp)) }
                            Box(
                                modifier = Modifier.size(56.dp).clip(CircleShape).background(primaryColor).clickable(onClick = onTogglePlay),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                            IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, null, tint = inkColor, modifier = Modifier.size(32.dp)) }
                        }
                    }
                }
                1 -> {
                    if (lyrics.isEmpty()) {
                        Text("Lyrics not available for this track.", color = inkColor.copy(alpha = 0.6f))
                    } else {
                        val activeIdx = lyrics.indexOfLast { it.timeMs in 1..posMs }
                        LazyColumn(
                            modifier = Modifier.widthIn(max = 640.dp).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(lyrics) { i, line ->
                                val active = i == activeIdx
                                Text(
                                    line.text,
                                    color = if (active) inkColor else inkColor.copy(alpha = 0.64f),
                                    fontSize = if (active) 20.sp else 16.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.clickable { if (line.timeMs > 0L) onSeekMs(line.timeMs) }
                                )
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
                val bmp = rememberArtwork(tr.artworkUrl, tr.id)
                Column(
                    modifier = Modifier.width(136.dp).pointerHoverIcon(PointerIcon.Hand).clickable { onSelectArtist(tr.artist) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.size(136.dp).clip(CircleShape).background(cardColor)) {
                        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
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
                val bmp = rememberArtwork(tr.artworkUrl, tr.id)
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
                            Box(Modifier.size(82.dp).clip(RoundedCornerShape(8.dp)).background(cardColor)) {
                                if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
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
    fallbackIcon: ImageVector,
    primaryColor: Color,
    cardColor: Color,
    inkColor: Color,
    onClick: () -> Unit,
) {
    val bmp = if (!artworkUrl.isNullOrBlank()) rememberArtwork(artworkUrl) else null
    Column(
        modifier = Modifier
            .width(152.dp)
            .clip(RoundedCornerShape(12.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(152.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cardColor),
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
) {
    val totalMb = remember(downloadedTracks.size) {
        val dir = java.io.File(System.getProperty("user.home"), ".swara/downloads")
        val bytes = if (dir.exists()) dir.listFiles()?.sumOf { it.length() } ?: 0L else 0L
        (bytes / (1024L * 1024L)).toInt()
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (showTitle) {
            Text("Downloads", color = inkColor, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(if (downloadedTracks.isNotEmpty()) Color.White else cardColor)
                    .pointerHoverIcon(if (downloadedTracks.isNotEmpty()) PointerIcon.Hand else PointerIcon.Default)
                    .clickable(enabled = downloadedTracks.isNotEmpty()) { onPlay(downloadedTracks, 0) }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        null,
                        tint = if (downloadedTracks.isNotEmpty()) Color(0xFF0A0A0C) else inkColor.copy(alpha = 0.45f),
                        modifier = Modifier.size(18.dp)
                    )
                    CenteredText("Play", if (downloadedTracks.isNotEmpty()) Color(0xFF0A0A0C) else inkColor.copy(alpha = 0.45f), 13.sp, FontWeight.Bold)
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
                onSaveToPlaylist = onSaveToPlaylist
            )
        }
    }
}
