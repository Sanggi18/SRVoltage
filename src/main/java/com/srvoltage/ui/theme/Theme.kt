// Copyright (C) 2026 Sanggi18
// SPDX-License-Identifier: GPL-3.0-or-later

package com.srvoltage.ui.theme

import android.app.Activity
import android.graphics.Color
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private class AppliedSystemBarsState(
    var isDark: Boolean? = null,
    var backgroundArgb: Int? = null
)

@Composable
fun ChargerVoltageInfoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val appContext = LocalContext.current.applicationContext
    val colorScheme = remember(darkTheme, dynamicColor, appContext) {
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(appContext) else dynamicLightColorScheme(appContext)
            }
            darkTheme -> darkColorScheme()
            else -> lightColorScheme()
        }
    }

    val targetBgArgb = colorScheme.background.toArgb()
    val view = LocalView.current

    if (!view.isInEditMode) {
        val appliedState = remember { AppliedSystemBarsState() }
        SideEffect {
            if (appliedState.isDark != darkTheme || appliedState.backgroundArgb != targetBgArgb) {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                if (appliedState.backgroundArgb != targetBgArgb) {
                    window.decorView.setBackgroundColor(targetBgArgb)
                }
                if (appliedState.isDark == null) {
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                    @Suppress("DEPRECATION")
                    window.statusBarColor = Color.TRANSPARENT
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = Color.TRANSPARENT
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isStatusBarContrastEnforced = false
                        window.isNavigationBarContrastEnforced = false
                    }
                }
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
                appliedState.isDark = darkTheme
                appliedState.backgroundArgb = targetBgArgb
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
