package com.focuslock.app

import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import kotlin.math.max

/** Foreground service: keeps the countdown alive and updates the notification every 30 s. */
class SessionService : Service() {

    private val handler = Handler(Looper.getMainLooper())

    private val tick = object : Runnable {
        override fun run() {
            val left = TaskStore.activeEnd(this@SessionService) - System.currentTimeMillis()
            if (left <= 0) {
                finishSession()
                return
            }
            getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buildNotification(left))
            handler.postDelayed(this, 30_000L)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Notifications.ensure(this)
        val left = TaskStore.activeEnd(this) - System.currentTimeMillis()
        startForeground(NOTIF_ID, buildNotification(left))
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_NOT_STICKY
    }

    private fun finishSession() {
        TaskStore.clearActive(this)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(leftMs: Long): Notification =
        NotificationCompat.Builder(this, Notifications.CH_RUN)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(TaskStore.activeName(this))
            .setContentText("${max(0L, leftMs / 60_000)} min left")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val NOTIF_ID = 2
    }
}
