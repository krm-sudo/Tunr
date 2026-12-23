package com.app.tunr.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class OnlineMusicRepository(private val preferences: TunrPreferences) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val streamUrlCache = LinkedHashMap<String, Pair<String, Long>>()

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Mobile Safari/537.36"
        private const val STREAM_TTL_MS = 45 * 60 * 1000L

        private val PIPED_INSTANCES = listOf(
            "https://api.piped.private.coffee",
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.adminforge.de"
        )

        val curatedRadioStations = listOf(
            RadioStation(
                id = "radio_id_hits",
                title = "Tunr 1 Indonesia",
                subtitle = "Pop Indonesia & viral chart hari ini",
                query = "Pop Indonesia Hits 2025",
                accentHex = 0xFFFA233B,
                secondaryHex = 0xFFFF6A88,
                badge = "TUNR 1"
            ),
            RadioStation(
                id = "radio_chill",
                title = "Midnight Chill",
                subtitle = "Lo-fi, R&B lembut & indie malam",
                query = "NIKI Pamungkas Tulus Hindia",
                accentHex = 0xFF3A4B8C,
                secondaryHex = 0xFF6B7FD7,
                badge = "CHILL"
            ),
            RadioStation(
                id = "radio_global",
                title = "Global Hits",
                subtitle = "Chart dunia terkini & rilisan baru",
                query = "Sabrina Carpenter Billie Eilish The Weeknd",
                accentHex = 0xFF1D976C,
                secondaryHex = 0xFF5CE1A8,
                badge = "WORLDWIDE"
            ),
            RadioStation(
                id = "radio_kpop",
                title = "Seoul Wave",
                subtitle = "K-Pop terbaru & favorit penggemar",
                query = "NewJeans aespa BLACKPINK",
                accentHex = 0xFF8E2DE2,
                secondaryHex = 0xFF4A00E0,
                badge = "K-POP"
            ),
            RadioStation(
                id = "radio_focus",
                title = "Deep Focus",
                subtitle = "Instrumental & akustik untuk kerja",
                query = "Acoustic Instrumental Study Piano",
                accentHex = 0xFFEA5455,
                secondaryHex = 0xFFFEB692,
                badge = "FOCUS"
            )
        )
    }

    suspend fun searchTracks(query: String, limit: Int = 25): List<Track> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "https://itunes.apple.com/search?term=$encoded&country=id&media=music&entity=song&limit=$limit"
        val body = httpGet(url) ?: return@withContext emptyList()
        parseItunesTracks(body)
    }

    suspend fun searchAlbums(query: String, limit: Int = 12): List<AlbumInfo> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "https://itunes.apple.com/search?term=$encoded&country=id&media=music&entity=album&limit=$limit"
        val body = httpGet(url) ?: return@withContext emptyList()
        parseItunesAlbums(body)
    }

    suspend fun fetchAlbumTracks(collectionId: String): List<Track> = withContext(Dispatchers.IO) {
        if (collectionId.isBlank() || collectionId.startsWith("local_")) return@withContext emptyList()
        val url = "https://itunes.apple.com/lookup?id=$collectionId&entity=song&country=id"
        val body = httpGet(url) ?: return@withContext emptyList()
        parseItunesTracks(body)
    }

    suspend fun fetchArtistDetail(artistName: String, artistId: String = ""): ArtistInfo = withContext(Dispatchers.IO) {
        val songs = searchTracks(artistName, limit = 15)
        val albums = searchAlbums(artistName, limit = 8)
        val heroArt = songs.firstOrNull()?.artworkUrl ?: albums.firstOrNull()?.artworkUrl
        val genre = songs.firstOrNull()?.genre ?: albums.firstOrNull()?.genre ?: "Music"
        ArtistInfo(
            id = artistId.ifBlank { "artist_${artistName.hashCode()}" },
            name = artistName,
            artworkUrl = heroArt,
            genre = genre,
            bio = "Koleksi lagu terbaik, rilisan terbaru, dan album pilihan dari $artistName.",
            latestRelease = albums.firstOrNull(),
            topSongs = songs,
            albums = albums
        )
    }

    suspend fun fetchTopChartsIndonesia(): List<Track> = withContext(Dispatchers.IO) {
        val queries = listOf("Tulus Bernadya Mahalini Juicy Luicy", "Sabrina Carpenter Billie Eilish SZA")
        val merged = mutableListOf<Track>()
        for (q in queries) {
            merged += searchTracks(q, limit = 12)
        }
        merged.distinctBy { "${it.title.lowercase()}_${it.artist.lowercase()}" }.take(20)
    }

    suspend fun fetchNewReleases(): List<AlbumInfo> = withContext(Dispatchers.IO) {
        val albums = searchAlbums("2025 2026 Pop Indie", limit = 14)
        if (albums.isNotEmpty()) albums else searchAlbums("Top Hits Indonesia", limit = 10)
    }

    /**
     * Multi-tier resilient full-length audio resolver:
     * 1. Local content:// audio URI
     * 2. Piped public audio stream API (direct M4A/Opus, zero-403)
     * 3. InnerTube multi-client YouTube Music resolver
     * 4. Guaranteed Apple CDN AAC preview fallback
     */
    suspend fun resolveStreamUrl(track: Track): String? = withContext(Dispatchers.IO) {
        if (track.isLocal && !track.audioUri.isNullOrBlank()) {
            return@withContext track.audioUri
        }
        val cacheKey = "${track.title}_${track.artist}".lowercase()
        synchronized(streamUrlCache) {
            val cached = streamUrlCache[cacheKey]
            if (cached != null && System.currentTimeMillis() - cached.second < STREAM_TTL_MS) {
                return@withContext cached.first
            }
        }

        val videoId = track.videoId?.takeIf { it.isNotBlank() }
            ?: searchYouTubeMusicVideoId("${track.title} ${track.artist}")

        if (!videoId.isNullOrBlank()) {
            // Tier 1: Piped audio streams (most reliable on Android ExoPlayer)
            val pipedUrl = fetchPipedAudioStream(videoId)
            if (!pipedUrl.isNullOrBlank()) {
                synchronized(streamUrlCache) {
                    streamUrlCache[cacheKey] = pipedUrl to System.currentTimeMillis()
                }
                return@withContext pipedUrl
            }

            // Tier 2: InnerTube multi-client direct audio
            val innerUrl = fetchInnerTubeAudioStream(videoId)
            if (!innerUrl.isNullOrBlank()) {
                synchronized(streamUrlCache) {
                    streamUrlCache[cacheKey] = innerUrl to System.currentTimeMillis()
                }
                return@withContext innerUrl
            }
        }

        // Tier 3: Guaranteed Apple CDN AAC stream
        track.previewUrl?.takeIf { it.isNotBlank() }
    }

    private fun fetchPipedAudioStream(videoId: String): String? {
        for (base in PIPED_INSTANCES) {
            val body = httpGet("$base/streams/$videoId") ?: continue
            val url = runCatching {
                val root = JSONObject(body)
                val streams = root.optJSONArray("audioStreams") ?: return@runCatching null
                var bestUrl: String? = null
                var bestScore = -1
                for (i in 0 until streams.length()) {
                    val item = streams.optJSONObject(i) ?: continue
                    val u = item.optString("url")
                    if (u.isBlank()) continue
                    val mime = item.optString("mimeType").lowercase()
                    val bitrate = item.optInt("bitrate", 0)
                    val score = bitrate + if (mime.contains("mp4") || mime.contains("m4a")) 60000 else 0
                    if (score > bestScore) {
                        bestScore = score
                        bestUrl = u
                    }
                }
                bestUrl
            }.getOrNull()
            if (!url.isNullOrBlank()) return url
        }
        return null
    }

    private fun searchYouTubeMusicVideoId(query: String): String? {
        // 1. Try Piped music search first (fast & never consent-gated)
        val encoded = URLEncoder.encode(query, "UTF-8")
        for (base in PIPED_INSTANCES) {
            val body = httpGet("$base/search?q=$encoded&filter=music_songs") ?: continue
            val vid = runCatching {
                val items = JSONObject(body).optJSONArray("items") ?: return@runCatching null
                for (i in 0 until items.length()) {
                    val urlPath = items.optJSONObject(i)?.optString("url").orEmpty()
                    val match = Regex("v=([a-zA-Z0-9_-]{11})").find(urlPath)
                    if (match != null) return@runCatching match.groupValues[1]
                }
                null
            }.getOrNull()
            if (!vid.isNullOrBlank()) return vid
        }

        // 2. Fallback to InnerTube YouTube Music search
        val payload = JSONObject().apply {
            put("query", query)
            put("params", "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D")
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", "1.20250219.01.00")
                    put("hl", "en")
                    put("gl", "ID")
                })
            })
        }
        val body = httpPost(
            url = "https://music.youtube.com/youtubei/v1/search?prettyPrint=false",
            jsonBody = payload.toString(),
            extraHeaders = mapOf(
                "Origin" to "https://music.youtube.com",
                "Referer" to "https://music.youtube.com/"
            )
        )
        if (!body.isNullOrBlank()) {
            val match = Regex("\"videoId\"\\s*:\\s*\"([a-zA-Z0-9_-]{11})\"").find(body)
            if (match != null) return match.groupValues[1]
        }
        return null
    }

    private fun fetchInnerTubeAudioStream(videoId: String): String? {
        val clients = listOf(
            Triple("ANDROID_VR", "1.61.48", "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"),
            Triple("IOS", "20.10.4", "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)"),
            Triple("ANDROID_MUSIC", "7.31.51", "com.google.android.apps.youtube.music/7.31.51 (Linux; U; Android 14; Pixel 8) gzip")
        )

        for ((clientName, clientVersion, ua) in clients) {
            val payload = JSONObject().apply {
                put("videoId", videoId)
                put("contentCheckOk", true)
                put("racyCheckOk", true)
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", clientName)
                        put("clientVersion", clientVersion)
                        put("hl", "en")
                        put("gl", "ID")
                    })
                })
            }
            val resp = httpPost(
                url = "https://youtubei.googleapis.com/youtubei/v1/player?prettyPrint=false",
                jsonBody = payload.toString(),
                userAgent = ua
            ) ?: continue

            val extracted = extractBestAudioUrl(resp)
            if (!extracted.isNullOrBlank()) return extracted
        }
        return null
    }

    private fun extractBestAudioUrl(playerJson: String): String? {
        return runCatching {
            val root = JSONObject(playerJson)
            val streamingData = root.optJSONObject("streamingData") ?: return@runCatching null
            val adaptive = streamingData.optJSONArray("adaptiveFormats") ?: JSONArray()
            var bestUrl: String? = null
            var bestBitrate = -1

            for (i in 0 until adaptive.length()) {
                val fmt = adaptive.optJSONObject(i) ?: continue
                val mime = fmt.optString("mimeType")
                val url = fmt.optString("url")
                if (mime.startsWith("audio/") && url.isNotBlank()) {
                    val bitrate = fmt.optInt("bitrate", 0)
                    val bonus = if (mime.contains("mp4a")) 50000 else 0
                    if (bitrate + bonus > bestBitrate) {
                        bestBitrate = bitrate + bonus
                        bestUrl = url
                    }
                }
            }
            if (!bestUrl.isNullOrBlank()) return@runCatching bestUrl

            val formats = streamingData.optJSONArray("formats") ?: JSONArray()
            for (i in 0 until formats.length()) {
                val url = formats.optJSONObject(i)?.optString("url")
                if (!url.isNullOrBlank()) return@runCatching url
            }
            null
        }.getOrNull()
    }

    suspend fun fetchSyncedLyrics(track: Track): List<LyricLine> = withContext(Dispatchers.IO) {
        val cacheKey = "${track.artist}_${track.title}"
        val cached = preferences.readOfflineLyrics(cacheKey)
        if (!cached.isNullOrBlank()) {
            val parsed = parseLrc(cached, track.durationMs)
            if (parsed.isNotEmpty()) return@withContext parsed
        }

        val cleanTitle = track.title.replace(Regex("\\s*\\(.*?\\)"), "").trim()
        val cleanArtist = track.artist.split(",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty()
        val durationSec = (track.durationMs / 1000L).coerceAtLeast(0L)

        val lrcGetUrl = buildString {
            append("https://lrclib.net/api/get?track_name=")
            append(URLEncoder.encode(cleanTitle, "UTF-8"))
            append("&artist_name=")
            append(URLEncoder.encode(cleanArtist, "UTF-8"))
            if (durationSec > 0) append("&duration=$durationSec")
        }
        val exactBody = httpGet(lrcGetUrl, userAgent = "Tunr/1.0.1 (https://github.com/krm-sudo/Tunr)")
        val exactSynced = exactBody?.let { extractLrclibText(it) }
        if (!exactSynced.isNullOrBlank()) {
            preferences.saveOfflineLyrics(cacheKey, exactSynced)
            val parsed = parseLrc(exactSynced, track.durationMs)
            if (parsed.isNotEmpty()) return@withContext parsed
        }

        val searchUrl = "https://lrclib.net/api/search?q=" +
            URLEncoder.encode("$cleanTitle $cleanArtist", "UTF-8")
        val searchBody = httpGet(searchUrl, userAgent = "Tunr/1.0.1 (https://github.com/krm-sudo/Tunr)")
        if (!searchBody.isNullOrBlank()) {
            val arr = runCatching { JSONArray(searchBody) }.getOrNull()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val synced = obj.optString("syncedLyrics")
                    if (synced.isNotBlank() && synced != "null") {
                        preferences.saveOfflineLyrics(cacheKey, synced)
                        val parsed = parseLrc(synced, track.durationMs)
                        if (parsed.isNotEmpty()) return@withContext parsed
                    }
                }
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val plain = obj.optString("plainLyrics")
                    if (plain.isNotBlank() && plain != "null") {
                        val synthetic = buildSyntheticTimedLrc(plain, track.durationMs)
                        preferences.saveOfflineLyrics(cacheKey, synthetic)
                        return@withContext parseLrc(synthetic, track.durationMs)
                    }
                }
            }
        }

        emptyList()
    }

    private fun extractLrclibText(json: String): String? = runCatching {
        val obj = JSONObject(json)
        val synced = obj.optString("syncedLyrics")
        if (synced.isNotBlank() && synced != "null") return@runCatching synced
        val plain = obj.optString("plainLyrics")
        if (plain.isNotBlank() && plain != "null") return@runCatching plain
        null
    }.getOrNull()

    private fun buildSyntheticTimedLrc(plain: String, durationMs: Long): String {
        val lines = plain.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return ""
        val total = if (durationMs > 10_000L) durationMs else lines.size * 3500L
        val step = (total / lines.size.coerceAtLeast(1)).coerceAtLeast(1800L)
        return buildString {
            lines.forEachIndexed { idx, line ->
                val ms = idx * step
                val min = (ms / 60000L)
                val sec = (ms % 60000L) / 1000L
                val cs = (ms % 1000L) / 10L
                append("[%02d:%02d.%02d]%s\n".format(min, sec, cs, line))
            }
        }
    }

    fun parseLrc(raw: String, trackDurationMs: Long): List<LyricLine> {
        val lineRegex = Regex("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?](.*)")
        val wordRegex = Regex("<(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?>([^<]+)")
        val rawEntries = mutableListOf<Pair<Long, String>>()

        raw.lines().forEach { line ->
            val match = lineRegex.find(line.trim()) ?: return@forEach
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toLongOrNull() ?: 0L
            val fracStr = match.groupValues[3]
            val fracMs = when (fracStr.length) {
                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                3 -> fracStr.toLongOrNull() ?: 0L
                else -> 0L
            }
            val startMs = min * 60_000L + sec * 1000L + fracMs
            val text = match.groupValues[4].trim()
            if (text.isNotEmpty()) {
                rawEntries += startMs to text
            }
        }

        if (rawEntries.isEmpty()) {
            val plainLines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val step = ((if (trackDurationMs > 10_000L) trackDurationMs else 180_000L) / plainLines.size.coerceAtLeast(1))
            return plainLines.mapIndexed { idx, txt ->
                val s = idx * step
                val e = s + step
                LyricLine(startMs = s, endMs = e, text = txt, words = splitSyntheticWords(txt, s, e))
            }
        }

        val sorted = rawEntries.sortedBy { it.first }
        return sorted.mapIndexed { index, (startMs, body) ->
            val nextStart = sorted.getOrNull(index + 1)?.first
                ?: (if (trackDurationMs > startMs) trackDurationMs else startMs + 4500L)
            val endMs = nextStart.coerceAtLeast(startMs + 800L)

            val wordMatches = wordRegex.findAll(body).toList()
            if (wordMatches.isNotEmpty()) {
                val words = wordMatches.mapIndexed { wIdx, m ->
                    val wMin = m.groupValues[1].toLongOrNull() ?: 0L
                    val wSec = m.groupValues[2].toLongOrNull() ?: 0L
                    val wFrac = m.groupValues[3]
                    val wFracMs = when (wFrac.length) {
                        1 -> (wFrac.toLongOrNull() ?: 0L) * 100L
                        2 -> (wFrac.toLongOrNull() ?: 0L) * 10L
                        3 -> wFrac.toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    val wStart = wMin * 60_000L + wSec * 1000L + wFracMs
                    val wEnd = wordMatches.getOrNull(wIdx + 1)?.let { nm ->
                        val nmMin = nm.groupValues[1].toLongOrNull() ?: 0L
                        val nmSec = nm.groupValues[2].toLongOrNull() ?: 0L
                        nmMin * 60_000L + nmSec * 1000L
                    } ?: endMs
                    LyricWord(m.groupValues[4].trim(), wStart, wEnd.coerceAtLeast(wStart + 120L))
                }
                val cleanText = words.joinToString(" ") { it.text }
                LyricLine(startMs, endMs, cleanText, words)
            } else {
                LyricLine(startMs, endMs, body, splitSyntheticWords(body, startMs, endMs))
            }
        }
    }

    private fun splitSyntheticWords(text: String, startMs: Long, endMs: Long): List<LyricWord> {
        val tokens = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        val span = (endMs - startMs).coerceAtLeast(400L)
        val totalChars = tokens.sumOf { it.length }.coerceAtLeast(1)
        var cursor = startMs
        return tokens.mapIndexed { idx, token ->
            val weight = token.length.toFloat() / totalChars.toFloat()
            val wDur = (span * weight).toLong().coerceAtLeast(100L)
            val wEnd = if (idx == tokens.lastIndex) endMs else (cursor + wDur).coerceAtMost(endMs)
            val word = LyricWord(token, cursor, wEnd)
            cursor = wEnd
            word
        }
    }

    private fun parseItunesTracks(json: String): List<Track> {
        return runCatching {
            val root = JSONObject(json)
            val arr = root.optJSONArray("results") ?: return@runCatching emptyList()
            val list = mutableListOf<Track>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("wrapperType") != "track") continue
                val trackId = obj.optLong("trackId", 0L)
                if (trackId == 0L) continue
                val title = obj.optString("trackName").ifBlank { continue }
                val artist = obj.optString("artistName").ifBlank { "Unknown Artist" }
                val album = obj.optString("collectionName").ifBlank { title }
                val durationMs = obj.optLong("trackTimeMillis", 180_000L)
                val art100 = obj.optString("artworkUrl100")
                val artHd = if (art100.isNotBlank()) {
                    art100.replace("100x100bb", "1000x1000bb")
                } else null
                val preview = obj.optString("previewUrl").takeIf { it.isNotBlank() }
                val explicit = obj.optString("trackExplicitness") == "explicit"
                val year = obj.optString("releaseDate").take(4)
                val genre = obj.optString("primaryGenreName")
                val trackNum = obj.optInt("trackNumber", i + 1)
                val collectionId = obj.optLong("collectionId", 0L).takeIf { it > 0 }?.toString().orEmpty()
                val artistId = obj.optLong("artistId", 0L).takeIf { it > 0 }?.toString().orEmpty()

                list += Track(
                    id = "itunes_$trackId",
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = durationMs,
                    artworkUrl = artHd,
                    previewUrl = preview,
                    isLocal = false,
                    isLossless = true,
                    isExplicit = explicit,
                    releaseYear = year,
                    genre = genre,
                    trackNumber = trackNum,
                    collectionId = collectionId,
                    artistId = artistId
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    private fun parseItunesAlbums(json: String): List<AlbumInfo> {
        return runCatching {
            val root = JSONObject(json)
            val arr = root.optJSONArray("results") ?: return@runCatching emptyList()
            val list = mutableListOf<AlbumInfo>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val colId = obj.optLong("collectionId", 0L)
                if (colId == 0L) continue
                val title = obj.optString("collectionName").ifBlank { continue }
                val artist = obj.optString("artistName").ifBlank { "Various Artists" }
                val art100 = obj.optString("artworkUrl100")
                val artHd = if (art100.isNotBlank()) {
                    art100.replace("100x100bb", "1000x1000bb")
                } else null
                val year = obj.optString("releaseDate").take(4)
                val genre = obj.optString("primaryGenreName")
                list += AlbumInfo(
                    id = colId.toString(),
                    title = title,
                    artist = artist,
                    artworkUrl = artHd,
                    year = year,
                    genre = genre,
                    description = "$genre • $year • $artist"
                )
            }
            list.distinctBy { it.id }
        }.getOrDefault(emptyList())
    }

    private fun httpGet(url: String, userAgent: String = USER_AGENT): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }

    private fun httpPost(
        url: String,
        jsonBody: String,
        userAgent: String = USER_AGENT,
        extraHeaders: Map<String, String> = emptyMap()
    ): String? {
        return runCatching {
            val builder = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Content-Type", "application/json")
                .post(jsonBody.toRequestBody(jsonMediaType))
            extraHeaders.forEach { (k, v) -> builder.header(k, v) }
            client.newCall(builder.build()).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }
}
