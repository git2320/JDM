package com.git2320.JDM.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val theme: String = "system",
    val wifiOnly: Boolean = false,
    val maxParallel: Int = 3,
    val maxRetries: Int = 3,
    val speedLimitKbps: Int = 0,
    val browserJs: Boolean = true,
    val desktopMode: Boolean = false,
    val adblock: Boolean = true,
    val homepage: String = "https://www.google.com"
)

object Prefs {
    private lateinit var sp: SharedPreferences
    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        sp = context.applicationContext.getSharedPreferences("jdm_prefs", Context.MODE_PRIVATE)
        _settings.value = AppSettings(
            theme = sp.getString("theme", "system") ?: "system",
            wifiOnly = sp.getBoolean("wifi_only", false),
            maxParallel = sp.getInt("max_parallel", 3).coerceIn(1, 5),
            maxRetries = sp.getInt("max_retries", 3).coerceIn(0, 10),
            speedLimitKbps = sp.getInt("speed_limit_kbps", 0).coerceAtLeast(0),
            browserJs = sp.getBoolean("browser_js", true),
            desktopMode = sp.getBoolean("desktop_mode", false),
            adblock = sp.getBoolean("adblock", true),
            homepage = sp.getString("homepage", "https://www.google.com")?.ifBlank { "https://www.google.com" }
                ?: "https://www.google.com"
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
                .putString("homepage", next.homepage)
                .apply()
        }
    }
}
