package com.screenguard.app

import android.app.Activity
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Calendar

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var screenGauge: ScreenTimeGauge
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = object : Runnable {
        override fun run() {
            if (::screenGauge.isInitialized) screenGauge.setScreenTime(getTodayScreenTime())
            handler.postDelayed(this, 30_000L)
        }
    }

    private val bg = Color.rgb(9, 14, 29)
    private val white = Color.WHITE
    private val muted = Color.rgb(169, 184, 207)
    private val cyan = Color.rgb(75, 222, 239)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        buildDashboard()
    }

    override fun onResume() {
        super.onResume()
        if (::screenGauge.isInitialized) screenGauge.setScreenTime(getTodayScreenTime())
        if (::status.isInitialized) updateStatus()
        handler.removeCallbacks(refresh)
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }

    private fun buildDashboard() {
        val scroll = ScrollView(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.rgb(13, 22, 44), bg, Color.rgb(12, 17, 34))
            )
            clipToPadding = false
            isFillViewport = true
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(32))
        }
        scroll.addView(root)

        // Brand header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brandIcon = TextView(this).apply {
            text = "🛡️"
            textSize = 27f
            gravity = Gravity.CENTER
            background = gradient(intArrayOf(Color.rgb(50, 214, 231), Color.rgb(83, 112, 255)), 19)
            elevation = dp(9).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(58), dp(58))
        }
        val brandText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        brandText.addView(label("ScreenGuard", 23f, white, true))
        brandText.addView(label("DIGITAL WELLNESS", 10f, cyan, true).apply {
            letterSpacing = .18f
            setPadding(0, dp(4), 0, 0)
        })
        val version = TextView(this).apply {
            text = "LIVE"
            textSize = 10f
            letterSpacing = .12f
            setTextColor(Color.rgb(129, 255, 204))
            gravity = Gravity.CENTER
            background = gradient(intArrayOf(Color.rgb(28, 76, 77), Color.rgb(23, 53, 69)), 30)
            setPadding(dp(13), dp(8), dp(13), dp(8))
        }
        header.addView(brandIcon)
        header.addView(brandText)
        header.addView(version)
        root.addView(header)

        root.addView(label("Hey there! 👋", 25f, white, true).apply {
            setPadding(0, dp(28), 0, dp(4))
        })
        root.addView(label("Let's make your screen time healthier.", 14f, muted, false).apply {
            setPadding(0, 0, 0, dp(18))
        })

        // Main 3D screen-time card
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(20), dp(20), dp(19))
            background = gradient(
                intArrayOf(Color.rgb(44, 83, 151), Color.rgb(72, 61, 153), Color.rgb(91, 48, 135)),
                30,
                Color.argb(90, 148, 185, 255)
            )
            elevation = dp(13).toFloat()
        }
        val heroTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val heroTitle = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        heroTitle.addView(label("TODAY'S SCREEN TIME", 12f, Color.rgb(220, 231, 255), true).apply {
            letterSpacing = .12f
        })
        heroTitle.addView(label("Your daily snapshot", 12f, Color.rgb(190, 205, 244), false).apply {
            setPadding(0, dp(5), 0, 0)
        })
        heroTop.addView(heroTitle)
        heroTop.addView(TextView(this).apply {
            text = "✨"
            textSize = 25f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(48, 255, 255, 255))
            }
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        })
        hero.addView(heroTop)

        screenGauge = ScreenTimeGauge(this).apply {
            setScreenTime(getTodayScreenTime())
            layoutParams = LinearLayout.LayoutParams(dp(218), dp(218)).apply {
                gravity = Gravity.CENTER
                topMargin = dp(8)
                bottomMargin = dp(5)
            }
        }
        hero.addView(screenGauge)

        status = TextView(this).apply {
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = .06f
            gravity = Gravity.CENTER
            setPadding(dp(15), dp(10), dp(15), dp(10))
            background = rounded(Color.argb(48, 255, 205, 117), 30)
        }
        hero.addView(status)
        root.addView(hero)

        root.addView(label("Your controls 🎮", 19f, white, true).apply {
            setPadding(0, dp(27), 0, dp(5))
        })
        root.addView(label("Everything you need, just one tap away.", 12f, muted, false).apply {
            setPadding(0, 0, 0, dp(13))
        })

        root.addView(actionTile(
            "🔐", "Grant Usage Access", "Allow ScreenGuard to read your screen-time stats",
            intArrayOf(Color.rgb(18, 112, 143), Color.rgb(32, 77, 143)), true
        ) {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        })

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(12), 0, 0)
        }
        actionRow.addView(actionTile(
            "🚀", "Start", "Start monitoring",
            intArrayOf(Color.rgb(14, 145, 115), Color.rgb(26, 103, 116)), false
        ) {
            if (!hasUsageAccess()) {
                status.text = "⚠  PLEASE GRANT USAGE ACCESS FIRST"
                status.background = rounded(Color.argb(65, 255, 190, 90), 30)
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            } else {
                if (android.os.Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
                }
                startForegroundService(Intent(this, MonitorService::class.java))
                NightReminderReceiver.schedule(this)
                updateStatus()
            }
        }, LinearLayout.LayoutParams(0, dp(135), 1f))
        actionRow.addView(View(this), LinearLayout.LayoutParams(dp(12), 1))
        actionRow.addView(actionTile(
            "⏹️", "Stop", "Pause monitoring",
            intArrayOf(Color.rgb(165, 62, 88), Color.rgb(111, 53, 111)), false
        ) {
            stopService(Intent(this, MonitorService::class.java))
            updateStatus()
        }, LinearLayout.LayoutParams(0, dp(135), 1f))
        root.addView(actionRow)

        root.addView(label("Little healthy habits 🌈", 19f, white, true).apply {
            setPadding(0, dp(28), 0, dp(13))
        })
        root.addView(infoCard("⏱️", "Take a tiny break", "A gentle reminder after 30 minutes of continuous screen-on time.", intArrayOf(Color.rgb(37, 70, 116), Color.rgb(36, 56, 91))))
        root.addView(infoCard("🌙", "Wind down at night", "Your daily reminder is set for 9:30 PM. Give your eyes a rest.", intArrayOf(Color.rgb(77, 56, 113), Color.rgb(47, 48, 91))))

        val privacyPolicy = TextView(this).apply {
            text = "🔒  PRIVACY POLICY"
            textSize = 12f
            letterSpacing = .08f
            gravity = Gravity.CENTER
            setTextColor(cyan)
            setPadding(dp(16), dp(15), dp(16), dp(15))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                val policyUrl = "https://aswini101014.github.io/ScreenGuard-Android/privacy-policy.html"
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(policyUrl)))
            }
        }
        root.addView(privacyPolicy)

        val footer = TextView(this).apply {
            text = "YOUR WELLBEING. YOUR CONTROL. 💙"
            textSize = 10f
            letterSpacing = .13f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(129, 150, 184))
            setPadding(0, dp(25), 0, dp(4))
        }
        root.addView(footer)
        setContentView(scroll)
        updateStatus()
    }

    private fun actionTile(
        icon: String,
        title: String,
        subtitle: String,
        colors: IntArray,
        wide: Boolean,
        params: LinearLayout.LayoutParams = LinearLayout.LayoutParams(-1, dp(82)),
        action: () -> Unit
    ): View {
        val tile = LinearLayout(this).apply {
            orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            gravity = if (wide) Gravity.CENTER_VERTICAL else Gravity.CENTER
            setPadding(dp(15), dp(13), dp(15), dp(13))
            background = gradient(colors, 22, Color.argb(70, 255, 255, 255))
            elevation = dp(8).toFloat()
            isClickable = true
            isFocusable = true
            layoutParams = params.apply { if (wide) bottomMargin = dp(2) }
            setOnClickListener { action() }
        }
        val iconView = TextView(this).apply {
            text = icon
            textSize = if (wide) 25f else 26f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(55, 255, 255, 255))
            }
            layoutParams = if (wide) LinearLayout.LayoutParams(dp(48), dp(48)) else LinearLayout.LayoutParams(dp(48), dp(43)).apply {
                bottomMargin = dp(7)
            }
        }
        tile.addView(iconView)
        val textBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (wide) Gravity.CENTER_VERTICAL else Gravity.CENTER
            if (wide) setPadding(dp(13), 0, 0, 0)
        }
        textBox.addView(label(title, if (wide) 15f else 14f, white, true).apply {
            gravity = if (wide) Gravity.START else Gravity.CENTER
        })
        textBox.addView(label(subtitle, if (wide) 11f else 10f, Color.rgb(218, 226, 245), false).apply {
            gravity = if (wide) Gravity.START else Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
        })
        tile.addView(textBox)
        return tile
    }

    private fun infoCard(icon: String, title: String, detail: String, colors: IntArray): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = gradient(colors, 20, Color.argb(40, 255, 255, 255))
            setPadding(dp(14), dp(15), dp(14), dp(15))
            elevation = dp(5).toFloat()
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(11) }
        }
        row.addView(TextView(this).apply {
            text = icon
            textSize = 25f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(55, 255, 255, 255))
            }
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        })
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
        }
        texts.addView(label(title, 14f, white, true))
        texts.addView(label(detail, 11f, Color.rgb(198, 210, 232), false).apply {
            setPadding(0, dp(5), 0, 0)
        })
        row.addView(texts)
        return row
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
    }

    private fun gradient(colors: IntArray, radius: Int, stroke: Int? = null) = GradientDrawable(
        GradientDrawable.Orientation.TL_BR, colors
    ).apply {
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun hasUsageAccess(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        return appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
    }

    private fun getTodayScreenTime(): Long {
        if (!hasUsageAccess()) return 0L
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val manager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        return manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, calendar.timeInMillis, System.currentTimeMillis())
            ?.sumOf { it.totalTimeInForeground } ?: 0L
    }

    private fun formatDuration(ms: Long): String {
        val total = ms / 60_000L
        return String.format("%dh %02dm", total / 60, total % 60)
    }

    private fun updateStatus() {
        if (!::status.isInitialized) return
        val active = try {
            val manager = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            @Suppress("DEPRECATION")
            manager.getRunningServices(Int.MAX_VALUE).any { it.service.className == MonitorService::class.java.name }
        } catch (_: Exception) { false }
        status.text = if (active) "●  MONITORING IS ON — GREAT JOB!" else "●  MONITORING IS PAUSED"
        status.setTextColor(if (active) Color.rgb(155, 255, 211) else Color.rgb(255, 221, 160))
        status.background = rounded(
            if (active) Color.argb(58, 91, 255, 185) else Color.argb(58, 255, 202, 111), 30
        )
    }

    private inner class ScreenTimeGauge(context: Context) : View(context) {
        private var screenTimeMs = 0L
        private val goalMs = 8L * 60L * 60L * 1000L
        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = dp(12).toFloat()
            color = Color.argb(65, 224, 232, 255)
        }
        private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = dp(12).toFloat()
            shader = android.graphics.LinearGradient(
                0f, 0f, dp(210).toFloat(), dp(210).toFloat(),
                intArrayOf(Color.rgb(104, 255, 226), Color.rgb(94, 202, 255), Color.rgb(255, 220, 133)),
                null, android.graphics.Shader.TileMode.CLAMP
            )
        }
        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 151, 211, 255)
            setShadowLayer(dp(17).toFloat(), 0f, dp(5).toFloat(), Color.rgb(91, 196, 255))
        }
        private val discPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val mainTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(205, 220, 255)
            textAlign = Paint.Align.CENTER
            letterSpacing = .08f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        init {
            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        }

        fun setScreenTime(value: Long) {
            screenTimeMs = value.coerceAtLeast(0L)
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val radius = minOf(width, height) * .385f
            val bounds = RectF(cx - radius, cy - radius, cx + radius, cy + radius)

            canvas.drawCircle(cx, cy, radius * 1.02f, glowPaint)
            discPaint.shader = android.graphics.RadialGradient(
                cx - radius * .25f, cy - radius * .35f, radius * 1.8f,
                intArrayOf(Color.rgb(73, 104, 177), Color.rgb(39, 57, 113), Color.rgb(31, 43, 88)),
                null, android.graphics.Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, radius * .82f, discPaint)
            discPaint.shader = null

            canvas.drawArc(bounds, -90f, 360f, false, trackPaint)
            val sweep = ((screenTimeMs.toFloat() / goalMs.toFloat()).coerceIn(0f, 1f) * 360f).coerceAtLeast(5f)
            canvas.drawArc(bounds, -90f, sweep, false, progressPaint)

            mainTextPaint.textSize = dp(27).toFloat()
            canvas.drawText(formatDuration(screenTimeMs), cx, cy + dp(2), mainTextPaint)
            subTextPaint.textSize = dp(10).toFloat()
            canvas.drawText("TODAY SO FAR", cx, cy + dp(25), subTextPaint)
        }
    }
}
