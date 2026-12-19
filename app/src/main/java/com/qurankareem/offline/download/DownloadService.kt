package com.qurankareem.offline.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.qurankareem.offline.MainActivity
import com.qurankareem.offline.util.toArabicDigits

/**
 * Keeps the app alive while a download is running and shows a progress notification.
 * The actual transfer is done by [DownloadEngine].
 */
class DownloadService : Service() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        val mgr = getSystemService(NotificationManager::class.java)
        mgr.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "تحميل التلاوات", NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
                enableLights(true)
                lightColor = android.graphics.Color.parseColor("#6FD3BE")
                description = "تقدّم تحميل السور"
            }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID, buildNotification("جاري تحميل التلاوات", "يبدأ التحميل الآن…", 0L, 0L))
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun update(title: String?, sub: String?, done: Long, total: Long) {
        val n = buildNotification(title ?: "جاري تحميل التلاوات", sub, done, total)
        try {
            androidx.core.app.NotificationManagerCompat.from(this).notify(NOTIF_ID, n)
        } catch (_: SecurityException) {
        }
    }

    private fun buildNotification(title: String, sub: String?, done: Long, total: Long): Notification {
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val b = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setColor(android.graphics.Color.parseColor("#6FD3BE"))
            .setContentTitle(title)
            .setContentText(sub ?: "")
            .setContentIntent(pi)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setSilent(true)
        if (total > 0L) {
            val pct = ((done * 100) / total).toInt().coerceIn(0, 100)
            b.setProgress(100, pct, false)
            b.setSubText("${pct.toArabicDigits()}٪")
        } else {
            b.setProgress(0, 0, true)
        }
        return b.build()
    }

    companion object {
        private const val CHANNEL_ID = "downloads"
        private const val NOTIF_ID = 1001

        @Volatile
        private var instance: DownloadService? = null

        fun start(ctx: Context) {
            try {
                ContextCompat.startForegroundService(ctx, Intent(ctx, DownloadService::class.java))
            } catch (_: Exception) {
            }
        }

        fun stop(ctx: Context) {
            try {
                ctx.stopService(Intent(ctx, DownloadService::class.java))
            } catch (_: Exception) {
            }
        }

        fun update(ctx: Context, title: String?, sub: String?, done: Long, total: Long) {
            instance?.update(title, sub, done, total)
        }
    }
}
