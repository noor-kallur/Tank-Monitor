package com.example.tankmonitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class TankViewModel : ViewModel() {
    private val _tankData = MutableStateFlow<TankData?>(null)
    val tankData: StateFlow<TankData?> = _tankData

    // Configuration for your tank (in cm)
    private val TANK_EMPTY_DISTANCE = 100f // Distance when tank is empty
    private val TANK_FULL_DISTANCE = 10f   // Distance when tank is full (sensor offset)

    private val _waterLevel = MutableStateFlow(0f)
    val waterLevel: StateFlow<Float> = _waterLevel

    private val _lastUpdated = MutableStateFlow<Long?>(null)
    val lastUpdated: StateFlow<Long?> = _lastUpdated

    private val apiService: TankApiService by lazy {
        Retrofit.Builder()
            .baseUrl("http://192.168.1.210/") // REPLACE with your ESP32's IP address
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TankApiService::class.java)
    }

    init {
        startDataPolling()
    }

    private fun startDataPolling() {
        viewModelScope.launch {
            while (true) {
                try {
                    val data = apiService.getTankData()
                    _tankData.value = data
                    
                    // Calculate level: 0.0 (empty) to 1.0 (full)
                    val rawLevel = (TANK_EMPTY_DISTANCE - data.distance) / (TANK_EMPTY_DISTANCE - TANK_FULL_DISTANCE)
                    _waterLevel.value = rawLevel.coerceIn(0f, 1f)
                    
                    // The App keeps track of time
                    _lastUpdated.value = System.currentTimeMillis()
                } catch (e: Exception) {
                    e.printStackTrace()
                    // Handle error (e.g., set error state)
                }
                delay(900) // Poll every 0.9 second
            }
        }
    }
}
