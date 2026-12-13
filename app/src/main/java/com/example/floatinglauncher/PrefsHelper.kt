package com.example.floatinglauncher

import android.content.Context

class PrefsHelper(context: Context) {
    private val prefs = context.getSharedPreferences("floating_launcher_prefs", Context.MODE_PRIVATE)

    var targetPackage: String
        get() = prefs.getString("target_package", "") ?: ""
        set(value) = prefs.edit().putString("target_package", value.trim()).apply()

    var delaySeconds: Float
        get() = prefs.getFloat("delay_seconds", 3.0f)
        set(value) = prefs.edit().putFloat("delay_seconds", value.coerceAtLeast(0f)).apply()

    var windowX: Int
        get() = prefs.getInt("window_x", 60)
        set(value) = prefs.edit().putInt("window_x", value).apply()

    var windowY: Int
        get() = prefs.getInt("window_y", 300)
        set(value) = prefs.edit().putInt("window_y", value).apply()

    var windowWidthDp: Int
        get() = prefs.getInt("window_width_dp", 120)
        set(value) = prefs.edit().putInt("window_width_dp", value.coerceIn(MIN_WIDTH_DP, MAX_WIDTH_DP)).apply()

    var windowHeightDp: Int
        get() = prefs.getInt("window_height_dp", 60)
        set(value) = prefs.edit().putInt("window_height_dp", value.coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP)).apply()

    fun resetWindow() {
        prefs.edit()
            .putInt("window_x", 60)
            .putInt("window_y", 300)
            .putInt("window_width_dp", 120)
            .putInt("window_height_dp", 60)
            .apply()
    }

    companion object {
        const val MIN_WIDTH_DP = 64
        const val MAX_WIDTH_DP = 284
        const val MIN_HEIGHT_DP = 44
        const val MAX_HEIGHT_DP = 204
    }
}
