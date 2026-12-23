package com.app.tunr.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.app.tunr.data.Track
import com.app.tunr.data.TunrTab
import com.app.tunr.ui.theme.LocalTunrColors
import com.app.tunr.ui.theme.TunrRed
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight

fun Modifier.tunrLiquidGlass(
    backdrop: Backdrop,
    shape: Shape,
    surfaceTint: Color,
    strokeColor: Color,
    blurDp: Dp = 1.2.dp
): Modifier = this
    .clip(shape)
    .drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        highlight = { Highlight.Default },
        effects = {
            vibrancy()
            blur(blurDp.toPx())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(
                    refractionHeight = 20.dp.toPx(),
                    refractionAmount = 38.dp.toPx(),
                    depthEffect = true,
                    chromaticAberration = false
                )
            }
        },
        onDrawSurface = {
            drawRect(color = surfaceTint, size = size)
        }
    )
    .border(width = 0.75.dp, color = strokeColor, shape = shape)

@Composable
fun TunrGlassCircleButton(
    backdrop: Backdrop,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 18.dp,
    tint: Color? = null,
    surfaceTintOverride: Color? = null
) {
    val colors = LocalTunrColors.current
    val resolvedTint = tint ?: colors.onBackground
    val surface = surfaceTintOverride ?: colors.glassSurfaceTint
    Box(
        modifier = modifier
            .size(size)
            .tunrLiquidGlass(
                backdrop = backdrop,
                shape = CircleShape,
                surfaceTint = surface,
                strokeColor = colors.glassStroke
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun TunrGlassCapsule(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    surfaceTintOverride: Color? = null,
    content: @Composable () -> Unit
) {
    val colors = LocalTunrColors.current
    Box(
        modifier = modifier
            .tunrLiquidGlass(
                backdrop = backdrop,
                shape = CircleShape,
                surfaceTint = surfaceTintOverride ?: colors.glassSurfaceTint,
                strokeColor = colors.glassStroke
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun TunrLiquidBottomDock(
    backdrop: Backdrop,
    selectedTab: TunrTab,
    isCollapsed: Boolean,
    currentTrack: Track?,
    isPlaying: Boolean,
    onSelectTab: (TunrTab) -> Unit,
    onExpandDock: () -> Unit,
    onSearchClick: () -> Unit,
    onMiniPlayerClick: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTunrColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedContent(
            targetState = isCollapsed,
            transitionSpec = {
                (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                    scaleIn(initialScale = 0.96f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)))
                    .togetherWith(
                        fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                            scaleOut(targetScale = 0.96f, animationSpec = spring(stiffness = Spring.StiffnessMedium))
                    )
            },
            label = "DockMorph"
        ) { collapsed ->
            if (collapsed) {
                // iOS 26 Collapsed 1-Row Morph (306198.jpg): [Active Tab Orb] [MiniPlayer Pill] [Search Orb]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TunrGlassCircleButton(
                        backdrop = backdrop,
                        icon = tabIcon(selectedTab),
                        contentDescription = selectedTab.label,
                        onClick = onExpandDock,
                        size = 54.dp,
                        iconSize = 23.dp,
                        tint = TunrRed
                    )

                    MiniPlayerPill(
                        backdrop = backdrop,
                        track = currentTrack,
                        isPlaying = isPlaying,
                        compact = true,
                        onClick = onMiniPlayerClick,
                        onPlayPause = onPlayPause,
                        onSkipNext = onSkipNext,
                        onSkipPrevious = onSkipPrevious,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                    )

                    TunrGlassCircleButton(
                        backdrop = backdrop,
                        icon = TunrIcons.Search,
                        contentDescription = "Search",
                        onClick = onSearchClick,
                        size = 54.dp,
                        iconSize = 22.dp,
                        tint = colors.onBackground
                    )
                }
            } else {
                // iOS 26 Expanded 2-Tier Dock (306196/306197/308711.jpg):
                // Tier 1: Floating MiniPlayer Pill
                // Tier 2: 4-Tab Liquid Glass Pill + Separate Search Orb
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniPlayerPill(
                        backdrop = backdrop,
                        track = currentTrack,
                        isPlaying = isPlaying,
                        compact = false,
                        onClick = onMiniPlayerClick,
                        onPlayPause = onPlayPause,
                        onSkipNext = onSkipNext,
                        onSkipPrevious = onSkipPrevious,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 4-Tab Liquid Glass Pill
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(62.dp)
                                .tunrLiquidGlass(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(31.dp),
                                    surfaceTint = colors.glassSurfaceTint,
                                    strokeColor = colors.glassStroke
                                )
                                .padding(horizontal = 5.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            TunrTab.entries.forEach { tab ->
                                val isSelected = tab == selectedTab
                                val itemScale by animateFloatAsState(
                                    targetValue = if (isSelected) 1.03f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "TabScale"
                                )
                                val pillBg = if (isSelected) {
                                    if (colors.isDark) Color.White.copy(alpha = 0.14f)
                                    else Color.Black.copy(alpha = 0.08f)
                                } else {
                                    Color.Transparent
                                }
                                val itemTint = if (isSelected) TunrRed else colors.onBackground.copy(alpha = 0.85f)

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .graphicsLayer {
                                            scaleX = itemScale
                                            scaleY = itemScale
                                        }
                                        .clip(RoundedCornerShape(26.dp))
                                        .background(pillBg)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) { onSelectTab(tab) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = tabIcon(tab),
                                        contentDescription = tab.label,
                                        tint = itemTint,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tab.label,
                                        color = itemTint,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Separate Circular Search Orb
                        TunrGlassCircleButton(
                            backdrop = backdrop,
                            icon = TunrIcons.Search,
                            contentDescription = "Search",
                            onClick = onSearchClick,
                            size = 62.dp,
                            iconSize = 24.dp,
                            tint = colors.onBackground
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerPill(
    backdrop: Backdrop,
    track: Track?,
    isPlaying: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTunrColors.current
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Row(
        modifier = modifier
            .tunrLiquidGlass(
                backdrop = backdrop,
                shape = RoundedCornerShape(28.dp),
                surfaceTint = colors.glassSurfaceTint,
                strokeColor = colors.glassStroke
            )
            .pointerInput(track?.id) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                    onDragEnd = {
                        if (dragAccum < -70f) onSkipNext()
                        else if (dragAccum > 70f) onSkipPrevious()
                        dragAccum = 0f
                    }
                )
            }
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkThumb(
            url = track?.artworkUrl,
            size = 38.dp,
            cornerRadius = 10.dp
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track?.title ?: "Not Playing",
                color = colors.onBackground,
                fontSize = if (compact) 13.sp else 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (track != null) {
                Text(
                    text = track.artist,
                    color = colors.secondaryText,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onPlayPause),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) TunrIcons.PauseFill else TunrIcons.PlayFill,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = colors.onBackground,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(2.dp))

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onSkipNext),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = TunrIcons.ForwardFill,
                contentDescription = "Next",
                tint = colors.onBackground,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

fun tabIcon(tab: TunrTab): ImageVector = when (tab) {
    TunrTab.HOME -> TunrIcons.HouseFill
    TunrTab.NEW -> TunrIcons.GridSquareFill
    TunrTab.RADIO -> TunrIcons.RadioWaves
    TunrTab.LIBRARY -> TunrIcons.LibraryStackFill
}

@Composable
fun ArtworkThumb(
    url: String?,
    size: Dp,
    cornerRadius: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalTunrColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.elevatedSurface),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = TunrIcons.MusicNote,
            contentDescription = null,
            tint = colors.tertiaryText,
            modifier = Modifier.size(size * 0.42f)
        )
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun TrackRowItem(
    track: Track,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    indexNumber: Int? = null,
    textColorOverride: Color? = null,
    secondaryColorOverride: Color? = null
) {
    val colors = LocalTunrColors.current
    val primaryText = textColorOverride ?: colors.onBackground
    val secondaryText = secondaryColorOverride ?: colors.secondaryText

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (indexNumber != null) {
            Text(
                text = indexNumber.toString(),
                color = if (isCurrent) TunrRed else secondaryText,
                fontSize = 14.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.width(26.dp)
            )
        } else {
            ArtworkThumb(url = track.artworkUrl, size = 48.dp, cornerRadius = 8.dp)
            Spacer(modifier = Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = track.title,
                    color = if (isCurrent) TunrRed else primaryText,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (track.isExplicit) {
                    Spacer(modifier = Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(secondaryText.copy(alpha = 0.22f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "E",
                            color = secondaryText,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (track.isLocal) {
                    Text(
                        text = if (track.isLossless) "LOSSLESS • " else "LOCAL • ",
                        color = TunrRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = track.artist,
                    color = secondaryText,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isFavorite) {
            Icon(
                imageVector = TunrIcons.StarFill,
                contentDescription = "Favorite",
                tint = TunrRed,
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .size(14.dp)
            )
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onMoreClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = TunrIcons.Ellipsis,
                contentDescription = "More",
                tint = secondaryText,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
