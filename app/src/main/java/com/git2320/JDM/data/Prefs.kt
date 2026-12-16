package com.git2320.JDM.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val theme: String = "light",
    val wifiOnly: Boolean = false,
    val maxParallel: Int = 3,
    val maxRetries: Int = 3,
    val speedLimitKbps: Int = 0,
    val browserJs: Boolean = true,
    val desktopMode: Boolean = false,
    val adblock: Boolean = true,
    val browserImages: Boolean = true,
    val showGrabber: Boolean = true,
    val blockPopups: Boolean = true,
    val privateMode: Boolean = false,
    val homepage: String = DEFAULT_HOMEPAGE,
    val profileName: String = "Your Name",
    val language: String = "English",
    val contentRegion: String = "Global",
    val dailySuggestions: Boolean = true,
    val hideTaskNotifications: Boolean = false,
    val singleClickOpen: Boolean = true,
    val playNotificationSound: Boolean = true
) {
    companion object {
        const val DEFAULT_HOMEPAGE = "https://m.youtube.com"
    }
}

object Prefs {
    private lateinit var sp: SharedPreferences
    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        sp = context.applicationContext.getSharedPreferences("jdm_prefs", Context.MODE_PRIVATE)
        _settings.value = AppSettings(
            theme = sp.getString("theme", "light") ?: "light",
            wifiOnly = sp.getBoolean("wifi_only", false),
            maxParallel = sp.getInt("max_parallel", 3).coerceIn(1, 5),
            maxRetries = sp.getInt("max_retries", 3).coerceIn(0, 10),
            speedLimitKbps = sp.getInt("speed_limit_kbps", 0).coerceAtLeast(0),
            browserJs = sp.getBoolean("browser_js", true),
            desktopMode = sp.getBoolean("desktop_mode", false),
            adblock = sp.getBoolean("adblock", true),
            browserImages = sp.getBoolean("browser_images", true),
            showGrabber = sp.getBoolean("show_grabber", true),
            blockPopups = sp.getBoolean("block_popups", true),
            privateMode = sp.getBoolean("private_mode", false),
            homepage = sp.getString("homepage", AppSettings.DEFAULT_HOMEPAGE)
                ?.ifBlank { AppSettings.DEFAULT_HOMEPAGE }
                ?: AppSettings.DEFAULT_HOMEPAGE,
            profileName = sp.getString("profile_name", "Your Name") ?: "Your Name",
            language = sp.getString("language", "English") ?: "English",
            contentRegion = sp.getString("content_region", "Global") ?: "Global",
            dailySuggestions = sp.getBoolean("daily_suggestions", true),
            hideTaskNotifications = sp.getBoolean("hide_task_notifications", false),
            singleClickOpen = sp.getBoolean("single_click_open", true),
            playNotificationSound = sp.getBoolean("play_notification_sound", true)
        )
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        if (::sp.isInitialized) {
            sp.edit()
                .putString("theme", next.theme)
                .putBoolean("wifi_only", next.wifiOnly)
                .putInt("max_parallel", next.maxParallel)
                .putInt("max_retries", next.maxRetries)
                .putInt("speed_limit_kbps", next.speedLimitKbps)
                .putBoolean("browser_js", next.browserJs)
                .putBoolean("desktop_mode", next.desktopMode)
                .putBoolean("adblock", next.adblock)
                .putBoolean("browser_images", next.browserImages)
                .putBoolean("show_grabber", next.showGrabber)
                .putBoolean("block_popups", next.blockPopups)
                .putBoolean("private_mode", next.privateMode)
                .putString("homepage", next.homepage)
                .putString("profile_name", next.profileName)
                .putString("language", next.language)
                .putString("content_region", next.contentRegion)
                .putBoolean("daily_suggestions", next.dailySuggestions)
                .putBoolean("hide_task_notifications", next.hideTaskNotifications)
                .putBoolean("single_click_open", next.singleClickOpen)
                .putBoolean("play_notification_sound", next.playNotificationSound)
                .apply()
        }
    }

    fun resetBrowserDefaults() {
        update {
            it.copy(
                browserJs = true,
                desktopMode = false,
                adblock = true,
                browserImages = true,
                showGrabber = true,
                blockPopups = true,
                privateMode = false,
                homepage = AppSettings.DEFAULT_HOMEPAGE
            )
        }
    }
}
