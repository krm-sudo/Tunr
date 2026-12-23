package com.app.tunr.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.tunr.data.AppIconStyle
import com.app.tunr.data.DynamicIslandConfig
import com.app.tunr.data.EqPreset
import com.app.tunr.data.ThemeMode
import com.app.tunr.data.TunrSettings
import com.app.tunr.ui.components.TunrIcons
import com.app.tunr.ui.theme.LocalTunrColors
import com.app.tunr.ui.theme.TunrCoral
import com.app.tunr.ui.theme.TunrRed
import kotlin.math.roundToInt

@Composable
fun SettingsSheet(
    settings: TunrSettings,
    hasOverlayPermission: Boolean,
    onClose: () -> Unit,
    onUpdateTheme: (ThemeMode) -> Unit,
    onUpdateAppIcon: (AppIconStyle) -> Unit,
    onUpdateDynamicIsland: (DynamicIslandConfig) -> Unit,
    onUpdateCrossfade: (Int) -> Unit,
    onUpdateAutoMix: (Boolean) -> Unit,
    onUpdateEq: (EqPreset) -> Unit
) {
    val colors = LocalTunrColors.current
    val context = LocalContext.current
    val di = settings.dynamicIsland

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Settings",
                color = colors.onBackground,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.elevatedSurface)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = TunrIcons.Close,
                    contentDescription = "Close",
                    tint = colors.onBackground,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Dynamic Island Free Placement Studio
            item(key = "sec_di") {
                SettingsCard(title = "Dynamic Island Music Player") {
                    if (!hasOverlayPermission) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(TunrRed.copy(alpha = 0.14f))
                                .clickable {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    runCatching { context.startActivity(intent) }
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Izinkan Tampil di Atas Aplikasi Lain",
                                    color = colors.onBackground,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Diperlukan agar Dynamic Island selalu aktif di semua aplikasi",
                                    color = colors.secondaryText,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                text = "Buka Izin",
                                color = TunrRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    SettingsToggleRow(
                        title = "Aktifkan Dynamic Island",
                        subtitle = "Pill musik melayang di layar + tap untuk expand player",
                        checked = di.enabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !hasOverlayPermission) {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { context.startActivity(intent) }
                            } else {
                                onUpdateDynamicIsland(di.copy(enabled = enabled))
                            }
                        }
                    )

                    SettingsToggleRow(
                        title = "Bebas Geser Langsung (Drag-to-Move)",
                        subtitle = "Sentuh & seret Dynamic Island ke posisi mana saja di layar",
                        checked = di.dragToMoveEnabled,
                        onCheckedChange = { onUpdateDynamicIsland(di.copy(dragToMoveEnabled = it)) }
                    )

                    SettingsToggleRow(
                        title = "Animasi Waveform Live",
                        subtitle = "Gelombang warna mengikuti cover lagu yang diputar",
                        checked = di.showWaveform,
                        onCheckedChange = { onUpdateDynamicIsland(di.copy(showWaveform = it)) }
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Precision Sliders: X, Y, Width, Height, Radius
                    SettingsSliderRow(
                        label = "Posisi Horizontal (X)",
                        valueText = "${(di.offsetXFraction * 100f).roundToInt()}%",
                        value = di.offsetXFraction,
                        valueRange = -0.45f..0.45f,
                        onValueChange = { onUpdateDynamicIsland(di.copy(offsetXFraction = it)) }
                    )

                    SettingsSliderRow(
                        label = "Posisi Vertikal (Y dari Atas)",
                        valueText = "${di.offsetYDp.roundToInt()} dp",
                        value = di.offsetYDp,
                        valueRange = 0f..480f,
                        onValueChange = { onUpdateDynamicIsland(di.copy(offsetYDp = it)) }
                    )

                    SettingsSliderRow(
                        label = "Lebar Pill (Width)",
                        valueText = "${di.widthDp.roundToInt()} dp",
                        value = di.widthDp,
                        valueRange = 120f..320f,
                        onValueChange = { onUpdateDynamicIsland(di.copy(widthDp = it)) }
                    )

                    SettingsSliderRow(
                        label = "Tinggi Pill (Height)",
                        valueText = "${di.heightDp.roundToInt()} dp",
                        value = di.heightDp,
                        valueRange = 26f..56f,
                        onValueChange = { onUpdateDynamicIsland(di.copy(heightDp = it)) }
                    )

                    SettingsSliderRow(
                        label = "Kelengkungan Sudut (Radius)",
                        valueText = "${di.cornerRadiusDp.roundToInt()} dp",
                        value = di.cornerRadiusDp,
                        valueRange = 8f..32f,
                        onValueChange = { onUpdateDynamicIsland(di.copy(cornerRadiusDp = it)) }
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.elevatedSurface)
                            .clickable {
                                onUpdateDynamicIsland(
                                    DynamicIslandConfig(enabled = di.enabled)
                                )
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Reset ke Posisi Tengah Atas Default",
                            color = TunrRed,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 2. App Icon Switcher (A Coral / C Light Glass / B Obsidian Dark)
            item(key = "sec_icon") {
                SettingsCard(title = "App Icon (T-Note)") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppIconStyle.entries.forEach { style ->
                            val selected = style == settings.appIconStyle
                            val swatchBrush = when (style) {
                                AppIconStyle.CORAL -> Brush.linearGradient(listOf(TunrCoral, TunrRed))
                                AppIconStyle.LIGHT -> Brush.linearGradient(listOf(Color.White, Color(0xFFEAEAEF)))
                                AppIconStyle.DARK -> Brush.linearGradient(listOf(Color(0xFF28282E), Color(0xFF0A0A0D)))
                            }
                            val noteTint = if (style == AppIconStyle.LIGHT) TunrRed else Color.White

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) TunrRed.copy(alpha = 0.14f) else colors.elevatedSurface)
                                    .border(
                                        width = if (selected) 1.5.dp else 0.dp,
                                        color = if (selected) TunrRed else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onUpdateAppIcon(style) }
                                    .padding(vertical = 12.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(swatchBrush),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = TunrIcons.MusicNote,
                                        contentDescription = style.label,
                                        tint = noteTint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = style.label,
                                    color = colors.onBackground,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 3. Appearance Theme
            item(key = "sec_theme") {
                SettingsCard(title = "Appearance") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = mode == settings.themeMode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) TunrRed else colors.elevatedSurface)
                                    .clickable { onUpdateTheme(mode) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    color = if (selected) Color.White else colors.onBackground,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // 4. Audio Engine (Crossfade, AutoMix, EQ)
            item(key = "sec_audio") {
                SettingsCard(title = "Audio & Playback") {
                    SettingsToggleRow(
                        title = "AutoMix Transitions",
                        subtitle = "Transisi halus antar lagu di antrean",
                        checked = settings.autoMixEnabled,
                        onCheckedChange = onUpdateAutoMix
                    )

                    SettingsSliderRow(
                        label = "Crossfade",
                        valueText = if (settings.crossfadeSeconds == 0) "Off" else "${settings.crossfadeSeconds} dtk",
                        value = settings.crossfadeSeconds.toFloat(),
                        valueRange = 0f..12f,
                        onValueChange = { onUpdateCrossfade(it.roundToInt()) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Equalizer Preset",
                        color = colors.onBackground,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        EqPreset.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { preset ->
                                    val sel = preset == settings.eqPreset
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(if (sel) TunrRed else colors.elevatedSurface)
                                            .clickable { onUpdateEq(preset) }
                                            .padding(vertical = 9.dp, horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = preset.label,
                                            color = if (sel) Color.White else colors.onBackground,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "sec_about") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Tunr v1.0.1",
                        color = colors.secondaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Hybrid Local + Streaming • iOS 26 Liquid Glass",
                        color = colors.tertiaryText,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = LocalTunrColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .padding(16.dp)
    ) {
        Text(
            text = title,
            color = colors.onBackground,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalTunrColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.onBackground,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = colors.secondaryText,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = TunrRed
            )
        )
    }
}

@Composable
private fun SettingsSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val colors = LocalTunrColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = colors.onBackground,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = valueText,
                color = TunrRed,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = TunrRed,
                activeTrackColor = TunrRed,
                inactiveTrackColor = colors.elevatedSurface
            )
        )
    }
}
