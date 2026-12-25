package com.sysora.battery.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.sysora.battery.BuildConfig
import com.sysora.battery.analytics.BatteryHealthEngine
import com.sysora.battery.data.repository.HistoryRepository
import com.sysora.battery.data.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant

/**
 * Exports 30-day battery sessions & health analytics to a shareable JSON file via FileProvider.
 * Requires zero external storage permissions.
 */
class BatteryReportExporter(
    private val context: Context,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository
) {

    suspend fun createShareIntent(): Intent = withContext(Dispatchers.IO) {
        val history = historyRepository.observeHistory(days = 30L).first()
        val prefs = settingsRepository.preferences.value
        val analysis = BatteryHealthEngine.analyze(
            chargeSessions = history.chargeSessions,
            dischargeSessions = history.dischargeSessions,
            dailySummaries = history.dailySummaries,
            designCapacityMah = prefs.effectiveDesignCapacityMah,
            isDualCellBattery = prefs.isDualCellBattery
        )

        val root = JSONObject().apply {
            put("app", "Sysora")
            put("version", BuildConfig.VERSION_NAME)
            put("exportedAt", Instant.now().toString())

            put("configuration", JSONObject().apply {
                put("designCapacityMah", prefs.effectiveDesignCapacityMah)
                put("isDualCellBattery", prefs.isDualCellBattery)
                put("chargeLimitAlertEnabled", prefs.chargeLimitAlertEnabled)
                put("chargeLimitPercent", prefs.chargeLimitPercent)
                put("highTempAlertEnabled", prefs.highTempAlertEnabled)
                put("highTempThresholdCelsius", prefs.highTempThresholdCelsius)
            })

            put("healthSummary", JSONObject().apply {
                put("estimatedCapacityMah", analysis.estimatedCapacityMah ?: JSONObject.NULL)
                put("estimatedHealthPercent", analysis.estimatedHealthPercent ?: JSONObject.NULL)
                put("confidenceLevel", analysis.confidenceLevel.name)
                put("validCalibrationSessions", analysis.validCalibrationSessions)
                put("avgDailyChargeCycles", analysis.avgDailyChargeCycles ?: JSONObject.NULL)
                put("avgChargingTempCelsius", analysis.avgChargingTempCelsius ?: JSONObject.NULL)
                put("avgScreenOnDrainPerHour", history.avgScreenOnDrainPerHour ?: JSONObject.NULL)
                put("avgScreenOffDrainPerHour", history.avgScreenOffDrainPerHour ?: JSONObject.NULL)
            })

            put("chargeSessions", JSONArray().apply {
                history.chargeSessions.forEach { session ->
                    put(JSONObject().apply {
                        put("id", session.id)
                        put("startTimeMillis", session.startTimeMillis)
                        put("endTimeMillis", session.endTimeMillis ?: JSONObject.NULL)
                        put("startLevelPercent", session.startLevelPercent)
                        put("endLevelPercent", session.endLevelPercent)
                        put("mahAddedEstimated", session.mahAddedEstimated ?: JSONObject.NULL)
                        put("averageWatts", session.averageWatts ?: JSONObject.NULL)
                        put("peakWatts", session.peakWatts ?: JSONObject.NULL)
                        put("peakTemperatureCelsius", session.peakTemperatureCelsius ?: JSONObject.NULL)
                        put("pluggedSource", session.pluggedSource)
                        put("chargerSpeed", session.chargerSpeed)
                        put("isMockData", session.isMockData)
                    })
                }
            })

            put("dischargeSessions", JSONArray().apply {
                history.dischargeSessions.forEach { session ->
                    put(JSONObject().apply {
                        put("id", session.id)
                        put("startTimeMillis", session.startTimeMillis)
                        put("endTimeMillis", session.endTimeMillis ?: JSONObject.NULL)
                        put("startLevelPercent", session.startLevelPercent)
                        put("endLevelPercent", session.endLevelPercent)
                        put("durationMillis", session.durationMillis)
                        put("screenOnDrainRatePerHour", session.screenOnDrainRatePerHour ?: JSONObject.NULL)
                        put("screenOffDrainRatePerHour", session.screenOffDrainRatePerHour ?: JSONObject.NULL)
                        put("peakTemperatureCelsius", session.peakTemperatureCelsius ?: JSONObject.NULL)
                        put("isMockData", session.isMockData)
                    })
                }
            })
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val exportFile = File(exportDir, "sysora_battery_report.json")
        exportFile.writeText(root.toString(2))

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            exportFile
        )

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Sysora Battery Health Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(sendIntent, null)
    }
}
