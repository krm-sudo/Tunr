package com.app.tunr.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.app.tunr.data.AlbumInfo
import com.app.tunr.data.Track
import com.app.tunr.ui.components.ArtworkThumb
import com.app.tunr.ui.components.TrackRowItem
import com.app.tunr.ui.components.TunrIcons
import com.app.tunr.ui.components.bouncyClickable
import com.app.tunr.ui.theme.LocalTunrColors
import com.app.tunr.ui.theme.TunrRed

@Composable
fun HomeScreen(
    listState: LazyListState,
    topCharts: List<Track>,
    newAlbums: List<AlbumInfo>,
    recentlyPlayed: List<Track>,
    localTracks: List<Track>,
    currentTrackId: String?,
    favoriteIds: Set<String>,
    onTrackClick: (Track, List<Track>) -> Unit,
    onAlbumClick: (AlbumInfo) -> Unit,
    onArtistClick: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToUpNext: (Track) -> Unit
) {
    val colors = LocalTunrColors.current
    val replayPlaylist = AlbumInfo(
        id = "replay_2026",
        title = "Replay 2026",
        artist = "Tunr Music for You",
        artworkUrl = topCharts.firstOrNull()?.artworkUrl ?: localTracks.firstOrNull()?.artworkUrl,
        year = "2026",
        genre = "Personal Mix",
        description = "Lagu favorit dan paling sering kamu putar tahun ini — diperbarui otomatis setiap hari.",
        isPlaylist = true,
        tracks = (recentlyPlayed + topCharts + localTracks).distinctBy { it.id }.take(25)
    )

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(bottom = 185.dp)
    ) {
        // Large iOS 26 Header
        item(key = "home_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Home",
                    color = colors.onBackground,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.9).sp
                )

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.elevatedSurface)
                        .border(0.75.dp, colors.divider, CircleShape)
                        .bouncyClickable(0.86f, onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = TunrIcons.PersonCircle,
                        contentDescription = "Settings",
                        tint = TunrRed,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        // Top Picks for You
        item(key = "top_picks_title") {
            SectionHeader(title = "Top Picks for You")
        }

        item(key = "top_picks_row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Signature Replay 2026 Card (308710.jpg)
                item(key = "replay_card") {
                    Box(
                        modifier = Modifier
                            .width(248.dp)
                            .height(294.dp)
                            .bouncyClickable(0.95f) { onAlbumClick(replayPlaylist) }
                            .shadow(12.dp, RoundedCornerShape(20.dp), ambientColor = Color(0xFF0A8F53), spotColor = Color(0xFF0A8F53))
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF22D986), Color(0xFF0C9B5B), Color(0xFF05522F))
                                )
                            )
                            .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                            .padding(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = TunrIcons.Sparkles,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "TUNR REPLAY",
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            }

                            Text(
                                text = "'26",
                                color = Color.White.copy(alpha = 0.94f),
                                fontSize = 96.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-4.5).sp
                            )

                            Column {
                                Text(
                                    text = "Replay 2026",
                                    color = Color.White,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Lagu favorit & top chart pilihanmu",
                                    color = Color.White.copy(alpha = 0.86f),
                                    fontSize = 13.5.sp,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                // Featured New Albums
                items(newAlbums.take(6), key = { "pick_${it.id}" }) { album ->
                    Box(
                        modifier = Modifier
                            .width(240.dp)
                            .height(294.dp)
                            .bouncyClickable(0.95f) { onAlbumClick(album) }
                            .shadow(10.dp, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.elevatedSurface)
                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                    ) {
                        if (!album.artworkUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = album.artworkUrl,
                                contentDescription = album.title,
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
                                            0.0f to Color.Transparent,
                                            0.50f to Color.Transparent,
                                            1.0f to Color.Black.copy(alpha = 0.84f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = album.genre.ifBlank { "FEATURED" }.uppercase(),
                                color = Color.White.copy(alpha = 0.82f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = album.title,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = album.artist,
                                color = Color.White.copy(alpha = 0.86f),
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Recently Played
        if (recentlyPlayed.isNotEmpty()) {
            item(key = "recent_title") {
                SectionHeader(title = "Recently Played")
            }
            item(key = "recent_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(recentlyPlayed.take(12), key = { "rec_${it.id}" }) { track ->
                        Column(
                            modifier = Modifier
                                .width(142.dp)
                                .bouncyClickable(0.95f) { onTrackClick(track, recentlyPlayed) }
                        ) {
                            ArtworkThumb(url = track.artworkUrl, size = 142.dp, cornerRadius = 14.dp)
                            Spacer(modifier = Modifier.height(7.dp))
                            Text(
                                text = track.title,
                                color = colors.onBackground,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                color = colors.secondaryText,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Made For You Mixes (306198.jpg)
        item(key = "made_for_you_title") {
            SectionHeader(title = "Made for You")
        }

        item(key = "made_for_you_row") {
            val mixes = listOf(
                Triple("Chill Mix", "Santai & akustik pilihan", Pair(Color(0xFF2454B5), Color(0xFF3FA9F5))),
                Triple("Get Up! Mix", "Energi tinggi untuk mulai hari", Pair(Color(0xFFEB4A24), Color(0xFFFF9B42))),
                Triple("Favorites Mix", "Lagu yang paling kamu suka", Pair(Color(0xFFFA233B), Color(0xFFFF688B)))
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(mixes, key = { it.first }) { (title, sub, grad) ->
                    val mixTracks = if (title == "Favorites Mix" && favoriteIds.isNotEmpty()) {
                        (localTracks + topCharts).filter { it.id in favoriteIds }.ifEmpty { topCharts }
                    } else {
                        (topCharts + localTracks).shuffled().take(15)
                    }
                    val mixAlbum = AlbumInfo(
                        id = "mix_${title.lowercase().replace(" ", "_")}",
                        title = title,
                        artist = "Tunr Personal Mix",
                        artworkUrl = mixTracks.firstOrNull()?.artworkUrl,
                        year = "2026",
                        genre = "Mix",
                        description = sub,
                        isPlaylist = true,
                        tracks = mixTracks
                    )
                    Box(
                        modifier = Modifier
                            .width(196.dp)
                            .height(196.dp)
                            .bouncyClickable(0.94f) { onAlbumClick(mixAlbum) }
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.linearGradient(listOf(grad.first, grad.second)))
                            .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                            .padding(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = TunrIcons.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Tunr Music",
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column {
                                Text(
                                    text = title,
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 27.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = sub,
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 12.5.sp,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Indonesia Live Streaming Charts
        item(key = "charts_title") {
            SectionHeader(title = "Top Charts Indonesia")
        }

        items(topCharts.take(10), key = { "chart_${it.id}" }) { track ->
            TrackRowItem(
                track = track,
                isCurrent = track.id == currentTrackId,
                isFavorite = track.id in favoriteIds,
                onClick = { onTrackClick(track, topCharts) },
                onMoreClick = { onAddToUpNext(track) }
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 85.dp, end = 20.dp),
                color = colors.divider,
                thickness = 0.5.dp
            )
        }

        // Artists Spotlight
        if (topCharts.isNotEmpty()) {
            val artists = topCharts.map { it.artist to it.artworkUrl }.distinctBy { it.first }.take(8)
            item(key = "artists_title") {
                SectionHeader(title = "Artists to Explore")
            }
            item(key = "artists_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(artists, key = { "art_${it.first}" }) { (artistName, artUrl) ->
                        Column(
                            modifier = Modifier
                                .width(106.dp)
                                .bouncyClickable(0.93f) { onArtistClick(artistName) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ArtworkThumb(url = artUrl, size = 100.dp, cornerRadius = 50.dp)
                            Spacer(modifier = Modifier.height(7.dp))
                            Text(
                                text = artistName,
                                color = colors.onBackground,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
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

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTunrColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = colors.onBackground,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp
        )
        Spacer(modifier = Modifier.width(5.dp))
        Icon(
            imageVector = TunrIcons.ChevronRight,
            contentDescription = null,
            tint = colors.tertiaryText,
            modifier = Modifier.size(16.dp)
        )
    }
}
