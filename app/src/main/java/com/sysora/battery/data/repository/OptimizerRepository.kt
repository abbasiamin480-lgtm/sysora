package com.sysora.battery.data.repository

import com.sysora.battery.optimizer.AppScannerDataSource
import com.sysora.battery.optimizer.OptimizationScanResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface OptimizerRepository {
    val scanResult: StateFlow<OptimizationScanResult>
    suspend fun refreshScan(isMockMode: Boolean, tempCelsius: Double?)
    suspend fun runOptimizeNow(isMockMode: Boolean, tempCelsius: Double?)
}

class DefaultOptimizerRepository(
    private val scannerDataSource: AppScannerDataSource
) : OptimizerRepository {

    private val _scanResult = MutableStateFlow(OptimizationScanResult())
    override val scanResult: StateFlow<OptimizationScanResult> = _scanResult.asStateFlow()

    override suspend fun refreshScan(isMockMode: Boolean, tempCelsius: Double?) {
        _scanResult.update { it.copy(isScanning = true) }
        val result = runCatching {
            scannerDataSource.scan(isMockMode = isMockMode, tempCelsius = tempCelsius)
        }.getOrElse {
            _scanResult.value.copy(isScanning = false)
        }
        _scanResult.value = result.copy(
            cleanedCachedProcessesCount = _scanResult.value.cleanedCachedProcessesCount,
            lastOptimizedTimestampMillis = _scanResult.value.lastOptimizedTimestampMillis
        )
    }

    override suspend fun runOptimizeNow(isMockMode: Boolean, tempCelsius: Double?) {
        val currentApps = _scanResult.value.heavyApps
        _scanResult.update { it.copy(isOptimizing = true) }
        val updated = runCatching {
            scannerDataSource.optimizeNow(
                currentApps = currentApps,
                isMockMode = isMockMode,
                tempCelsius = tempCelsius
            )
        }.getOrElse {
            _scanResult.value.copy(isOptimizing = false)
        }
        _scanResult.value = updated
    }
}
