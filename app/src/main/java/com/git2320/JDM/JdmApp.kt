package com.git2320.JDM

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.git2320.JDM.data.AppDatabase
import com.git2320.JDM.data.BookmarksRepo
import com.git2320.JDM.data.DownloadsRepo
import com.git2320.JDM.data.HistoryRepo
import com.git2320.JDM.data.Prefs
import com.git2320.JDM.download.DownloadEngine

class JdmApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        Prefs.init(this)
        db = AppDatabase(this)
        createDownloadChannel()
        db.pauseActiveDownloads()
        DownloadsRepo.refresh()
        BookmarksRepo.refresh()
        HistoryRepo.refresh()
        seedBookmarks()
        DownloadEngine.init(this)
    }

    private fun seedBookmarks() {
        if (BookmarksRepo.items.value.isNotEmpty()) return
        val defaults = listOf(
            "Google" to "https://google.com/",
            "Bing" to "https://bing.com/",
            "Yahoo" to "https://yahoo.com/",
            "DuckDuckGo" to "https://duckduckgo.com/",
            "Wikipedia" to "https://wikipedia.org/",
            "YouTube" to "https://m.youtube.com/",
            "Facebook" to "https://m.facebook.com/",
            "Instagram" to "https://www.instagram.com/",
            "WhatsApp" to "https://web.whatsapp.com/",
            "YT Music" to "https://music.youtube.com/",
            "SoundCloud" to "https://soundcloud.com/",
            "Pinterest" to "https://www.pinterest.com/",
            "TikTok" to "https://www.tiktok.com/",
            "Dailymotion" to "https://www.dailymotion.com/",
            "Reddit" to "https://www.reddit.com/",
            "X.com" to "https://x.com/",
            "TED Talks" to "https://www.ted.com/",
            "GitHub" to "https://github.com/"
        )
        defaults.forEach { (title, url) -> BookmarksRepo.add(title, url) }
    }

    companion object {
        lateinit var instance: JdmApp
            private set

        lateinit var db: AppDatabase
            private set

        const val CHANNEL_DOWNLOADS = "jdm_downloads"

        fun ensureChannel() {
            if (!::instance.isInitialized) return
            instance.createDownloadChannel()
        }
    }

    private fun createDownloadChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_DOWNLOADS) == null) {
            val channel = NotificationChannel(
                CHANNEL_DOWNLOADS,
                "Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Download progress and completion notifications"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
