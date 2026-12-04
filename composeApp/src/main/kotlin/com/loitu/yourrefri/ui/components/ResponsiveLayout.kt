package com.loitu.yourrefri.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp

internal val MAX_READING_WIDTH_DP = 640.dp

internal fun adaptiveGridColumns(screenWidthDp: Int): Int = when {
    screenWidthDp >= 840 -> 4
    screenWidthDp >= 600 -> 3
    else -> 2
}

@Composable
internal fun rememberAdaptiveGridColumns(): Int = adaptiveGridColumns(LocalConfiguration.current.screenWidthDp)
