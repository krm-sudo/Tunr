package com.app.tunr.player

import android.content.Context
import android.content.Intent
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.app.tunr.data.EqPreset
import com.app.tunr.data.LyricLine
import com.app.tunr.data.OnlineMusicRepository
import com.app.tunr.data.RepeatMode
import com.app.tunr.data.Track
import com.app.tunr.data.TunrPreferences
import com.app.tunr.ui.theme.ArtworkPalette
import com.app.tunr.ui.theme.extractArtworkPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val lyrics: List<LyricLine> = emptyList(),
    val isLoadingLyrics: Boolean = false,
    val artworkPalette: ArtworkPalette = ArtworkPalette.Default,
    val statusMessage: String? = null,
    val recentlyPlayed: List<Track> = emptyList()
)

object TunrPlayerManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var appContext: Context? = null
    private var preferences: TunrPreferences? = null
    private var onlineRepo: OnlineMusicRepository? = null
    private var exoPlayer: ExoPlayer? = null
    private var equalizer: Equalizer? = null

    private var tickerJob: Job? = null
    private var resolveJob: Job? = null
    private var lyricsJob: Job? = null
    private var paletteJob: Job? = null
    private var statusJob: Job? = null

    private var crossfadeSeconds: Int = 0
    private var currentEqPreset: EqPreset = EqPreset.FLAT
    private var attemptedPreviewFallback: Boolean = false

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update { it.copy(isBuffering = buffering) }
            if (playbackState == Player.STATE_READY) {
                val dur = exoPlayer?.duration?.takeIf { it > 0L }
                if (dur != null) {
                    _state.update { it.copy(durationMs = dur) }
                }
            }
            if (playbackState == Player.STATE_ENDED) {
                onTrackEnded()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val track = _state.value.currentTrack
            val preview = track?.previewUrl?.takeIf { it.isNotBlank() }
            if (track != null && !track.isLocal && !attemptedPreviewFallback && preview != null) {
                attemptedPreviewFallback = true
                playResolvedUri(track, preview, isPreviewFallback = true)
            } else {
                _state.update { it.copy(isBuffering = false, isPlaying = false) }
                showTemporaryStatus("Gagal memuat stream, coba lagu lain")
            }
        }
    }

    fun init(context: Context, prefs: TunrPreferences, repo: OnlineMusicRepository) {
        if (appContext != null) return
        appContext = context.applicationContext
        preferences = prefs
        onlineRepo = repo
        getOrCreatePlayer(context.applicationContext)
        startPositionTicker()
    }

    @OptIn(UnstableApi::class)
    fun getOrCreatePlayer(context: Context): ExoPlayer {
        exoPlayer?.let { return it }
        val appCtx = context.applicationContext

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        val httpFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent("Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Mobile Safari/537.36")
        val dataSourceFactory = DefaultDataSource.Factory(appCtx, httpFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val created = ExoPlayer.Builder(appCtx)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        created.addListener(playerListener)
        exoPlayer = created
        applyEqPreset(currentEqPreset)
        return created
    }

    private fun startBackgroundServiceIfPossible() {
        val ctx = appContext ?: return
        val intent = Intent(ctx, TunrPlaybackService::class.java)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(intent)
            } else {
                ctx.startService(intent)
            }
        }
    }

    fun playQueue(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        val finalQueue = if (shuffle) tracks.shuffled() else tracks
        val safeIndex = startIndex.coerceIn(0, finalQueue.lastIndex)
        val chosen = finalQueue[safeIndex]

        _state.update { s ->
            val updatedRecent = (listOf(chosen) + s.recentlyPlayed.filterNot { it.id == chosen.id }).take(20)
            s.copy(
                queue = finalQueue,
                currentIndex = safeIndex,
                currentTrack = chosen,
                shuffleEnabled = shuffle,
                positionMs = 0L,
                durationMs = chosen.durationMs,
                recentlyPlayed = updatedRecent,
                statusMessage = null
            )
        }
        loadAndPlayTrack(chosen)
    }

    fun playTrack(track: Track) {
        val currentQueue = _state.value.queue
        val existingIndex = currentQueue.indexOfFirst { it.id == track.id }
        if (existingIndex >= 0) {
            playAtIndex(existingIndex)
        } else {
            val newQueue = listOf(track) + currentQueue.filterNot { it.id == track.id }
            playQueue(newQueue, 0, _state.value.shuffleEnabled)
        }
    }

    fun addToUpNext(track: Track) {
        _state.update { s ->
            val list = s.queue.toMutableList()
            val insertIdx = (s.currentIndex + 1).coerceIn(0, list.size)
            list.add(insertIdx, track)
            s.copy(queue = list)
        }
        showTemporaryStatus("Ditambahkan ke Playing Next")
    }

    fun playAtIndex(index: Int) {
        val s = _state.value
        if (index !in s.queue.indices) return
        val chosen = s.queue[index]
        _state.update { st ->
            val updatedRecent = (listOf(chosen) + st.recentlyPlayed.filterNot { it.id == chosen.id }).take(20)
            st.copy(
                currentIndex = index,
                currentTrack = chosen,
                positionMs = 0L,
                durationMs = chosen.durationMs,
                recentlyPlayed = updatedRecent,
                statusMessage = null
            )
        }
        loadAndPlayTrack(chosen)
    }

    private fun loadAndPlayTrack(track: Track) {
        resolveJob?.cancel()
        lyricsJob?.cancel()
        paletteJob?.cancel()
        attemptedPreviewFallback = false

        val ctx = appContext ?: return
        getOrCreatePlayer(ctx)
        startBackgroundServiceIfPossible()

        // Dominant palette extraction
        paletteJob = scope.launch {
            val pal = extractArtworkPalette(ctx, track.artworkUrl)
            _state.update { it.copy(artworkPalette = pal) }
        }

        // Synced offline/online lyrics
        onlineRepo?.let { repo ->
            lyricsJob = scope.launch {
                _state.update { it.copy(isLoadingLyrics = true, lyrics = emptyList()) }
                val lines = repo.fetchSyncedLyrics(track)
                _state.update { it.copy(lyrics = lines, isLoadingLyrics = false) }
            }
        }

        // Fast path for local files
        if (track.isLocal && !track.audioUri.isNullOrBlank()) {
            playResolvedUri(track, track.audioUri, isPreviewFallback = false)
            return
        }

        resolveJob = scope.launch {
            _state.update { it.copy(isBuffering = true, statusMessage = null) }
            val resolved = onlineRepo?.resolveStreamUrl(track)
            if (resolved.isNullOrBlank()) {
                val preview = track.previewUrl?.takeIf { it.isNotBlank() }
                if (preview != null) {
                    attemptedPreviewFallback = true
                    playResolvedUri(track, preview, isPreviewFallback = true)
                } else {
                    _state.update { it.copy(isBuffering = false, isPlaying = false) }
                    showTemporaryStatus("Stream tidak tersedia untuk lagu ini")
                }
            } else {
                val isPrev = resolved == track.previewUrl
                if (isPrev) attemptedPreviewFallback = true
                playResolvedUri(track, resolved, isPreviewFallback = isPrev)
            }
        }
    }

    private fun playResolvedUri(track: Track, uriString: String, isPreviewFallback: Boolean) {
        val ctx = appContext ?: return
        val player = getOrCreatePlayer(ctx)

        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .apply {
                track.artworkUrl?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()

        val mediaItem = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uriString)
            .setMediaMetadata(metadata)
            .build()

        player.setMediaItem(mediaItem)
        player.prepare()
        player.playWhenReady = true

        if (isPreviewFallback) {
            showTemporaryStatus("Memutar preview AAC (server penuh)")
        }

        if (crossfadeSeconds > 0) {
            player.volume = 0.08f
            player.play()
            scope.launch {
                val steps = 12
                val stepDelay = (crossfadeSeconds * 1000L / steps).coerceIn(40L, 400L)
                for (i in 1..steps) {
                    delay(stepDelay)
                    player.volume = (i.toFloat() / steps.toFloat()).coerceIn(0.08f, 1f)
                }
            }
        } else {
            player.volume = 1f
            player.play()
        }
    }

    private fun showTemporaryStatus(msg: String) {
        statusJob?.cancel()
        _state.update { it.copy(statusMessage = msg) }
        statusJob = scope.launch {
            delay(2800L)
            _state.update { it.copy(statusMessage = null) }
        }
    }

    fun togglePlayPause() {
        val ctx = appContext ?: return
        val player = getOrCreatePlayer(ctx)
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                _state.value.currentTrack?.let { loadAndPlayTrack(it) }
            } else {
                player.play()
            }
        }
    }

    fun skipNext() {
        val s = _state.value
        if (s.queue.isEmpty()) return
        val nextIndex = if (s.currentIndex + 1 < s.queue.size) {
            s.currentIndex + 1
        } else if (s.repeatMode == RepeatMode.ALL) {
            0
        } else {
            return
        }
        playAtIndex(nextIndex)
    }

    fun skipPrevious() {
        val player = exoPlayer
        if (player != null && player.currentPosition > 3500L) {
            player.seekTo(0L)
            _state.update { it.copy(positionMs = 0L) }
            return
        }
        val s = _state.value
        if (s.queue.isEmpty()) return
        val prevIndex = if (s.currentIndex > 0) s.currentIndex - 1 else s.queue.lastIndex
        playAtIndex(prevIndex)
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        exoPlayer?.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun toggleShuffle() {
        _state.update { s ->
            val nextShuffle = !s.shuffleEnabled
            if (nextShuffle && s.queue.size > 2) {
                val cur = s.currentTrack
                val rest = s.queue.filterNot { it.id == cur?.id }.shuffled()
                val newQ = if (cur != null) listOf(cur) + rest else rest
                s.copy(shuffleEnabled = true, queue = newQ, currentIndex = 0)
            } else {
                s.copy(shuffleEnabled = nextShuffle)
            }
        }
    }

    fun cycleRepeatMode() {
        _state.update { s ->
            val next = when (s.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            s.copy(repeatMode = next)
        }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        crossfadeSeconds = seconds.coerceIn(0, 12)
    }

    @OptIn(UnstableApi::class)
    fun applyEqPreset(preset: EqPreset) {
        currentEqPreset = preset
        val sessionId = exoPlayer?.audioSessionId ?: return
        if (sessionId <= 0) return
        runCatching {
            if (equalizer == null) {
                equalizer = Equalizer(0, sessionId)
            }
            equalizer?.let { eq ->
                eq.enabled = preset != EqPreset.FLAT
                val bands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                for (b in 0 until bands) {
                    val level = preset.bandLevelsMb.getOrElse(b) { 0 }
                        .toShort()
                        .coerceIn(range[0], range[1])
                    eq.setBandLevel(b.toShort(), level)
                }
            }
        }
    }

    private fun onTrackEnded() {
        val s = _state.value
        when (s.repeatMode) {
            RepeatMode.ONE -> {
                exoPlayer?.seekTo(0L)
                exoPlayer?.play()
            }
            RepeatMode.ALL -> skipNext()
            RepeatMode.OFF -> {
                if (s.currentIndex + 1 < s.queue.size) {
                    skipNext()
                } else {
                    _state.update { it.copy(isPlaying = false, positionMs = 0L) }
                }
            }
        }
    }

    private fun startPositionTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val p = exoPlayer
                if (p != null && p.isPlaying) {
                    val pos = p.currentPosition.coerceAtLeast(0L)
                    val dur = p.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                }
                delay(100L)
            }
        }
    }
}
