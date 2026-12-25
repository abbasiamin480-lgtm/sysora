package com.sysora.battery.data.source

import android.annotation.SuppressLint
import android.content.Context

/**
 * Safely attempts to read factory battery design capacity (mAh) via Android's internal PowerProfile.
 * Falls back cleanly to null on restricted OEM ROMs or emulators.
 */
object DesignCapacityDetector {

    private const val POWER_PROFILE_CLASS = "com.android.internal.os.PowerProfile"
    private const val MIN_VALID_MAH = 800
    private const val MAX_VALID_MAH = 20_000

    @SuppressLint("PrivateApi")
    fun detectDesignCapacityMah(context: Context): Int? = runCatching {
        val powerProfileClass = Class.forName(POWER_PROFILE_CLASS)
        val constructor = powerProfileClass.getConstructor(Context::class.java)
        val instance = constructor.newInstance(context.applicationContext)
        val method = powerProfileClass.getMethod("getBatteryCapacity")
        val rawMah = (method.invoke(instance) as? Number)?.toDouble() ?: return@runCatching null
        val rounded = rawMah.toInt()
        rounded.takeIf { it in MIN_VALID_MAH..MAX_VALID_MAH }
    }.getOrNull()
}
