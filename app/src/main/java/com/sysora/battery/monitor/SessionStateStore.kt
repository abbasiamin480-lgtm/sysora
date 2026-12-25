package com.sysora.battery.monitor

import android.content.Context

data class SessionSampleState(
    val lastSampleTimeMillis: Long,
    val lastSampleLevelPercent: Int,
    val lastSampleWasScreenOn: Boolean,
    val lastSampleWasPlugged: Boolean
)

/**
 * Persists lightweight sample checkpoints and alert cooldown/latch flags across process restarts
 * so drain attribution and notifications stay accurate without a background service.
 */
class SessionStateStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun read(): SessionSampleState? {
        if (!prefs.contains(KEY_LAST_TIME)) return null
        return SessionSampleState(
            lastSampleTimeMillis = prefs.getLong(KEY_LAST_TIME, 0L),
            lastSampleLevelPercent = prefs.getInt(KEY_LAST_LEVEL, -1),
            lastSampleWasScreenOn = prefs.getBoolean(KEY_LAST_SCREEN_ON, true),
            lastSampleWasPlugged = prefs.getBoolean(KEY_LAST_PLUGGED, false)
        )
    }

    fun write(state: SessionSampleState) {
        prefs.edit()
            .putLong(KEY_LAST_TIME, state.lastSampleTimeMillis)
            .putInt(KEY_LAST_LEVEL, state.lastSampleLevelPercent)
            .putBoolean(KEY_LAST_SCREEN_ON, state.lastSampleWasScreenOn)
            .putBoolean(KEY_LAST_PLUGGED, state.lastSampleWasPlugged)
            .apply()
    }

    fun isChargeLimitNotified(): Boolean = prefs.getBoolean(KEY_CHARGE_LIMIT_NOTIFIED, false)

    fun setChargeLimitNotified(notified: Boolean) {
        prefs.edit().putBoolean(KEY_CHARGE_LIMIT_NOTIFIED, notified).apply()
    }

    fun getLastThermalAlertTime(): Long = prefs.getLong(KEY_LAST_THERMAL_ALERT_MS, 0L)

    fun setLastThermalAlertTime(timestampMillis: Long) {
        prefs.edit().putLong(KEY_LAST_THERMAL_ALERT_MS, timestampMillis).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "sysora_session_state"
        const val KEY_LAST_TIME = "last_time_ms"
        const val KEY_LAST_LEVEL = "last_level_pct"
        const val KEY_LAST_SCREEN_ON = "last_screen_on"
        const val KEY_LAST_PLUGGED = "last_plugged"
        const val KEY_CHARGE_LIMIT_NOTIFIED = "charge_limit_notified"
        const val KEY_LAST_THERMAL_ALERT_MS = "last_thermal_alert_ms"
    }
}
