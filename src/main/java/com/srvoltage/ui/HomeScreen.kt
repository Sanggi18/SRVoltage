// Copyright (C) 2026 Sanggi18
// SPDX-License-Identifier: GPL-3.0-or-later

package com.srvoltage.ui

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.srvoltage.R
import com.srvoltage.measure.BatteryInfo
import com.srvoltage.measure.ChargingState
import com.srvoltage.measure.MeasureInfo
import java.util.Locale
import kotlin.math.abs

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onSettingsClick: () -> Unit
) {
    val measure by viewModel.measure.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Card(
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = stringResource(R.string.app_name),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Card(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onSettingsClick),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.settings),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                val info = measure
                if (info == null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.measuring),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    CurrentHeroSection(
                        info = info,
                        onResetMinMax = viewModel::resetMinMax
                    )
                    BatteryInfoCard(info.battery)
                    DeviceInfoCard()
                }
            }
        }
    }
}

@Composable
private fun CurrentHeroSection(
    info: MeasureInfo,
    onResetMinMax: () -> Unit
) {
    val isCharging =
        info.battery.chargingState == ChargingState.CHARGING ||
        info.battery.chargingState == ChargingState.FULL

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = formatSignedMa(info.current.currentMa),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displayLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = if (isCharging) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )

        Text(
            text = formatWatt(abs(info.current.powerMw)),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!info.current.isValid) {
            Text(
                text = stringResource(R.string.error_no_current),
                modifier = Modifier.padding(top = 4.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MinMaxStatCard(
                label = stringResource(R.string.min_label),
                currentMa = info.current.minCurrentMa,
                powerMw = info.current.minPowerMw,
                onClick = onResetMinMax,
                modifier = Modifier.weight(1f)
            )
            MinMaxStatCard(
                label = stringResource(R.string.max_label),
                currentMa = info.current.maxCurrentMa,
                powerMw = info.current.maxPowerMw,
                onClick = onResetMinMax,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MinMaxStatCard(
    label: String,
    currentMa: Int,
    powerMw: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = formatSignedMa(currentMa),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = formatWatt(abs(powerMw)),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun BatteryInfoCard(battery: BatteryInfo) {
    val locale = Locale.getDefault()
    val energyWh = if (battery.chargeCounterMah != null && battery.voltageMv > 0) {
        val wh = (battery.chargeCounterMah.toDouble() * battery.voltageMv.toDouble()) / 1_000_000.0
        String.format(locale, "%.1f Wh", wh)
    } else {
        "-"
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DetailRow(stringResource(R.string.state), chargingStateText(battery.chargingState))
            DetailRow(stringResource(R.string.connection), pluggedText(battery.pluggedRaw))
            DetailRow(stringResource(R.string.level), "${battery.levelPercent}%")
            DetailRow(stringResource(R.string.health), healthText(battery.healthRaw))
            DetailRow(stringResource(R.string.technology), battery.technology?.takeIf { it.isNotBlank() } ?: "-")
            DetailRow(
                stringResource(R.string.max_capacity),
                battery.maxCapacityMah?.let { String.format(locale, "%,d mAh", it) } ?: "-"
            )
            DetailRow(
                stringResource(R.string.current_capacity),
                battery.chargeCounterMah?.let { String.format(locale, "%,d mAh", it) } ?: "-"
            )
            DetailRow(stringResource(R.string.energy), energyWh)
            DetailRow(
                stringResource(R.string.temperature),
                battery.temperatureC?.let { String.format(locale, "%.1f °C", it) } ?: "-"
            )
            DetailRow(stringResource(R.string.voltage), formatVolt(battery.voltageMv))
        }
    }
}

@Composable
fun DeviceInfoCard() {
    val chipset = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val model = Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
            val vendor = Build.SOC_MANUFACTURER.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
                ?.let { if (it.equals("QTI", ignoreCase = true)) "Qualcomm" else it }
            when {
                vendor != null && model != null -> "$vendor $model"
                model != null -> model
                else -> Build.HARDWARE
            }
        } else {
            Build.HARDWARE
        }
    }
    val androidVersion = remember { "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})" }
    val kernelVersion = remember { System.getProperty("os.version") ?: "-" }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DetailRow(stringResource(R.string.manufacturer), Build.MANUFACTURER)
            DetailRow(stringResource(R.string.model), Build.MODEL)
            DetailRow(stringResource(R.string.chipset), chipset)
            DetailRow(stringResource(R.string.android_version), androidVersion)
            DetailRow(stringResource(R.string.build_id), Build.ID)
            DetailRow(stringResource(R.string.kernel_version), kernelVersion)
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End
        )
    }
}

fun formatSignedMa(value: Int): String {
    val sign = if (value > 0) "+" else if (value < 0) "-" else ""
    return "$sign${String.format(Locale.getDefault(), "%,d mA", abs(value))}"
}

fun formatVolt(voltageMv: Int): String {
    return String.format(Locale.getDefault(), "%.2f V", voltageMv / 1000f)
}

fun formatWatt(powerMw: Int): String {
    return String.format(Locale.getDefault(), "%.1f W", powerMw / 1000f)
}

@Composable
fun chargingStateText(state: ChargingState): String {
    return when (state) {
        ChargingState.CHARGING -> stringResource(R.string.charging)
        ChargingState.DISCHARGING -> stringResource(R.string.discharging)
        ChargingState.FULL -> stringResource(R.string.full)
        ChargingState.NOT_CHARGING -> stringResource(R.string.discharging)
        ChargingState.UNKNOWN -> stringResource(R.string.unknown)
    }
}

@Composable
fun pluggedText(plugged: Int): String {
    return when (plugged) {
        1 -> stringResource(R.string.plugged_ac)
        2 -> stringResource(R.string.plugged_usb)
        4 -> stringResource(R.string.plugged_wireless)
        8 -> stringResource(R.string.plugged_dock)
        else -> "-"
    }
}

@Composable
fun healthText(health: Int): String {
    return when (health) {
        2 -> stringResource(R.string.health_good)
        3 -> stringResource(R.string.health_overheat)
        4 -> stringResource(R.string.health_dead)
        5 -> stringResource(R.string.health_over_voltage)
        6 -> stringResource(R.string.health_failure)
        7 -> stringResource(R.string.health_cold)
        else -> stringResource(R.string.unknown)
    }
}
