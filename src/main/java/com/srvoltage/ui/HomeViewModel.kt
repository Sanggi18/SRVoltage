// Copyright (C) 2026 Sanggi18
// SPDX-License-Identifier: GPL-3.0-or-later

package com.srvoltage.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.srvoltage.ChargerVoltageInfoApp
import com.srvoltage.measure.MeasureEngine
import com.srvoltage.measure.MeasureInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = (application as ChargerVoltageInfoApp).settingsStore
    private val engine = MeasureEngine(
        context = application.applicationContext,
        isRootEnabled = { settingsStore.settings.value.rootEnabled }
    )

    val measure: StateFlow<MeasureInfo?> = engine
        .observeRealTime(intervalMs = 500L)
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000L),
            initialValue = null
        )

    fun resetMinMax() {
        engine.resetMinMax()
    }
}
