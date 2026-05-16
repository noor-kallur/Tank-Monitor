package com.example.tankmonitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

data class HistoryEntry(val level: Float, val timestamp: Long)

class TankViewModel : ViewModel() {
    private val _tankData = MutableStateFlow<TankData?>(null)
    val tankData: StateFlow<TankData?> = _tankData

    private val _waterLevel = MutableStateFlow(0f)
    val waterLevel: StateFlow<Float> = _waterLevel

    private val _lastUpdated = MutableStateFlow<Long?>(null)
    val lastUpdated: StateFlow<Long?> = _lastUpdated

    // History
    private val _history = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val history: StateFlow<List<HistoryEntry>> = _history

    // Settings (Default values)
    var lowLevelThreshold = MutableStateFlow(0.2f)
    var rapidDropThreshold = MutableStateFlow(0.05f) // 5% drop
    var notificationsEnabled = MutableStateFlow(true)
    var alertSoundEnabled = MutableStateFlow(true)

    // Configuration for your tank (in cm)
    private var TANK_EMPTY_DISTANCE = 100f
    private var TANK_FULL_DISTANCE = 10f

    private var pollingJob: Job? = null
    
    private val apiService: TankApiService by lazy {
        Retrofit.Builder()
            .baseUrl("http://192.168.1.210/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TankApiService::class.java)
    }

    init {
        startDataPolling()
    }

    fun refreshData() {
        viewModelScope.launch {
            fetchLatestData()
        }
    }

    private fun startDataPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (true) {
                fetchLatestData()
                delay(500)
            }
        }
    }

    private suspend fun fetchLatestData() {
        try {
            val data = apiService.getTankData()
            val oldLevel = _waterLevel.value
            
            // Calculate level
            val rawLevel = (TANK_EMPTY_DISTANCE - data.distance) / (TANK_EMPTY_DISTANCE - TANK_FULL_DISTANCE)
            val newLevel = rawLevel.coerceIn(0f, 1f)
            
            _tankData.value = data
            _waterLevel.value = newLevel
            val now = System.currentTimeMillis()
            _lastUpdated.value = now

            // Check for Alerts
            checkAlerts(oldLevel, newLevel)

            // Update History if diff > 5%
            val lastEntryLevel = _history.value.lastOrNull()?.level ?: -1f
            if (Math.abs(newLevel - lastEntryLevel) >= 0.05f) {
                _history.value = _history.value + HistoryEntry(newLevel, now)
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun checkAlerts(oldLevel: Float, newLevel: Float) {
        if (!notificationsEnabled.value) return

        // Rapid Drop Alert
        if (oldLevel - newLevel >= rapidDropThreshold.value && oldLevel > newLevel) {
            triggerAlert("Rapid Water Drop Detected!")
        }

        // Low Level Alert
        if (newLevel <= lowLevelThreshold.value && oldLevel > lowLevelThreshold.value) {
            triggerAlert("Water Level is Critically Low!")
        }
    }

    private fun triggerAlert(message: String) {
        // In a real app, we'd trigger a system notification here
        println("ALERT: $message")
    }
}
