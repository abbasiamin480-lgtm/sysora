package com.sysora.battery.monitor

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sysora.battery.R
import com.sysora.battery.data.model.BatteryChargeStatus
import com.sysora.battery.data.model.BatteryTelemetry
import com.sysora.battery.data.model.PluggedSource
import com.sysora.battery.data.model.TemperatureUnit
import com.sysora.battery.data.model.UserPreferences
import com.sysora.battery.ui.MainActivity
import java.util.Locale

/**
 * Evaluates battery telemetry against user alert thresholds and dispatches
 * Charge Limit & High-Temperature notifications with latching and cooldowns.
 */
class BatteryAlertManager(
    private val context: Context,
    private val stateStore: SessionStateStore
) {

    fun ensureChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val chargeChannel = NotificationChannel(
            CHANNEL_CHARGE_LIMIT,
            context.getString(R.string.channel_charge_limit_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_charge_limit_desc)
            enableVibration(true)
        }

        val thermalChannel = NotificationChannel(
            CHANNEL_HIGH_TEMP,
            context.getString(R.string.channel_high_temp_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_high_temp_desc)
            enableVibration(true)
        }

        manager.createNotificationChannel(chargeChannel)
        manager.createNotificationChannel(thermalChannel)
    }

    fun evaluateAndNotify(telemetry: BatteryTelemetry, prefs: UserPreferences) {
        evaluateChargeLimit(telemetry, prefs)
        evaluateHighTemperature(telemetry, prefs)
    }

    private fun evaluateChargeLimit(telemetry: BatteryTelemetry, prefs: UserPreferences) {
        val isPluggedCharging = telemetry.status == BatteryChargeStatus.CHARGING ||
            telemetry.status == BatteryChargeStatus.FULL ||
            telemetry.pluggedSource != PluggedSource.BATTERY

        if (!isPluggedCharging || telemetry.levelPercent <= prefs.chargeLimitPercent - 3) {
            if (stateStore.isChargeLimitNotified()) {
                stateStore.setChargeLimitNotified(false)
            }
            return
        }

        if (prefs.chargeLimitAlertEnabled &&
            telemetry.levelPercent >= prefs.chargeLimitPercent &&
            !stateStore.isChargeLimitNotified()
        ) {
            stateStore.setChargeLimitNotified(true)
            val locContext = localizedContext(prefs)
            postNotification(
                notificationId = NOTIFICATION_ID_CHARGE_LIMIT,
                channelId = CHANNEL_CHARGE_LIMIT,
                title = locContext.getString(
                    R.string.notif_charge_limit_title,
                    telemetry.levelPercent
                ),
                body = locContext.getString(
                    R.string.notif_charge_limit_body,
                    prefs.chargeLimitPercent
                )
            )
        }
    }

    private fun evaluateHighTemperature(telemetry: BatteryTelemetry, prefs: UserPreferences) {
        val tempC = telemetry.temperatureCelsius ?: return
        if (!prefs.highTempAlertEnabled) return

        val now = telemetry.timestampMillis
        val lastFired = stateStore.getLastThermalAlertTime()
        if (tempC >= prefs.highTempThresholdCelsius &&
            now - lastFired >= THERMAL_COOLDOWN_MS
        ) {
            stateStore.setLastThermalAlertTime(now)
            val locContext = localizedContext(prefs)
            val formattedTemp = if (prefs.temperatureUnit == TemperatureUnit.FAHRENHEIT) {
                String.format(Locale.US, "%.1f°F", tempC * 9.0 / 5.0 + 32.0)
            } else {
                String.format(Locale.US, "%.1f°C", tempC)
            }
            postNotification(
                notificationId = NOTIFICATION_ID_HIGH_TEMP,
                channelId = CHANNEL_HIGH_TEMP,
                title = locContext.getString(R.string.notif_high_temp_title, formattedTemp),
                body = locContext.getString(R.string.notif_high_temp_body)
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun postNotification(
        notificationId: Int,
        channelId: String,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels()

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_splash_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    private fun localizedContext(prefs: UserPreferences): Context {
        val locale = Locale(prefs.language.tag)
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return context.createConfigurationContext(config)
    }

    companion object {
        const val CHANNEL_CHARGE_LIMIT = "sysora_charge_alerts"
        const val CHANNEL_HIGH_TEMP = "sysora_thermal_alerts"
        private const val NOTIFICATION_ID_CHARGE_LIMIT = 1001
        private const val NOTIFICATION_ID_HIGH_TEMP = 1002
        private const val THERMAL_COOLDOWN_MS = 20 * 60 * 1000L

        fun hasNotificationPermission(context: Context): Boolean {
            val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
            if (!enabled) return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }
    }
}
