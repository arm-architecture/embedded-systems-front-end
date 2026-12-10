package com.example.master_esp32_app.data_layer.model

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class GasSensorResponse(
    @SerializedName("raw") val raw: Int = 0,
    @SerializedName("pin_v") val pinV: Double = 0.0,
    @SerializedName("sensor_v") val sensorV: Double = 0.0,
    @SerializedName("alert") val alert: Boolean = false
) {
    fun calculatePercentage(): Int {
        if (raw <= 0) return 0
        // El ESP32 utiliza una resolución ADC de 12 bits (0..4095)
        val pct = (raw.toDouble() / 4095.0 * 100.0).toInt()
        return pct.coerceIn(0, 100)
    }
}
