package com.kioskapp

import android.content.Context
import android.content.SharedPreferences

class LocalPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("KioskPrefs", Context.MODE_PRIVATE)

    fun saveBlockedApps(apps: Set<String>) {
        prefs.edit().putStringSet("BLOCKED_APPS", apps).apply()
    }

    fun getBlockedApps(): Set<String> {
        return prefs.getStringSet("BLOCKED_APPS", emptySet()) ?: emptySet()
    }

    fun saveAvailableApps(apps: Set<String>) {
        prefs.edit().putStringSet("AVAILABLE_APPS", apps).apply()
    }

    fun getAvailableApps(): Set<String> {
        return prefs.getStringSet("AVAILABLE_APPS", emptySet()) ?: emptySet()
    }
}
