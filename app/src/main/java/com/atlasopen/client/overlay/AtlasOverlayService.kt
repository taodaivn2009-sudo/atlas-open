package com.atlasopen.client.overlay

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Process
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executors
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import com.atlasopen.client.data.McpackGenerator
import com.atlasopen.client.data.ModCatalog
import com.atlasopen.client.data.ProfileRepository
import com.atlasopen.client.data.TranslationManager
import com.atlasopen.client.model.AtlasConfigBundle
import com.atlasopen.client.model.ModDefinition
import com.atlasopen.client.model.ModRuntimeState
import com.atlasopen.client.model.ModSettingDef
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Full Atlas Client-style in-game overlay:
 * - Zero HUD overlap when menu or HUD Hub is open
 * - Custom Atlas royal-blue pill toggles (consistent across Samsung One UI / Xiaomi / Pixel)
 * - Full 74-mod A-Z 2-column Split-Pane menu with all setting types (Toggle, Slider, Choice, Color, Text, Keybind)
 * - Real UI click sounds + Haptics + Live FPS / 1% Low / Frame Time / Clock / Compass / Crosshair / Debug Menu
 */
class AtlasOverlayService : Service(), Choreographer.FrameCallback, SensorEventListener {

    companion object {
        const val ACTION_START = "com.atlasopen.client.overlay.START"
        const val ACTION_STOP = "com.atlasopen.client.overlay.STOP"
        const val ACTION_RELOAD = "com.atlasopen.client.overlay.RELOAD"
        var isRunning: Boolean = false
            private set

        private val COL_PANEL_BG = Color.parseColor("#F01C1E22")
        private val COL_PILL_BG = Color.parseColor("#D92A2D33")
        private val COL_PILL_STROKE = Color.parseColor("#FF3E424B")
        private val COL_BLUE = Color.parseColor("#FF5865F2")
        private val COL_GRAY_OFF = Color.parseColor("#FF686C75")
        private val COL_LIGHT_BTN = Color.parseColor("#E6D4D7DD")
        private val COL_RED = Color.parseColor("#FFEF4444")
        private val COL_TEXT = Color.parseColor("#FFF3F4F6")
        private val COL_MUTED = Color.parseColor("#FF9CA3AF")

        private val PRESET_COLORS = listOf(
            0xFFFFFFFFL, 0xFF5865F2L, 0xFF38BDF8L, 0xFF34D399L,
            0xFFFACC15L, 0xFFEF4444L, 0xFFA855F7L, 0xFF111827L
        )
    }

    private enum class RightPaneMode {
        CLIENT_SETTINGS, MOD_SETTINGS, PROFILES, SHADERS, SKINS
    }

    private lateinit var windowManager: WindowManager
    private lateinit var repository: ProfileRepository
    private lateinit var translations: TranslationManager
    private lateinit var bundle: AtlasConfigBundle
    private var sensorManager: SensorManager? = null
    private var audioManager: AudioManager? = null
    private var vibrator: Vibrator? = null

    private var menuButtonView: View? = null
    private var liveHudLayer: FrameLayout? = null
    private var hudHubOverlay: FrameLayout? = null
    private var splitMenuOverlay: FrameLayout? = null

    private val liveHudViews = mutableMapOf<String, TextView>()
    private var crosshairView: View? = null

    // Split menu dynamic state
    private var rightPaneMode = RightPaneMode.CLIENT_SETTINGS
    private var selectedModId: String? = null
    private var searchQuery: String = ""
    private var modGridContainer: LinearLayout? = null
    private var rightPaneContainer: LinearLayout? = null
    private var rightHeaderTitle: TextView? = null
    private var rightHeaderToggleSlot: FrameLayout? = null
    private var rightHeaderReset: TextView? = null

    // Live metrics
    private val handler = Handler(Looper.getMainLooper())
    private var lastFrameNanos = 0L
    private var frameCount = 0
    private var lastFpsUpdateNanos = 0L
    private var currentFps = 60
    private var onePercentLowFps = 58
    private var currentFrameMs = 16.6f
    private var compassDegrees = 0f
    private var currentPingMs = -1
    private var hudHidden = false
    private var inMinecraftContext = true
    private var lastForegroundPkg: String? = null
    private val netExecutor = Executors.newSingleThreadExecutor()

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                setOverlayVisibilityForGame(false)
            }
        }
    }

    private val foregroundWatcher = object : Runnable {
        override fun run() {
            if (!isRunning) return
            val shouldShow = isMinecraftLikelyForeground()
            setOverlayVisibilityForGame(shouldShow)
            handler.postDelayed(this, 600L)
        }
    }

    private val pingTicker = object : Runnable {
        override fun run() {
            if (!isRunning) return
            netExecutor.execute {
                val start = System.currentTimeMillis()
                val ms = try {
                    Socket().use { sock ->
                        sock.connect(InetSocketAddress("1.1.1.1", 443), 1500)
                    }
                    (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
                } catch (_: Exception) {
                    -1
                }
                currentPingMs = ms
            }
            handler.postDelayed(this, 4000L)
        }
    }

    private val ticker = object : Runnable {
        override fun run() {
            updateLiveHudValues()
            handler.postDelayed(this, 350L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        repository = ProfileRepository(this)
        translations = TranslationManager(this)
        sensorManager = getSystemService(SENSOR_SERVICE) as? SensorManager
        audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
        @Suppress("DEPRECATION")
        vibrator = getSystemService(VIBRATOR_SERVICE) as? Vibrator
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                bundle = repository.load()
                translations.loadLanguage(bundle.settings.language)
                rebuildBaseOverlays()
                if (!isRunning) {
                    isRunning = true
                    Choreographer.getInstance().postFrameCallback(this)
                    handler.post(ticker)
                    handler.post(pingTicker)
                    handler.post(foregroundWatcher)
                    runCatching {
                        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            registerReceiver(screenReceiver, filter, RECEIVER_NOT_EXPORTED)
                        } else {
                            registerReceiver(screenReceiver, filter)
                        }
                    }
                    sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let { sensor ->
                        sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
                    }
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        Choreographer.getInstance().removeFrameCallback(this)
        handler.removeCallbacks(ticker)
        handler.removeCallbacks(pingTicker)
        handler.removeCallbacks(foregroundWatcher)
        runCatching { unregisterReceiver(screenReceiver) }
        netExecutor.shutdownNow()
        sensorManager?.unregisterListener(this)
        removeAllWindows()
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (newConfig.orientation != Configuration.ORIENTATION_LANDSCAPE) {
            setOverlayVisibilityForGame(false)
        } else {
            setOverlayVisibilityForGame(isMinecraftLikelyForeground())
        }
    }

    private fun hasUsageStatsPermission(): Boolean {
        val appOps = getSystemService(APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun isMinecraftLikelyForeground(): Boolean {
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (!isLandscape) return false

        if (hasUsageStatsPermission()) {
            val usm = getSystemService(USAGE_STATS_SERVICE) as? UsageStatsManager
            if (usm != null) {
                val now = System.currentTimeMillis()
                val events = usm.queryEvents(now - 5000L, now)
                val ev = UsageEvents.Event()
                while (events.hasNextEvent()) {
                    events.getNextEvent(ev)
                    if (ev.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                        lastForegroundPkg = ev.packageName
                    }
                }
                val pkg = lastForegroundPkg
                if (pkg != null) {
                    return pkg.startsWith("com.mojang.minecraftpe")
                }
            }
        }
        return true
    }

    private fun setOverlayVisibilityForGame(visible: Boolean) {
        if (inMinecraftContext == visible) return
        inMinecraftContext = visible
        if (!visible) {
            removeViewSafe(splitMenuOverlay)
            removeViewSafe(hudHubOverlay)
            splitMenuOverlay = null
            hudHubOverlay = null
            liveHudLayer?.visibility = View.GONE
            menuButtonView?.visibility = View.GONE
        } else {
            if (splitMenuOverlay == null && hudHubOverlay == null) {
                menuButtonView?.visibility = View.VISIBLE
                if (liveHudLayer == null) rebuildLiveHud()
                else liveHudLayer?.visibility = if (hudHidden) View.GONE else View.VISIBLE
            }
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!isRunning) return
        if (lastFrameNanos != 0L) {
            val deltaNs = frameTimeNanos - lastFrameNanos
            val ms = (deltaNs / 1_000_000.0f).coerceIn(1f, 250f)
            currentFrameMs = ms
            val instFps = (1000f / ms).roundToInt().coerceAtLeast(1)
            if (instFps < onePercentLowFps) onePercentLowFps = instFps
        }
        lastFrameNanos = frameTimeNanos
        frameCount++
        if (lastFpsUpdateNanos == 0L) {
            lastFpsUpdateNanos = frameTimeNanos
        } else if (frameTimeNanos - lastFpsUpdateNanos >= 500_000_000L) {
            val elapsedSec = (frameTimeNanos - lastFpsUpdateNanos) / 1_000_000_000.0
            currentFps = (frameCount / elapsedSec).roundToInt().coerceAtLeast(1)
            onePercentLowFps = (onePercentLowFps + currentFps) / 2
            frameCount = 0
            lastFpsUpdateNanos = frameTimeNanos
        }
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
            val rotMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
            SensorManager.getOrientation(rotMatrix, orientation)
            val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
            compassDegrees = (deg + 360f) % 360f
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).roundToInt()

    private fun playUiFeedback() {
        if (bundle.settings.uiClickSounds) {
            runCatching { audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK) }
        }
        if (modState("haptics").enabled) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(18L)
                }
            }
        }
    }

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun activeProfile() =
        bundle.profiles.firstOrNull { it.name == bundle.activeProfile } ?: bundle.profiles.first()

    private fun modState(modId: String): ModRuntimeState {
        return activeProfile().mods[modId]
            ?: ModCatalog.byId[modId]?.let { repository.defaultStateFor(it) }
            ?: ModRuntimeState()
    }

    private fun saveBundle(newBundle: AtlasConfigBundle) {
        bundle = newBundle
        repository.save(bundle)
    }

    private fun updateMod(modId: String, transform: (ModRuntimeState) -> ModRuntimeState) {
        val current = modState(modId)
        val updated = transform(current)
        val updatedProfiles = bundle.profiles.map { p ->
            if (p.name != bundle.activeProfile) p
            else p.copy(mods = p.mods + (modId to updated))
        }
        saveBundle(bundle.copy(profiles = updatedProfiles))
        // IMPORTANT: Only rebuild live gameplay HUD when NO menu is currently open!
        if (splitMenuOverlay == null && hudHubOverlay == null) {
            rebuildLiveHud()
        }
    }

    private fun removeViewSafe(v: View?) {
        if (v != null) runCatching { windowManager.removeView(v) }
    }

    private fun removeAllWindows() {
        removeViewSafe(splitMenuOverlay)
        removeViewSafe(hudHubOverlay)
        removeViewSafe(liveHudLayer)
        removeViewSafe(menuButtonView)
        splitMenuOverlay = null
        hudHubOverlay = null
        liveHudLayer = null
        menuButtonView = null
        liveHudViews.clear()
        crosshairView = null
    }

    private fun rebuildBaseOverlays() {
        removeViewSafe(liveHudLayer)
        removeViewSafe(menuButtonView)
        liveHudLayer = null
        menuButtonView = null
        if (splitMenuOverlay == null && hudHubOverlay == null) {
            rebuildLiveHud()
        }
        if (bundle.settings.menuButton) {
            createFloatingAtlasButton()
        }
    }

    // ==================== CUSTOM ATLAS PILL TOGGLE (CONSISTENT ON ALL DEVICES) ====================
    private fun createAtlasToggle(
        initialChecked: Boolean,
        onToggle: (Boolean) -> Unit
    ): View {
        var checked = initialChecked
        val trackW = dp(42)
        val trackH = dp(22)
        val thumbSize = dp(16)
        val pad = dp(3)

        val trackBg = GradientDrawable().apply {
            cornerRadius = (trackH / 2f)
            setColor(if (checked) COL_BLUE else COL_GRAY_OFF)
        }
        val thumbView = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.WHITE)
            }
        }
        val thumbLp = FrameLayout.LayoutParams(thumbSize, thumbSize).apply {
            gravity = Gravity.CENTER_VERTICAL or (if (checked) Gravity.END else Gravity.START)
            leftMargin = pad
            rightMargin = pad
        }

        val container = FrameLayout(this).apply {
            background = trackBg
            layoutParams = LinearLayout.LayoutParams(trackW, trackH)
            addView(thumbView, thumbLp)
            setOnClickListener {
                checked = !checked
                playUiFeedback()
                trackBg.setColor(if (checked) COL_BLUE else COL_GRAY_OFF)
                thumbLp.gravity = Gravity.CENTER_VERTICAL or (if (checked) Gravity.END else Gravity.START)
                thumbView.layoutParams = thumbLp
                onToggle(checked)
            }
        }
        return container
    }

    // ==================== LIVE GAMEPLAY HUD OVERLAY ====================
    private fun rebuildLiveHud() {
        removeViewSafe(liveHudLayer)
        liveHudLayer = null
        liveHudViews.clear()
        crosshairView = null

        // Never draw gameplay HUD over the Atlas Menu, HUD Hub, Home Screen (portrait), or when Quick Hide HUD is active
        if (splitMenuOverlay != null || hudHubOverlay != null || hudHidden || !inMinecraftContext) return

        val dm = resources.displayMetrics
        val screenW = dm.widthPixels
        val screenH = dm.heightPixels

        val root = FrameLayout(this)
        val enabledHudMods = ModCatalog.allMods.filter { it.hasHud && modState(it.id).enabled }

        if (!bundle.settings.disableWatermark) {
            val wm = makeHudTextView("ATLAS OPEN", COL_BLUE, 0.85f, 1.0f, true)
            val lp = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = dp(12)
                topMargin = dp(8)
            }
            root.addView(wm, lp)
        }

        if (modState("crosshair").enabled) {
            val cross = TextView(this).apply {
                text = "+"
                setTextColor(Color.WHITE)
                textSize = 20f
                typeface = Typeface.DEFAULT_BOLD
            }
            val lp = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
            crosshairView = cross
            root.addView(cross, lp)
        }

        for (def in enabledHudMods) {
            val st = modState(def.id)
            val tv = makeHudTextView(
                text = computeHudText(def),
                textColor = st.hud.textColorArgb.toInt(),
                opacity = st.hud.opacity,
                scale = st.hud.scale,
                mcFont = st.hud.minecraftFont
            )
            val lp = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = (st.hud.x.coerceIn(0f, 0.9f) * screenW).roundToInt()
                topMargin = (st.hud.y.coerceIn(0f, 0.9f) * screenH).roundToInt()
            }
            liveHudViews[def.id] = tv
            root.addView(tv, lp)
        }

        if (root.childCount == 0) return

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        liveHudLayer = root
        runCatching { windowManager.addView(root, params) }
    }

    private fun makeHudTextView(
        text: String,
        textColor: Int,
        opacity: Float,
        scale: Float,
        mcFont: Boolean
    ): TextView {
        val bgAlpha = (opacity.coerceIn(0.1f, 1.0f) * 190).roundToInt()
        val bg = GradientDrawable().apply {
            setColor(Color.argb(bgAlpha, 20, 22, 27))
            cornerRadius = dp(6).toFloat()
            setStroke(dp(1), Color.argb(65, 255, 255, 255))
        }
        return TextView(this).apply {
            this.text = text
            setTextColor(textColor)
            textSize = 11.5f * scale * bundle.settings.uiScale
            typeface = if (mcFont) Typeface.MONOSPACE else Typeface.SANS_SERIF
            background = bg
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
    }

    private fun computeHudText(def: ModDefinition): String {
        val st = modState(def.id)
        return when (def.id) {
            "fps_display" -> {
                val lows = st.boolSettings["show_lows"] == true
                if (lows) "$currentFps FPS ($onePercentLowFps low)" else "$currentFps FPS"
            }
            "frame_time_display" -> "${"%.1f".format(currentFrameMs)} ms"
            "clock" -> {
                val h24 = st.boolSettings["twenty_four_hour_time"] ?: true
                val sec = st.boolSettings["show_seconds"] ?: true
                val pattern = buildString {
                    append(if (h24) "HH:mm" else "hh:mm")
                    if (sec) append(":ss")
                    if (!h24) append(" a")
                }
                SimpleDateFormat(pattern, Locale.getDefault()).format(Date())
            }
            "ping_display" -> if (currentPingMs > 0) "$currentPingMs ms" else "-- ms"
            "server_display" -> {
                val pingTxt = if (currentPingMs > 0) " (${currentPingMs}ms)" else ""
                "Minecraft 1.26.71.1$pingTxt"
            }
            "direction_hud" -> formatCompass(compassDegrees)
            "debug_menu" -> {
                val am = getSystemService(ACTIVITY_SERVICE) as? ActivityManager
                val mi = ActivityManager.MemoryInfo()
                am?.getMemoryInfo(mi)
                val availMb = mi.availMem / (1024 * 1024)
                val pingTxt = if (currentPingMs > 0) "${currentPingMs}ms" else "--"
                "Atlas Open · $currentFps FPS (${"%.1f".format(currentFrameMs)}ms) · Ping: $pingTxt\nRAM Free: ${availMb}MB · MC 1.26.71.1"
            }
            else -> def.hudPreviewText.ifBlank { translations.modName(def.id) }
        }
    }

    private fun formatCompass(deg: Float): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((deg + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
        val prev = dirs[(idx + 7) % 8]
        val next = dirs[(idx + 1) % 8]
        return "$prev  ·  ${dirs[idx]} (${deg.roundToInt()}°)  ·  $next"
    }

    private fun updateLiveHudValues() {
        for ((id, tv) in liveHudViews) {
            val def = ModCatalog.byId[id] ?: continue
            if (id in listOf("fps_display", "frame_time_display", "clock", "direction_hud", "debug_menu", "ping_display", "server_display")) {
                tv.text = computeHudText(def)
            }
        }
    }

    // ==================== FLOATING ATLAS BUTTON ====================
    private fun createFloatingAtlasButton() {
        val btn = TextView(this).apply {
            text = "A"
            setTextColor(Color.WHITE)
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            alpha = bundle.settings.menuButtonOpacity.coerceIn(0.25f, 1.0f)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E0181A20"))
                setStroke(dp(2), COL_BLUE)
            }
        }

        val sizePx = dp(44)
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(18)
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
                    val dx = (event.rawX - touchX).roundToInt()
                    val dy = (event.rawY - touchY).roundToInt()
                    if (abs(dx) > 8 || abs(dy) > 8) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    runCatching { windowManager.updateViewLayout(btn, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        playUiFeedback()
                        if (splitMenuOverlay != null || hudHubOverlay != null) closeAllMenus()
                        else openHudHubOverlay()
                    }
                    true
                }
                else -> false
            }
        }

        menuButtonView = btn
        runCatching { windowManager.addView(btn, params) }
    }

    private fun closeAllMenus() {
        removeViewSafe(splitMenuOverlay)
        removeViewSafe(hudHubOverlay)
        splitMenuOverlay = null
        hudHubOverlay = null
        menuButtonView?.visibility = View.VISIBLE
        rebuildLiveHud()
    }

    // ==================== STAGE 1: ATLAS HUD HUB ====================
    private fun openHudHubOverlay() {
        removeViewSafe(splitMenuOverlay)
        removeViewSafe(hudHubOverlay)
        removeViewSafe(liveHudLayer)
        splitMenuOverlay = null
        hudHubOverlay = null
        liveHudLayer = null
        menuButtonView?.visibility = View.GONE

        val dm = resources.displayMetrics
        val screenW = dm.widthPixels
        val screenH = dm.heightPixels

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.argb(75, 0, 0, 0))
        }

        val closeBtn = TextView(this).apply {
            text = translations.get("generic.close", "Close")
            setTextColor(Color.WHITE)
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(8), dp(22), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#CC1B1E24"))
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), COL_BLUE)
            }
            setOnClickListener {
                playUiFeedback()
                closeAllMenus()
            }
        }
        root.addView(
            closeBtn,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            ).apply {
                topMargin = dp(14)
                rightMargin = dp(18)
            }
        )

        val centerCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val row1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val btnW = dp(160)
        val btnH = dp(42)

        val clientSettingsBtn = makeHubButton(
            label = "⊞  ${translations.get("menu.client_settings", "Client Settings")}",
            highlighted = true
        ) {
            rightPaneMode = RightPaneMode.CLIENT_SETTINGS
            selectedModId = null
            openSplitMenuOverlay()
        }
        val profilesBtn = makeHubButton(
            label = "📁  ${translations.get("menu.profiles", "Profiles")}",
            highlighted = false
        ) {
            rightPaneMode = RightPaneMode.PROFILES
            selectedModId = null
            openSplitMenuOverlay()
        }
        val shadersBtn = makeHubButton(
            label = "⬡  ${translations.get("menu.shaders", "Shaders")}",
            highlighted = false
        ) {
            rightPaneMode = RightPaneMode.SHADERS
            selectedModId = null
            openSplitMenuOverlay()
        }
        val skinsBtn = makeHubButton(
            label = "👕  ${translations.get("menu.skins", "Skins & Geometry")}",
            highlighted = false
        ) {
            rightPaneMode = RightPaneMode.SKINS
            selectedModId = null
            openSplitMenuOverlay()
        }

        row1.addView(clientSettingsBtn, LinearLayout.LayoutParams(btnW, btnH).apply { rightMargin = dp(8) })
        row1.addView(profilesBtn, LinearLayout.LayoutParams(btnW, btnH))

        row2.addView(shadersBtn, LinearLayout.LayoutParams(btnW, btnH).apply { rightMargin = dp(8) })
        row2.addView(skinsBtn, LinearLayout.LayoutParams(btnW, btnH))

        centerCol.addView(row1, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
        centerCol.addView(row2, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) })

        val hint1 = TextView(this).apply {
            text = "Tap/click and drag to move mods"
            setTextColor(Color.WHITE)
            textSize = 12.5f
            setShadowLayer(4f, 0f, 1f, Color.BLACK)
        }
        val hint2 = TextView(this).apply {
            text = "Long press/right-click to open a mod's settings"
            setTextColor(Color.WHITE)
            textSize = 12.5f
            setShadowLayer(4f, 0f, 1f, Color.BLACK)
        }
        centerCol.addView(hint1, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) })
        centerCol.addView(hint2, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) })

        // Quick-Action Bar (Quick Hide HUD + Auto GG / Command Hotkey copy)
        val quickRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val hideHudBtn = makeHubButton(if (hudHidden) "👁 Show HUD" else "🚫 Hide HUD", false) {
            hudHidden = !hudHidden
            closeAllMenus()
        }
        val ggText = modState("auto_gg").stringSettings["text"]?.ifBlank { "gg" } ?: "gg"
        val ggBtn = makeHubButton("Copy '$ggText'", false) {
            val cm = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("AtlasGG", ggText))
            closeAllMenus()
        }
        val cmdText = modState("command_hotkey").stringSettings["command"]?.ifBlank { "/hub" } ?: "/hub"
        val cmdBtn = makeHubButton("Copy '$cmdText'", false) {
            val cm = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("AtlasCmd", cmdText))
            closeAllMenus()
        }
        quickRow.addView(hideHudBtn, LinearLayout.LayoutParams(dp(112), dp(34)).apply { rightMargin = dp(6) })
        quickRow.addView(ggBtn, LinearLayout.LayoutParams(dp(96), dp(34)).apply { rightMargin = dp(6) })
        quickRow.addView(cmdBtn, LinearLayout.LayoutParams(dp(106), dp(34)))
        centerCol.addView(quickRow)

        root.addView(
            centerCol,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )

        // Draggable enabled HUD widgets
        val enabledHudMods = ModCatalog.allMods.filter { it.hasHud && modState(it.id).enabled }
        for (def in enabledHudMods) {
            val st = modState(def.id)
            val tv = makeHudTextView(
                text = computeHudText(def),
                textColor = st.hud.textColorArgb.toInt(),
                opacity = st.hud.opacity,
                scale = st.hud.scale,
                mcFont = st.hud.minecraftFont
            ).apply {
                background = GradientDrawable().apply {
                    setColor(Color.argb(210, 20, 22, 28))
                    cornerRadius = dp(6).toFloat()
                    setStroke(dp(1), COL_BLUE)
                }
            }
            val lp = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = (st.hud.x.coerceIn(0f, 0.9f) * screenW).roundToInt()
                topMargin = (st.hud.y.coerceIn(0f, 0.9f) * screenH).roundToInt()
            }

            var startLeft = lp.leftMargin
            var startTop = lp.topMargin
            var downX = 0f
            var downY = 0f
            var downTime = 0L
            var dragged = false

            tv.setOnTouchListener { _, ev ->
                when (ev.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startLeft = lp.leftMargin
                        startTop = lp.topMargin
                        downX = ev.rawX
                        downY = ev.rawY
                        downTime = System.currentTimeMillis()
                        dragged = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (ev.rawX - downX).roundToInt()
                        val dy = (ev.rawY - downY).roundToInt()
                        if (abs(dx) > 6 || abs(dy) > 6) dragged = true
                        lp.leftMargin = (startLeft + dx).coerceIn(0, (screenW - tv.width).coerceAtLeast(1))
                        lp.topMargin = (startTop + dy).coerceIn(0, (screenH - tv.height).coerceAtLeast(1))
                        tv.layoutParams = lp
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (dragged) {
                            val nx = lp.leftMargin.toFloat() / screenW.coerceAtLeast(1)
                            val ny = lp.topMargin.toFloat() / screenH.coerceAtLeast(1)
                            updateMod(def.id) { cur -> cur.copy(hud = cur.hud.copy(x = nx, y = ny)) }
                        } else if (System.currentTimeMillis() - downTime >= 300L) {
                            playUiFeedback()
                            selectedModId = def.id
                            rightPaneMode = RightPaneMode.MOD_SETTINGS
                            openSplitMenuOverlay()
                        }
                        true
                    }
                    else -> false
                }
            }
            root.addView(tv, lp)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        hudHubOverlay = root
        runCatching { windowManager.addView(root, params) }
    }

    private fun makeHubButton(label: String, highlighted: Boolean, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(if (highlighted) Color.WHITE else Color.parseColor("#FF111827"))
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(if (highlighted) COL_BLUE else COL_LIGHT_BTN)
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener {
                playUiFeedback()
                onClick()
            }
        }
    }

    // ==================== STAGE 2: ATLAS SPLIT-PANE MENU ====================
    private fun openSplitMenuOverlay() {
        removeViewSafe(hudHubOverlay)
        removeViewSafe(splitMenuOverlay)
        removeViewSafe(liveHudLayer)
        hudHubOverlay = null
        splitMenuOverlay = null
        liveHudLayer = null
        menuButtonView?.visibility = View.GONE

        val dm = resources.displayMetrics
        val panelW = (dm.widthPixels * 0.90f).roundToInt()
        val panelH = (dm.heightPixels * 0.85f).roundToInt()

        val backdrop = FrameLayout(this).apply {
            setBackgroundColor(Color.argb(135, 10, 12, 16))
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = GradientDrawable().apply {
                setColor(COL_PANEL_BG)
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), COL_PILL_STROKE)
            }
        }

        // ---------- LEFT PANE (59%) ----------
        val leftPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(12), dp(12))
        }

        val leftHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logoA = TextView(this).apply {
            text = "A"
            setTextColor(COL_BLUE)
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, dp(8), 0)
        }
        val titleTv = TextView(this).apply {
            text = "Atlas Open"
            setTextColor(COL_TEXT)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, dp(12), 0)
        }
        val searchBox = EditText(this).apply {
            hint = translations.get("menu.search_modules", "Search modules")
            setText(searchQuery)
            setTextColor(COL_TEXT)
            setHintTextColor(COL_MUTED)
            textSize = 13f
            isSingleLine = true
            setPadding(dp(14), dp(6), dp(14), dp(6))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FF2D3037"))
                cornerRadius = dp(14).toFloat()
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchQuery = s?.toString().orEmpty()
                    populateModGrid()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        leftHeader.addView(logoA)
        leftHeader.addView(titleTv)
        leftHeader.addView(searchBox, LinearLayout.LayoutParams(0, dp(34), 1f))
        leftPane.addView(leftHeader, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(10)
        })

        leftPane.addView(View(this).apply {
            setBackgroundColor(COL_PILL_STROKE)
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
            bottomMargin = dp(8)
        })

        val modScroll = ScrollView(this)
        val gridCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        modGridContainer = gridCol
        modScroll.addView(gridCol)
        leftPane.addView(modScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        val vDivider = View(this).apply { setBackgroundColor(COL_PILL_STROKE) }

        // ---------- RIGHT PANE (41%) ----------
        val rightPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }

        val rightHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val resetBtn = TextView(this).apply {
            text = translations.get("generic.reset", "Reset")
            setTextColor(COL_RED)
            textSize = 12f
            setPadding(dp(12), dp(5), dp(12), dp(5))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#26EF4444"))
                cornerRadius = dp(8).toFloat()
                setStroke(dp(1), COL_RED)
            }
            setOnClickListener {
                playUiFeedback()
                selectedModId?.let { id ->
                    ModCatalog.byId[id]?.let { def ->
                        updateMod(id) { repository.defaultStateFor(def) }
                        populateModGrid()
                        populateRightPane()
                    }
                }
            }
        }
        val toggleSlot = FrameLayout(this).apply {
            setPadding(dp(8), 0, 0, 0)
        }
        val headerTitle = TextView(this).apply {
            text = translations.get("menu.client_settings", "Client Settings")
            setTextColor(COL_TEXT)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), 0, dp(8), 0)
        }
        val closeX = TextView(this).apply {
            text = "✕"
            setTextColor(COL_TEXT)
            textSize = 18f
            setPadding(dp(10), dp(2), dp(4), dp(2))
            setOnClickListener {
                playUiFeedback()
                closeAllMenus()
            }
        }
        rightHeaderReset = resetBtn
        rightHeaderToggleSlot = toggleSlot
        rightHeaderTitle = headerTitle

        rightHeader.addView(resetBtn)
        rightHeader.addView(toggleSlot)
        rightHeader.addView(headerTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        rightHeader.addView(closeX)

        rightPane.addView(rightHeader, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(10)
        })
        rightPane.addView(View(this).apply {
            setBackgroundColor(COL_PILL_STROKE)
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
            bottomMargin = dp(10)
        })

        val rightScroll = ScrollView(this)
        val rightContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        rightPaneContainer = rightContent
        rightScroll.addView(rightContent)
        rightPane.addView(rightScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        card.addView(leftPane, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.59f))
        card.addView(vDivider, LinearLayout.LayoutParams(dp(1), LinearLayout.LayoutParams.MATCH_PARENT))
        card.addView(rightPane, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.41f))

        backdrop.addView(
            card,
            FrameLayout.LayoutParams(panelW, panelH, Gravity.CENTER)
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                (if (bundle.settings.menuBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) WindowManager.LayoutParams.FLAG_BLUR_BEHIND else 0),
            PixelFormat.TRANSLUCENT
        ).apply {
            if (bundle.settings.menuBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                blurBehindRadius = (bundle.settings.menuBlurIntensity.coerceIn(0.1f, 1.0f) * 32).roundToInt()
            }
        }
        splitMenuOverlay = backdrop
        runCatching { windowManager.addView(backdrop, params) }

        populateModGrid()
        populateRightPane()
    }

    private fun populateModGrid() {
        val container = modGridContainer ?: return
        container.removeAllViews()

        val q = searchQuery.trim().lowercase()
        val sortedMods = ModCatalog.allMods
            .sortedBy { translations.modName(it.id).lowercase() }
            .filter { def ->
                if (q.isEmpty()) true
                else translations.modName(def.id).lowercase().contains(q) ||
                    def.id.contains(q) ||
                    (bundle.settings.searchDescriptions && translations.modDesc(def.id).lowercase().contains(q))
            }

        val cols = if (bundle.settings.menuLayout == "list") 1 else 2
        var i = 0
        while (i < sortedMods.size) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (c in 0 until cols) {
                val idx = i + c
                if (idx < sortedMods.size) {
                    val def = sortedMods[idx]
                    val pill = createModPill(def)
                    val lp = LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                        if (c == 0 && cols == 2) rightMargin = dp(8)
                    }
                    row.addView(pill, lp)
                } else {
                    row.addView(View(this), LinearLayout.LayoutParams(0, dp(42), 1f))
                }
            }
            container.addView(
                row,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(7)
                }
            )
            i += cols
        }
    }

    private fun createModPill(def: ModDefinition): View {
        val st = modState(def.id)
        val isSelected = rightPaneMode == RightPaneMode.MOD_SETTINGS && selectedModId == def.id

        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = GradientDrawable().apply {
                setColor(COL_PILL_BG)
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), if (isSelected) COL_BLUE else COL_PILL_STROKE)
            }
            setOnClickListener {
                playUiFeedback()
                selectedModId = def.id
                rightPaneMode = RightPaneMode.MOD_SETTINGS
                populateModGrid()
                populateRightPane()
            }
        }

        val toggle = createAtlasToggle(st.enabled) { checked ->
            updateMod(def.id) { it.copy(enabled = checked) }
            if (selectedModId == def.id && rightPaneMode == RightPaneMode.MOD_SETTINGS) {
                populateRightPane()
            }
        }

        val nameTv = TextView(this).apply {
            text = translations.modName(def.id)
            setTextColor(COL_TEXT)
            textSize = 12.5f
            maxLines = 1
            setPadding(dp(10), 0, dp(4), 0)
        }

        val chevron = TextView(this).apply {
            text = "›"
            setTextColor(COL_MUTED)
            textSize = 18f
        }

        pill.addView(toggle)
        pill.addView(nameTv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        pill.addView(chevron)
        return pill
    }

    private fun populateRightPane() {
        val container = rightPaneContainer ?: return
        container.removeAllViews()
        rightHeaderToggleSlot?.removeAllViews()

        when (rightPaneMode) {
            RightPaneMode.MOD_SETTINGS -> {
                val id = selectedModId ?: return
                val def = ModCatalog.byId[id] ?: return
                val st = modState(id)

                rightHeaderReset?.visibility = View.VISIBLE
                rightHeaderTitle?.text = translations.modName(id)
                rightHeaderToggleSlot?.addView(createAtlasToggle(st.enabled) { checked ->
                    updateMod(id) { it.copy(enabled = checked) }
                    populateModGrid()
                })

                val desc = translations.modDesc(id)
                if (desc.isNotBlank()) {
                    container.addView(TextView(this).apply {
                        text = desc
                        setTextColor(Color.parseColor("#FFD1D5DB"))
                        textSize = 12.5f
                    }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = dp(12)
                    })
                }

                // Mod-specific settings
                for (setting in def.settings) {
                    val label = translations.modSettingName(id, setting.key, setting.fallbackLabel)
                    when (setting) {
                        is ModSettingDef.Toggle -> {
                            val value = st.boolSettings[setting.key] ?: setting.defaultValue
                            container.addView(makeSettingToggle(label, value) { v ->
                                updateMod(id) { cur -> cur.copy(boolSettings = cur.boolSettings + (setting.key to v)) }
                            })
                        }
                        is ModSettingDef.FloatSlider -> {
                            val value = st.floatSettings[setting.key] ?: setting.defaultValue
                            container.addView(makeSettingSlider(label, value, setting.min, setting.max, setting.suffix) { v ->
                                updateMod(id) { cur -> cur.copy(floatSettings = cur.floatSettings + (setting.key to v)) }
                            })
                        }
                        is ModSettingDef.IntSlider -> {
                            val value = st.intSettings[setting.key] ?: setting.defaultValue
                            container.addView(makeSettingSlider(label, value.toFloat(), setting.min.toFloat(), setting.max.toFloat(), setting.suffix, true) { v ->
                                updateMod(id) { cur -> cur.copy(intSettings = cur.intSettings + (setting.key to v.roundToInt())) }
                            })
                        }
                        is ModSettingDef.Choice -> {
                            val curVal = st.stringSettings[setting.key] ?: setting.defaultValue
                            container.addView(makeSegmentedRow(label, setting.options, curVal) { chosen ->
                                updateMod(id) { cur -> cur.copy(stringSettings = cur.stringSettings + (setting.key to chosen)) }
                                populateRightPane()
                            })
                        }
                        is ModSettingDef.Color -> {
                            val curColor = st.colorSettings[setting.key] ?: setting.defaultArgb
                            container.addView(makeColorPickerRow(label, curColor) { picked ->
                                updateMod(id) { cur -> cur.copy(colorSettings = cur.colorSettings + (setting.key to picked)) }
                                populateRightPane()
                            })
                        }
                        is ModSettingDef.Keybind -> {
                            val code = st.intSettings[setting.key] ?: setting.defaultKeyCode
                            container.addView(makeKeybindRow(label, code) { nextCode ->
                                updateMod(id) { cur -> cur.copy(intSettings = cur.intSettings + (setting.key to nextCode)) }
                                populateRightPane()
                            })
                        }
                        is ModSettingDef.Text -> {
                            val curText = st.stringSettings[setting.key] ?: setting.defaultValue
                            container.addView(makeTextInputRow(label, curText) { v ->
                                updateMod(id) { cur -> cur.copy(stringSettings = cur.stringSettings + (setting.key to v)) }
                            })
                        }
                    }
                }

                if (def.hasHud) {
                    container.addView(makeSettingSlider("HUD Scale", st.hud.scale, 0.5f, 2.0f, "x") { v ->
                        updateMod(id) { cur -> cur.copy(hud = cur.hud.copy(scale = v)) }
                    })
                    container.addView(makeSettingSlider("HUD Opacity", st.hud.opacity, 0.1f, 1.0f, "") { v ->
                        updateMod(id) { cur -> cur.copy(hud = cur.hud.copy(opacity = v)) }
                    })
                    container.addView(makeSettingToggle("Minecraft Font", st.hud.minecraftFont) { v ->
                        updateMod(id) { cur -> cur.copy(hud = cur.hud.copy(minecraftFont = v)) }
                    })
                }
            }

            RightPaneMode.CLIENT_SETTINGS -> {
                rightHeaderReset?.visibility = View.GONE
                rightHeaderTitle?.text = translations.get("menu.client_settings", "Client Settings")

                val s = bundle.settings
                container.addView(TextView(this).apply {
                    text = "Global client settings"
                    setTextColor(COL_MUTED)
                    textSize = 12.5f
                }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(10)
                })

                container.addView(makeSegmentedRow("Language", listOf("vi", "en", "es", "id", "pt", "ru"), s.language) { lang ->
                    translations.loadLanguage(lang)
                    saveBundle(bundle.copy(settings = bundle.settings.copy(language = lang)))
                    populateModGrid()
                    populateRightPane()
                })
                container.addView(makeSettingToggle("Click sounds in UI", s.uiClickSounds) { v ->
                    saveBundle(bundle.copy(settings = bundle.settings.copy(uiClickSounds = v)))
                })
                container.addView(makeSegmentedRow("Menu Layout", listOf("grid", "list"), s.menuLayout) { lay ->
                    saveBundle(bundle.copy(settings = bundle.settings.copy(menuLayout = lay)))
                    populateModGrid()
                    populateRightPane()
                })
                container.addView(makeSettingSlider("Atlas UI Scale", s.uiScale, 0.7f, 1.4f, "") { v ->
                    saveBundle(bundle.copy(settings = bundle.settings.copy(uiScale = v)))
                })
                container.addView(makeSettingSlider("Atlas menu button opacity", s.menuButtonOpacity, 0.25f, 1.0f, "") { v ->
                    saveBundle(bundle.copy(settings = bundle.settings.copy(menuButtonOpacity = v)))
                    menuButtonView?.alpha = v
                })
                container.addView(makeSettingToggle("Menu Blur", s.menuBlur) { v ->
                    saveBundle(bundle.copy(settings = bundle.settings.copy(menuBlur = v)))
                    openSplitMenuOverlay()
                })
                container.addView(makeSettingSlider("Menu Blur Intensity", s.menuBlurIntensity, 0.1f, 1.0f, "") { v ->
                    saveBundle(bundle.copy(settings = bundle.settings.copy(menuBlurIntensity = v)))
                })
                container.addView(makeSettingToggle("Disable Watermark", s.disableWatermark) { v ->
                    saveBundle(bundle.copy(settings = bundle.settings.copy(disableWatermark = v)))
                })
                container.addView(makeSettingToggle("Performance Mode", s.performanceMode) { v ->
                    saveBundle(bundle.copy(settings = bundle.settings.copy(performanceMode = v)))
                })

                val stopBtn = TextView(this).apply {
                    text = "Hide Atlas Overlay"
                    setTextColor(COL_RED)
                    textSize = 13f
                    gravity = Gravity.CENTER
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#22EF4444"))
                        cornerRadius = dp(10).toFloat()
                        setStroke(dp(1), COL_RED)
                    }
                    setOnClickListener { stopSelf() }
                }
                container.addView(stopBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(12)
                })
            }

            RightPaneMode.PROFILES -> {
                rightHeaderReset?.visibility = View.GONE
                rightHeaderTitle?.text = translations.get("menu.profiles", "Profiles")

                for (p in bundle.profiles) {
                    val active = p.name == bundle.activeProfile
                    val row = TextView(this).apply {
                        text = if (active) "✓  ${p.name} (Active)" else p.name
                        setTextColor(Color.WHITE)
                        textSize = 13f
                        setPadding(dp(12), dp(10), dp(12), dp(10))
                        background = GradientDrawable().apply {
                            setColor(if (active) COL_BLUE else COL_PILL_BG)
                            cornerRadius = dp(10).toFloat()
                        }
                        setOnClickListener {
                            playUiFeedback()
                            saveBundle(bundle.copy(activeProfile = p.name))
                            populateModGrid()
                            populateRightPane()
                        }
                    }
                    container.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = dp(8)
                    })
                }
            }

            RightPaneMode.SHADERS -> {
                rightHeaderReset?.visibility = View.GONE
                rightHeaderTitle?.text = translations.get("menu.shaders", "Shaders")

                container.addView(makeSettingToggle(
                    translations.get("menu.shaders_screen.load_from_packs", "Load material.bin shaders"),
                    bundle.settings.loadShaderPacks
                ) { v ->
                    saveBundle(bundle.copy(settings = bundle.settings.copy(loadShaderPacks = v)))
                })

                val applyPackBtn = TextView(this).apply {
                    text = "Export & Apply Visuals (.mcpack)"
                    setTextColor(Color.WHITE)
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    background = GradientDrawable().apply {
                        setColor(COL_BLUE)
                        cornerRadius = dp(10).toFloat()
                    }
                    setOnClickListener {
                        playUiFeedback()
                        closeAllMenus()
                        McpackGenerator.generateAndImport(this@AtlasOverlayService, activeProfile())
                    }
                }
                container.addView(applyPackBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(12)
                })
            }

            RightPaneMode.SKINS -> {
                rightHeaderReset?.visibility = View.GONE
                rightHeaderTitle?.text = translations.get("menu.skins", "Skins & Geometry")

                container.addView(makeSettingToggle(
                    translations.get("menu.skins_screen.load_custom_geometry", "Load 4D custom geometry"),
                    bundle.settings.loadCustomSkinGeometry
                ) { v ->
                    saveBundle(bundle.copy(settings = bundle.settings.copy(loadCustomSkinGeometry = v)))
                })
            }
        }
    }

    private fun makeSettingToggle(label: String, initial: Boolean, onChange: (Boolean) -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(10))
        }
        val toggle = createAtlasToggle(initial, onChange)
        val tv = TextView(this).apply {
            text = label
            setTextColor(COL_TEXT)
            textSize = 12.5f
            setPadding(dp(10), 0, 0, 0)
        }
        row.addView(toggle)
        row.addView(tv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        return row
    }

    private fun makeSettingSlider(
        label: String,
        initial: Float,
        min: Float,
        max: Float,
        suffix: String,
        isInt: Boolean = false,
        onChange: (Float) -> Unit
    ): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(10))
        }
        col.addView(TextView(this).apply {
            text = label
            setTextColor(COL_TEXT)
            textSize = 12.5f
        })
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val valBox = TextView(this).apply {
            text = if (isInt) "${initial.roundToInt()}$suffix" else "${"%.2f".format(initial)}$suffix"
            setTextColor(COL_TEXT)
            textSize = 12f
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(3), dp(8), dp(3))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FF181A1F"))
                cornerRadius = dp(6).toFloat()
                setStroke(dp(1), COL_BLUE)
            }
        }
        val steps = 100
        val seek = SeekBar(this).apply {
            this.max = steps
            progress = (((initial - min) / (max - min).coerceAtLeast(0.001f)) * steps).roundToInt().coerceIn(0, steps)
            progressTintList = ColorStateList.valueOf(COL_BLUE)
            thumbTintList = ColorStateList.valueOf(COL_BLUE)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = min + (max - min) * (p.toFloat() / steps)
                    valBox.text = if (isInt) "${v.roundToInt()}$suffix" else "${"%.2f".format(v)}$suffix"
                    if (fromUser) onChange(v)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) = Unit
            })
        }
        row.addView(seek, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(valBox, LinearLayout.LayoutParams(dp(58), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(6)
        })
        col.addView(row)
        return col
    }

    private fun makeSegmentedRow(
        label: String,
        options: List<String>,
        selected: String,
        onSelect: (String) -> Unit
    ): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(10))
        }
        col.addView(TextView(this).apply {
            text = label
            setTextColor(COL_TEXT)
            textSize = 12.5f
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(6)
        })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (opt in options) {
            val isSel = opt == selected
            val chip = TextView(this).apply {
                text = opt.replaceFirstChar { it.uppercase() }
                setTextColor(if (isSel) Color.WHITE else Color.parseColor("#FF111827"))
                textSize = 11.5f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(6), dp(10), dp(6))
                background = GradientDrawable().apply {
                    setColor(if (isSel) COL_BLUE else COL_LIGHT_BTN)
                    cornerRadius = dp(8).toFloat()
                }
                setOnClickListener {
                    playUiFeedback()
                    onSelect(opt)
                }
            }
            row.addView(chip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                rightMargin = dp(6)
            })
        }
        col.addView(row)
        return col
    }

    private fun makeColorPickerRow(label: String, selectedArgb: Long, onPick: (Long) -> Unit): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(10))
        }
        col.addView(TextView(this).apply {
            text = label
            setTextColor(COL_TEXT)
            textSize = 12.5f
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(6)
        })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (argb in PRESET_COLORS) {
            val isSel = argb == selectedArgb
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(argb.toInt())
                    setStroke(if (isSel) dp(2) else dp(1), if (isSel) COL_BLUE else Color.GRAY)
                }
                setOnClickListener {
                    playUiFeedback()
                    onPick(argb)
                }
            }
            row.addView(dot, LinearLayout.LayoutParams(dp(24), dp(24)).apply { rightMargin = dp(8) })
        }
        col.addView(row)
        return col
    }

    private fun makeKeybindRow(label: String, keyCode: Int, onChange: (Int) -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(10))
        }
        val tv = TextView(this).apply {
            text = "$label: ${if (keyCode == 0) "None" else "Key #$keyCode"}"
            setTextColor(COL_TEXT)
            textSize = 12.5f
        }
        val btn = TextView(this).apply {
            text = translations.get("menu.change_key", "Change Key")
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply {
                setColor(COL_BLUE)
                cornerRadius = dp(8).toFloat()
            }
            setOnClickListener {
                playUiFeedback()
                onChange(if (keyCode == 0) 31 else 0)
            }
        }
        row.addView(tv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(btn)
        return row
    }

    private fun makeTextInputRow(label: String, initial: String, onChange: (String) -> Unit): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(10))
        }
        col.addView(TextView(this).apply {
            text = label
            setTextColor(COL_TEXT)
            textSize = 12.5f
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(4)
        })
        val edit = EditText(this).apply {
            setText(initial)
            setTextColor(COL_TEXT)
            textSize = 12.5f
            isSingleLine = true
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FF2D3037"))
                cornerRadius = dp(8).toFloat()
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    onChange(s?.toString().orEmpty())
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        col.addView(edit, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(36)))
        return col
    }
}
