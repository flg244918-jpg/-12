package com.infinix.camhelper

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.text.TextUtils
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.core.app.NotificationCompat
import kotlin.math.abs

class OverlayService : Service() {

    companion object {
        const val ACTION_START = "com.infinix.camhelper.START"
        const val ACTION_STOP = "com.infinix.camhelper.STOP"
        private const val CHANNEL_ID = "infinix_cam_overlay_channel"
        private const val NOTIF_ID = 1001
        const val PREFS_NAME = "infinix_cam_prefs"
        const val KEY_CHECKED_PREFIX = "chk_"
        const val KEY_PANEL_ALPHA = "panel_alpha"
        const val KEY_GRID_ALPHA = "grid_alpha"
        const val KEY_GRID_TYPE = "grid_type"
        const val KEY_SHOW_LEVEL = "show_level"

        @Volatile
        var isRunning: Boolean = false
            private set
    }

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: SharedPreferences
    private lateinit var levelSensor: LevelSensorHelper

    private var gridView: GridOverlayView? = null
    private var bubbleView: View? = null
    private var panelView: View? = null

    private lateinit var bubbleParams: WindowManager.LayoutParams
    private lateinit var panelParams: WindowManager.LayoutParams
    private lateinit var gridParams: WindowManager.LayoutParams

    private var isPanelExpanded = false
    private var selectedTab = 0
    private var selectedPresetId = "day"
    private var selectedCategory = "الكل"

    private var shotTimer: CountDownTimer? = null
    private var activeTimerSeconds = 0
    private var progressTextRef: TextView? = null
    private var panelContainerRef: LinearLayout? = null
    private var contentContainerRef: LinearLayout? = null
    private var timerStatusTextRef: TextView? = null

    private var screenW = 1080
    private var screenH = 2400

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        readScreenSize()

        createNotificationChannel()
        startForegroundCompat()

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        levelSensor = LevelSensorHelper(this) { angle, isLevel, isFlat ->
            gridView?.updateLevel(angle, isLevel, isFlat)
        }

        setupGridOverlay()
        setupFloatingBubble()
        setupExpandedPanel()

        if (prefs.getBoolean(KEY_SHOW_LEVEL, true)) {
            levelSensor.start()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        shotTimer?.cancel()
        if (::levelSensor.isInitialized) {
            levelSensor.stop()
        }
        safeRemove(bubbleView)
        safeRemove(panelView)
        safeRemove(gridView)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun readScreenSize() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            screenW = bounds.width()
            screenH = bounds.height()
        } else {
            @Suppress("DEPRECATION")
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(dm)
            screenW = dm.widthPixels
            screenH = dm.heightPixels
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "مساعد التصوير العائم",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "يعرض أداة التحكم فوق تطبيق الكاميرا"
            setShowBadge(false)
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    private fun startForegroundCompat() {
        val openIntent = Intent(this, MainActivity::class.java)
        val openPi = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, OverlayService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_camera)
            .setContentTitle("مساعد كاميرا انفنكس شغّال")
            .setContentText("الخطوط والفقاعة العائمة جاهزة فوق الكاميرا")
            .setContentIntent(openPi)
            .setOngoing(true)
            .addAction(0, "إيقاف وإخفاء", stopPi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun overlayWindowType(): Int = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY

    @SuppressLint("RtlHardcoded")
    private fun setupGridOverlay() {
        val savedGridName = prefs.getString(KEY_GRID_TYPE, GridType.THIRDS.name) ?: GridType.THIRDS.name
        val savedGrid = GridType.entries.find { it.name == savedGridName } ?: GridType.THIRDS
        val savedAlpha = prefs.getFloat(KEY_GRID_ALPHA, 0.72f)
        val showLevel = prefs.getBoolean(KEY_SHOW_LEVEL, true)

        gridView = GridOverlayView(this).apply {
            gridType = savedGrid
            gridAlpha = savedAlpha
            this.showLevel = showLevel
        }

        gridParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        windowManager.addView(gridView, gridParams)
    }

    @SuppressLint("ClickableViewAccessibility", "RtlHardcoded")
    private fun setupFloatingBubble() {
        val size = dp(52)
        val bubble = FrameLayout(this).apply {
            background = roundRect(
                fillColor = Color.argb(232, 17, 24, 39),
                strokeColor = Color.parseColor("#F59E0B"),
                strokePx = dp(2),
                radiusPx = size / 2f
            )
            elevation = dp(8).toFloat()
        }

        val label = TextView(this).apply {
            text = "كاميرا"
            setTextColor(Color.parseColor("#F59E0B"))
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        bubble.addView(label)

        bubbleParams = WindowManager.LayoutParams(
            size,
            size,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = screenW - size - dp(12)
            y = dp(180)
        }

        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var dragging = false

        bubble.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = bubbleParams.x
                    initialY = bubbleParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        dragging = true
                    }
                    if (dragging) {
                        bubbleParams.x = (initialX + dx).coerceIn(0, screenW - size)
                        bubbleParams.y = (initialY + dy).coerceIn(dp(24), screenH - size - dp(40))
                        if (bubble.isAttachedToWindow) {
                            windowManager.updateViewLayout(bubble, bubbleParams)
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragging) {
                        togglePanel()
                    } else {
                        bubbleParams.x = if (bubbleParams.x + size / 2 < screenW / 2) {
                            dp(8)
                        } else {
                            screenW - size - dp(8)
                        }
                        if (bubble.isAttachedToWindow) {
                            windowManager.updateViewLayout(bubble, bubbleParams)
                        }
                    }
                    true
                }
                else -> false
            }
        }

        bubbleView = bubble
        windowManager.addView(bubble, bubbleParams)
    }

    @SuppressLint("RtlHardcoded")
    private fun setupExpandedPanel() {
        val panelW = (screenW * 0.90f).toInt().coerceAtMost(dp(380))
        val panelMaxH = (screenH * 0.56f).toInt()

        val rootCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            val alphaFloat = prefs.getFloat(KEY_PANEL_ALPHA, 0.88f)
            background = roundRect(
                fillColor = colorWithAlpha("#0D1117", alphaFloat),
                strokeColor = Color.parseColor("#374151"),
                strokePx = dp(1),
                radiusPx = dp(18).toFloat()
            )
            visibility = View.GONE
        }
        panelContainerRef = rootCard

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val title = TextView(this).apply {
            text = "دليل كاميرا انفنكس"
            setTextColor(Color.parseColor("#F59E0B"))
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        header.addView(title)

        header.addView(makeSmallChip("تصغير", "#1F2937", "#F0F6FC") {
            togglePanel()
        })

        header.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(6), dp(1))
        })

        header.addView(makeSmallChip("إغلاق", "#7F1D1D", "#FECACA") {
            stopSelf()
        })
        rootCard.addView(header)

        val tabsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, dp(6))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        rootCard.addView(tabsRow)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (panelMaxH - dp(100)).coerceAtLeast(dp(190))
            )
        }
        val contentCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }
        scroll.addView(contentCol)
        rootCard.addView(scroll)
        contentContainerRef = contentCol

        val tabTitles = listOf("الأوضاع السريعة", "الخطوات (22)", "الشبكة والمؤقت")
        fun renderTabs() {
            tabsRow.removeAllViews()
            tabTitles.forEachIndexed { idx, label ->
                val isSelected = idx == selectedTab
                val tv = TextView(this).apply {
                    text = label
                    gravity = Gravity.CENTER
                    textSize = 11.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    setTextColor(if (isSelected) Color.parseColor("#0D1117") else Color.parseColor("#E5E7EB"))
                    setPadding(dp(4), dp(7), dp(4), dp(7))
                    background = roundRect(
                        fillColor = Color.parseColor(if (isSelected) "#F59E0B" else "#1F2937"),
                        strokeColor = Color.TRANSPARENT,
                        strokePx = 0,
                        radiusPx = dp(10).toFloat()
                    )
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (idx > 0) marginStart = dp(5)
                    }
                    setOnClickListener {
                        selectedTab = idx
                        renderTabs()
                        renderTabContent()
                    }
                }
                tabsRow.addView(tv)
            }
        }
        renderTabs()
        renderTabContent()

        panelParams = WindowManager.LayoutParams(
            panelW,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = (screenW - panelW) / 2
            y = dp(76)
        }

        panelView = rootCard
        windowManager.addView(rootCard, panelParams)
    }

    private fun renderTabContent() {
        val container = contentContainerRef ?: return
        container.removeAllViews()

        when (selectedTab) {
            0 -> renderPresetsTab(container)
            1 -> renderChecklistTab(container)
            2 -> renderGridAndTimerTab(container)
        }
    }

    private fun renderPresetsTab(container: LinearLayout) {
        container.removeAllViews()

        val hs = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, 0, 0, dp(8))
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        CameraGuideData.presets.forEach { preset ->
            val active = preset.id == selectedPresetId
            val chip = TextView(this).apply {
                text = preset.title
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(if (active) Color.parseColor("#0D1117") else Color.WHITE)
                setPadding(dp(12), dp(6), dp(12), dp(6))
                background = roundRect(
                    fillColor = Color.parseColor(if (active) "#10B981" else "#1F2937"),
                    strokeColor = Color.TRANSPARENT,
                    strokePx = 0,
                    radiusPx = dp(16).toFloat()
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(6) }
                setOnClickListener {
                    selectedPresetId = preset.id
                    renderPresetsTab(container)
                }
            }
            row.addView(chip)
        }
        hs.addView(row)
        container.addView(hs)

        val current = CameraGuideData.presets.first { it.id == selectedPresetId }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = roundRect(
                fillColor = Color.argb(180, 22, 27, 34),
                strokeColor = Color.parseColor("#30363D"),
                strokePx = dp(1),
                radiusPx = dp(12).toFloat()
            )
        }

        card.addView(TextView(this).apply {
            text = "${current.title}  •  ${current.badge}"
            setTextColor(Color.parseColor("#F59E0B"))
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })

        card.addView(TextView(this).apply {
            text = "الوضع: ${current.cameraMode}"
            setTextColor(Color.WHITE)
            textSize = 12.5f
            setPadding(0, dp(6), 0, dp(4))
        })

        card.addView(TextView(this).apply {
            text = current.proSettings
            setTextColor(Color.parseColor("#34D399"))
            textSize = 11.5f
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = roundRect(
                fillColor = Color.argb(190, 6, 78, 59),
                strokeColor = Color.TRANSPARENT,
                strokePx = 0,
                radiusPx = dp(8).toFloat()
            )
        })

        current.tips.forEach { tip ->
            card.addView(TextView(this).apply {
                text = "• $tip"
                setTextColor(Color.parseColor("#D1D5DB"))
                textSize = 12f
                setPadding(0, dp(6), 0, 0)
            })
        }

        val applyGridBtn = Button(this).apply {
            text = "تطبيق شبكة (${current.recommendedGrid.labelAr}) لهذا الوضع"
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.parseColor("#0D1117"))
            background = roundRect(
                fillColor = Color.parseColor("#F59E0B"),
                strokeColor = Color.TRANSPARENT,
                strokePx = 0,
                radiusPx = dp(10).toFloat()
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(38)
            ).apply { topMargin = dp(10) }
            setOnClickListener {
                setGridType(current.recommendedGrid)
                vibrateLight(35)
                text = "تم تطبيق شبكة ${current.recommendedGrid.labelAr} ✓"
            }
        }
        card.addView(applyGridBtn)
        container.addView(card)

        val timerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(2))
        }
        timerRow.addView(TextView(this).apply {
            text = "مؤقت سريع:"
            setTextColor(Color.parseColor("#9CA3AF"))
            textSize = 11.5f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(6) }
        })

        listOf(3 to "3ث صورة", 5 to "5ث لقطة", 7 to "7ث فيديو").forEach { (sec, txt) ->
            val btn = makeSmallChip(txt, "#1E293B", "#F8FAFC") {
                startShotTimer(sec)
                togglePanel()
            }
            btn.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(6) }
            timerRow.addView(btn)
        }
        container.addView(timerRow)
    }

    private fun renderChecklistTab(container: LinearLayout) {
        container.removeAllViews()

        val total = CameraGuideData.checklistItems.size
        val doneCount = CameraGuideData.checklistItems.count { isItemChecked(it.id) }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(6))
        }

        val progTv = TextView(this).apply {
            text = "المكتمل: $doneCount / $total"
            setTextColor(Color.parseColor("#10B981"))
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        progressTextRef = progTv
        topBar.addView(progTv)

        topBar.addView(makeSmallChip("تصفير القائمة", "#374151", "#F3F4F6") {
            val ed = prefs.edit()
            CameraGuideData.checklistItems.forEach { ed.putBoolean(KEY_CHECKED_PREFIX + it.id, false) }
            ed.apply()
            renderChecklistTab(container)
        })
        container.addView(topBar)

        val hs = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, 0, 0, dp(8))
        }
        val catRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        CameraGuideData.categories.forEach { cat ->
            val selected = cat == selectedCategory
            val chip = TextView(this).apply {
                text = cat
                textSize = 11f
                setTextColor(if (selected) Color.parseColor("#0D1117") else Color.parseColor("#E5E7EB"))
                setPadding(dp(10), dp(5), dp(10), dp(5))
                background = roundRect(
                    fillColor = Color.parseColor(if (selected) "#F59E0B" else "#1F2937"),
                    strokeColor = Color.TRANSPARENT,
                    strokePx = 0,
                    radiusPx = dp(14).toFloat()
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(5) }
                setOnClickListener {
                    selectedCategory = cat
                    renderChecklistTab(container)
                }
            }
            catRow.addView(chip)
        }
        hs.addView(catRow)
        container.addView(hs)

        val filtered = if (selectedCategory == "الكل") {
            CameraGuideData.checklistItems
        } else {
            CameraGuideData.checklistItems.filter { it.category == selectedCategory }
        }

        var lastCat = ""
        filtered.forEach { item ->
            if (selectedCategory == "الكل" && item.category != lastCat) {
                lastCat = item.category
                container.addView(TextView(this).apply {
                    text = lastCat
                    setTextColor(Color.parseColor("#F59E0B"))
                    textSize = 11.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    setPadding(0, dp(8), 0, dp(3))
                })
            }

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.TOP
                setPadding(dp(8), dp(6), dp(8), dp(6))
                background = roundRect(
                    fillColor = Color.argb(165, 22, 27, 34),
                    strokeColor = Color.TRANSPARENT,
                    strokePx = 0,
                    radiusPx = dp(10).toFloat()
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(4) }
            }

            val cb = CheckBox(this).apply {
                isChecked = isItemChecked(item.id)
                buttonTintList = ColorStateList.valueOf(Color.parseColor("#10B981"))
            }

            val textCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val labelTv = TextView(this).apply {
                text = item.label
                textSize = 12f
                setTextColor(if (cb.isChecked) Color.parseColor("#9CA3AF") else Color.WHITE)
            }
            textCol.addView(labelTv)

            if (!item.hint.isNullOrBlank()) {
                textCol.addView(TextView(this).apply {
                    text = item.hint
                    textSize = 10.5f
                    setTextColor(Color.parseColor("#9CA3AF"))
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                })
            }

            cb.setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(KEY_CHECKED_PREFIX + item.id, checked).apply()
                labelTv.setTextColor(if (checked) Color.parseColor("#9CA3AF") else Color.WHITE)
                val nowDone = CameraGuideData.checklistItems.count { isItemChecked(it.id) }
                progressTextRef?.text = "المكتمل: $nowDone / $total"
            }

            row.setOnClickListener { cb.isChecked = !cb.isChecked }
            row.addView(cb)
            row.addView(textCol)
            container.addView(row)
        }
    }

    private fun renderGridAndTimerTab(container: LinearLayout) {
        container.removeAllViews()

        val currentGrid = gridView?.gridType ?: GridType.THIRDS

        container.addView(TextView(this).apply {
            text = "اختر شبكة التأطير (اللمس يمر مباشرة للكاميرا)"
            setTextColor(Color.parseColor("#F59E0B"))
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(0, 0, 0, dp(6))
        })

        val gridRow1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val gridRow2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(6), 0, dp(10))
        }

        GridType.entries.forEachIndexed { idx, type ->
            val selected = type == currentGrid
            val tv = TextView(this).apply {
                text = type.labelAr
                gravity = Gravity.CENTER
                textSize = 11.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(if (selected) Color.parseColor("#0D1117") else Color.WHITE)
                setPadding(dp(6), dp(8), dp(6), dp(8))
                background = roundRect(
                    fillColor = Color.parseColor(if (selected) "#10B981" else "#1F2937"),
                    strokeColor = Color.TRANSPARENT,
                    strokePx = 0,
                    radiusPx = dp(10).toFloat()
                )
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(5)
                }
                setOnClickListener {
                    setGridType(type)
                    renderGridAndTimerTab(container)
                }
            }
            if (idx < 3) gridRow1.addView(tv) else gridRow2.addView(tv)
        }
        container.addView(gridRow1)
        container.addView(gridRow2)

        val levelRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = roundRect(
                fillColor = Color.argb(175, 22, 27, 34),
                strokeColor = Color.TRANSPARENT,
                strokePx = 0,
                radiusPx = dp(10).toFloat()
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        levelRow.addView(TextView(this).apply {
            text = "ميزان الأفق المباشر (أخضر عند الاستقامة)"
            setTextColor(Color.WHITE)
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        levelRow.addView(Switch(this).apply {
            isChecked = prefs.getBoolean(KEY_SHOW_LEVEL, true)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(KEY_SHOW_LEVEL, checked).apply()
                gridView?.showLevel = checked
                if (checked) levelSensor.start() else levelSensor.stop()
            }
        })
        container.addView(levelRow)

        container.addView(makeSeekBarRow(
            title = "وضوح خطوط التأطير",
            initialPct = (prefs.getFloat(KEY_GRID_ALPHA, 0.72f) * 100).toInt().coerceIn(20, 100),
            onChange = { pct ->
                val f = pct / 100f
                gridView?.gridAlpha = f
                prefs.edit().putFloat(KEY_GRID_ALPHA, f).apply()
            }
        ))

        container.addView(makeSeekBarRow(
            title = "شفافية النافذة العائمة",
            initialPct = (prefs.getFloat(KEY_PANEL_ALPHA, 0.88f) * 100).toInt().coerceIn(45, 98),
            minPct = 45,
            onChange = { pct ->
                val f = pct / 100f
                prefs.edit().putFloat(KEY_PANEL_ALPHA, f).apply()
                panelContainerRef?.background = roundRect(
                    fillColor = colorWithAlpha("#0D1117", f),
                    strokeColor = Color.parseColor("#374151"),
                    strokePx = dp(1),
                    radiusPx = dp(18).toFloat()
                )
            }
        ))

        container.addView(TextView(this).apply {
            text = "مؤقت اللقطة مع هزة خفيفة"
            setTextColor(Color.parseColor("#F59E0B"))
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(0, dp(8), 0, dp(6))
        })

        val tRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(3 to "3 ثواني", 5 to "5 ثواني", 7 to "7 ثواني").forEach { (sec, label) ->
            val btn = makeSmallChip(label, "#1E293B", "#F8FAFC") {
                startShotTimer(sec)
                togglePanel()
            }
            btn.layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply { marginEnd = dp(6) }
            tRow.addView(btn)
        }
        val stopTimerBtn = makeSmallChip("إيقاف", "#7F1D1D", "#FECACA") {
            stopShotTimer()
        }
        stopTimerBtn.layoutParams = LinearLayout.LayoutParams(0, dp(36), 0.9f)
        tRow.addView(stopTimerBtn)
        container.addView(tRow)

        val tStatus = TextView(this).apply {
            text = if (activeTimerSeconds > 0) "المؤقت شغّال: $activeTimerSeconds ث" else "اضغط أي مدة ويغلق الدليل تلقائياً حتى تبدأ التصوير."
            setTextColor(Color.parseColor("#9CA3AF"))
            textSize = 11f
            setPadding(0, dp(6), 0, dp(2))
        }
        timerStatusTextRef = tStatus
        container.addView(tStatus)
    }

    private fun makeSeekBarRow(
        title: String,
        initialPct: Int,
        minPct: Int = 20,
        onChange: (Int) -> Unit
    ): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        val tv = TextView(this).apply {
            text = "$title: $initialPct%"
            setTextColor(Color.parseColor("#E5E7EB"))
            textSize = 11.5f
        }
        val sb = SeekBar(this).apply {
            max = 100 - minPct
            progress = (initialPct - minPct).coerceIn(0, max)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val value = minPct + progress
                    tv.text = "$title: $value%"
                    onChange(value)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        box.addView(tv)
        box.addView(sb)
        return box
    }

    private fun togglePanel() {
        isPanelExpanded = !isPanelExpanded
        panelView?.visibility = if (isPanelExpanded) View.VISIBLE else View.GONE
        bubbleView?.visibility = if (isPanelExpanded) View.GONE else View.VISIBLE
        if (isPanelExpanded) {
            renderTabContent()
        }
    }

    private fun setGridType(type: GridType) {
        gridView?.gridType = type
        prefs.edit().putString(KEY_GRID_TYPE, type.name).apply()
    }

    private fun isItemChecked(id: String): Boolean =
        prefs.getBoolean(KEY_CHECKED_PREFIX + id, false)

    private fun startShotTimer(seconds: Int) {
        shotTimer?.cancel()
        activeTimerSeconds = seconds
        vibrateLight(45)
        val totalMs = seconds * 1000L

        shotTimer = object : CountDownTimer(totalMs, 100L) {
            override fun onTick(millisUntilFinished: Long) {
                val elapsed = totalMs - millisUntilFinished
                val prog = elapsed.toFloat() / totalMs.toFloat()
                val remSec = ((millisUntilFinished + 999L) / 1000L).toInt()
                gridView?.updateTimer(prog, "متبقي ${remSec}ث")
                timerStatusTextRef?.text = "جاري العد: متبقي ${remSec} ث..."
            }

            override fun onFinish() {
                activeTimerSeconds = 0
                vibrateDouble()
                gridView?.updateTimer(1f, "اكتملت اللقطة ✓")
                timerStatusTextRef?.text = "انتهى المؤقت ✓"
                gridView?.postDelayed({
                    if (activeTimerSeconds == 0) {
                        gridView?.updateTimer(0f, "")
                    }
                }, 1400L)
            }
        }.start()
    }

    private fun stopShotTimer() {
        shotTimer?.cancel()
        activeTimerSeconds = 0
        gridView?.updateTimer(0f, "")
        timerStatusTextRef?.text = "تم إيقاف المؤقت."
    }

    private fun getVibratorCompat(): Vibrator {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    private fun vibrateLight(ms: Long) {
        val vib = getVibratorCompat()
        if (vib.hasVibrator()) {
            vib.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun vibrateDouble() {
        val vib = getVibratorCompat()
        if (vib.hasVibrator()) {
            vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 80, 90, 120), -1))
        }
    }

    private fun makeSmallChip(text: String, bgHex: String, fgHex: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            this.text = text
            gravity = Gravity.CENTER
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(Color.parseColor(fgHex))
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = roundRect(
                fillColor = Color.parseColor(bgHex),
                strokeColor = Color.TRANSPARENT,
                strokePx = 0,
                radiusPx = dp(8).toFloat()
            )
            setOnClickListener { onClick() }
        }
    }

    private fun roundRect(fillColor: Int, strokeColor: Int, strokePx: Int, radiusPx: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(fillColor)
            if (strokePx > 0) setStroke(strokePx, strokeColor)
        }
    }

    private fun colorWithAlpha(hex: String, alphaFloat: Float): Int {
        val base = Color.parseColor(hex)
        val a = (alphaFloat.coerceIn(0.2f, 1f) * 255).toInt()
        return Color.argb(a, Color.red(base), Color.green(base), Color.blue(base))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun safeRemove(view: View?) {
        if (view != null && view.isAttachedToWindow) {
            runCatching { windowManager.removeView(view) }
        }
    }
}
