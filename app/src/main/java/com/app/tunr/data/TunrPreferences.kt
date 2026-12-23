package com.app.tunr.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

private val Context.tunrDataStore: DataStore<Preferences> by preferencesDataStore(name = "tunr_prefs")

class TunrPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_ICON = stringPreferencesKey("app_icon")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_sec")
        val AUTOMIX = booleanPreferencesKey("automix")
        val LOSSLESS_BADGE = booleanPreferencesKey("lossless_badge")
        val EQ_PRESET = stringPreferencesKey("eq_preset")

        val DI_ENABLED = booleanPreferencesKey("di_enabled")
        val DI_OFFSET_X = floatPreferencesKey("di_offset_x")
        val DI_OFFSET_Y = floatPreferencesKey("di_offset_y")
        val DI_WIDTH = floatPreferencesKey("di_width")
        val DI_HEIGHT = floatPreferencesKey("di_height")
        val DI_RADIUS = floatPreferencesKey("di_radius")
        val DI_DRAG = booleanPreferencesKey("di_drag")
        val DI_WAVEFORM = booleanPreferencesKey("di_waveform")

        val FAVORITE_IDS = stringSetPreferencesKey("favorite_ids")
        val PINNED_IDS = stringSetPreferencesKey("pinned_ids")
    }

    val settingsFlow: Flow<TunrSettings> = context.tunrDataStore.data.map { p ->
        val theme = runCatching {
            ThemeMode.valueOf(p[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)

        val icon = runCatching {
            AppIconStyle.valueOf(p[Keys.APP_ICON] ?: AppIconStyle.CORAL.name)
        }.getOrDefault(AppIconStyle.CORAL)

        val eq = runCatching {
            EqPreset.valueOf(p[Keys.EQ_PRESET] ?: EqPreset.FLAT.name)
        }.getOrDefault(EqPreset.FLAT)

        TunrSettings(
            themeMode = theme,
            appIconStyle = icon,
            crossfadeSeconds = p[Keys.CROSSFADE_SEC] ?: 0,
            autoMixEnabled = p[Keys.AUTOMIX] ?: true,
            losslessBadgeEnabled = p[Keys.LOSSLESS_BADGE] ?: true,
            eqPreset = eq,
            dynamicIsland = DynamicIslandConfig(
                enabled = p[Keys.DI_ENABLED] ?: false,
                offsetXFraction = (p[Keys.DI_OFFSET_X] ?: 0f).coerceIn(-0.45f, 0.45f),
                offsetYDp = (p[Keys.DI_OFFSET_Y] ?: 10f).coerceIn(0f, 600f),
                widthDp = (p[Keys.DI_WIDTH] ?: 186f).coerceIn(110f, 340f),
                heightDp = (p[Keys.DI_HEIGHT] ?: 36f).coerceIn(26f, 64f),
                cornerRadiusDp = (p[Keys.DI_RADIUS] ?: 22f).coerceIn(8f, 36f),
                dragToMoveEnabled = p[Keys.DI_DRAG] ?: true,
                showWaveform = p[Keys.DI_WAVEFORM] ?: true
            )
        )
    }

    val favoriteIdsFlow: Flow<Set<String>> = context.tunrDataStore.data.map { p ->
        p[Keys.FAVORITE_IDS] ?: emptySet()
    }

    val pinnedIdsFlow: Flow<Set<String>> = context.tunrDataStore.data.map { p ->
        p[Keys.PINNED_IDS] ?: emptySet()
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.tunrDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateAppIcon(style: AppIconStyle) {
        context.tunrDataStore.edit { it[Keys.APP_ICON] = style.name }
        applyAppIconAlias(context, style)
    }

    suspend fun updateCrossfade(seconds: Int) {
        context.tunrDataStore.edit { it[Keys.CROSSFADE_SEC] = seconds.coerceIn(0, 12) }
    }

    suspend fun updateAutoMix(enabled: Boolean) {
        context.tunrDataStore.edit { it[Keys.AUTOMIX] = enabled }
    }

    suspend fun updateEqPreset(preset: EqPreset) {
        context.tunrDataStore.edit { it[Keys.EQ_PRESET] = preset.name }
    }

    suspend fun updateDynamicIsland(config: DynamicIslandConfig) {
        context.tunrDataStore.edit {
            it[Keys.DI_ENABLED] = config.enabled
            it[Keys.DI_OFFSET_X] = config.offsetXFraction.coerceIn(-0.45f, 0.45f)
            it[Keys.DI_OFFSET_Y] = config.offsetYDp.coerceIn(0f, 600f)
            it[Keys.DI_WIDTH] = config.widthDp.coerceIn(110f, 340f)
            it[Keys.DI_HEIGHT] = config.heightDp.coerceIn(26f, 64f)
            it[Keys.DI_RADIUS] = config.cornerRadiusDp.coerceIn(8f, 36f)
            it[Keys.DI_DRAG] = config.dragToMoveEnabled
            it[Keys.DI_WAVEFORM] = config.showWaveform
        }
    }

    suspend fun toggleFavorite(trackId: String) {
        context.tunrDataStore.edit { p ->
            val current = p[Keys.FAVORITE_IDS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(trackId)) current.remove(trackId)
            p[Keys.FAVORITE_IDS] = current
        }
    }

    suspend fun togglePin(itemId: String) {
        context.tunrDataStore.edit { p ->
            val current = p[Keys.PINNED_IDS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(itemId)) current.remove(itemId)
            p[Keys.PINNED_IDS] = current
        }
    }

    // Offline lyrics cache on internal storage (iOS 26.2 Offline Lyrics parity)
    private fun lyricsCacheFile(trackKey: String): File {
        val dir = File(context.filesDir, "offline_lyrics").apply { mkdirs() }
        val safeName = trackKey.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(80)
        return File(dir, "$safeName.lrc")
    }

    suspend fun readOfflineLyrics(trackKey: String): String? = withContext(Dispatchers.IO) {
        val file = lyricsCacheFile(trackKey)
        if (file.exists() && file.length() > 4) file.readText() else null
    }

    suspend fun saveOfflineLyrics(trackKey: String, rawLrc: String) = withContext(Dispatchers.IO) {
        if (rawLrc.isBlank()) return@withContext
        runCatching { lyricsCacheFile(trackKey).writeText(rawLrc) }
    }

    companion object {
        fun applyAppIconAlias(context: Context, selected: AppIconStyle) {
            val pm = context.packageManager
            val pkg = context.packageName
            AppIconStyle.entries.forEach { style ->
                val state = if (style == selected) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                runCatching {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, style.aliasClass),
                        state,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
    }
}
