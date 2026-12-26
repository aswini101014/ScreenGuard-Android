package com.screenguard.app

import android.app.Activity
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Calendar

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var usageValue: TextView
    private lateinit var startButton: Button
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = object : Runnable {
        override fun run() {
            usageValue.text = formatDuration(getTodayScreenTime())
            handler.postDelayed(this, 30_000L)
        }
    }

    private val bg = Color.rgb(10, 16, 30)
    private val panel = Color.rgb(20, 30, 49)
    private val cyan = Color.rgb(52, 211, 235)
    private val muted = Color.rgb(157, 174, 198)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        buildDashboard()
    }

    override fun onResume() {
        super.onResume()
        if (::usageValue.isInitialized) {
            usageValue.text = formatDuration(getTodayScreenTime())
            updateStatus()
        }
        handler.removeCallbacks(refresh)
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }

    private fun buildDashboard() {
        val scroll = ScrollView(this).apply { setBackgroundColor(bg); clipToPadding = false }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(22), dp(22), dp(30))
        }
        scroll.addView(root)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        brand.addView(label("SCREENGUARD", 23f, white, true))
        brand.addView(label("DIGITAL WELLNESS", 11f, muted, true).apply { letterSpacing = .14f; setPadding(0, dp(4), 0, 0) })
        val mark = TextView(this).apply {
            text = "◈"; textSize = 27f; gravity = Gravity.CENTER; setTextColor(cyan)
            background = rounded(panel, 18); layoutParams = LinearLayout.LayoutParams(dp(54), dp(54))
        }
        header.addView(brand); header.addView(mark); root.addView(header)

        val welcome = label("Your screen-time companion", 15f, muted, false)
        welcome.setPadding(0, dp(24), 0, dp(16)); root.addView(welcome)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(20), dp(25), dp(20), dp(24))
            background = rounded(panel, 26)
        }
        hero.addView(label("TODAY'S SCREEN TIME", 12f, muted, true))
        usageValue = label(formatDuration(getTodayScreenTime()), 43f, white, true).apply {
            setPadding(0, dp(12), 0, dp(8))
        }
        hero.addView(usageValue)
        hero.addView(label("Total phone screen-on usage today", 13f, muted, false))
        val divider = View(this).apply { setBackgroundColor(Color.rgb(43, 59, 83)); layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(22); bottomMargin = dp(17) } }
        hero.addView(divider)
        status = label("●  MONITORING NOT STARTED", 13f, Color.rgb(255, 190, 90), true)
        hero.addView(status)
        root.addView(hero)

        val actionsTitle = label("Quick actions", 18f, white, true).apply { setPadding(0, dp(25), 0, dp(12)) }
        root.addView(actionsTitle)
        val access = actionButton("Grant Usage Access", "Allow ScreenGuard to read screen-time statistics", cyan) {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        root.addView(access)
        startButton = actionButton("▶   Start Monitoring", "Begin background screen-time reminders", Color.rgb(34, 197, 145)) {
            if (!hasUsageAccess()) {
                status.text = "●  PLEASE GRANT USAGE ACCESS FIRST"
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
        }
        root.addView(startButton)
        root.addView(actionButton("■   Stop Monitoring", "Stop background monitoring service", Color.rgb(248, 113, 113)) {
            stopService(Intent(this, MonitorService::class.java))
            updateStatus()
        })

        root.addView(label("REMINDERS", 12f, cyan, true).apply { setPadding(0, dp(25), 0, dp(10)); letterSpacing = .12f })
        root.addView(infoCard("⏱", "Screen break", "A reminder after 30 minutes of continuous screen-on time."))
        root.addView(infoCard("☾", "Night reminder", "Daily reminder at 9:30 PM to put your phone away."))
        root.addView(label("Your wellbeing. Your control.", 12f, muted, false).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(26), 0, 0)
        })
        setContentView(scroll)
        updateStatus()
    }

    private fun actionButton(title: String, subtitle: String, accent: Int, action: () -> Unit): Button {
        return Button(this).apply {
            text = "$title\n$subtitle"
            textSize = 14f; isAllCaps = false; gravity = Gravity.CENTER_VERTICAL
            setTextColor(white); background = rounded(accent, 16)
            setPadding(dp(16), dp(9), dp(16), dp(9))
            minHeight = dp(66)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
            setOnClickListener { action() }
        }
    }

    private fun infoCard(icon: String, title: String, detail: String): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = rounded(panel, 16); setPadding(dp(15), dp(14), dp(15), dp(14))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) }
        }
        row.addView(TextView(this).apply {
            text = icon; textSize = 23f; gravity = Gravity.CENTER; setTextColor(cyan)
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(42))
        })
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), 0, 0, 0) }
        texts.addView(label(title, 15f, white, true))
        texts.addView(label(detail, 12f, muted, false).apply { setPadding(0, dp(4), 0, 0) })
        row.addView(texts)
        return row
    }

    private fun label(textValue: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = textValue; textSize = size; setTextColor(color)
        if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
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
        calendar.set(Calendar.HOUR_OF_DAY, 0); calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0); calendar.set(Calendar.MILLISECOND, 0)
        val manager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        return manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, calendar.timeInMillis, System.currentTimeMillis())
            ?.sumOf { it.totalTimeInForeground } ?: 0L
    }

    private fun formatDuration(ms: Long): String {
        val total = ms / 60_000L
        val hours = total / 60
        val minutes = total % 60
        return String.format("%dh %02dm", hours, minutes)
    }

    private fun updateStatus() {
        if (!::status.isInitialized) return
        val running = android.app.ActivityManager.RunningServiceInfo::class.java
        val active = try {
            val manager = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            @Suppress("DEPRECATION")
            manager.getRunningServices(Int.MAX_VALUE).any { it.service.className == MonitorService::class.java.name }
        } catch (_: Exception) { false }
        status.text = if (active) "●  MONITORING ACTIVE" else "●  MONITORING NOT STARTED"
        status.setTextColor(if (active) Color.rgb(52, 211, 153) else Color.rgb(255, 190, 90))
    }
}