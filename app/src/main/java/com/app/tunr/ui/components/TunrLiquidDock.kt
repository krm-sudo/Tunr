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
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.app.tunr.data.Track
import com.app.tunr.data.TunrTab
import com.app.tunr.ui.theme.LocalTunrColors
import com.app.tunr.ui.theme.TunrRed
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import kotlin.math.roundToInt

private val DOCK_PILL_INSET = 4.dp
private val DOCK_HEIGHT = 70.dp
private val DOCK_ICON_SIZE = 26.dp

internal fun ios26GlassHighlight(isDark: Boolean): Highlight =
    Highlight(
        width = 0.75.dp,
        blurRadius = 1.dp,
        alpha = if (isDark) 0.34f else 0.72f,
        style = HighlightStyle.Default
    )

/**
 * Elastic iOS 26 spring press-bounce modifier for cards, buttons, and controls.
 */
fun Modifier.bouncyClickable(
    pressedScale: Float = 0.93f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.52f,
            stiffness = 480f
        ),
        label = "BouncyScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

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
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    tint: Color? = null,
    surfaceTintOverride: Color? = null
) {
    val colors = LocalTunrColors.current
    val resolvedTint = tint ?: colors.onBackground
    val surface = surfaceTintOverride ?: colors.glassSurfaceTint
    Box(
        modifier = modifier
            .size(size)
            .bouncyClickable(pressedScale = 0.86f, onClick = onClick)
            .tunrLiquidGlass(
                backdrop = backdrop,
                shape = CircleShape,
                surfaceTint = surface,
                strokeColor = colors.glassStroke
            ),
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
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()

    val tabs = TunrTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val useRealGlass = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    val pill = remember { GlassPillMotion(scope, selectedIndex) }
    val barGlassBackdrop = rememberLayerBackdrop()
    val tabRowBackdrop = rememberLayerBackdrop()

    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    var lastHapticTab by remember { mutableIntStateOf(selectedIndex) }
    var lastSelectedTabIndex by remember { mutableIntStateOf(selectedIndex) }

    val tabWidthPx = if (rowSize.width > 0) rowSize.width.toFloat() / tabs.size else 0f
    val rowHeightPx = rowSize.height.toFloat()
    pill.stepDp = if (density.density > 0f) tabWidthPx / density.density else 0f

    val padPx = with(density) { DOCK_PILL_INSET.toPx() }
    val restSize = Size(tabWidthPx, rowHeightPx)
    val pillLeftInRow: (Float) -> Float = { pos ->
        if (isRtl) rowSize.width - (pos + 1f) * tabWidthPx else pos * tabWidthPx
    }

    LaunchedEffect(selectedIndex) {
        if (lastSelectedTabIndex < 0) {
            pill.snapTo(selectedIndex)
        } else if (selectedIndex != pill.index) {
            pill.animateTo(selectedIndex)
        }
        lastSelectedTabIndex = selectedIndex
        lastHapticTab = selectedIndex
    }

    LaunchedEffect(isCollapsed) {
        if (isCollapsed) {
            pill.snapTo(selectedIndex)
        }
    }

    val currentSelectedIndexState = rememberUpdatedState(selectedIndex)
    val currentTabStepPxState = rememberUpdatedState(tabWidthPx)
    val currentIsRtlState = rememberUpdatedState(isRtl)
    val currentOnSelectState = rememberUpdatedState(onSelectTab)

    val indicatorColor = if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)
    val dockInactiveColor = if (colors.isDark) Color.White.copy(alpha = 0.92f) else Color(0xFF111113).copy(alpha = 0.88f)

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
                (fadeIn(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)) +
                    scaleIn(
                        initialScale = 0.95f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                    ))
                    .togetherWith(
                        fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                            scaleOut(targetScale = 0.95f, animationSpec = spring(stiffness = Spring.StiffnessMedium))
                    )
            },
            label = "DockMorph"
        ) { collapsed ->
            if (collapsed) {
                // Collapsed 1-Row Morph (306198.jpg): [Active Tab Orb] [MiniPlayer Pill] [Search Orb]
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
                        size = 58.dp,
                        iconSize = 25.dp,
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
                            .height(58.dp)
                    )

                    TunrGlassCircleButton(
                        backdrop = backdrop,
                        icon = TunrIcons.Search,
                        contentDescription = "Search",
                        onClick = onSearchClick,
                        size = 58.dp,
                        iconSize = 24.dp,
                        tint = colors.onBackground
                    )
                }
            } else {
                // Expanded 2-Tier Dock (306196/306197/308711.jpg) with 120fps Sliding Water-Drop Lens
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
                            .height(60.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Outer UNCLIPPED Box so the lifted GlassSelectionPill inflates past bar edges!
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(DOCK_HEIGHT)
                                .graphicsLayer {
                                    val s = 1f + 0.032f * pill.dockBreath
                                    scaleX = s
                                    scaleY = s
                                    translationX = pill.overdragDp * density.density
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .shadow(
                                        elevation = 10.dp,
                                        shape = pillShape,
                                        ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.34f else 0.14f),
                                        spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.34f else 0.14f)
                                    )
                                    .clip(pillShape)
                            ) {
                                // Crystal-clear Kyant0 Liquid Glass base
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .layerBackdrop(barGlassBackdrop)
                                        .drawBackdrop(
                                            backdrop = backdrop,
                                            shape = { pillShape },
                                            highlight = { ios26GlassHighlight(colors.isDark) },
                                            effects = {
                                                vibrancy()
                                                blur(1.2.dp.toPx())
                                                if (useRealGlass) {
                                                    lens(
                                                        refractionHeight = 20.dp.toPx(),
                                                        refractionAmount = 38.dp.toPx(),
                                                        depthEffect = true,
                                                        chromaticAberration = false
                                                    )
                                                }
                                            },
                                            onDrawSurface = {
                                                drawRect(color = colors.glassSurfaceTint, size = size)
                                            }
                                        )
                                        .border(0.75.dp, colors.glassStroke, pillShape)
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(DOCK_PILL_INSET),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Resting/gliding flat selection pill
                                    if (tabWidthPx > 0f && rowHeightPx > 0f && (!useRealGlass || !pill.isGlassActive)) {
                                        FlatSelectionPill(
                                            color = indicatorColor,
                                            restSize = restSize,
                                            motion = pill,
                                            translationXProvider = { pillLeftInRow(pill.position) },
                                            modifier = Modifier.align(Alignment.CenterStart)
                                        )
                                    }

                                    // 4-Tab Interactive Sliding Row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .onSizeChanged { rowSize = it }
                                            .layerBackdrop(tabRowBackdrop)
                                            .pointerInput(Unit) {
                                                awaitPointerEventScope {
                                                    while (true) {
                                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                                        val anyDown = event.changes.any { it.pressed }
                                                        if (anyDown && !pill.isPressing) {
                                                            pill.startPress()
                                                        } else if (!anyDown && pill.isPressing) {
                                                            pill.endPress()
                                                        }
                                                    }
                                                }
                                            }
                                            .pointerInput(tabs.size) {
                                                var totalDrag = 0f
                                                var dragStartIndex = 0
                                                var direction = 1f
                                                var step = 0f
                                                var holding = false
                                                detectHorizontalDragGestures(
                                                    onDragStart = {
                                                        step = currentTabStepPxState.value
                                                        holding = step > 0f
                                                        if (!holding) return@detectHorizontalDragGestures
                                                        direction = if (currentIsRtlState.value) -1f else 1f
                                                        totalDrag = 0f
                                                        dragStartIndex = currentSelectedIndexState.value
                                                        pill.startDrag()
                                                    },
                                                    onDragCancel = {
                                                        if (holding) pill.release(currentSelectedIndexState.value)
                                                        holding = false
                                                    },
                                                    onDragEnd = {
                                                        if (!holding) return@detectHorizontalDragGestures
                                                        holding = false
                                                        val absoluteIndexFloat = (dragStartIndex + totalDrag / step)
                                                            .coerceIn(0f, tabs.lastIndex.toFloat())
                                                        val newIndex = absoluteIndexFloat.roundToInt()
                                                        pill.release(newIndex)
                                                        if (newIndex != currentSelectedIndexState.value) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            currentOnSelectState.value(tabs[newIndex])
                                                        }
                                                    },
                                                    onHorizontalDrag = { _, delta ->
                                                        if (!holding) return@detectHorizontalDragGestures
                                                        totalDrag += delta * direction
                                                        val rawIndexFloat = dragStartIndex + totalDrag / step
                                                        val absoluteIndexFloat = rawIndexFloat
                                                            .coerceIn(0f, tabs.lastIndex.toFloat())
                                                        pill.dragTo(absoluteIndexFloat)
                                                        val excess = (rawIndexFloat - absoluteIndexFloat) * direction
                                                        pill.setOverdrag(excess)

                                                        val approxTab = absoluteIndexFloat.roundToInt()
                                                        if (approxTab != lastHapticTab) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            lastHapticTab = approxTab
                                                        }
                                                    }
                                                )
                                            },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val activeVisualIndex by remember(selectedIndex, tabs.size) {
                                            derivedStateOf {
                                                if (pill.isFlat) {
                                                    selectedIndex
                                                } else {
                                                    pill.position.roundToInt().coerceIn(0, tabs.lastIndex)
                                                }
                                            }
                                        }

                                        tabs.forEachIndexed { idx, tab ->
                                            val isSelected = idx == activeVisualIndex
                                            val tint = if (isSelected) TunrRed else dockInactiveColor
                                            val iconScale by animateFloatAsState(
                                                targetValue = if (isSelected) 1.07f else 1f,
                                                animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
                                                label = "TabScale"
                                            )

                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(percent = 50))
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null
                                                    ) {
                                                        if (!isSelected) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onSelectTab(tab)
                                                        }
                                                    }
                                                    .padding(vertical = 5.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = tabIcon(tab),
                                                    contentDescription = tab.label,
                                                    tint = tint,
                                                    modifier = Modifier
                                                        .size(DOCK_ICON_SIZE)
                                                        .graphicsLayer {
                                                            scaleX = iconScale
                                                            scaleY = iconScale
                                                        }
                                                )
                                                Spacer(modifier = Modifier.height(2.5.dp))
                                                Text(
                                                    text = tab.label,
                                                    color = tint,
                                                    fontSize = 11.5.sp,
                                                    lineHeight = 13.sp,
                                                    letterSpacing = 0.1.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Locked-120fps lifted Liquid Glass magnifying water-drop lens!
                            if (useRealGlass && tabWidthPx > 0f && rowHeightPx > 0f && pill.isGlassActive) {
                                GlassSelectionPill(
                                    motion = pill,
                                    restSize = restSize,
                                    translationXProvider = { padPx + pillLeftInRow(pill.position) },
                                    translationYOffsetPx = padPx,
                                    fillColor = indicatorColor,
                                    pageBackdrop = backdrop,
                                    barGlassBackdrop = barGlassBackdrop,
                                    tabRowBackdrop = tabRowBackdrop,
                                    isDark = colors.isDark,
                                    modifier = Modifier.align(Alignment.TopStart)
                                )
                            }
                        }

                        // Separate Circular Search Orb (70dp matching Dock height)
                        TunrGlassCircleButton(
                            backdrop = backdrop,
                            icon = TunrIcons.Search,
                            contentDescription = "Search",
                            onClick = onSearchClick,
                            size = DOCK_HEIGHT,
                            iconSize = 27.dp,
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
            .bouncyClickable(pressedScale = 0.97f, onClick = onClick)
            .tunrLiquidGlass(
                backdrop = backdrop,
                shape = RoundedCornerShape(30.dp),
                surfaceTint = colors.glassSurfaceTint,
                strokeColor = colors.glassStroke
            )
            .pointerInput(track?.id) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                    onDragEnd = {
                        if (dragAccum < -65f) onSkipNext()
                        else if (dragAccum > 65f) onSkipPrevious()
                        dragAccum = 0f
                    }
                )
            }
            .padding(start = 9.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkThumb(
            url = track?.artworkUrl,
            size = 42.dp,
            cornerRadius = 11.dp
        )

        Spacer(modifier = Modifier.width(11.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track?.title ?: "Not Playing",
                color = colors.onBackground,
                fontSize = if (compact) 14.sp else 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (track != null) {
                Text(
                    text = track.artist,
                    color = colors.secondaryText,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .bouncyClickable(pressedScale = 0.82f, onClick = onPlayPause),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) TunrIcons.PauseFill else TunrIcons.PlayFill,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = colors.onBackground,
                modifier = Modifier.size(21.dp)
            )
        }

        Spacer(modifier = Modifier.width(2.dp))

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .bouncyClickable(pressedScale = 0.82f, onClick = onSkipNext),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = TunrIcons.ForwardFill,
                contentDescription = "Next",
                tint = colors.onBackground,
                modifier = Modifier.size(22.dp)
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
            .bouncyClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (indexNumber != null) {
            Text(
                text = indexNumber.toString(),
                color = if (isCurrent) TunrRed else secondaryText,
                fontSize = 15.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.width(28.dp)
            )
        } else {
            ArtworkThumb(url = track.artworkUrl, size = 52.dp, cornerRadius = 10.dp)
            Spacer(modifier = Modifier.width(13.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = track.title,
                    color = if (isCurrent) TunrRed else primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (track.isExplicit) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(secondaryText.copy(alpha = 0.22f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "E",
                            color = secondaryText,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (track.isLocal) {
                    Text(
                        text = if (track.isLossless) "LOSSLESS • " else "LOCAL • ",
                        color = TunrRed,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = track.artist,
                    color = secondaryText,
                    fontSize = 13.5.sp,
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
                    .size(15.dp)
            )
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .bouncyClickable(pressedScale = 0.85f, onClick = onMoreClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = TunrIcons.Ellipsis,
                contentDescription = "More",
                tint = secondaryText,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}
