package com.sysora.battery.data.source

import com.sysora.battery.data.model.BatteryChargeStatus
import com.sysora.battery.data.model.ChargerSpeed
import com.sysora.battery.data.model.PluggedSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TelemetryNormalizerTest {

    @Test
    fun `normalizeCurrentMa handles microamperes and aligns sign with status`() {
        val charging = TelemetryNormalizer.normalizeCurrentMa(
            rawCurrent = -3_250_000L, // some OEMs invert sign in µA
            status = BatteryChargeStatus.CHARGING
        )
        assertEquals(3250.0, charging!!, 0.01)

        val discharging = TelemetryNormalizer.normalizeCurrentMa(
            rawCurrent = 650_000L,
            status = BatteryChargeStatus.DISCHARGING
        )
        assertEquals(-650.0, discharging!!, 0.01)
    }

    @Test
    fun `normalizeCurrentMa handles OEMs reporting milliamperes directly`() {
        val oemMilli = TelemetryNormalizer.normalizeCurrentMa(
            rawCurrent = 2_400L,
            status = BatteryChargeStatus.CHARGING
        )
        assertEquals(2400.0, oemMilli!!, 0.01)
    }

    @Test
    fun `normalizeCurrentMa rejects sentinel values`() {
        assertNull(
            TelemetryNormalizer.normalizeCurrentMa(
                Int.MIN_VALUE.toLong(),
                BatteryChargeStatus.CHARGING
            )
        )
        assertNull(
            TelemetryNormalizer.normalizeCurrentMa(
                Long.MIN_VALUE,
                BatteryChargeStatus.DISCHARGING
            )
        )
    }

    @Test
    fun `normalizeVoltageVolts converts mV uV and V safely`() {
        assertEquals(4.28, TelemetryNormalizer.normalizeVoltageVolts(4280)!!, 0.001)
        assertEquals(4.0, TelemetryNormalizer.normalizeVoltageVolts(4)!!, 0.001)
        assertEquals(4.35, TelemetryNormalizer.normalizeVoltageVolts(4_350_000)!!, 0.001)
        assertNull(TelemetryNormalizer.normalizeVoltageVolts(0))
        assertNull(TelemetryNormalizer.normalizeVoltageVolts(-1))
    }

    @Test
    fun `normalizeTemperatureCelsius converts tenths of degree`() {
        assertEquals(33.7, TelemetryNormalizer.normalizeTemperatureCelsius(337)!!, 0.01)
        assertNull(TelemetryNormalizer.normalizeTemperatureCelsius(Int.MIN_VALUE))
    }

    @Test
    fun `calculatePowerWatts and classifyChargerSpeed compute expected tiers`() {
        val wattsFast = TelemetryNormalizer.calculatePowerWatts(4.30, 6000.0)!!
        assertEquals(25.8, wattsFast, 0.01)
        assertEquals(
            ChargerSpeed.FAST,
            TelemetryNormalizer.classifyChargerSpeed(
                BatteryChargeStatus.CHARGING,
                PluggedSource.AC,
                wattsFast
            )
        )

        assertEquals(
            ChargerSpeed.SUPER_FAST,
            TelemetryNormalizer.classifyChargerSpeed(
                BatteryChargeStatus.CHARGING,
                PluggedSource.AC,
                65.0
            )
        )
        assertEquals(
            ChargerSpeed.SLOW,
            TelemetryNormalizer.classifyChargerSpeed(
                BatteryChargeStatus.CHARGING,
                PluggedSource.USB,
                2.5
            )
        )
        assertEquals(
            ChargerSpeed.IDLE,
            TelemetryNormalizer.classifyChargerSpeed(
                BatteryChargeStatus.DISCHARGING,
                PluggedSource.BATTERY,
                3.2
            )
        )
    }
}
