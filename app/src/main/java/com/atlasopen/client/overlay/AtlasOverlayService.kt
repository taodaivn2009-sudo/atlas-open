package com.atlasopen.client.overlay

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import com.atlasopen.client.data.ModCatalog
import com.atlasopen.client.data.ProfileRepository
import com.atlasopen.client.data.TranslationManager
import com.atlasopen.client.model.AtlasConfigBundle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * In-game floating overlay service for Atlas Open.
 * Displays:
 * 1) Non-touchable live HUD widgets (FPS, Frame Time, Clock, active HUD items)
 * 2) Draggable floating Atlas button -> opens compact in-game Mod Toggle Menu
 */
class AtlasOverlayService : Service(), Choreographer.FrameCallback {

    companion object {
        const val ACTION_START = "com.atlasopen.client.overlay.START"
        const val ACTION_STOP = "com.atlasopen.client.overlay.STOP"
        const val ACTION_RELOAD = "com.atlasopen.client.overlay.RELOAD"
        var isRunning: Boolean = false
            private set
    }

    private lateinit var windowManager: WindowManager
    private lateinit var repository: ProfileRepository
    private lateinit var translations: TranslationManager
    private lateinit var bundle: AtlasConfigBundle

    private var menuButtonView: View? = null
    private var hudContainerView: LinearLayout? = null
    private var menuPanelView: View? = null

    private var fpsTextView: TextView? = null
    private var frameTimeTextView: TextView? = null
    private var clockTextView: TextView? = null

    private val handler = Handler(Looper.getMainLooper())
    private var lastFrameNanos = 0L
    private var frameCount = 0
    private var lastFpsUpdateNanos = 0L
    private var currentFps = 60
    private var currentFrameMs = 16.6f

    private val clockTicker = object : Runnable {
        override fun run() {
            updateLiveHudValues()
            handler.postDelayed(this, 500L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        repository = ProfileRepository(this)
        translations = TranslationManager(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RELOAD, ACTION_START, null -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                bundle = repository.load()
                translations.loadLanguage(bundle.settings.language)
                rebuildOverlays()
                if (!isRunning) {
                    isRunning = true
                    Choreographer.getInstance().postFrameCallback(this)
                    handler.post(clockTicker)
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        Choreographer.getInstance().removeFrameCallback(this)
        handler.removeCallbacks(clockTicker)
        removeAllViews()
        super.onDestroy()
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!isRunning) return
        if (lastFrameNanos != 0L) {
            val deltaNs = frameTimeNanos - lastFrameNanos
            currentFrameMs = (deltaNs / 1_000_000.0f).coerceIn(1f, 200f)
        }
        lastFrameNanos = frameTimeNanos
        frameCount++
        if (lastFpsUpdateNanos == 0L) {
            lastFpsUpdateNanos = frameTimeNanos
        } else if (frameTimeNanos - lastFpsUpdateNanos >= 500_000_000L) {
            val elapsedSec = (frameTimeNanos - lastFpsUpdateNanos) / 1_000_000_000.0
            currentFps = (frameCount / elapsedSec).roundToInt().coerceAtLeast(1)
            frameCount = 0
            lastFpsUpdateNanos = frameTimeNanos
        }
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun removeAllViews() {
        menuButtonView?.let { runCatching { windowManager.removeView(it) } }
        hudContainerView?.let { runCatching { windowManager.removeView(it) } }
        menuPanelView?.let { runCatching { windowManager.removeView(it) } }
        menuButtonView = null
        hudContainerView = null
        menuPanelView = null
        fpsTextView = null
        frameTimeTextView = null
        clockTextView = null
    }

    private fun rebuildOverlays() {
        removeAllViews()
        createHudOverlay()
        if (bundle.settings.menuButton) {
            createFloatingMenuButton()
        }
    }

    private fun activeProfile() =
        bundle.profiles.firstOrNull { it.name == bundle.activeProfile } ?: bundle.profiles.first()

    private fun createHudOverlay() {
        val profile = activeProfile()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 8, 8, 8)
        }

        val showFps = profile.mods["fps_display"]?.enabled == true
        val showFrameTime = profile.mods["frame_time_display"]?.enabled == true
        val showClock = profile.mods["clock"]?.enabled == true
        val showWatermark = !bundle.settings.disableWatermark

        if (showWatermark) {
            container.addView(makeHudBadge("ATLAS OPEN", Color.parseColor("#38BDF8"), 0.85f))
        }
        if (showFps) {
            val tv = makeHudBadge("$currentFps FPS", Color.WHITE, profile.mods["fps_display"]?.hud?.opacity ?: 0.85f)
            fpsTextView = tv
            container.addView(tv)
        }
        if (showFrameTime) {
            val tv = makeHudBadge("${"%.1f".format(currentFrameMs)} ms", Color.WHITE, profile.mods["frame_time_display"]?.hud?.opacity ?: 0.85f)
            frameTimeTextView = tv
            container.addView(tv)
        }
        if (showClock) {
            val tv = makeHudBadge(formatTime(), Color.WHITE, profile.mods["clock"]?.hud?.opacity ?: 0.85f)
            clockTextView = tv
            container.addView(tv)
        }

        if (container.childCount == 0) return

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 24
        }

        hudContainerView = container
        runCatching { windowManager.addView(container, params) }
    }

    private fun makeHudBadge(text: String, textColor: Int, opacity: Float): TextView {
        val alpha = (opacity.coerceIn(0.15f, 1.0f) * 200).toInt()
        val bg = GradientDrawable().apply {
            setColor(Color.argb(alpha, 13, 17, 23))
            cornerRadius = 14f
            setStroke(2, Color.argb(90, 56, 189, 248))
        }
        return TextView(this).apply {
            this.text = text
            setTextColor(textColor)
            textSize = 12f * bundle.settings.uiScale
            typeface = Typeface.MONOSPACE
            background = bg
            setPadding(18, 8, 18, 8)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = 8
            layoutParams = lp
        }
    }

    private fun createFloatingMenuButton() {
        val btn = TextView(this).apply {
            text = "A"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            alpha = bundle.settings.menuButtonOpacity.coerceIn(0.3f, 1.0f)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#DD0F172A"))
                setStroke(3, Color.parseColor("#38BDF8"))
            }
        }

        val sizePx = (44 * resources.displayMetrics.density).roundToInt()
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 24
            y = 140
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        btn.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (touchX - event.rawX).roundToInt()
                    val dy = (event.rawY - touchY).roundToInt()
                    if (abs(dx) > 8 || abs(dy) > 8) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    runCatching { windowManager.updateViewLayout(btn, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) toggleInGameMenu()
                    true
                }
                else -> false
            }
        }

        menuButtonView = btn
        runCatching { windowManager.addView(btn, params) }
    }

    private fun toggleInGameMenu() {
        if (menuPanelView != null) {
            runCatching { windowManager.removeView(menuPanelView) }
            menuPanelView = null
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 24)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F00B0F17"))
                cornerRadius = 28f
                setStroke(3, Color.parseColor("#38BDF8"))
            }
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "ATLAS OPEN · ${bundle.activeProfile}"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.WHITE)
            textSize = 18f
            setPadding(16, 4, 8, 4)
            setOnClickListener { toggleInGameMenu() }
        }
        header.addView(title)
        header.addView(closeBtn)
        root.addView(header)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (260 * resources.displayMetrics.density).roundToInt()
            ).apply { topMargin = 14 }
        }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val profile = activeProfile()
        ModCatalog.allMods.forEach { def ->
            val modState = profile.mods[def.id] ?: repository.defaultStateFor(def)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(6, 8, 6, 8)
            }
            val label = TextView(this).apply {
                text = translations.modName(def.id)
                setTextColor(Color.WHITE)
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val sw = Switch(this).apply {
                isChecked = modState.enabled
                setOnCheckedChangeListener { _, checked ->
                    val updatedProfiles = bundle.profiles.map { p ->
                        if (p.name != bundle.activeProfile) p
                        else p.copy(mods = p.mods + (def.id to modState.copy(enabled = checked)))
                    }
                    bundle = bundle.copy(profiles = updatedProfiles)
                    repository.save(bundle)
                    hudContainerView?.let { runCatching { windowManager.removeView(it) } }
                    hudContainerView = null
                    fpsTextView = null
                    frameTimeTextView = null
                    clockTextView = null
                    createHudOverlay()
                }
            }
            row.addView(label)
            row.addView(sw)
            list.addView(row)
        }
        scroll.addView(list)
        root.addView(scroll)

        val hideOverlayBtn = TextView(this).apply {
            text = "Hide Overlay"
            setTextColor(Color.parseColor("#F87171"))
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(16, 16, 16, 8)
            setOnClickListener { stopSelf() }
        }
        root.addView(hideOverlayBtn)

        val widthPx = (300 * resources.displayMetrics.density).roundToInt()
        val params = WindowManager.LayoutParams(
            widthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        menuPanelView = root
        runCatching { windowManager.addView(root, params) }
    }

    private fun updateLiveHudValues() {
        fpsTextView?.text = "$currentFps FPS"
        frameTimeTextView?.text = "${"%.1f".format(currentFrameMs)} ms"
        clockTextView?.text = formatTime()
    }

    private fun formatTime(): String =
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
}
