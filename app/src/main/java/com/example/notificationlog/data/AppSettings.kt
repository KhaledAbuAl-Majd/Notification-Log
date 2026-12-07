package com.example.notificationlog.data

import android.content.Context
import com.example.notificationlog.model.ThemeMode

class AppSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("notif_log_prefs", Context.MODE_PRIVATE)

    var retentionDays: Int
        get() = prefs.getInt("retention_days", 0)
        set(value) = prefs.edit().putInt("retention_days", value).apply()

    var retentionAuto: Boolean
        get() = prefs.getBoolean("retention_auto", false)
        set(value) = prefs.edit().putBoolean("retention_auto", value).apply()

    var lastRetentionPrompt: String
        get() = prefs.getString("retention_last_prompt", "") ?: ""
        set(value) = prefs.edit().putString("retention_last_prompt", value).apply()

    var filterMode: String
        get() = prefs.getString("filter_mode", "off") ?: "off"
        set(value) = prefs.edit().putString("filter_mode", value).apply()

    var filterPackages: Set<String>
        get() = prefs.getString("filter_pkgs", "")
            ?.split('\n')
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
        set(value) = prefs.edit().putString("filter_pkgs", value.joinToString("\n")).apply()

    var displayFilterMode: String
        get() = prefs.getString("display_filter_mode", "off") ?: "off"
        set(value) = prefs.edit().putString("display_filter_mode", value).apply()

    var displayFilterPackages: Set<String>
        get() = prefs.getString("display_filter_pkgs", "")
            ?.split('\n')
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
        set(value) = prefs.edit().putString("display_filter_pkgs", value.joinToString("\n")).apply()

    var themeMode: ThemeMode
        get() = ThemeMode.fromKey(prefs.getString("theme_mode", ThemeMode.SYSTEM.key))
        set(value) = prefs.edit().putString("theme_mode", value.key).apply()

    var lastConnected: String
        get() = prefs.getString("last_connected", "") ?: ""
        set(value) = prefs.edit().putString("last_connected", value).apply()

    var lastDisconnected: String
        get() = prefs.getString("last_disconnected", "") ?: ""
        set(value) = prefs.edit().putString("last_disconnected", value).apply()

    fun isAllowed(pkg: String): Boolean = matchesFilter(filterMode, filterPackages, pkg)

    fun isDisplayAllowed(pkg: String): Boolean = matchesFilter(displayFilterMode, displayFilterPackages, pkg)

    private fun matchesFilter(mode: String, packages: Set<String>, pkg: String): Boolean = when (mode) {
        "black" -> pkg !in packages
        "white" -> pkg in packages
        else -> true
    }
}
