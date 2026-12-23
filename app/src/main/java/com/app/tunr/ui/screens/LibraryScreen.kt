package com.app.tunr.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.tunr.data.AlbumInfo
import com.app.tunr.data.Track
import com.app.tunr.ui.components.ArtworkThumb
import com.app.tunr.ui.components.TrackRowItem
import com.app.tunr.ui.components.TunrIcons
import com.app.tunr.ui.theme.LocalTunrColors
import com.app.tunr.ui.theme.TunrRed

private enum class LibraryFilter(val label: String, val icon: ImageVector) {
    OVERVIEW("Recently Added", TunrIcons.LibraryStackFill),
    LOCAL("Downloaded / Local", TunrIcons.DownloadCircle),
    FAVORITES("Favorites", TunrIcons.StarFill),
    SONGS("All Songs", TunrIcons.MusicNote)
}

@Composable
fun LibraryScreen(
    listState: LazyListState,
    localTracks: List<Track>,
    onlineCharts: List<Track>,
    favoriteIds: Set<String>,
    hasAudioPermission: Boolean,
    currentTrackId: String?,
    onRequestAudioPermission: () -> Unit,
    onRescanLocal: () -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onAlbumClick: (AlbumInfo) -> Unit,
    onOpenSettings: () -> Unit,
    onAddToUpNext: (Track) -> Unit
) {
    val colors = LocalTunrColors.current
    var activeFilter by remember { mutableStateOf(LibraryFilter.OVERVIEW) }

    val localAlbums = remember(localTracks) {
        localTracks.groupBy { it.album }.map { (albumName, tracks) ->
            AlbumInfo(
                id = tracks.firstOrNull()?.collectionId ?: "loc_${albumName.hashCode()}",
                title = albumName,
                artist = tracks.firstOrNull()?.artist ?: "Local Artist",
                artworkUrl = tracks.firstOrNull()?.artworkUrl,
                year = tracks.firstOrNull()?.releaseYear.orEmpty(),
                genre = if (tracks.any { it.isLossless }) "Lossless" else "Local",
                tracks = tracks
            )
        }
    }

    val favoriteTracks = remember(localTracks, onlineCharts, favoriteIds) {
        (localTracks + onlineCharts).distinctBy { it.id }.filter { it.id in favoriteIds }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(bottom = 170.dp)
    ) {
        item(key = "lib_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Library",
                    color = colors.onBackground,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.elevatedSurface)
                            .clickable(onClick = onRescanLocal),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = TunrIcons.ResetArrow,
                            contentDescription = "Scan Local Audio",
                            tint = TunrRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.elevatedSurface)
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = TunrIcons.Settings,
                            contentDescription = "Settings",
                            tint = TunrRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Permission banner if local audio permission not yet granted
        if (!hasAudioPermission) {
            item(key = "perm_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TunrRed.copy(alpha = 0.12f))
                        .clickable(onClick = onRequestAudioPermission)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Izinkan Akses Musik Lokal",
                            color = colors.onBackground,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tap untuk scan MP3, FLAC, M4A & WAV di HP kamu",
                            color = colors.secondaryText,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = "Izinkan",
                        color = TunrRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Apple Music Library Categories List
        item(key = "lib_categories") {
            Column(modifier = Modifier.fillMaxWidth()) {
                LibraryCategoryRow(
                    icon = TunrIcons.DownloadCircle,
                    label = "Downloaded / Local (${localTracks.size})",
                    selected = activeFilter == LibraryFilter.LOCAL,
                    onClick = {
                        activeFilter = if (activeFilter == LibraryFilter.LOCAL) LibraryFilter.OVERVIEW else LibraryFilter.LOCAL
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 58.dp),
                    color = colors.divider,
                    thickness = 0.5.dp
                )
                LibraryCategoryRow(
                    icon = TunrIcons.StarFill,
                    label = "Favorite Songs (${favoriteTracks.size})",
                    selected = activeFilter == LibraryFilter.FAVORITES,
                    onClick = {
                        activeFilter = if (activeFilter == LibraryFilter.FAVORITES) LibraryFilter.OVERVIEW else LibraryFilter.FAVORITES
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 58.dp),
                    color = colors.divider,
                    thickness = 0.5.dp
                )
                LibraryCategoryRow(
                    icon = TunrIcons.MusicNoteList,
                    label = "All Songs (${localTracks.size + onlineCharts.size})",
                    selected = activeFilter == LibraryFilter.SONGS,
                    onClick = {
                        activeFilter = if (activeFilter == LibraryFilter.SONGS) LibraryFilter.OVERVIEW else LibraryFilter.SONGS
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 58.dp),
                    color = colors.divider,
                    thickness = 0.5.dp
                )
            }
        }

        when (activeFilter) {
            LibraryFilter.LOCAL -> {
                item(key = "local_hdr") { SectionHeader(title = "Local Audio Files") }
                if (localTracks.isEmpty()) {
                    item(key = "local_empty") {
                        Text(
                            text = "Belum ada file audio lokal ditemukan. Pastikan izin musik aktif dan tap refresh di kanan atas.",
                            color = colors.secondaryText,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    items(localTracks, key = { "loc_${it.id}" }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isFavorite = track.id in favoriteIds,
                            onClick = { onTrackClick(track, localTracks) },
                            onMoreClick = { onAddToUpNext(track) }
                        )
                    }
                }
            }

            LibraryFilter.FAVORITES -> {
                item(key = "fav_hdr") { SectionHeader(title = "Favorite Songs") }
                if (favoriteTracks.isEmpty()) {
                    item(key = "fav_empty") {
                        Text(
                            text = "Tap ikon bintang di Now Playing untuk menyimpan lagu favoritmu.",
                            color = colors.secondaryText,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    items(favoriteTracks, key = { "fav_${it.id}" }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isFavorite = true,
                            onClick = { onTrackClick(track, favoriteTracks) },
                            onMoreClick = { onAddToUpNext(track) }
                        )
                    }
                }
            }

            LibraryFilter.SONGS -> {
                val all = (localTracks + onlineCharts).distinctBy { it.id }
                item(key = "all_hdr") { SectionHeader(title = "All Songs") }
                items(all, key = { "all_${it.id}" }) { track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isFavorite = track.id in favoriteIds,
                        onClick = { onTrackClick(track, all) },
                        onMoreClick = { onAddToUpNext(track) }
                    )
                }
            }

            LibraryFilter.OVERVIEW -> {
                // Recently Added 2-Column Grid (306197.jpg inspired)
                item(key = "recent_added_hdr") {
                    SectionHeader(title = "Recently Added")
                }

                val gridAlbums = if (localAlbums.isNotEmpty()) {
                    localAlbums
                } else {
                    onlineCharts.groupBy { it.album }.map { (alb, trks) ->
                        AlbumInfo(
                            id = trks.first().collectionId.ifBlank { "on_${alb.hashCode()}" },
                            title = alb,
                            artist = trks.first().artist,
                            artworkUrl = trks.first().artworkUrl,
                            year = trks.first().releaseYear,
                            genre = trks.first().genre,
                            tracks = trks
                        )
                    }
                }

                items(gridAlbums.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        pair.forEach { album ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onAlbumClick(album) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.elevatedSurface)
                                ) {
                                    ArtworkThumb(
                                        url = album.artworkUrl,
                                        size = 200.dp,
                                        cornerRadius = 12.dp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = album.title,
                                    color = colors.onBackground,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = album.artist,
                                    color = colors.secondaryText,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryCategoryRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalTunrColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TunrRed,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            color = if (selected) TunrRed else colors.onBackground,
            fontSize = 18.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = TunrIcons.ChevronRight,
            contentDescription = null,
            tint = colors.tertiaryText,
            modifier = Modifier.size(14.dp)
        )
    }
}
