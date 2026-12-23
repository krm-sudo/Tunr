package com.app.tunr

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.app.tunr.data.AlbumInfo
import com.app.tunr.data.ArtistInfo
import com.app.tunr.data.LocalMusicRepository
import com.app.tunr.data.OnlineMusicRepository
import com.app.tunr.data.RadioStation
import com.app.tunr.data.Track
import com.app.tunr.data.TunrDestination
import com.app.tunr.data.TunrPreferences
import com.app.tunr.data.TunrSettings
import com.app.tunr.data.TunrTab
import com.app.tunr.overlay.DynamicIslandService
import com.app.tunr.player.TunrPlayerManager
import com.app.tunr.ui.components.TunrLiquidBottomDock
import com.app.tunr.ui.screens.AlbumDetailScreen
import com.app.tunr.ui.screens.ArtistDetailScreen
import com.app.tunr.ui.screens.HomeScreen
import com.app.tunr.ui.screens.LibraryScreen
import com.app.tunr.ui.screens.NewScreen
import com.app.tunr.ui.screens.NowPlayingOverlay
import com.app.tunr.ui.screens.RadioScreen
import com.app.tunr.ui.screens.SearchScreen
import com.app.tunr.ui.screens.SettingsSheet
import com.app.tunr.ui.theme.TunrTheme
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var preferences: TunrPreferences
    private lateinit var localRepo: LocalMusicRepository
    private lateinit var onlineRepo: OnlineMusicRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        preferences = TunrPreferences(applicationContext)
        localRepo = LocalMusicRepository(applicationContext)
        onlineRepo = OnlineMusicRepository(preferences)
        TunrPlayerManager.init(applicationContext, preferences, onlineRepo)

        handleAudioIntent(intent)

        setContent {
            val settings by preferences.settingsFlow.collectAsState(initial = TunrSettings())
            TunrTheme(themeMode = settings.themeMode) {
                TunrRootHost(
                    settings = settings,
                    preferences = preferences,
                    localRepo = localRepo,
                    onlineRepo = onlineRepo
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAudioIntent(intent)
    }

    private fun handleAudioIntent(intent: Intent?) {
        val uri = intent?.data ?: return
        if (intent.action == Intent.ACTION_VIEW) {
            val title = uri.lastPathSegment?.substringAfterLast("/") ?: "Local Audio"
            val track = Track(
                id = "intent_${uri.hashCode()}",
                title = title,
                artist = "Local File",
                album = "Device Storage",
                durationMs = 0L,
                artworkUrl = null,
                audioUri = uri.toString(),
                isLocal = true
            )
            TunrPlayerManager.playTrack(track)
        }
    }
}

@Composable
private fun TunrRootHost(
    settings: TunrSettings,
    preferences: TunrPreferences,
    localRepo: LocalMusicRepository,
    onlineRepo: OnlineMusicRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val playbackState by TunrPlayerManager.state.collectAsState()
    val favoriteIds by preferences.favoriteIdsFlow.collectAsState(initial = emptySet())

    var selectedTab by remember { mutableStateOf(TunrTab.HOME) }
    var destination by remember { mutableStateOf<TunrDestination>(TunrDestination.RootTabs) }
    var searchInitialQuery by remember { mutableStateOf("") }
    var showNowPlaying by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    var localTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var topCharts by remember { mutableStateOf<List<Track>>(emptyList()) }
    var newAlbums by remember { mutableStateOf<List<AlbumInfo>>(emptyList()) }
    var activeStationId by remember { mutableStateOf<String?>(null) }

    var detailTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var detailLoading by remember { mutableStateOf(false) }
    var loadedArtist by remember { mutableStateOf<ArtistInfo?>(null) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasOverlayPermission by remember {
        mutableStateOf(Settings.canDrawOverlays(context))
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[audioPermission] == true
        hasAudioPermission = granted
        if (granted) {
            scope.launch { localTracks = localRepo.scanLocalTracks() }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = Settings.canDrawOverlays(context)
                hasAudioPermission =
                    ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
                DynamicIslandService.syncService(context, settings.dynamicIsland.enabled)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(settings.crossfadeSeconds, settings.eqPreset, settings.dynamicIsland.enabled, hasOverlayPermission) {
        TunrPlayerManager.setCrossfadeSeconds(settings.crossfadeSeconds)
        TunrPlayerManager.applyEqPreset(settings.eqPreset)
        DynamicIslandService.syncService(context, settings.dynamicIsland.enabled)
    }

    LaunchedEffect(Unit) {
        if (hasAudioPermission) {
            localTracks = localRepo.scanLocalTracks()
        } else {
            val perms = buildList {
                add(audioPermission)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            permLauncher.launch(perms)
        }
        launch { topCharts = onlineRepo.fetchTopChartsIndonesia() }
        launch { newAlbums = onlineRepo.fetchNewReleases() }
    }

    val homeListState = rememberLazyListState()
    val newListState = rememberLazyListState()
    val radioListState = rememberLazyListState()
    val libraryListState = rememberLazyListState()
    val detailListState = rememberLazyListState()

    val activeListState: LazyListState = when (destination) {
        is TunrDestination.AlbumDetail, is TunrDestination.ArtistDetail -> detailListState
        TunrDestination.RootTabs -> when (selectedTab) {
            TunrTab.HOME -> homeListState
            TunrTab.NEW -> newListState
            TunrTab.RADIO -> radioListState
            TunrTab.LIBRARY -> libraryListState
        }
        TunrDestination.Search -> homeListState
    }

    var manualDockExpanded by remember { mutableStateOf(false) }
    val isScrolledDown by remember(activeListState) {
        derivedStateOf {
            activeListState.firstVisibleItemIndex > 0 || activeListState.firstVisibleItemScrollOffset > 160
        }
    }
    LaunchedEffect(isScrolledDown) {
        if (!isScrolledDown) manualDockExpanded = false
    }
    val isDockCollapsed = isScrolledDown && !manualDockExpanded && destination != TunrDestination.Search

    val openAlbum: (AlbumInfo) -> Unit = { album ->
        destination = TunrDestination.AlbumDetail(album)
        detailTracks = album.tracks
        if (album.tracks.isEmpty()) {
            detailLoading = true
            scope.launch {
                detailTracks = onlineRepo.fetchAlbumTracks(album.id)
                detailLoading = false
            }
        } else {
            detailLoading = false
        }
    }

    val openArtist: (String) -> Unit = { artistName ->
        val placeholder = ArtistInfo(
            id = "art_${artistName.hashCode()}",
            name = artistName,
            artworkUrl = topCharts.firstOrNull { it.artist.equals(artistName, ignoreCase = true) }?.artworkUrl
        )
        loadedArtist = placeholder
        destination = TunrDestination.ArtistDetail(placeholder)
        detailLoading = true
        scope.launch {
            val full = onlineRepo.fetchArtistDetail(artistName)
            loadedArtist = full
            detailLoading = false
        }
    }

    val playRadioStation: (RadioStation) -> Unit = { station ->
        activeStationId = station.id
        scope.launch {
            val tracks = onlineRepo.searchTracks(station.query, limit = 20)
            if (tracks.isNotEmpty()) {
                TunrPlayerManager.playQueue(tracks, 0, shuffle = true)
            }
        }
    }

    BackHandler(enabled = showNowPlaying || showSettings || destination != TunrDestination.RootTabs) {
        when {
            showNowPlaying -> showNowPlaying = false
            showSettings -> showSettings = false
            destination != TunrDestination.RootTabs -> destination = TunrDestination.RootTabs
        }
    }

    val rootBackdrop = rememberLayerBackdrop()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(rootBackdrop)
        ) {
            AnimatedContent(
                targetState = Pair(destination, selectedTab),
                transitionSpec = {
                    (fadeIn(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) +
                        scaleIn(
                            initialScale = 0.97f,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                        ))
                        .togetherWith(
                            fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                                scaleOut(targetScale = 0.98f, animationSpec = spring(stiffness = Spring.StiffnessMedium))
                        )
                },
                label = "MainScreenTransition"
            ) { (dest, tab) ->
                when (dest) {
                    TunrDestination.RootTabs -> {
                        when (tab) {
                            TunrTab.HOME -> HomeScreen(
                                listState = homeListState,
                                topCharts = topCharts,
                                newAlbums = newAlbums,
                                recentlyPlayed = playbackState.recentlyPlayed,
                                localTracks = localTracks,
                                currentTrackId = playbackState.currentTrack?.id,
                                favoriteIds = favoriteIds,
                                onTrackClick = { track, list ->
                                    val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                    TunrPlayerManager.playQueue(list, idx)
                                },
                                onAlbumClick = openAlbum,
                                onArtistClick = openArtist,
                                onOpenSettings = { showSettings = true },
                                onToggleFavorite = { t -> scope.launch { preferences.toggleFavorite(t.id) } },
                                onAddToUpNext = { TunrPlayerManager.addToUpNext(it) }
                            )

                            TunrTab.NEW -> NewScreen(
                                listState = newListState,
                                newAlbums = newAlbums,
                                topCharts = topCharts,
                                currentTrackId = playbackState.currentTrack?.id,
                                favoriteIds = favoriteIds,
                                onAlbumClick = openAlbum,
                                onTrackClick = { track, list ->
                                    val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                    TunrPlayerManager.playQueue(list, idx)
                                },
                                onGenreClick = { genre ->
                                    searchInitialQuery = genre
                                    destination = TunrDestination.Search
                                },
                                onAddToUpNext = { TunrPlayerManager.addToUpNext(it) }
                            )

                            TunrTab.RADIO -> RadioScreen(
                                listState = radioListState,
                                activeStationId = activeStationId,
                                onPlayStation = playRadioStation
                            )

                            TunrTab.LIBRARY -> LibraryScreen(
                                listState = libraryListState,
                                localTracks = localTracks,
                                onlineCharts = topCharts,
                                favoriteIds = favoriteIds,
                                hasAudioPermission = hasAudioPermission,
                                currentTrackId = playbackState.currentTrack?.id,
                                onRequestAudioPermission = { permLauncher.launch(arrayOf(audioPermission)) },
                                onRescanLocal = {
                                    scope.launch { localTracks = localRepo.scanLocalTracks() }
                                },
                                onTrackClick = { track, list ->
                                    val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                    TunrPlayerManager.playQueue(list, idx)
                                },
                                onAlbumClick = openAlbum,
                                onOpenSettings = { showSettings = true },
                                onAddToUpNext = { TunrPlayerManager.addToUpNext(it) }
                            )
                        }
                    }

                    is TunrDestination.AlbumDetail -> {
                        AlbumDetailScreen(
                            backdrop = rootBackdrop,
                            listState = detailListState,
                            album = dest.album,
                            tracks = detailTracks,
                            isLoading = detailLoading,
                            currentTrackId = playbackState.currentTrack?.id,
                            favoriteIds = favoriteIds,
                            onBack = { destination = TunrDestination.RootTabs },
                            onPlayAll = { list, shuf -> TunrPlayerManager.playQueue(list, 0, shuffle = shuf) },
                            onTrackClick = { track, list ->
                                val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                TunrPlayerManager.playQueue(list, idx)
                            },
                            onArtistClick = openArtist,
                            onAddToUpNext = { TunrPlayerManager.addToUpNext(it) }
                        )
                    }

                    is TunrDestination.ArtistDetail -> {
                        ArtistDetailScreen(
                            backdrop = rootBackdrop,
                            listState = detailListState,
                            artist = loadedArtist ?: dest.artist,
                            isLoading = detailLoading,
                            currentTrackId = playbackState.currentTrack?.id,
                            favoriteIds = favoriteIds,
                            onBack = { destination = TunrDestination.RootTabs },
                            onPlayAll = { list, shuf -> TunrPlayerManager.playQueue(list, 0, shuffle = shuf) },
                            onTrackClick = { track, list ->
                                val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                TunrPlayerManager.playQueue(list, idx)
                            },
                            onAlbumClick = openAlbum,
                            onAddToUpNext = { TunrPlayerManager.addToUpNext(it) }
                        )
                    }

                    TunrDestination.Search -> {
                        SearchScreen(
                            initialQuery = searchInitialQuery,
                            localTracks = localTracks,
                            onlineRepo = onlineRepo,
                            currentTrackId = playbackState.currentTrack?.id,
                            favoriteIds = favoriteIds,
                            onBack = { destination = TunrDestination.RootTabs },
                            onTrackClick = { track, list ->
                                val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                TunrPlayerManager.playQueue(list, idx)
                            },
                            onAlbumClick = openAlbum,
                            onAddToUpNext = { TunrPlayerManager.addToUpNext(it) }
                        )
                    }
                }
            }
        }

        // Persistent Floating iOS 26 Sliding Liquid Glass Bottom Dock + MiniPlayer
        if (!showNowPlaying && !showSettings) {
            TunrLiquidBottomDock(
                backdrop = rootBackdrop,
                selectedTab = selectedTab,
                isCollapsed = isDockCollapsed,
                currentTrack = playbackState.currentTrack,
                isPlaying = playbackState.isPlaying,
                onSelectTab = { tab ->
                    selectedTab = tab
                    destination = TunrDestination.RootTabs
                    manualDockExpanded = false
                },
                onExpandDock = { manualDockExpanded = true },
                onSearchClick = {
                    searchInitialQuery = ""
                    destination = TunrDestination.Search
                },
                onMiniPlayerClick = { showNowPlaying = true },
                onPlayPause = { TunrPlayerManager.togglePlayPause() },
                onSkipNext = { TunrPlayerManager.skipNext() },
                onSkipPrevious = { TunrPlayerManager.skipPrevious() },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Full-Screen Now Playing + Word-Synced Offline Lyrics + Landscape Split-Screen
        AnimatedVisibility(
            visible = showNowPlaying,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 300f)
            ) + fadeIn(spring(stiffness = Spring.StiffnessMediumLow)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.90f, stiffness = 380f)
            ) + fadeOut()
        ) {
            NowPlayingOverlay(
                state = playbackState,
                favoriteIds = favoriteIds,
                onDismiss = { showNowPlaying = false },
                onPlayPause = { TunrPlayerManager.togglePlayPause() },
                onSkipNext = { TunrPlayerManager.skipNext() },
                onSkipPrevious = { TunrPlayerManager.skipPrevious() },
                onSeekTo = { TunrPlayerManager.seekTo(it) },
                onToggleShuffle = { TunrPlayerManager.toggleShuffle() },
                onCycleRepeat = { TunrPlayerManager.cycleRepeatMode() },
                onToggleFavorite = { t -> scope.launch { preferences.toggleFavorite(t.id) } },
                onSelectQueueIndex = { TunrPlayerManager.playAtIndex(it) },
                onArtistClick = { name ->
                    showNowPlaying = false
                    openArtist(name)
                }
            )
        }

        // Full Settings & Dynamic Island Placement Studio
        AnimatedVisibility(
            visible = showSettings,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f)
            ) + fadeIn(),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.90f, stiffness = 380f)
            ) + fadeOut()
        ) {
            SettingsSheet(
                settings = settings,
                hasOverlayPermission = hasOverlayPermission,
                onClose = { showSettings = false },
                onUpdateTheme = { mode -> scope.launch { preferences.updateThemeMode(mode) } },
                onUpdateAppIcon = { style -> scope.launch { preferences.updateAppIcon(style) } },
                onUpdateDynamicIsland = { cfg -> scope.launch { preferences.updateDynamicIsland(cfg) } },
                onUpdateCrossfade = { sec -> scope.launch { preferences.updateCrossfade(sec) } },
                onUpdateAutoMix = { en -> scope.launch { preferences.updateAutoMix(en) } },
                onUpdateEq = { eq -> scope.launch { preferences.updateEqPreset(eq) } }
            )
        }
    }
}
