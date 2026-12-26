package com.screenguard.app

import android.app.Activity
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 32)
            setBackgroundColor(0xFF101827.toInt())
        }
        val title = TextView(this).apply {
            text = "ScreenGuard"
            textSize = 30f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Digital Wellness • Version 1.0"
            textSize = 15f
            setTextColor(0xFFB8C4D6.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 24)
        }
        status = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            text = "Monitoring is stopped"
            setPadding(0, 16, 0, 24)
        }
        val usage = makeButton("1. Grant Usage Access") {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        val start = makeButton("2. Start Monitoring") {
            if (!hasUsageAccess()) {
                status.text = "Please grant Usage Access first."
            } else {
                startForegroundService(Intent(this, MonitorService::class.java))
                NightReminderReceiver.schedule(this)
                status.text = "Monitoring is running • Warning: 30 min • Night reminder: 9:30 PM"
            }
        }
        val stop = makeButton("Stop Monitoring") {
            stopService(Intent(this, MonitorService::class.java))
            status.text = "Monitoring is stopped"
        }
        root.addView(title); root.addView(subtitle); root.addView(status)
        root.addView(usage); root.addView(start); root.addView(stop)
        setContentView(root)
    }
    private fun makeButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { action() }
    }
    private fun hasUsageAccess(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        return appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
    }
}
