package com.app.tunr.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.app.tunr.data.AlbumInfo
import com.app.tunr.data.ArtistInfo
import com.app.tunr.data.Track
import com.app.tunr.ui.components.ArtworkThumb
import com.app.tunr.ui.components.TrackRowItem
import com.app.tunr.ui.components.TunrGlassCapsule
import com.app.tunr.ui.components.TunrGlassCircleButton
import com.app.tunr.ui.components.TunrIcons
import com.app.tunr.ui.theme.ArtworkPalette
import com.app.tunr.ui.theme.extractArtworkPalette
import com.kyant.backdrop.Backdrop

/**
 * iOS 26.4 / 27 Full-Bleed Color-Matched Album & Playlist Page (308718.jpg & 308710.jpg)
 */
@Composable
fun AlbumDetailScreen(
    backdrop: Backdrop,
    listState: LazyListState,
    album: AlbumInfo,
    tracks: List<Track>,
    isLoading: Boolean,
    currentTrackId: String?,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onPlayAll: (List<Track>, Boolean) -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onArtistClick: (String) -> Unit,
    onAddToUpNext: (Track) -> Unit
) {
    val context = LocalContext.current
    var palette by remember(album.id) { mutableStateOf(ArtworkPalette.Default) }

    LaunchedEffect(album.artworkUrl) {
        palette = extractArtworkPalette(context, album.artworkUrl)
    }

    val isLightWash = palette.isLightDominant
    val onWash = if (isLightWash) Color(0xFF0A0A0C) else Color.White
    val secondaryWash = if (isLightWash) Color(0xFF0A0A0C).copy(alpha = 0.68f) else Color.White.copy(alpha = 0.74f)
    val playPillBg = if (isLightWash) Color(0xFF0E0E10) else Color.White
    val playPillText = if (isLightWash) Color.White else Color(0xFF0E0E10)
    val circleBtnBg = onWash.copy(alpha = 0.14f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.dominant,
                        palette.dominant.copy(alpha = 0.92f),
                        palette.darkMuted
                    )
                )
            )
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 175.dp)
        ) {
            item(key = "album_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 64.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(236.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.2f))
                    ) {
                        if (!album.artworkUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = album.artworkUrl,
                                contentDescription = album.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = album.title,
                        color = onWash,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = album.artist,
                        color = secondaryWash,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { onArtistClick(album.artist) }
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    val metaLine = listOfNotNull(
                        album.genre.takeIf { it.isNotBlank() },
                        album.year.takeIf { it.isNotBlank() },
                        "Lossless"
                    ).joinToString(" • ")

                    Text(
                        text = metaLine,
                        color = secondaryWash.copy(alpha = 0.85f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // iOS 26.4 Centered Play Pill flanked by circular Shuffle & Add buttons (308718.jpg)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(circleBtnBg)
                                .clickable { if (tracks.isNotEmpty()) onPlayAll(tracks, true) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = TunrIcons.Shuffle,
                                contentDescription = "Shuffle",
                                tint = onWash,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .width(156.dp)
                                .clip(CircleShape)
                                .background(playPillBg)
                                .clickable { if (tracks.isNotEmpty()) onPlayAll(tracks, false) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = TunrIcons.PlayFill,
                                contentDescription = "Play",
                                tint = playPillText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Play",
                                color = playPillText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(circleBtnBg)
                                .clickable {
                                    tracks.firstOrNull()?.let { onAddToUpNext(it) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = TunrIcons.Plus,
                                contentDescription = "Add",
                                tint = onWash,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (album.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = album.description,
                            color = secondaryWash,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = onWash.copy(alpha = 0.14f), thickness = 0.5.dp)
                }
            }

            if (isLoading) {
                item(key = "album_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = onWash, strokeWidth = 2.5.dp)
                    }
                }
            } else {
                itemsIndexed(tracks, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isFavorite = track.id in favoriteIds,
                        indexNumber = idx + 1,
                        textColorOverride = onWash,
                        secondaryColorOverride = secondaryWash,
                        onClick = { onTrackClick(track, tracks) },
                        onMoreClick = { onAddToUpNext(track) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 46.dp, end = 18.dp),
                        color = onWash.copy(alpha = 0.10f),
                        thickness = 0.5.dp
                    )
                }
            }
        }

        // Floating iOS 26.4/27 Top Liquid Glass Header: < Back + [ Share | ••• ] Capsule
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TunrGlassCircleButton(
                backdrop = backdrop,
                icon = TunrIcons.ChevronLeft,
                contentDescription = "Back",
                onClick = onBack,
                tint = onWash
            )

            TunrGlassCapsule(
                backdrop = backdrop,
                modifier = Modifier.height(42.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = TunrIcons.Share,
                        contentDescription = "Share",
                        tint = onWash,
                        modifier = Modifier.size(18.dp)
                    )
                    Icon(
                        imageVector = TunrIcons.Ellipsis,
                        contentDescription = "More",
                        tint = onWash,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * iOS 27 Full-Bleed Color-Matched Artist Page (308717.jpg)
 * Hero photo + centered Artist name + [ i ] [ Play ] [ ☆ ] + Frosted Latest Release Card + Top Songs
 */
@Composable
fun ArtistDetailScreen(
    backdrop: Backdrop,
    listState: LazyListState,
    artist: ArtistInfo,
    isLoading: Boolean,
    currentTrackId: String?,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onPlayAll: (List<Track>, Boolean) -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onAlbumClick: (AlbumInfo) -> Unit,
    onAddToUpNext: (Track) -> Unit
) {
    val context = LocalContext.current
    var palette by remember(artist.id) { mutableStateOf(ArtworkPalette.Default) }
    var starred by remember(artist.id) { mutableStateOf(false) }

    LaunchedEffect(artist.artworkUrl) {
        palette = extractArtworkPalette(context, artist.artworkUrl)
    }

    val washBg = palette.darkMuted
    val onWash = Color.White
    val secondaryWash = Color.White.copy(alpha = 0.72f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(washBg)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 175.dp)
        ) {
            item(key = "artist_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                ) {
                    if (!artist.artworkUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = artist.artworkUrl,
                            contentDescription = artist.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Black.copy(alpha = 0.25f),
                                        0.52f to Color.Transparent,
                                        0.85f to washBg.copy(alpha = 0.85f),
                                        1.0f to washBg
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = artist.name,
                            color = onWash,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // iOS 27 Artist Action Cluster: [ i ]  [ Big Play Circle ]  [ ☆ ]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = TunrIcons.InfoCircle,
                                    contentDescription = "Artist Info",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .clickable {
                                        if (artist.topSongs.isNotEmpty()) onPlayAll(artist.topSongs, false)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = TunrIcons.PlayFill,
                                    contentDescription = "Play Artist",
                                    tint = Color.Black,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .clickable { starred = !starred },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (starred) TunrIcons.StarFill else TunrIcons.Star,
                                    contentDescription = "Favorite Artist",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Frosted Latest Release Card (308717.jpg)
            artist.latestRelease?.let { latest ->
                item(key = "artist_latest") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable { onAlbumClick(latest) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkThumb(url = latest.artworkUrl, size = 68.dp, cornerRadius = 10.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LATEST RELEASE • ${latest.year.ifBlank { "2026" }}",
                                color = secondaryWash,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = latest.title,
                                color = onWash,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = latest.genre.ifBlank { artist.genre },
                                color = secondaryWash,
                                fontSize = 12.5.sp
                            )
                        }
                        Icon(
                            imageVector = TunrIcons.Plus,
                            contentDescription = "Open Album",
                            tint = onWash,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(18.dp)
                        )
                    }
                }
            }

            item(key = "artist_top_hdr") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Top Songs",
                        color = onWash,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = TunrIcons.ChevronRight,
                        contentDescription = null,
                        tint = secondaryWash,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (isLoading) {
                item(key = "artist_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
                    }
                }
            } else {
                itemsIndexed(artist.topSongs, key = { idx, t -> "at_${t.id}_$idx" }) { _, track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isFavorite = track.id in favoriteIds,
                        textColorOverride = onWash,
                        secondaryColorOverride = secondaryWash,
                        onClick = { onTrackClick(track, artist.topSongs) },
                        onMoreClick = { onAddToUpNext(track) }
                    )
                }
            }
        }

        // Top Floating Glass Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TunrGlassCircleButton(
                backdrop = backdrop,
                icon = TunrIcons.ChevronLeft,
                contentDescription = "Back",
                onClick = onBack,
                tint = Color.White
            )

            TunrGlassCapsule(
                backdrop = backdrop,
                modifier = Modifier.height(42.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = TunrIcons.Share,
                        contentDescription = "Share",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Icon(
                        imageVector = TunrIcons.Ellipsis,
                        contentDescription = "More",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
