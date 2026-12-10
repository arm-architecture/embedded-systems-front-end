package com.example.master_esp32_app.data_layer.network

import com.example.master_esp32_app.data_layer.model.FanControlResponse
import com.example.master_esp32_app.data_layer.model.GasSensorResponse
import com.example.master_esp32_app.data_layer.model.MotorCommandResponse
import com.example.master_esp32_app.data_layer.model.Esp32StatusResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Url

interface Esp32ApiService {

    @GET
    suspend fun sendMotorCommand(@Url url: String): Response<MotorCommandResponse>

    @GET
    suspend fun setFanSpeed(@Url url: String): Response<FanControlResponse>

    @GET
    suspend fun getGasSensorData(@Url url: String): Response<GasSensorResponse>

    @GET
    suspend fun getEsp32Status(@Url url: String): Response<Esp32StatusResponse>
}
