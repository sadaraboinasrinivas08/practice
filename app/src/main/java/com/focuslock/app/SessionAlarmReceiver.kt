package com.focuslock.app

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/** Fires at the task's start time: starts the session and shows a full-screen prompt. */
class SessionAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getIntExtra("id", -1)
        val task = TaskStore.getTask(ctx, id) ?: return
        Notifications.ensure(ctx)

        val end = System.currentTimeMillis() + task.minutes * 60_000L
        TaskStore.setActive(ctx, id, end)
        ContextCompat.startForegroundService(ctx, Intent(ctx, SessionService::class.java))

        val full = PendingIntent.getActivity(
            ctx, id, Intent(ctx, LockActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val note = NotificationCompat.Builder(ctx, Notifications.CH_ALARM)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Focus session started")
            .setContentText(task.name)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(full, true)
            .setAutoCancel(true)
            .build()
        ctx.getSystemService(NotificationManager::class.java).notify(1000 + id, note)
    }
}
