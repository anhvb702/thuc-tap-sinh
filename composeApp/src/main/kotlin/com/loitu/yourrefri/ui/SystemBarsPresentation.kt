package com.loitu.yourrefri.ui

import android.graphics.Color
import androidx.activity.SystemBarStyle

/**
 * Thông số thanh hệ thống (status bar / navigation bar) cho chế độ edge-to-edge trên Android 12–16.
 * Tách thành hàm thuần để kiểm thử JVM không phụ thuộc Activity.
 */
internal data class SystemBarStyleSpec(
    val darkIcons: Boolean,
    val scrimArgb: Int,
    val darkScrimArgb: Int,
)

// Scrim tối bán trong suốt (giống DefaultDarkScrim của AndroidX Activity) để nút điều hướng 3 nút
// vẫn đọc được trên API 24–25 khi dùng nền sáng.
internal const val EDGE_TO_EDGE_LIGHT_DARK_SCRIM: Int = 0x801B1B1B.toInt()

internal fun systemBarStyleSpec(darkTheme: Boolean): SystemBarStyleSpec =
    if (darkTheme) {
        SystemBarStyleSpec(
            darkIcons = false,
            scrimArgb = Color.TRANSPARENT,
            darkScrimArgb = Color.TRANSPARENT,
        )
    } else {
        SystemBarStyleSpec(
            darkIcons = true,
            scrimArgb = Color.TRANSPARENT,
            darkScrimArgb = EDGE_TO_EDGE_LIGHT_DARK_SCRIM,
        )
    }

internal fun SystemBarStyleSpec.toSystemBarStyle(): SystemBarStyle =
    if (darkIcons) {
        SystemBarStyle.light(scrim = scrimArgb, darkScrim = darkScrimArgb)
    } else {
        SystemBarStyle.dark(scrim = darkScrimArgb)
    }
