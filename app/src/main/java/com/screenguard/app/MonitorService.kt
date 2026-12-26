package com.screenguard.app

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock

class MonitorService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var lastCheck = 0L
    private var accumulatedMs = 0L
    private var lastWarningMs = 0L
    private val checkTask = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            val power = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (lastCheck != 0L && power.isInteractive) {
                accumulatedMs += (now - lastCheck)
            }
            lastCheck = now
            if (accumulatedMs >= 30 * 60 * 1000L && now - lastWarningMs >= 30 * 60 * 1000L) {
                ScreenAlerts.show(this@MonitorService, "Screen-time reminder", "You have been using your phone. Take a 5-minute break.")
                lastWarningMs = now
            }
            handler.postDelayed(this, 60_000L)
        }
    }
    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("monitor", "ScreenGuard monitoring", NotificationManager.IMPORTANCE_LOW))
        val notification = Notification.Builder(this, "monitor")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("ScreenGuard is active")
            .setContentText("Monitoring screen time")
            .setOngoing(true).build()
        startForeground(100, notification)
        lastCheck = SystemClock.elapsedRealtime()
        handler.post(checkTask)
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY
    override fun onDestroy() { handler.removeCallbacks(checkTask); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
