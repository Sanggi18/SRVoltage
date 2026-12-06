// Copyright (C) 2026 Sanggi18
// SPDX-License-Identifier: GPL-3.0-or-later

package com.srvoltage.measure

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ChargingState {
    CHARGING, DISCHARGING, FULL, NOT_CHARGING, UNKNOWN
}

data class BatteryInfo(
    val voltageMv: Int,
    val levelPercent: Int,
    val chargingState: ChargingState,
    val healthRaw: Int,
    val pluggedRaw: Int,
    val temperatureC: Float?,
    val technology: String?,
    val chargeCounterMah: Int?,
    val maxCapacityMah: Int?
)

data class CurrentInfo(
    val currentMa: Int,
    val minCurrentMa: Int,
    val maxCurrentMa: Int,
    val powerMw: Int,
    val minPowerMw: Int,
    val maxPowerMw: Int,
    val isValid: Boolean
)

data class MeasureInfo(
    val battery: BatteryInfo,
    val current: CurrentInfo
)

class MeasureEngine(
    context: Context,
    private val isRootEnabled: () -> Boolean = { false }
) {
    private val appContext = context.applicationContext
    private val batteryManager = appContext.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    private val useApiCurrent: Boolean =
        batteryManager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) != Long.MIN_VALUE ||
        batteryManager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE) != Long.MIN_VALUE

    private val fallbackSysfsPath: String? by lazy {
        CURRENT_SYSFS_PATHS.firstOrNull { File(it).exists() }
    }

    private var isMicroAmp: Boolean? = null
    private val cachedDesignCapacityMah: Int? = readDesignCapacityOnce()

    private var lastIsChargingDirection: Boolean? = null
    private var hasMinMax = false
    private var minCurrentMa = 0
    private var maxCurrentMa = 0
    private var minPowerMw = 0
    private var maxPowerMw = 0

    @Synchronized
    fun resetMinMax() {
        hasMinMax = false
        minCurrentMa = 0
        maxCurrentMa = 0
        minPowerMw = 0
        maxPowerMw = 0
    }

    fun observeRealTime(intervalMs: Long = 500L): Flow<MeasureInfo> = callbackFlow {
        val latestBatteryIntent = AtomicReference(
            appContext.registerReceiver(null, BATTERY_FILTER)
        )

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent != null) {
                    latestBatteryIntent.set(intent)
                    trySend(readSnapshot(intent))
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(receiver, BATTERY_FILTER, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            appContext.registerReceiver(receiver, BATTERY_FILTER)
        }

        val ticker = launch {
            while (isActive) {
                trySend(readSnapshot(latestBatteryIntent.get()))
                delay(intervalMs)
            }
        }

        awaitClose {
            ticker.cancel()
            runCatching { appContext.unregisterReceiver(receiver) }
        }
    }

    @Synchronized
    fun readSnapshot(cachedIntent: Intent? = null): MeasureInfo {
        val intent = cachedIntent ?: appContext.registerReceiver(null, BATTERY_FILTER)
        val rootReading = if (isRootEnabled()) RootKernelReader.readBattery() else null
        val baseBattery = readBatteryInfo(intent)
        val battery = if (rootReading != null) {
            baseBattery.copy(
                voltageMv = rootReading.voltageMv ?: baseBattery.voltageMv,
                temperatureC = rootReading.tempC ?: baseBattery.temperatureC,
                maxCapacityMah = rootReading.designCapacityMah ?: baseBattery.maxCapacityMah
            )
        } else {
            baseBattery
        }
        val rawMa = rootReading?.currentRaw?.let { normalizeToMa(it.toDouble(), null) }
            ?: readInstantCurrentMa()
        val isChargingDirection =
            battery.chargingState == ChargingState.CHARGING ||
            battery.chargingState == ChargingState.FULL

        if (lastIsChargingDirection != null && lastIsChargingDirection != isChargingDirection) {
            resetMinMax()
        }
        lastIsChargingDirection = isChargingDirection

        val direction = if (isChargingDirection) 1 else -1
        val displayMa = if (rawMa != null) direction * abs(rawMa) else 0
        val powerMw = if (battery.voltageMv > 0) {
            ((battery.voltageMv.toLong() * displayMa) / 1000L).toInt()
        } else {
            0
        }

        if (rawMa != null) {
            if (!hasMinMax) {
                minCurrentMa = displayMa
                maxCurrentMa = displayMa
                minPowerMw = powerMw
                maxPowerMw = powerMw
                hasMinMax = true
            } else {
                if (displayMa < minCurrentMa) minCurrentMa = displayMa
                if (displayMa > maxCurrentMa) maxCurrentMa = displayMa
                if (powerMw < minPowerMw) minPowerMw = powerMw
                if (powerMw > maxPowerMw) maxPowerMw = powerMw
            }
        }

        return MeasureInfo(
            battery = battery,
            current = CurrentInfo(
                currentMa = displayMa,
                minCurrentMa = minCurrentMa,
                maxCurrentMa = maxCurrentMa,
                powerMw = powerMw,
                minPowerMw = minPowerMw,
                maxPowerMw = maxPowerMw,
                isValid = useApiCurrent || fallbackSysfsPath != null
            )
        )
    }

    private fun readInstantCurrentMa(): Int? {
        if (useApiCurrent) {
            val now = batteryManager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            val avg = batteryManager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
            val raw = when {
                now != Long.MIN_VALUE && now != 0L -> now
                avg != Long.MIN_VALUE -> avg
                now != Long.MIN_VALUE -> now
                else -> return null
            }
            return normalizeToMa(raw.toDouble(), avg)
        }
        val path = fallbackSysfsPath ?: return null
        val raw = try {
            File(path).readText().trim().toDoubleOrNull()
        } catch (_: Exception) {
            null
        } ?: return null
        return normalizeToMa(raw, null)
    }

    private fun normalizeToMa(raw: Double, secondaryAvg: Long?): Int {
        val absRaw = abs(raw)
        val absAvg = if (secondaryAvg != null && secondaryAvg != Long.MIN_VALUE) abs(secondaryAvg) else 0L
        if (absRaw >= 15_000.0 || absAvg >= 15_000L) {
            isMicroAmp = true
        }
        return if (isMicroAmp == true) (raw / 1000.0).roundToInt() else raw.roundToInt()
    }

    private fun readBatteryInfo(intent: Intent?): BatteryInfo {
        if (intent == null) {
            return BatteryInfo(0, 0, ChargingState.UNKNOWN, 0, -1, null, null, null, cachedDesignCapacityMah)
        }
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val chargingState = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> ChargingState.CHARGING
            BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargingState.DISCHARGING
            BatteryManager.BATTERY_STATUS_FULL -> ChargingState.FULL
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargingState.NOT_CHARGING
            else -> ChargingState.UNKNOWN
        }
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val levelPercent = if (scale > 0) level * 100 / scale else 0
        val health = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
        val temperatureC = if (intent.hasExtra(BatteryManager.EXTRA_TEMPERATURE)) {
            intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
        } else {
            null
        }
        val technology = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
        val chargeCounter = batteryManager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        val chargeCounterMah = if (chargeCounter != Long.MIN_VALUE && chargeCounter > 0L) {
            (chargeCounter / 1000L).toInt()
        } else {
            null
        }
        val maxCapacityMah = cachedDesignCapacityMah ?: run {
            if (chargeCounterMah != null && levelPercent > 0) chargeCounterMah * 100 / levelPercent else null
        }
        var voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        if (voltageMv <= 0) voltageMv = readVoltageMvFromSysfs() ?: 0
        return BatteryInfo(
            voltageMv = voltageMv,
            levelPercent = levelPercent,
            chargingState = chargingState,
            healthRaw = health,
            pluggedRaw = plugged,
            temperatureC = temperatureC,
            technology = technology,
            chargeCounterMah = chargeCounterMah,
            maxCapacityMah = maxCapacityMah
        )
    }

    private fun readVoltageMvFromSysfs(): Int? {
        for (path in VOLTAGE_SYSFS_PATHS) {
            val raw = try {
                File(path).readText().trim().toLongOrNull()
            } catch (_: Exception) {
                null
            } ?: continue
            var value = abs(raw)
            while (value > 5000) value /= 1000
            return value.toInt()
        }
        return null
    }

    @SuppressLint("PrivateApi")
    private fun readDesignCapacityOnce(): Int? {
        try {
            val powerProfileClass = Class.forName("com.android.internal.os.PowerProfile")
            val instance = powerProfileClass.getConstructor(Context::class.java).newInstance(appContext)
            val batteryCapacity = runCatching {
                powerProfileClass.getMethod("getBatteryCapacity").invoke(instance) as? Double
            }.getOrNull() ?: runCatching {
                powerProfileClass.getMethod("getAveragePower", String::class.java)
                    .invoke(instance, "battery.capacity") as? Double
            }.getOrNull()
            if (batteryCapacity != null && batteryCapacity >= 500.0) {
                return batteryCapacity.roundToInt()
            }
        } catch (_: Exception) {
        }

        for (path in CAPACITY_SYSFS_PATHS) {
            val raw = try {
                File(path).readText().trim().toLongOrNull()
            } catch (_: Exception) {
                null
            } ?: continue
            if (raw <= 0L) continue
            val mah = if (raw > 20_000L) (raw / 1000L).toInt() else raw.toInt()
            if (mah in 500..30_000) return mah
        }
        return null
    }

    private companion object {
        val BATTERY_FILTER = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val CURRENT_SYSFS_PATHS = arrayOf(
            "/sys/class/power_supply/battery/current_now",
            "/sys/class/power_supply/battery/current_avg",
            "/sys/class/power_supply/battery/BatteryAverageCurrent"
        )
        val VOLTAGE_SYSFS_PATHS = arrayOf(
            "/sys/class/power_supply/battery/voltage_now",
            "/sys/class/power_supply/battery/BatterySenseVoltage"
        )
        val CAPACITY_SYSFS_PATHS = arrayOf(
            "/sys/class/power_supply/battery/charge_full_design",
            "/sys/class/power_supply/bms/charge_full_design",
            "/sys/class/power_supply/battery/charge_full",
            "/sys/class/power_supply/bms/charge_full"
        )
    }
}
