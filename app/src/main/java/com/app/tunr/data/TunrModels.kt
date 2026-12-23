package com.app.tunr.data

import androidx.compose.runtime.Immutable

enum class TunrTab(val label: String) {
    HOME("Home"),
    NEW("New"),
    RADIO("Radio"),
    LIBRARY("Library")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppIconStyle(val aliasClass: String, val label: String, val subtitle: String) {
    CORAL("com.app.tunr.IconCoralAlias", "Coral Red", "Apple Music iOS 26 Signature"),
    LIGHT("com.app.tunr.IconLightAlias", "Light Glass", "Clean Frost White + Coral"),
    DARK("com.app.tunr.IconDarkAlias", "Obsidian Dark", "Deep OLED Dark Glass")
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class EqPreset(val label: String, val bandLevelsMb: List<Int>) {
    FLAT("Off (Flat)", listOf(0, 0, 0, 0, 0)),
    BASS_BOOST("Bass Booster", listOf(500, 350, 50, 0, 100)),
    VOCAL("Vocal Enhancer", listOf(-100, 100, 450, 350, 100)),
    LOUDNESS("Late Night / Loudness", listOf(400, 150, -50, 200, 450)),
    ACOUSTIC("Acoustic", listOf(200, 100, 150, 250, 200)),
    ELECTRONIC("Electronic", listOf(450, 250, 0, 250, 400))
}

@Immutable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val artworkUrl: String?,
    val audioUri: String? = null,
    val videoId: String? = null,
    val previewUrl: String? = null,
    val isLocal: Boolean = false,
    val isLossless: Boolean = false,
    val isExplicit: Boolean = false,
    val releaseYear: String = "",
    val genre: String = "",
    val trackNumber: Int = 0,
    val collectionId: String = "",
    val artistId: String = ""
)

@Immutable
data class AlbumInfo(
    val id: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val year: String = "",
    val genre: String = "",
    val description: String = "",
    val isPlaylist: Boolean = false,
    val tracks: List<Track> = emptyList()
)

@Immutable
data class ArtistInfo(
    val id: String,
    val name: String,
    val artworkUrl: String?,
    val genre: String = "",
    val bio: String = "",
    val latestRelease: AlbumInfo? = null,
    val topSongs: List<Track> = emptyList(),
    val albums: List<AlbumInfo> = emptyList()
)

@Immutable
data class RadioStation(
    val id: String,
    val title: String,
    val subtitle: String,
    val query: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val badge: String = "LIVE MIX"
)

@Immutable
data class LyricWord(
    val text: String,
    val startMs: Long,
    val endMs: Long
)

@Immutable
data class LyricLine(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val words: List<LyricWord> = emptyList()
)

@Immutable
data class DynamicIslandConfig(
    val enabled: Boolean = false,
    val offsetXFraction: Float = 0f,     // -0.45f .. +0.45f relative to screen width center
    val offsetYDp: Float = 10f,          // 0f .. 500f dp from top of screen
    val widthDp: Float = 186f,           // 120f .. 320f dp (compact pill width)
    val heightDp: Float = 36f,           // 26f .. 56f dp (compact pill height)
    val cornerRadiusDp: Float = 22f,     // 8f .. 32f dp
    val dragToMoveEnabled: Boolean = true,
    val showWaveform: Boolean = true
)

@Immutable
data class TunrSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appIconStyle: AppIconStyle = AppIconStyle.CORAL,
    val crossfadeSeconds: Int = 0,
    val autoMixEnabled: Boolean = true,
    val losslessBadgeEnabled: Boolean = true,
    val eqPreset: EqPreset = EqPreset.FLAT,
    val dynamicIsland: DynamicIslandConfig = DynamicIslandConfig()
)

sealed interface TunrDestination {
    data object RootTabs : TunrDestination
    data class AlbumDetail(val album: AlbumInfo) : TunrDestination
    data class ArtistDetail(val artist: ArtistInfo) : TunrDestination
    data object Search : TunrDestination
}
