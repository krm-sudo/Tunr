package com.app.tunr.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.app.tunr.data.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val TunrRed = Color(0xFFFA233B)
val TunrCoral = Color(0xFFFB5C74)
val TunrDarkBg = Color(0xFF000000)
val TunrDarkSurface = Color(0xFF1C1C1E)
val TunrDarkElevated = Color(0xFF2C2C2E)
val TunrLightBg = Color(0xFFFFFFFF)
val TunrLightSurface = Color(0xFFF2F2F7)
val TunrLightElevated = Color(0xFFE5E5EA)

@Immutable
data class TunrColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val onBackground: Color,
    val secondaryText: Color,
    val tertiaryText: Color,
    val divider: Color,
    val accent: Color,
    val glassSurfaceTint: Color,
    val glassStroke: Color,
    val cardBg: Color
)

val LocalTunrColors = staticCompositionLocalOf {
    TunrColors(
        isDark = false,
        background = TunrLightBg,
        surface = TunrLightSurface,
        elevatedSurface = TunrLightElevated,
        onBackground = Color(0xFF000000),
        secondaryText = Color(0xFF6E6E73),
        tertiaryText = Color(0xFF8E8E93),
        divider = Color(0x1F000000),
        accent = TunrRed,
        glassSurfaceTint = Color(0xFFFFFFFF).copy(alpha = 0.22f),
        glassStroke = Color(0xFFFFFFFF).copy(alpha = 0.65f),
        cardBg = Color(0xFFF5F5F7)
    )
}

private val TunrDarkScheme = darkColorScheme(
    primary = TunrRed,
    secondary = TunrCoral,
    background = TunrDarkBg,
    surface = TunrDarkSurface,
    surfaceVariant = TunrDarkElevated,
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White
)

private val TunrLightScheme = lightColorScheme(
    primary = TunrRed,
    secondary = TunrCoral,
    background = TunrLightBg,
    surface = TunrLightSurface,
    surfaceVariant = TunrLightElevated,
    onPrimary = Color.White,
    onBackground = Color.Black,
    onSurface = Color.Black
)

private val TunrTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.2).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun TunrTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val tunrColors = if (isDark) {
        TunrColors(
            isDark = true,
            background = TunrDarkBg,
            surface = TunrDarkSurface,
            elevatedSurface = TunrDarkElevated,
            onBackground = Color.White,
            secondaryText = Color(0xFFAEAEB2),
            tertiaryText = Color(0xFF7C7C82),
            divider = Color(0x24FFFFFF),
            accent = TunrRed,
            glassSurfaceTint = Color(0xFF141416).copy(alpha = 0.16f),
            glassStroke = Color(0xFFFFFFFF).copy(alpha = 0.22f),
            cardBg = Color(0xFF1C1C1E)
        )
    } else {
        TunrColors(
            isDark = false,
            background = TunrLightBg,
            surface = TunrLightSurface,
            elevatedSurface = TunrLightElevated,
            onBackground = Color.Black,
            secondaryText = Color(0xFF6E6E73),
            tertiaryText = Color(0xFF8E8E93),
            divider = Color(0x1A000000),
            accent = TunrRed,
            glassSurfaceTint = Color(0xFFFFFFFF).copy(alpha = 0.22f),
            glassStroke = Color(0xFFFFFFFF).copy(alpha = 0.65f),
            cardBg = Color(0xFFF5F5F7)
        )
    }

    CompositionLocalProvider(LocalTunrColors provides tunrColors) {
        MaterialTheme(
            colorScheme = if (isDark) TunrDarkScheme else TunrLightScheme,
            typography = TunrTypography,
            content = content
        )
    }
}

data class ArtworkPalette(
    val dominant: Color,
    val vibrant: Color,
    val darkMuted: Color,
    val isLightDominant: Boolean
) {
    companion object {
        val Default = ArtworkPalette(
            dominant = Color(0xFF282038),
            vibrant = Color(0xFFFA233B),
            darkMuted = Color(0xFF121018),
            isLightDominant = false
        )
    }
}

suspend fun extractArtworkPalette(context: Context, artworkModel: Any?): ArtworkPalette {
    if (artworkModel == null || (artworkModel is String && artworkModel.isBlank())) {
        return ArtworkPalette.Default
    }
    return withContext(Dispatchers.IO) {
        try {
            val request = ImageRequest.Builder(context)
                .data(artworkModel)
                .size(160)
                .allowHardware(false)
                .build()
            val result = context.imageLoader.execute(request)
            val bitmap: Bitmap? = (result as? SuccessResult)?.drawable?.let { drawable ->
                (drawable as? BitmapDrawable)?.bitmap
            }
            if (bitmap == null) return@withContext ArtworkPalette.Default

            val palette = Palette.from(bitmap).maximumColorCount(16).generate()
            val domInt = palette.getVibrantColor(
                palette.getDominantColor(
                    palette.getMutedColor(0xFF282038.toInt())
                )
            )
            val vibInt = palette.getLightVibrantColor(
                palette.getVibrantColor(0xFFFA233B.toInt())
            )
            val darkInt = palette.getDarkMutedColor(
                palette.getDarkVibrantColor(0xFF14121A.toInt())
            )
            val domColor = Color(domInt)
            ArtworkPalette(
                dominant = domColor,
                vibrant = Color(vibInt),
                darkMuted = Color(darkInt),
                isLightDominant = domColor.luminance() > 0.45f
            )
        } catch (_: Throwable) {
            ArtworkPalette.Default
        }
    }
}
