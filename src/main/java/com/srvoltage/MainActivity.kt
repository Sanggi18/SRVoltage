// Copyright (C) 2026 Sanggi18
// SPDX-License-Identifier: GPL-3.0-or-later

package com.srvoltage

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.srvoltage.notification.PowerNotificationService
import com.srvoltage.settings.AppLocaleManager
import com.srvoltage.settings.ThemeMode
import com.srvoltage.ui.HomeScreen
import com.srvoltage.ui.HomeViewModel
import com.srvoltage.ui.SettingsScreen
import com.srvoltage.ui.theme.ChargerVoltageInfoTheme

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocaleManager.wrapBaseContext(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsStore = (application as ChargerVoltageInfoApp).settingsStore

        if (settingsStore.settings.value.notificationEnabled) {
            val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                PowerNotificationService.start(this)
            } else {
                settingsStore.setNotificationEnabled(false)
            }
        }

        setContent {
            val settings by settingsStore.settings.collectAsStateWithLifecycle()
            val localizedContext = remember(settings.languageCode) {
                AppLocaleManager.createLocalizedContext(baseContext, settings.languageCode)
            }
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            var showSettings by rememberSaveable { mutableStateOf(false) }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity
            ) {
                ChargerVoltageInfoTheme(darkTheme = darkTheme) {
                    val viewModel: HomeViewModel = viewModel()
                    if (showSettings) {
                        SettingsScreen(
                            settingsStore = settingsStore,
                            onBack = { showSettings = false }
                        )
                    } else {
                        HomeScreen(
                            viewModel = viewModel,
                            onSettingsClick = { showSettings = true }
                        )
                    }
                }
            }
        }
    }
}
