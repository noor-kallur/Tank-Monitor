package com.example.tankmonitor

import retrofit2.http.GET

data class TankData(
    val distance: Float // Distance in cm from the sensor
)

interface TankApiService {
    @GET("status") // Change this to your ESP32's endpoint
    suspend fun getTankData(): TankData
}
