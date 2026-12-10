package com.example.master_esp32_app.data_layer.model

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class MotorCommandResponse(
    @SerializedName("status") val status: String = "",
    @SerializedName("dir") val dir: String = "",
    @SerializedName("speed") val speed: Int = 0,
    @SerializedName("message") val message: String? = null
)
