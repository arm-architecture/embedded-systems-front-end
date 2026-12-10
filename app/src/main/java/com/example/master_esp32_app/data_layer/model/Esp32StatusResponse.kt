package com.example.master_esp32_app.data_layer.model

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class Esp32StatusResponse(
    @SerializedName("status") val status: String = "",
    @SerializedName("ip") val ip: String = "",
    @SerializedName("sta_ip") val staIp: String = "",
    @SerializedName("ip_address") val ipAddress: String = "",
    @SerializedName("rssi") val rssi: Int = 0,
    @SerializedName("message") val message: String? = null
) {
    fun getEffectiveIp(): String {
        return when {
            ip.isNotBlank() -> ip
            staIp.isNotBlank() -> staIp
            ipAddress.isNotBlank() -> ipAddress
            else -> ""
        }
    }
}
