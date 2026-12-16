package com.git2320.JDM.download

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.git2320.JDM.JdmApp
import com.git2320.JDM.MainActivity
import com.git2320.JDM.R
import com.git2320.JDM.data.DownloadItem
import com.git2320.JDM.data.DownloadStatus
import com.git2320.JDM.util.formatBytes

class DownloadService : Service() {

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        JdmApp.ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification(this))
        when (intent?.action) {
            ACTION_PAUSE -> {
                val id = intent.getLongExtra(EXTRA_ID, -1L)
                if (id > 0) DownloadEngine.pause(this, id)
            }
            ACTION_RESUME -> {
                val id = intent.getLongExtra(EXTRA_ID, -1L)
                if (id > 0) DownloadEngine.resume(this, id)
            }
            ACTION_CANCEL -> {
                val id = intent.getLongExtra(EXTRA_ID, -1L)
                if (id > 0) DownloadEngine.cancel(this, id)
            }
            ACTION_RETRY -> {
                val id = intent.getLongExtra(EXTRA_ID, -1L)
                if (id > 0) DownloadEngine.retry(this, id)
            }
        }
        DownloadEngine.pump()
        if (DownloadEngine.isIdle()) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_PUMP = "com.git2320.JDM.action.PUMP"
        const val ACTION_PAUSE = "com.git2320.JDM.action.PAUSE"
        const val ACTION_RESUME = "com.git2320.JDM.action.RESUME"
        const val ACTION_CANCEL = "com.git2320.JDM.action.CANCEL"
        const val ACTION_RETRY = "com.git2320.JDM.action.RETRY"
        const val EXTRA_ID = "extra_id"
        const val NOTIFICATION_ID = 4201

        @Volatile
        var isRunning: Boolean = false
            private set

        private var lastNotifyAt = 0L

        fun start(context: Context) {
            val intent = Intent(context, DownloadService::class.java).setAction(ACTION_PUMP)
            ContextCompat.startForegroundService(context, intent)
        }

        fun updateNotification(context: Context?) {
            val ctx = context ?: return
            if (!isRunning) return
            val now = SystemClock.elapsedRealtime()
            if (now - lastNotifyAt < 600L) return
            lastNotifyAt = now
            try {
                val manager = ctx.getSystemService(NotificationManager::class.java)
                manager?.notify(NOTIFICATION_ID, buildNotification(ctx))
            } catch (_: Throwable) {
            }
        }

        fun buildNotification(context: Context): Notification {
            JdmApp.ensureChannel()
            val active = runCatching {
                JdmApp.db.getDownloads().filter { it.isActive }
            }.getOrDefault(emptyList())

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, JdmApp.CHANNEL_DOWNLOADS)
                .setSmallIcon(R.drawable.ic_stat_download)
                .setContentIntent(pending)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)

            if (active.isEmpty()) {
                builder.setContentTitle("JDM")
                    .setContentText("Preparing downloads…")
                    .setProgress(0, 0, true)
                return builder.build()
            }

            if (active.size == 1) {
                val item: DownloadItem = active[0]
                val total = if (item.needsMerge) item.totalBytes + item.audioTotal else item.totalBytes
                val done = if (item.needsMerge) item.bytesDownloaded + item.audioDownloaded else item.bytesDownloaded
                val text = when {
                    item.status == DownloadStatus.MERGING -> "Merging video and audio…"
                    item.status == DownloadStatus.QUEUED -> "Starting download…"
                    else -> buildString {
                        append(formatBytes(done))
                        if (total > 0) append(" / ").append(formatBytes(total))
                        item.speedBps.takeIf { it > 0 }?.let { append(" • ").append(formatBytes(it)).append("/s") }
                    }
                }
                builder.setContentTitle(item.title.take(48))
                    .setContentText(text)
                    .setProgress(1000, (item.progress * 1000f).toInt().coerceIn(0, 1000), total <= 0L && item.status != DownloadStatus.MERGING)
                return builder.build()
            }

            var total = 0L
            var done = 0L
            var speed = 0L
            for (item in active) {
                total += if (item.needsMerge) item.totalBytes + item.audioTotal else item.totalBytes
                done += if (item.needsMerge) item.bytesDownloaded + item.audioDownloaded else item.bytesDownloaded
                speed += item.speedBps
            }
            val fraction = if (total > 0L) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
            builder.setContentTitle("Downloading ${active.size} files")
                .setContentText(buildString {
                    append(formatBytes(done))
                    if (total > 0) append(" / ").append(formatBytes(total))
                    if (speed > 0) append(" • ").append(formatBytes(speed)).append("/s")
                })
                .setProgress(1000, (fraction * 1000f).toInt(), total <= 0L)
            return builder.build()
        }
    }
}
