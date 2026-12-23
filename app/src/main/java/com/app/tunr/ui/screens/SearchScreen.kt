package com.app.tunr.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.tunr.data.AlbumInfo
import com.app.tunr.data.OnlineMusicRepository
import com.app.tunr.data.Track
import com.app.tunr.ui.components.ArtworkThumb
import com.app.tunr.ui.components.TrackRowItem
import com.app.tunr.ui.components.TunrIcons
import com.app.tunr.ui.components.bouncyClickable
import com.app.tunr.ui.theme.LocalTunrColors
import com.app.tunr.ui.theme.TunrRed
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    initialQuery: String,
    localTracks: List<Track>,
    onlineRepo: OnlineMusicRepository,
    currentTrackId: String?,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onAlbumClick: (AlbumInfo) -> Unit,
    onAddToUpNext: (Track) -> Unit
) {
    val colors = LocalTunrColors.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    fun dismissKeyboard() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var onlineTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var onlineAlbums by remember { mutableStateOf<List<AlbumInfo>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    val localMatches = remember(query, localTracks) {
        if (query.isBlank()) emptyList()
        else {
            val q = query.trim().lowercase()
            localTracks.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            }.take(15)
        }
    }

    LaunchedEffect(query) {
        if (query.trim().length < 2) {
            onlineTracks = emptyList()
            onlineAlbums = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(280L)
        onlineTracks = onlineRepo.searchTracks(query.trim(), limit = 20)
        onlineAlbums = onlineRepo.searchAlbums(query.trim(), limit = 8)
        isSearching = false
    }

    val quickTags = listOf("Tulus", "Bernadya", "Sabrina Carpenter", "Billie Eilish", "NIKI", "Hindia", "NewJeans")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Search Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(colors.elevatedSurface)
                    .bouncyClickable {
                        dismissKeyboard()
                        onBack()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = TunrIcons.ChevronLeft,
                    contentDescription = "Back",
                    tint = colors.onBackground,
                    modifier = Modifier.size(19.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(colors.surface)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = TunrIcons.Search,
                    contentDescription = null,
                    tint = colors.tertiaryText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Artists, Songs, Lyrics & Local...",
                            color = colors.tertiaryText,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.onBackground,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(TunrRed),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { dismissKeyboard() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(colors.elevatedSurface)
                            .bouncyClickable { query = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = TunrIcons.Close,
                            contentDescription = "Clear",
                            tint = colors.secondaryText,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 185.dp)
        ) {
            if (query.isBlank()) {
                item(key = "quick_hdr") {
                    SectionHeader(title = "Trending Searches")
                }
                item(key = "quick_chips") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(quickTags, key = { it }) { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.surface)
                                    .bouncyClickable {
                                        query = tag
                                        dismissKeyboard()
                                    }
                                    .padding(horizontal = 15.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = tag,
                                    color = colors.onBackground,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            } else {
                if (isSearching) {
                    item(key = "search_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = TunrRed, strokeWidth = 2.5.dp)
                        }
                    }
                }

                if (localMatches.isNotEmpty()) {
                    item(key = "loc_match_hdr") {
                        SectionHeader(title = "In Your Device (${localMatches.size})")
                    }
                    items(localMatches, key = { "sloc_${it.id}" }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isFavorite = track.id in favoriteIds,
                            onClick = {
                                dismissKeyboard()
                                onTrackClick(track, localMatches)
                            },
                            onMoreClick = {
                                dismissKeyboard()
                                onAddToUpNext(track)
                            }
                        )
                    }
                }

                if (onlineAlbums.isNotEmpty()) {
                    item(key = "alb_match_hdr") {
                        SectionHeader(title = "Albums")
                    }
                    item(key = "alb_match_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(onlineAlbums, key = { "salb_${it.id}" }) { album ->
                                Column(
                                    modifier = Modifier
                                        .width(142.dp)
                                        .bouncyClickable(pressedScale = 0.95f) {
                                            dismissKeyboard()
                                            onAlbumClick(album)
                                        }
                                ) {
                                    ArtworkThumb(url = album.artworkUrl, size = 142.dp, cornerRadius = 14.dp)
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
                        }
                    }
                }

                if (onlineTracks.isNotEmpty()) {
                    item(key = "onl_match_hdr") {
                        SectionHeader(title = "Online Streaming")
                    }
                    items(onlineTracks, key = { "sonl_${it.id}" }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isFavorite = track.id in favoriteIds,
                            onClick = {
                                dismissKeyboard()
                                onTrackClick(track, onlineTracks)
                            },
                            onMoreClick = {
                                dismissKeyboard()
                                onAddToUpNext(track)
                            }
                        )
                    }
                }
            }
        }
    }
}
