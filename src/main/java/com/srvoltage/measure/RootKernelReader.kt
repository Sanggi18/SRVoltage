// Copyright (C) 2026 Sanggi18
// SPDX-License-Identifier: GPL-3.0-or-later

package com.srvoltage.measure

import android.os.Build
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class RootBatteryReading(
    val currentRaw: Long?,
    val voltageMv: Int?,
    val tempC: Float?,
    val designCapacityMah: Int?
)

object RootKernelReader {
    fun requestRootAccess(): Boolean {
        val output = runSu("id", timeoutMs = 5_000L) ?: return false
        return output.contains("uid=0")
    }

    fun readBattery(): RootBatteryReading? {
        val cmd = "for k in current_now voltage_now temp charge_full_design charge_full; do " +
            "p=/sys/class/power_supply/battery/\$k; " +
            "[ -r \"\$p\" ] && echo \"\$k=\$(cat \"\$p\" 2>/dev/null)\"; done"
        val output = runSu(cmd, timeoutMs = 1_500L) ?: return null
        val map = HashMap<String, Long>(5)
        output.lineSequence().forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                val key = line.substring(0, idx).trim()
                val value = line.substring(idx + 1).trim().toLongOrNull()
                if (value != null) map[key] = value
            }
        }
        if (map.isEmpty()) return null

        val voltageMv = map["voltage_now"]?.let { raw ->
            var v = abs(raw)
            while (v > 5000L) v /= 1000L
            v.toInt().takeIf { it > 0 }
        }
        val tempC = map["temp"]?.let { it / 10f }
        val designMah = (map["charge_full_design"] ?: map["charge_full"])?.let { raw ->
            val mah = if (raw > 20_000L) (raw / 1000L).toInt() else raw.toInt()
            mah.takeIf { it in 500..30_000 }
        }

        return RootBatteryReading(
            currentRaw = map["current_now"],
            voltageMv = voltageMv,
            tempC = tempC,
            designCapacityMah = designMah
        )
    }

    private fun runSu(command: String, timeoutMs: Long): String? {
        var process: Process? = null
        return try {
            process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val finished = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            } else {
                process.waitFor()
                true
            }
            if (!finished) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) process.destroyForcibly()
                else process.destroy()
                return null
            }
            if (process.exitValue() != 0) return null
            process.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            process?.destroy()
        }
    }
}
