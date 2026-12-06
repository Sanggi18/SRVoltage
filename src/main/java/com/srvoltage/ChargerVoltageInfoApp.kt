// Copyright (C) 2026 Sanggi18
// SPDX-License-Identifier: GPL-3.0-or-later

package com.srvoltage

import android.app.Application
import android.content.Context
import com.srvoltage.settings.AppLocaleManager
import com.srvoltage.settings.SettingsStore

class ChargerVoltageInfoApp : Application() {
    val settingsStore: SettingsStore by lazy { SettingsStore(applicationContext) }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocaleManager.wrapBaseContext(base))
    }
}
