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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.app.tunr.ui.theme.LocalTunrColors

@Composable
fun NewScreen(
    listState: LazyListState,
    newAlbums: List<AlbumInfo>,
    topCharts: List<Track>,
    currentTrackId: String?,
    favoriteIds: Set<String>,
    onAlbumClick: (AlbumInfo) -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onGenreClick: (String) -> Unit,
    onAddToUpNext: (Track) -> Unit
) {
    val colors = LocalTunrColors.current
    val moods = listOf(
        "Pop Indonesia" to Color(0xFFFA233B),
        "Chill & Lo-Fi" to Color(0xFF3A7BD5),
        "R&B / Soul" to Color(0xFF8E2DE2),
        "Indie" to Color(0xFF11998E),
        "K-Pop" to Color(0xFFFF416C),
        "Hip-Hop" to Color(0xFFF7971E)
    )

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(bottom = 170.dp)
    ) {
        item(key = "new_header") {
            Text(
                text = "New",
                color = colors.onBackground,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            )
        }

        // Featured Editorial Hero Carousel
        item(key = "new_hero_row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(newAlbums.take(6), key = { "hero_${it.id}" }) { album ->
                    Column(
                        modifier = Modifier
                            .width(296.dp)
                            .clickable { onAlbumClick(album) }
                    ) {
                        Text(
                            text = "NEW RELEASE",
                            color = colors.secondaryText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = album.title,
                            color = colors.onBackground,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = album.artist,
                            color = colors.secondaryText,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.elevatedSurface)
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
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                                        )
                                    )
                            )
                            Text(
                                text = "${album.genre.ifBlank { "Music" }} • ${album.year.ifBlank { "2026" }}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Latest Songs
        item(key = "latest_songs_title") {
            SectionHeader(title = "Latest Songs")
        }

        items(topCharts.take(8), key = { "new_song_${it.id}" }) { track ->
            TrackRowItem(
                track = track,
                isCurrent = track.id == currentTrackId,
                isFavorite = track.id in favoriteIds,
                onClick = { onTrackClick(track, topCharts) },
                onMoreClick = { onAddToUpNext(track) }
            )
        }

        // Browse by Mood & Genre
        item(key = "moods_title") {
            SectionHeader(title = "Browse by Mood")
        }

        item(key = "moods_grid") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                moods.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (label, tint) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(tint, tint.copy(alpha = 0.72f))
                                        )
                                    )
                                    .clickable { onGenreClick(label) }
                                    .padding(14.dp),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                Text(
                                    text = label,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // New Albums Strip
        if (newAlbums.size > 4) {
            item(key = "new_albums_title") {
                SectionHeader(title = "Fresh Albums")
            }
            item(key = "new_albums_strip") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(newAlbums.drop(2), key = { "fresh_${it.id}" }) { album ->
                        Column(
                            modifier = Modifier
                                .width(148.dp)
                                .clickable { onAlbumClick(album) }
                        ) {
                            ArtworkThumb(url = album.artworkUrl, size = 148.dp, cornerRadius = 12.dp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = album.title,
                                color = colors.onBackground,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = album.artist,
                                color = colors.secondaryText,
                                fontSize = 12.sp,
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
