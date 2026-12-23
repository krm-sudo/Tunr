package com.app.tunr.ui.components

import android.os.Build
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign

/** Shared spring for active icon pop. */
internal val GlassSpring = spring<Float>(dampingRatio = 0.58f, stiffness = 390f)

/**
 * Locked-120fps physics engine for the iOS 26 Liquid Glass dock capsule:
 * - Zero per-frame layout resizing (fixed layout size + outer graphicsLayer translationX +
 *   drawBackdrop layerBlock scaleX/scaleY, matching Kyant0/AndroidLiquidGlass 1.0.6).
 * - Under-damped velocity spring (dampingRatio ~0.55) makes the capsule visibly elastic/kenyal
 *   while sliding/dragging, then snaps cleanly back to its exact resting dock shape on stop.
 */
@Stable
internal class GlassPillMotion(
    private val scope: CoroutineScope,
    initialIndex: Int,
) {
    var position by mutableFloatStateOf(initialIndex.toFloat())
        private set
    var liftX by mutableFloatStateOf(0f)
        private set
    var liftY by mutableFloatStateOf(0f)
        private set
    var material by mutableFloatStateOf(0f)
        private set

    var dockBreath by mutableFloatStateOf(0f)
        private set
    var velocitySmooth by mutableFloatStateOf(0f)
        private set
    var glassPresence by mutableFloatStateOf(0f)
        private set
    var overdragDp by mutableFloatStateOf(0f)
        private set
    var isFlat by mutableStateOf(true)
        private set
    var isGlassActive by mutableStateOf(false)
        private set
    var index: Int = initialIndex
        private set

    var stepDp: Float = 0f
    var reduceMotion: Boolean = false

    private var travelPos = initialIndex.toDouble()
    private var travelVel = 0.0
    private var travelTarget = travelPos
    private var travelFrom = travelPos
    private var travelActive = false
    private var tapTransit = false

    private var lifted = false
    private var liftXPos = 0.0
    private var liftXVel = 0.0
    private var liftYPos = 0.0
    private var liftYVel = 0.0
    private var liftPos = 0.0
    private var liftVel = 0.0
    private var dockBreathPos = 0.0
    private var dockBreathVel = 0.0

    // Under-damped spring-smoothed velocity (drives elastic stretch while dragging/sliding)
    private var velSpringPos = 0.0
    private var velSpringVel = 0.0

    var isPressing: Boolean = false
        private set
    private var dragging = false
    private var stillHoldTime = 0.0
    private var lastDragTargetSeen = 0.0
    private var dragTarget = 0.0
    private var dragFollow = 0.0
    private var prevPos = initialIndex.toDouble()

    private var overdragTarget = 0.0
    private var overdragPos = 0.0
    private var overdragVel = 0.0

    private var handover = 1.0
    private var running = false

    private fun resetAllPhysics() {
        lifted = false
        tapTransit = false
        isGlassActive = false
        liftXPos = 0.0; liftXVel = 0.0
        liftYPos = 0.0; liftYVel = 0.0
        liftPos = 0.0; liftVel = 0.0
        dockBreathPos = 0.0; dockBreathVel = 0.0
        velSpringPos = 0.0; velSpringVel = 0.0
        overdragTarget = 0.0; overdragPos = 0.0; overdragVel = 0.0
        handover = 1.0
        stillHoldTime = 0.0
    }

    fun startPress() {
        isPressing = true
        stillHoldTime = 0.0
        if (reduceMotion) return
        lifted = true
        isGlassActive = true
        isFlat = false
        start()
    }

    fun endPress() {
        isPressing = false
        if (!dragging && !tapTransit) {
            lifted = false
            start()
        }
    }

    fun animateTo(next: Int) {
        if (next == index) return
        if (reduceMotion) {
            snapTo(next)
            return
        }
        index = next
        travelActive = true
        tapTransit = true
        travelFrom = travelPos
        travelTarget = next.toDouble()
        lifted = true
        isGlassActive = true
        isFlat = false
        start()
    }

    fun snapTo(target: Int) {
        index = target
        travelPos = target.toDouble()
        travelTarget = travelPos
        travelFrom = travelPos
        prevPos = travelPos
        travelVel = 0.0
        travelActive = false
        dragging = false
        isPressing = false
        resetAllPhysics()
        publish()
        isFlat = true
    }

    fun startDrag() {
        dragging = true
        isPressing = true
        travelActive = false
        tapTransit = false
        lifted = !reduceMotion
        isGlassActive = !reduceMotion
        dragFollow = travelPos
        dragTarget = travelPos
        lastDragTargetSeen = travelPos
        stillHoldTime = 0.0
        prevPos = travelPos
        travelVel = 0.0
        overdragTarget = 0.0
        isFlat = false
        start()
    }

    fun dragTo(position: Float) {
        if (dragging) {
            val next = position.toDouble()
            if (abs(next - lastDragTargetSeen) > 0.004) {
                stillHoldTime = 0.0
                lastDragTargetSeen = next
            }
            dragTarget = next
        }
    }

    fun setOverdrag(excessTabs: Float) {
        if (reduceMotion || !dragging) {
            overdragTarget = 0.0
            return
        }
        val clamped = excessTabs.toDouble()
        overdragTarget = if (abs(clamped) < 1e-4) {
            0.0
        } else {
            MAX_OVERDRAG_DP * sign(clamped) * (1.0 - exp(-abs(clamped) * 2.2))
        }
    }

    fun release(next: Int) {
        if (!dragging) return
        val from = dragFollow
        dragging = false
        isPressing = false
        overdragTarget = 0.0
        index = next
        if (reduceMotion) {
            snapTo(next)
            return
        }
        travelActive = true
        travelPos = from
        travelVel = velSpringPos.coerceIn(-10.0, 10.0) * 0.55
        travelFrom = from
        travelTarget = next.toDouble()
        tapTransit = abs(travelTarget - from) > 0.14
        lifted = tapTransit
        start()
    }

    private fun start() {
        if (running) return
        running = true
        scope.launch {
            var last = -1L
            try {
                while (true) {
                    val now = withFrameNanos { it }
                    val dt = if (last < 0) 0.0 else ((now - last) / 1e9).coerceAtMost(0.05)
                    last = now
                    if (!tick(dt)) break
                }
            } finally {
                running = false
            }
        }
    }

    private fun tick(dt: Double): Boolean {
        var travelSettled = true
        if (travelActive) {
            val r = springStep(travelPos, travelVel, travelTarget, dt, TRAVEL_STIFFNESS, TRAVEL_DAMPING)
            travelPos = r.first
            travelVel = r.second
            travelSettled = abs(travelPos - travelTarget) < 0.002 && abs(travelVel) < 0.04
            if (travelSettled) {
                travelPos = travelTarget
                travelVel = 0.0
            }
            if (tapTransit && travelProgress() >= TAP_HANDOVER_PROGRESS) {
                tapTransit = false
            }
        } else {
            tapTransit = false
        }

        if (dragging) {
            dragFollow += if (reduceMotion) {
                dragTarget - dragFollow
            } else {
                (dragTarget - dragFollow) * (1.0 - exp(-dt / FOLLOW_TAU))
            }
        }

        val currentPos = if (dragging) dragFollow else travelPos
        val instVel = if (dt > 1e-5) ((currentPos - prevPos) / dt).coerceIn(-12.0, 12.0) else 0.0
        prevPos = currentPos

        // Under-damped spring on velocity -> smooth elastic stretch during drag/slide, rebounds cleanly to 0 on stop
        val velTarget = if (dragging || travelActive) instVel else 0.0
        val vr = springStep(velSpringPos, velSpringVel, velTarget, dt, VEL_SPRING_STIFFNESS, VEL_SPRING_DAMPING)
        velSpringPos = vr.first
        velSpringVel = vr.second
        if (!dragging && !travelActive && abs(velSpringPos) < 0.02 && abs(velSpringVel) < 0.05) {
            velSpringPos = 0.0
            velSpringVel = 0.0
        }

        val isMoving = if (dragging) {
            abs(dragTarget - dragFollow) > 0.012 || abs(instVel) > 0.15 || abs(velSpringPos) > 0.15
        } else {
            abs(velSpringPos) > 0.12
        }
        if ((dragging || isPressing) && !tapTransit && !isMoving) {
            stillHoldTime += dt
        } else if (isMoving || tapTransit) {
            stillHoldTime = 0.0
        }
        val relaxedStillHold = stillHoldTime > 0.18 && !tapTransit && abs(overdragPos) < 0.15
        // Capsule ALWAYS stays inflated & glassy while finger is pressing/holding/dragging (BitChord physics)
        lifted = (dragging || isPressing || tapTransit) && !reduceMotion
        val liftTarget = if (lifted) 1.0 else 0.0
        // Outer dock bouncy breath relaxes gently on still hold without deflating the capsule
        val dockBreathTarget = if ((dragging || isPressing || tapTransit) && !relaxedStillHold && !reduceMotion) 1.0 else 0.0
        stepLift(dockBreathPos, dockBreathVel, dockBreathTarget, dt, MATERIAL_STIFFNESS, MATERIAL_DAMPING).let {
            dockBreathPos = it.first; dockBreathVel = it.second
        }

        // Dual-axis slightly under-damped lift/return springs (returns cleanly to exact resting dock shape)
        stepLift(liftXPos, liftXVel, liftTarget, dt, LIFT_STIFFNESS, LIFT_DAMPING_X).let {
            liftXPos = it.first; liftXVel = it.second
        }
        stepLift(liftYPos, liftYVel, liftTarget, dt, LIFT_STIFFNESS, LIFT_DAMPING_Y).let {
            liftYPos = it.first; liftYVel = it.second
        }
        // Critically-damped optical glass fade
        stepLift(liftPos, liftVel, liftTarget, dt, MATERIAL_STIFFNESS, MATERIAL_DAMPING).let {
            liftPos = it.first; liftVel = it.second
        }

        // Smooth edge rubber-band return for outer dock
        if (dragging) {
            overdragPos += (overdragTarget - overdragPos) * (1.0 - exp(-dt / 0.025))
            overdragVel = 0.0
        } else {
            val od = springStep(overdragPos, overdragVel, 0.0, dt, 340.0, 32.0)
            overdragPos = od.first
            overdragVel = od.second
            if (abs(overdragPos) < 0.02 && abs(overdragVel) < 0.05) {
                overdragPos = 0.0
                overdragVel = 0.0
            }
        }

        val liftSettled = !lifted &&
            abs(liftXPos) < 0.006 && abs(liftXVel) < 0.03 &&
            abs(liftYPos) < 0.006 && abs(liftYVel) < 0.03 &&
            liftPos < 0.015

        if (travelActive && travelSettled && !dragging) {
            travelActive = false
            tapTransit = false
        }

        val handoverTarget = if (lifted) 0.0 else 1.0
        val tau = if (handoverTarget > handover) HANDOVER_TAU else GLASS_RETURN_TAU
        handover += (handoverTarget - handover) * (1.0 - exp(-dt / tau))
        if (abs(handoverTarget - handover) < 0.015) handover = handoverTarget

        val settled = !travelActive && !dragging && !isPressing && !lifted && !tapTransit &&
            liftSettled && abs(velSpringPos) < 0.02 && abs(overdragPos) < 0.02 && handover >= 0.985
        if (settled) {
            liftXPos = 0.0; liftXVel = 0.0
            liftYPos = 0.0; liftYVel = 0.0
            liftPos = 0.0; liftVel = 0.0
            dockBreathPos = 0.0; dockBreathVel = 0.0
            velSpringPos = 0.0; velSpringVel = 0.0
            overdragPos = 0.0; overdragVel = 0.0; overdragTarget = 0.0
            handover = 1.0
        }
        publish()
        isFlat = settled
        return !settled
    }

    private fun publish() {
        position = (if (dragging) dragFollow else travelPos).toFloat()
        liftX = liftXPos.toFloat()
        liftY = liftYPos.toFloat()
        material = liftPos.coerceIn(0.0, 1.0).toFloat()
        dockBreath = dockBreathPos.coerceIn(0.0, 1.0).toFloat()
        velocitySmooth = if (reduceMotion) 0f else velSpringPos.toFloat()
        glassPresence = (1.0 - handover).coerceIn(0.0, 1.0).toFloat()
        overdragDp = if (reduceMotion) 0f else overdragPos.toFloat()
        isGlassActive = (lifted || tapTransit || (glassPresence > 0.04f && material > 0.04f)) && !reduceMotion
    }

    private fun travelProgress(): Double {
        val span = abs(travelTarget - travelFrom)
        if (span < 1e-6) return 1.0
        return (1.0 - abs(travelTarget - travelPos) / span).coerceIn(0.0, 1.0)
    }

    fun computeScaleX(): Float {
        if (reduceMotion) return 1f
        // Bold iOS 26 / BitChord press-and-hold Liquid Glass lens bloom (proudly expands on hold)
        val base = 1f + 0.34f * liftX
        val stretch = (abs(velocitySmooth) * 0.025f).coerceIn(0f, 0.18f)
        return (base / (1f - stretch)).coerceIn(0.88f, 1.56f)
    }

    fun computeScaleY(): Float {
        if (reduceMotion) return 1f
        // Proudly blooms above & below the 72dp dock bar on press & hold
        val base = 1f + 0.34f * liftY
        val squash = (abs(velocitySmooth) * 0.013f).coerceIn(0f, 0.085f)
        return (base * (1f - squash)).coerceIn(0.86f, 1.48f)
    }

    private companion object {
        // iOS 26 under-damped horizontal slide (dampingRatio ~0.67 -> juicy single overshoot)
        const val TRAVEL_STIFFNESS = 420.0
        const val TRAVEL_DAMPING = 27.5

        // Under-damped velocity spring (dampingRatio ~0.57 -> silky elastic drag deformation)
        const val VEL_SPRING_STIFFNESS = 360.0
        const val VEL_SPRING_DAMPING = 21.8

        // Subtly under-damped dual-axis lift/return (X ~0.60, Y ~0.68 -> 1 crisp jelly rebound)
        const val LIFT_STIFFNESS = 370.0
        const val LIFT_DAMPING_X = 23.2
        const val LIFT_DAMPING_Y = 26.0

        // Fast critically-damped optical glass material fade
        const val MATERIAL_STIFFNESS = 1050.0
        const val MATERIAL_DAMPING = 64.8

        const val TAP_HANDOVER_PROGRESS = 0.72
        const val HANDOVER_TAU = 0.018
        const val GLASS_RETURN_TAU = 0.045
        const val FOLLOW_TAU = 0.022
        const val MAX_OVERDRAG_DP = 7.5

        fun springStep(
            x: Double,
            vel: Double,
            target: Double,
            dt: Double,
            stiffness: Double,
            damping: Double,
        ): Pair<Double, Double> {
            var t = dt
            var px = x
            var pv = vel
            while (t > 0.0) {
                val step = if (t > 1.0 / 240.0) 1.0 / 240.0 else t
                val accel = -stiffness * (px - target) - damping * pv
                pv += accel * step
                px += pv * step
                t -= step
            }
            return px to pv
        }

        fun stepLift(
            x: Double,
            vel: Double,
            target: Double,
            dt: Double,
            stiffness: Double,
            damping: Double,
        ): Pair<Double, Double> {
            val r = springStep(x, vel, target, dt, stiffness, damping)
            return if (abs(r.first - target) < 0.01 && abs(r.second) < 0.06) target to 0.0 else r
        }
    }
}

/**
 * Pure-GPU resting/gliding flat pill (zero layout thrashing on every frame!).
 */
@Composable
internal fun FlatSelectionPill(
    color: Color,
    restSize: Size,
    motion: GlassPillMotion,
    translationXProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val shape = remember { RoundedCornerShape(percent = 50) }
    val widthDp = with(density) { restSize.width.toDp() }
    val heightDp = with(density) { restSize.height.toDp() }
    Box(
        modifier = modifier
            .size(width = widthDp, height = heightDp)
            .graphicsLayer {
                translationX = translationXProvider()
                scaleX = motion.computeScaleX()
                scaleY = motion.computeScaleY()
            }
            .background(color, shape)
    )
}

/**
 * Draws bottom-to-top: page -> barGlass -> fading resting fill -> tabRow.
 */
private class SelectionPillBackdrop(
    private val page: Backdrop,
    private val bar: Backdrop,
    private val tabs: Backdrop,
    private val fill: () -> Color,
) : Backdrop {

    override val isCoordinatesDependent: Boolean = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        with(page) { drawBackdrop(density, coordinates, layerBlock) }
        with(bar) { drawBackdrop(density, coordinates, layerBlock) }
        val color = fill()
        if (color.alpha > 0.002f) {
            drawRect(
                color = color,
                topLeft = Offset(-size.width, -size.height),
                size = Size(size.width * 3f, size.height * 3f),
            )
        }
        with(tabs) { drawBackdrop(density, coordinates, layerBlock) }
    }
}

/**
 * Locked-120fps Pure Clear iOS 26 Liquid Glass active capsule:
 * - Fixed layout size (zero per-frame RenderEffect/GraphicsLayer reallocation!).
 * - Outer graphicsLayer handles translationX (keeps LayerBackdrop coordinates 100% aligned).
 * - drawBackdrop layerBlock handles ONLY scaleX / scaleY (elastic stretch & lift on GPU!).
 */
@Composable
internal fun GlassSelectionPill(
    motion: GlassPillMotion,
    restSize: Size,
    translationXProvider: () -> Float,
    translationYOffsetPx: Float,
    fillColor: Color,
    pageBackdrop: Backdrop,
    barGlassBackdrop: LayerBackdrop,
    tabRowBackdrop: LayerBackdrop,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val shape = remember { RoundedCornerShape(percent = 50) }
    val widthDp = with(density) { restSize.width.toDp() }
    val heightDp = with(density) { restSize.height.toDp() }
    val pillBackdrop = remember(pageBackdrop, barGlassBackdrop, tabRowBackdrop, fillColor) {
        SelectionPillBackdrop(pageBackdrop, barGlassBackdrop, tabRowBackdrop) {
            fillColor.copy(alpha = fillColor.alpha * (1f - motion.material))
        }
    }

    Box(
        modifier = modifier
            .size(width = widthDp, height = heightDp)
            .graphicsLayer {
                translationX = translationXProvider()
                translationY = translationYOffsetPx
            }
            .drawBackdrop(
                backdrop = pillBackdrop,
                shape = { shape },
                highlight = {
                    val p = (motion.material * motion.glassPresence).coerceIn(0f, 1f)
                    if (p > 0.02f) {
                        val base = ios26GlassHighlight(isDark)
                        base.copy(alpha = (base.alpha * 1.35f * p).coerceIn(0f, 1f))
                    } else {
                        null
                    }
                },
                shadow = {
                    val p = (motion.material * motion.glassPresence).coerceIn(0f, 1f)
                    if (p > 0.02f) {
                        Shadow(
                            radius = 14.dp,
                            color = Color.Black.copy(alpha = if (isDark) 0.16f else 0.08f),
                            alpha = p,
                        )
                    } else {
                        null
                    }
                },
                innerShadow = {
                    val p = (motion.material * motion.glassPresence).coerceIn(0f, 1f)
                    if (p > 0.02f) {
                        InnerShadow(
                            radius = (6f * p).coerceAtLeast(0.5f).dp,
                            color = Color.Black.copy(alpha = if (isDark) 0.10f else 0.06f),
                            alpha = p * 0.65f,
                        )
                    } else {
                        null
                    }
                },
                layerBlock = {
                    scaleX = motion.computeScaleX()
                    scaleY = motion.computeScaleY()
                },
                effects = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        motion.glassPresence > 0.03f &&
                        motion.material > 0.03f
                    ) {
                        val minDim = size.minDimension
                        if (minDim > 4f) {
                            val h = (10.dp.toPx() * motion.glassPresence).coerceAtMost(minDim * 0.42f)
                            val a = (16.dp.toPx() * motion.material).coerceAtMost(minDim * 0.45f)
                            if (h > 0.5f && a > 0.5f) {
                                lens(
                                    refractionHeight = h,
                                    refractionAmount = a,
                                    depthEffect = true,
                                    chromaticAberration = true,
                                )
                            }
                        }
                    }
                },
                onDrawSurface = {
                    val p = (motion.material * motion.glassPresence).coerceIn(0f, 1f)
                    if (p > 0.02f) {
                        drawRect(
                            color = Color.White.copy(alpha = (if (isDark) 0.06f else 0.10f) * p),
                            size = size,
                        )
                    }
                }
            )
    )
}
