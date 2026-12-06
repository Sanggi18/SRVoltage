// Copyright (C) 2026 Sanggi18
// SPDX-License-Identifier: GPL-3.0-or-later

package com.srvoltage.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.srvoltage.ChargerVoltageInfoApp
import com.srvoltage.MainActivity
import com.srvoltage.R
import com.srvoltage.measure.ChargingState
import com.srvoltage.measure.MeasureEngine
import com.srvoltage.settings.AppLocaleManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class PowerNotificationService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var engine: MeasureEngine
    private lateinit var notificationManager: NotificationManager
    private var pollingJob: Job? = null

    private var screenInteractive = true
    private var screenOnMs = 0L
    private var screenOffMs = 0L
    private var deepSleepMs = 0L
    private var lastElapsedMs = 0L
    private var lastUptimeMs = 0L
    private var wasCharging: Boolean? = null

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON -> {
                    flushTimeStats(wasScreenInteractive = false)
                    screenInteractive = true
                    startPolling()
                    serviceScope.launch { updateNotificationNow(null) }
                }
                Intent.ACTION_SCREEN_OFF -> {
                    flushTimeStats(wasScreenInteractive = true)
                    screenInteractive = false
                    stopPolling()
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    if (screenInteractive) {
                        serviceScope.launch { updateNotificationNow(intent) }
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val settingsStore = (application as ChargerVoltageInfoApp).settingsStore
        engine = MeasureEngine(
            context = applicationContext,
            isRootEnabled = { settingsStore.settings.value.rootEnabled }
        )
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        screenInteractive = powerManager.isInteractive
        lastElapsedMs = SystemClock.elapsedRealtime()
        lastUptimeMs = SystemClock.uptimeMillis()

        createChannel()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stateReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(stateReceiver, filter)
        }

        startForeground(NOTIFICATION_ID, buildNotification(null))
        if (screenInteractive) startPolling()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (screenInteractive) {
            serviceScope.launch { updateNotificationNow(null) }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopPolling()
        runCatching { unregisterReceiver(stateReceiver) }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startPolling() {
        if (pollingJob?.isActive == true) return
        pollingJob = serviceScope.launch {
            while (isActive && screenInteractive) {
                updateNotificationNow(null)
                delay(2_000L)
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun updateNotificationNow(batteryIntent: Intent?) {
        val notification = buildNotification(batteryIntent)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    @Synchronized
    private fun flushTimeStats(wasScreenInteractive: Boolean) {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowUptime = SystemClock.uptimeMillis()
        val elapsedDelta = (nowElapsed - lastElapsedMs).coerceAtLeast(0L)
        val uptimeDelta = (nowUptime - lastUptimeMs).coerceAtLeast(0L)
        lastElapsedMs = nowElapsed
        lastUptimeMs = nowUptime

        if (wasScreenInteractive) {
            screenOnMs += elapsedDelta
        } else {
            screenOffMs += elapsedDelta
            deepSleepMs += (elapsedDelta - uptimeDelta).coerceAtLeast(0L)
        }
    }

    @Synchronized
    private fun resetSessionStats() {
        screenOnMs = 0L
        screenOffMs = 0L
        deepSleepMs = 0L
        lastElapsedMs = SystemClock.elapsedRealtime()
        lastUptimeMs = SystemClock.uptimeMillis()
    }

    private fun buildNotification(batteryIntent: Intent?): Notification {
        flushTimeStats(wasScreenInteractive = screenInteractive)

        val settingsStore = (application as ChargerVoltageInfoApp).settingsStore
        val localized = AppLocaleManager.createLocalizedContext(
            applicationContext,
            settingsStore.settings.value.languageCode
        )
        val locales = localized.resources.configuration.locales
        val locale = if (!locales.isEmpty) locales.get(0) else Locale.getDefault()

        val info = engine.readSnapshot(batteryIntent)
        val isCharging =
            info.battery.chargingState == ChargingState.CHARGING ||
            info.battery.chargingState == ChargingState.FULL

        if (wasCharging != null && wasCharging != isCharging) {
            resetSessionStats()
        }
        wasCharging = isCharging

        val label = if (isCharging) {
            localized.getString(R.string.notif_power_in)
        } else {
            localized.getString(R.string.notif_power_out)
        }

        val maText = String.format(locale, "%,d mA", abs(info.current.currentMa))
        val titleParts = ArrayList<String>(3).apply {
            add(label)
            info.battery.temperatureC?.let { add("${it.roundToInt()}Â°C") }
            add(maText)
        }
        val title = titleParts.joinToString(" Â· ")

        val voltText = String.format(locale, "%.2f V", info.battery.voltageMv / 1000f)
        val wattText = String.format(locale, "%.1f W", abs(info.current.powerMw) / 1000f)
        val totalSessionMs = (screenOnMs + screenOffMs).coerceAtLeast(1L)
        val deepSleepPct = String.format(locale, "%.1f%%", deepSleepMs * 100.0 / totalSessionMs)

        val expandedText = buildString {
            append("${localized.getString(R.string.voltage)}: $voltText Â· $wattText")
            append('\n')
            append("${localized.getString(R.string.notif_screen_on)}: ${formatDuration(screenOnMs, localized)}")
            append('\n')
            append("${localized.getString(R.string.notif_screen_off)}: ${formatDuration(screenOffMs, localized)}")
            append('\n')
            append("${localized.getString(R.string.notif_deep_sleep)}: ${formatDuration(deepSleepMs, localized)} ($deepSleepPct)")
        }

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bolt)
            .setContentTitle(title)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(expandedText)
            )
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
    }

    private fun formatDuration(ms: Long, context: Context): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val days = totalSec / 86_400L
        val hours = (totalSec % 86_400L) / 3_600L
        val mins = (totalSec % 3_600L) / 60L
        val secs = totalSec % 60L

        val uSec = context.getString(R.string.unit_sec)
        val uMin = context.getString(R.string.unit_min)
        val uHour = context.getString(R.string.unit_hour)
        val uDay = context.getString(R.string.unit_day)

        return when {
            days > 0L -> listOfNotNull(
                "${days}$uDay",
                "${hours}$uHour",
                if (mins > 0L) "${mins}$uMin" else null
            ).joinToString(" ")
            hours > 0L -> "${hours}$uHour ${mins}$uMin"
            mins > 0L -> "${mins}$uMin ${secs}$uSec"
            else -> "${secs}$uSec"
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val localized = AppLocaleManager.createLocalizedContext(
                applicationContext,
                (application as ChargerVoltageInfoApp).settingsStore.settings.value.languageCode
            )
            val channel = NotificationChannel(
                CHANNEL_ID,
                localized.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = localized.getString(R.string.notif_channel_desc)
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "power_monitor"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, PowerNotificationService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PowerNotificationService::class.java))
        }
    }
}
