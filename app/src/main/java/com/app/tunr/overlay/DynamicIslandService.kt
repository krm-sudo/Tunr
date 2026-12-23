package com.app.tunr.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import coil.load
import com.app.tunr.MainActivity
import com.app.tunr.data.DynamicIslandConfig
import com.app.tunr.data.TunrPreferences
import com.app.tunr.player.PlaybackUiState
import com.app.tunr.player.TunrPlayerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

class DynamicIslandService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var preferences: TunrPreferences

    private var rootContainer: FrameLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var currentConfig = DynamicIslandConfig()
    private var isExpanded = false

    // Compact views
    private var compactRow: LinearLayout? = null
    private var compactCover: ImageView? = null
    private var compactTitle: TextView? = null
    private var waveformView: IslandWaveformView? = null

    // Expanded views
    private var expandedBox: LinearLayout? = null
    private var expandedCover: ImageView? = null
    private var expandedTitle: TextView? = null
    private var expandedArtist: TextView? = null
    private var expandedProgress: ProgressBar? = null
    private var expandedPlayBtn: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        preferences = TunrPreferences(this)

        buildOverlayView()
        observeState()
    }

    private fun observeState() {
        serviceScope.launch {
            preferences.settingsFlow.collectLatest { settings ->
                currentConfig = settings.dynamicIsland
                if (!currentConfig.enabled) {
                    stopSelf()
                    return@collectLatest
                }
                applyLayoutFromConfig()
            }
        }

        serviceScope.launch {
            TunrPlayerManager.state.collectLatest { state ->
                renderPlaybackState(state)
            }
        }
    }

    private fun buildOverlayView() {
        val density = resources.displayMetrics.density
        fun dp(v: Float): Int = (v * density).roundToInt()

        val root = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FF050507"))
                cornerRadius = dp(currentConfig.cornerRadiusDp).toFloat()
                setStroke(dp(0.8f), Color.parseColor("#38FFFFFF"))
            }
            elevation = dp(10f).toFloat()
            clipToOutline = true
        }

        // --- Compact Pill Row ---
        val cRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(7f), dp(4f), dp(10f), dp(4f))
        }

        val cCover = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            outlineProvider = roundedOutline(dp(6f).toFloat())
            clipToOutline = true
            setBackgroundColor(Color.parseColor("#FF2A2A2E"))
        }
        cRow.addView(cCover, LinearLayout.LayoutParams(dp(24f), dp(24f)))

        val cTitle = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            text = "Tunr"
        }
        cRow.addView(
            cTitle,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(7f)
                marginEnd = dp(6f)
            }
        )

        val wave = IslandWaveformView(this)
        cRow.addView(wave, LinearLayout.LayoutParams(dp(22f), dp(16f)))

        root.addView(
            cRow,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // --- Expanded Dynamic Island Music Card ---
        val eBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16f), dp(14f), dp(16f), dp(14f))
            visibility = View.GONE
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val eCover = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            outlineProvider = roundedOutline(dp(12f).toFloat())
            clipToOutline = true
            setBackgroundColor(Color.parseColor("#FF2C2C2E"))
            setOnClickListener { openTunrApp() }
        }
        topRow.addView(eCover, LinearLayout.LayoutParams(dp(50f), dp(50f)))

        val metaCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setOnClickListener { openTunrApp() }
        }
        val eTitle = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            text = "Not Playing"
        }
        val eArtist = TextView(this).apply {
            setTextColor(Color.parseColor("#B3FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            text = "Tunr Music"
        }
        metaCol.addView(eTitle)
        metaCol.addView(eArtist)
        topRow.addView(
            metaCol,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12f)
                marginEnd = dp(8f)
            }
        )

        val collapseBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.parseColor("#99FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            setOnClickListener { toggleExpanded(false) }
        }
        topRow.addView(collapseBtn, LinearLayout.LayoutParams(dp(28f), dp(28f)))
        eBox.addView(topRow)

        val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progress = 0
            progressDrawable?.setTint(Color.WHITE)
        }
        eBox.addView(
            progress,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(4f)).apply {
                topMargin = dp(12f)
                bottomMargin = dp(10f)
            }
        )

        val controlsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        fun makeCtrl(symbol: String, onClick: () -> Unit): TextView {
            return TextView(this).apply {
                text = symbol
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                gravity = Gravity.CENTER
                setOnClickListener { onClick() }
            }
        }

        val prevBtn = makeCtrl("⏮") { TunrPlayerManager.skipPrevious() }
        val playBtn = makeCtrl("▶") { TunrPlayerManager.togglePlayPause() }
        val nextBtn = makeCtrl("⏭") { TunrPlayerManager.skipNext() }

        controlsRow.addView(prevBtn, LinearLayout.LayoutParams(dp(56f), dp(36f)))
        controlsRow.addView(playBtn, LinearLayout.LayoutParams(dp(64f), dp(36f)))
        controlsRow.addView(nextBtn, LinearLayout.LayoutParams(dp(56f), dp(36f)))
        eBox.addView(controlsRow)

        root.addView(
            eBox,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )

        // Touch handler: Tap toggles expand/collapse, Drag moves freely anywhere on screen
        var downRawX = 0f
        var downRawY = 0f
        var startParamX = 0
        var startParamY = 0
        var isDragging = false

        root.setOnTouchListener { _, event ->
            val lp = layoutParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startParamX = lp.x
                    startParamY = lp.y
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (currentConfig.dragToMoveEnabled && (abs(dx) > 10f || abs(dy) > 10f)) {
                        isDragging = true
                        lp.x = (startParamX + dx).roundToInt()
                        lp.y = (startParamY + dy).roundToInt().coerceAtLeast(0)
                        runCatching { windowManager.updateViewLayout(root, lp) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (isDragging) {
                        val screenW = resources.displayMetrics.widthPixels.coerceAtLeast(1)
                        val newFrac = (lp.x.toFloat() / screenW.toFloat()).coerceIn(-0.45f, 0.45f)
                        val newYDp = (lp.y.toFloat() / density).coerceIn(0f, 600f)
                        val updated = currentConfig.copy(
                            offsetXFraction = newFrac,
                            offsetYDp = newYDp
                        )
                        currentConfig = updated
                        serviceScope.launch { preferences.updateDynamicIsland(updated) }
                    } else {
                        toggleExpanded(!isExpanded)
                    }
                    true
                }
                else -> false
            }
        }

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val lp = WindowManager.LayoutParams(
            dp(currentConfig.widthDp),
            dp(currentConfig.heightDp),
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = (currentConfig.offsetXFraction * resources.displayMetrics.widthPixels).roundToInt()
            y = dp(currentConfig.offsetYDp)
        }

        rootContainer = root
        layoutParams = lp
        compactRow = cRow
        compactCover = cCover
        compactTitle = cTitle
        waveformView = wave
        expandedBox = eBox
        expandedCover = eCover
        expandedTitle = eTitle
        expandedArtist = eArtist
        expandedProgress = progress
        expandedPlayBtn = playBtn

        runCatching { windowManager.addView(root, lp) }
    }

    private fun toggleExpanded(expand: Boolean) {
        isExpanded = expand
        compactRow?.visibility = if (expand) View.GONE else View.VISIBLE
        expandedBox?.visibility = if (expand) View.VISIBLE else View.GONE
        applyLayoutFromConfig()
    }

    private fun applyLayoutFromConfig() {
        val root = rootContainer ?: return
        val lp = layoutParams ?: return
        val density = resources.displayMetrics.density
        val screenW = resources.displayMetrics.widthPixels
        fun dp(v: Float): Int = (v * density).roundToInt()

        if (isExpanded) {
            lp.width = (screenW * 0.90f).roundToInt().coerceAtMost(dp(360f))
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT
        } else {
            lp.width = dp(currentConfig.widthDp)
            lp.height = dp(currentConfig.heightDp)
        }

        lp.x = (currentConfig.offsetXFraction * screenW).roundToInt()
        lp.y = dp(currentConfig.offsetYDp)

        (root.background as? GradientDrawable)?.cornerRadius =
            dp(if (isExpanded) 28f else currentConfig.cornerRadiusDp).toFloat()

        waveformView?.visibility = if (currentConfig.showWaveform) View.VISIBLE else View.GONE
        runCatching { windowManager.updateViewLayout(root, lp) }
    }

    private fun renderPlaybackState(state: PlaybackUiState) {
        val track = state.currentTrack
        compactTitle?.text = track?.title ?: "Tunr"
        expandedTitle?.text = track?.title ?: "Not Playing"
        expandedArtist?.text = track?.artist ?: "Tap to open Tunr"
        expandedPlayBtn?.text = if (state.isPlaying) "⏸" else "▶"

        val ratio = if (state.durationMs > 0L) {
            ((state.positionMs.toFloat() / state.durationMs.toFloat()) * 1000f).roundToInt().coerceIn(0, 1000)
        } else 0
        expandedProgress?.progress = ratio

        val accentArgb = state.artworkPalette.vibrant.toArgb()
        waveformView?.setWaveState(state.isPlaying, accentArgb)

        val art = track?.artworkUrl
        if (!art.isNullOrBlank()) {
            compactCover?.load(art) { crossfade(true) }
            expandedCover?.load(art) { crossfade(true) }
        }
    }

    private fun openTunrApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        runCatching { startActivity(intent) }
        toggleExpanded(false)
    }

    private fun roundedOutline(radiusPx: Float): ViewOutlineProvider {
        return object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        rootContainer?.let { runCatching { windowManager.removeView(it) } }
        rootContainer = null
        super.onDestroy()
    }

    private class IslandWaveformView(context: Context) : View(context) {
        private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFB5C74")
            style = Paint.Style.FILL
        }
        private val rect = RectF()
        private var playing = false
        private var phase = 0f

        fun setWaveState(isPlaying: Boolean, colorArgb: Int) {
            playing = isPlaying
            barPaint.color = colorArgb
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            val barCount = 4
            val gap = w * 0.12f
            val barW = (w - gap * (barCount - 1)) / barCount
            val centerY = h / 2f

            for (i in 0 until barCount) {
                val factor = if (playing) {
                    (0.32f + 0.68f * ((sin(phase + i * 1.15f) + 1f) * 0.5f))
                } else {
                    0.26f
                }
                val barH = (h * factor).coerceAtLeast(barW)
                val left = i * (barW + gap)
                rect.set(left, centerY - barH / 2f, left + barW, centerY + barH / 2f)
                canvas.drawRoundRect(rect, barW / 2f, barW / 2f, barPaint)
            }

            if (playing) {
                phase += 0.24f
                postInvalidateOnAnimation()
            }
        }
    }

    companion object {
        fun syncService(context: Context, enabled: Boolean) {
            val intent = Intent(context, DynamicIslandService::class.java)
            if (enabled && Settings.canDrawOverlays(context)) {
                runCatching { context.startService(intent) }
            } else {
                runCatching { context.stopService(intent) }
            }
        }
    }
}
