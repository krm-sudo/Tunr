package com.app.tunr.ui.screens

import android.content.Context
import android.content.res.Configuration
import android.media.AudioManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.app.tunr.data.LyricLine
import com.app.tunr.data.RepeatMode
import com.app.tunr.data.Track
import com.app.tunr.player.PlaybackUiState
import com.app.tunr.ui.components.ArtworkThumb
import com.app.tunr.ui.components.TunrIcons
import com.app.tunr.ui.theme.TunrRed

private enum class NowPlayingMode {
    ARTWORK,
    LYRICS,
    QUEUE
}

/**
 * Full-Screen Apple Music iOS 26.2 / 27 Now Playing Overlay:
 * - Animated full-bleed atmospheric mesh gradient from album artwork
 * - Word-by-word synced Offline Lyrics (308712.jpg)
 * - Automatic 2-Column Landscape Split-Screen (308721.mp4)
 */
@Composable
fun NowPlayingOverlay(
    state: PlaybackUiState,
    favoriteIds: Set<String>,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onArtistClick: (String) -> Unit
) {
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
    var mode by remember { mutableStateOf(NowPlayingMode.ARTWORK) }
    var dismissDragY by remember { mutableFloatStateOf(0f) }

    val pal = state.artworkPalette
    val animDom by animateColorAsState(
        targetValue = pal.dominant,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "NpDom"
    )
    val animDark by animateColorAsState(
        targetValue = pal.darkMuted,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "NpDark"
    )
    val animVib by animateColorAsState(
        targetValue = pal.vibrant,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "NpVib"
    )

    val inf = rememberInfiniteTransition(label = "MeshAnim")
    val drift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = FastOutSlowInEasing),
            repeatMode = AnimRepeatMode.Reverse
        ),
        label = "MeshDrift"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        animDom.copy(alpha = 0.96f),
                        animDark,
                        animVib.copy(alpha = 0.48f),
                        Color(0xFF0A0A0D)
                    ),
                    start = Offset(0f, 300f * drift),
                    end = Offset(1100f, 1800f - 300f * drift)
                )
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dismissDragY = 0f },
                    onVerticalDrag = { _, dragAmount -> dismissDragY += dragAmount },
                    onDragEnd = {
                        if (dismissDragY > 160f) onDismiss()
                        dismissDragY = 0f
                    }
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (isLandscape) {
            // Automatic 2-Column Landscape Split-Screen (308721.mp4)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Left Column: Artwork + Metadata + Scrubber + Transport
                Column(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = TunrIcons.ChevronDown,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier
                                .size(22.dp)
                                .clickable(onClick = onDismiss)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LandscapePanelChip(
                                icon = TunrIcons.QuoteBubble,
                                active = mode != NowPlayingMode.QUEUE,
                                onClick = { mode = NowPlayingMode.LYRICS }
                            )
                            LandscapePanelChip(
                                icon = TunrIcons.ListBullet,
                                active = mode == NowPlayingMode.QUEUE,
                                onClick = { mode = NowPlayingMode.QUEUE }
                            )
                        }
                    }

                    NowPlayingArtworkCard(
                        track = state.currentTrack,
                        isPlaying = state.isPlaying,
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp)
                            .aspectRatio(1f)
                    )

                    NowPlayingControlsBlock(
                        state = state,
                        isFavorite = state.currentTrack?.id in favoriteIds,
                        onPlayPause = onPlayPause,
                        onSkipNext = onSkipNext,
                        onSkipPrevious = onSkipPrevious,
                        onSeekTo = onSeekTo,
                        onToggleFavorite = { state.currentTrack?.let(onToggleFavorite) },
                        onArtistClick = onArtistClick,
                        compact = true
                    )
                }

                // Right Column: Live Word-Synced Lyrics OR Up Next Queue
                Box(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                ) {
                    if (mode == NowPlayingMode.QUEUE) {
                        UpNextQueuePanel(
                            queue = state.queue,
                            currentIndex = state.currentIndex,
                            shuffleEnabled = state.shuffleEnabled,
                            repeatMode = state.repeatMode,
                            onToggleShuffle = onToggleShuffle,
                            onCycleRepeat = onCycleRepeat,
                            onSelectIndex = onSelectQueueIndex
                        )
                    } else {
                        SyncedLyricsPanel(
                            lyrics = state.lyrics,
                            isLoading = state.isLoadingLyrics,
                            positionMs = state.positionMs,
                            onSeekTo = onSeekTo
                        )
                    }
                }
            }
        } else {
            // Portrait Apple Music iOS 26.2 / 27 Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Grab Handle
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp, bottom = 10.dp)
                        .width(42.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.42f))
                        .clickable(onClick = onDismiss)
                )

                when (mode) {
                    NowPlayingMode.ARTWORK -> {
                        Spacer(modifier = Modifier.weight(0.3f))
                        NowPlayingArtworkCard(
                            track = state.currentTrack,
                            isPlaying = state.isPlaying,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                                .aspectRatio(1f)
                        )
                        Spacer(modifier = Modifier.weight(0.5f))
                        NowPlayingControlsBlock(
                            state = state,
                            isFavorite = state.currentTrack?.id in favoriteIds,
                            onPlayPause = onPlayPause,
                            onSkipNext = onSkipNext,
                            onSkipPrevious = onSkipPrevious,
                            onSeekTo = onSeekTo,
                            onToggleFavorite = { state.currentTrack?.let(onToggleFavorite) },
                            onArtistClick = onArtistClick,
                            compact = false
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        SystemVolumeBar()
                    }

                    NowPlayingMode.LYRICS -> {
                        // Compact Top Header (308712.jpg): Mini Cover + Title/Artist + ☆ + •••
                        CompactNowPlayingHeader(
                            track = state.currentTrack,
                            isFavorite = state.currentTrack?.id in favoriteIds,
                            onToggleFavorite = { state.currentTrack?.let(onToggleFavorite) },
                            onBackToArtwork = { mode = NowPlayingMode.ARTWORK }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            SyncedLyricsPanel(
                                lyrics = state.lyrics,
                                isLoading = state.isLoadingLyrics,
                                positionMs = state.positionMs,
                                onSeekTo = onSeekTo
                            )
                        }
                    }

                    NowPlayingMode.QUEUE -> {
                        CompactNowPlayingHeader(
                            track = state.currentTrack,
                            isFavorite = state.currentTrack?.id in favoriteIds,
                            onToggleFavorite = { state.currentTrack?.let(onToggleFavorite) },
                            onBackToArtwork = { mode = NowPlayingMode.ARTWORK }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            UpNextQueuePanel(
                                queue = state.queue,
                                currentIndex = state.currentIndex,
                                shuffleEnabled = state.shuffleEnabled,
                                repeatMode = state.repeatMode,
                                onToggleShuffle = onToggleShuffle,
                                onCycleRepeat = onCycleRepeat,
                                onSelectIndex = onSelectQueueIndex
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom Mode Bar: Lyrics | AirPlay/Status | Queue
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomModeIcon(
                        icon = TunrIcons.QuoteBubble,
                        active = mode == NowPlayingMode.LYRICS,
                        onClick = {
                            mode = if (mode == NowPlayingMode.LYRICS) NowPlayingMode.ARTWORK else NowPlayingMode.LYRICS
                        }
                    )
                    BottomModeIcon(
                        icon = TunrIcons.AirPlay,
                        active = false,
                        onClick = onDismiss
                    )
                    BottomModeIcon(
                        icon = TunrIcons.ListBullet,
                        active = mode == NowPlayingMode.QUEUE,
                        onClick = {
                            mode = if (mode == NowPlayingMode.QUEUE) NowPlayingMode.ARTWORK else NowPlayingMode.QUEUE
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingArtworkCard(
    track: Track?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.86f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "ArtScale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(22.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black, spotColor = Color.Black)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = TunrIcons.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.4f),
            modifier = Modifier.size(72.dp)
        )
        if (!track?.artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = track?.artworkUrl,
                contentDescription = track?.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun NowPlayingControlsBlock(
    state: PlaybackUiState,
    isFavorite: Boolean,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onArtistClick: (String) -> Unit,
    compact: Boolean
) {
    val track = state.currentTrack
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }

    val duration = state.durationMs.coerceAtLeast(1L)
    val currentRatio = if (scrubbing) scrubValue else (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val displayedPosMs = if (scrubbing) (scrubValue * duration).toLong() else state.positionMs

    Column(modifier = Modifier.fillMaxWidth()) {
        // Title + Artist + Star Favorite
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track?.title ?: "Not Playing",
                    color = Color.White,
                    fontSize = if (compact) 18.sp else 21.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track?.artist ?: "Tunr Music",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = if (compact) 14.sp else 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable {
                        track?.artist?.let(onArtistClick)
                    }
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) TunrIcons.StarFill else TunrIcons.Star,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) Color.White else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        if (!state.statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = state.statusMessage,
                color = Color(0xFFFFD166),
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(if (compact) 6.dp else 14.dp))

        // Glossy iOS Scrubber
        Slider(
            value = currentRatio,
            onValueChange = {
                scrubbing = true
                scrubValue = it
            },
            onValueChangeFinished = {
                onSeekTo((scrubValue * duration).toLong())
                scrubbing = false
            },
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTimeMs(displayedPosMs),
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
            if (track?.isLossless == true) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (track.isLocal) "LOSSLESS LOCAL" else "HI-RES STREAM",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = "-${formatTimeMs((duration - displayedPosMs).coerceAtLeast(0L))}",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(if (compact) 6.dp else 16.dp))

        // Transport Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSkipPrevious),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = TunrIcons.BackwardFill,
                    contentDescription = "Previous",
                    tint = Color.White,
                    modifier = Modifier.size(if (compact) 28.dp else 34.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(if (compact) 58.dp else 70.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center
            ) {
                if (state.isBuffering) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(34.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (state.isPlaying) TunrIcons.PauseFill else TunrIcons.PlayFill,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(if (compact) 36.dp else 44.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSkipNext),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = TunrIcons.ForwardFill,
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier.size(if (compact) 28.dp else 34.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactNowPlayingHeader(
    track: Track?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBackToArtwork: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onBackToArtwork)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkThumb(url = track?.artworkUrl, size = 48.dp, cornerRadius = 10.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track?.title ?: "Not Playing",
                color = Color.White,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track?.artist ?: "Tunr",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
                .clickable(onClick = onToggleFavorite),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isFavorite) TunrIcons.StarFill else TunrIcons.Star,
                contentDescription = "Favorite",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Apple Music iOS 26.2 Word-Synced Offline Lyrics Panel (308712.jpg)
 */
@Composable
private fun SyncedLyricsPanel(
    lyrics: List<LyricLine>,
    isLoading: Boolean,
    positionMs: Long,
    onSeekTo: (Long) -> Unit
) {
    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
        }
        return
    }

    if (lyrics.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = TunrIcons.QuoteBubble,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Lirik sinkron tidak tersedia untuk lagu ini",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        return
    }

    val activeIndex = remember(lyrics, positionMs) {
        lyrics.indexOfLast { positionMs >= it.startMs }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        itemsIndexed(lyrics, key = { idx, line -> "${line.startMs}_$idx" }) { idx, line ->
            val isActive = idx == activeIndex
            val distance = kotlin.math.abs(idx - activeIndex)
            val blurRadius = when {
                isActive -> 0.dp
                distance == 1 -> 1.2.dp
                else -> 2.4.dp
            }

            val annotated = buildAnnotatedString {
                if (isActive && line.words.isNotEmpty()) {
                    line.words.forEachIndexed { wIdx, w ->
                        val lit = positionMs >= w.startMs
                        withStyle(
                            SpanStyle(
                                color = if (lit) Color.White else Color.White.copy(alpha = 0.46f),
                                fontWeight = FontWeight.ExtraBold
                            )
                        ) {
                            append(w.text)
                            if (wIdx != line.words.lastIndex) append(" ")
                        }
                    }
                } else {
                    withStyle(
                        SpanStyle(
                            color = if (isActive) Color.White else Color.White.copy(alpha = 0.36f),
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append(line.text)
                    }
                }
            }

            Text(
                text = annotated,
                fontSize = if (isActive) 28.sp else 23.sp,
                lineHeight = if (isActive) 34.sp else 29.sp,
                letterSpacing = (-0.5).sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .blur(blurRadius)
                    .clickable { onSeekTo(line.startMs) }
            )
        }
    }
}

@Composable
private fun UpNextQueuePanel(
    queue: List<Track>,
    currentIndex: Int,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSelectIndex: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Playing Next",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (shuffleEnabled) Color.White else Color.White.copy(alpha = 0.16f))
                        .clickable(onClick = onToggleShuffle)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = TunrIcons.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleEnabled) Color.Black else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (repeatMode != RepeatMode.OFF) Color.White else Color.White.copy(alpha = 0.16f))
                        .clickable(onClick = onCycleRepeat)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = if (repeatMode == RepeatMode.ONE) TunrIcons.RepeatOne else TunrIcons.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != RepeatMode.OFF) Color.Black else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(queue, key = { idx, t -> "q_${t.id}_$idx" }) { idx, track ->
                val isCur = idx == currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isCur) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onSelectIndex(idx) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkThumb(url = track.artworkUrl, size = 44.dp, cornerRadius = 8.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = if (isCur) TunrRed else Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isCur) {
                        Icon(
                            imageVector = TunrIcons.Waveform,
                            contentDescription = "Playing",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemVolumeBar() {
    val context = LocalContext.current
    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxVol = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volRatio by remember {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol.toFloat()
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = TunrIcons.SpeakerMin,
            contentDescription = "Low Volume",
            tint = Color.White.copy(alpha = 0.68f),
            modifier = Modifier.size(15.dp)
        )
        Slider(
            value = volRatio,
            onValueChange = { v ->
                volRatio = v
                val target = (v * maxVol).toInt().coerceIn(0, maxVol)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            },
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White.copy(alpha = 0.88f),
                inactiveTrackColor = Color.White.copy(alpha = 0.24f)
            ),
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
        )
        Icon(
            imageVector = TunrIcons.SpeakerMax,
            contentDescription = "High Volume",
            tint = Color.White.copy(alpha = 0.68f),
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun BottomModeIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) Color.White else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) Color.Black else Color.White.copy(alpha = 0.78f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun LandscapePanelChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (active) Color.White else Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) Color.Black else Color.White,
            modifier = Modifier.size(16.dp)
        )
    }
}

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
