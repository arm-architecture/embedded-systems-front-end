package com.example.master_esp32_app.data_layer.model

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class FanControlResponse(
    @SerializedName("status") val status: String = "",
    @SerializedName("requested_duty") val requestedDuty: Int = 0,
    @SerializedName("applied_duty") val appliedDuty: Int = 0,
    @SerializedName("message") val message: String? = null
)
