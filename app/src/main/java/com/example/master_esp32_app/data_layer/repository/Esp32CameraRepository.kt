package com.example.master_esp32_app.data_layer.repository

import com.example.master_esp32_app.data_layer.model.FanControlResponse
import com.example.master_esp32_app.data_layer.model.GasSensorResponse
import com.example.master_esp32_app.data_layer.model.MotorCommandResponse
import com.example.master_esp32_app.data_layer.network.Esp32NetworkClient
import com.google.gson.JsonSyntaxException
import com.google.gson.stream.MalformedJsonException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

object Esp32CameraRepository {

    const val DEFAULT_MOTOR_SPEED = 200
    const val DEFAULT_FAN_DUTY = 128
    const val FAN_MIN_ACTIVE_DUTY = 80
    const val DEFAULT_STREAM_PORT = 81

    private val VALID_MOTOR_DIRS = setOf("F", "B", "L", "R", "S")

    private val apiService get() = Esp32NetworkClient.apiService

    fun extractHost(ipAddress: String): String {
        return ipAddress.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
            .substringBefore(":")
            .trim()
    }

    fun buildCmdUrl(ipAddress: String, dir: String, speed: Int? = null): String {
        val host = extractHost(ipAddress)
        val normalizedDir = dir.trim().uppercase().let { if (it in VALID_MOTOR_DIRS) it else "S" }
        return if (speed != null) {
            val clampedSpeed = speed.coerceIn(0, 255)
            "http://$host/cmd?dir=$normalizedDir&speed=$clampedSpeed"
        } else {
            "http://$host/cmd?dir=$normalizedDir"
        }
    }

    fun buildFanUrl(ipAddress: String, speed: Int): String {
        val host = extractHost(ipAddress)
        val clampedSpeed = speed.coerceIn(0, 255)
        return "http://$host/fan?speed=$clampedSpeed"
    }

    fun buildGasUrl(ipAddress: String): String {
        val host = extractHost(ipAddress)
        return "http://$host/gas"
    }

    fun buildStreamUrl(ipAddress: String, port: Int = DEFAULT_STREAM_PORT): String {
        val host = extractHost(ipAddress)
        val safePort = if (port in 1..65535) port else DEFAULT_STREAM_PORT
        return "http://$host:$safePort/stream"
    }

    suspend fun sendMotorCommand(
        ipAddress: String,
        dir: String,
        speed: Int? = null
    ): Result<MotorCommandResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val host = extractHost(ipAddress)
                if (host.isEmpty()) return@withContext Result.failure(Exception("La dirección IP está vacía"))

                val urlString = buildCmdUrl(host, dir, speed)
                val response = apiService.sendMotorCommand(urlString)
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    Result.success(body)
                } else {
                    val errorMessage = parseMotorError(response.errorBody()?.string())
                        ?: "Error HTTP ${response.code()}"
                    Result.failure(Exception(errorMessage))
                }
            } catch (_: JsonSyntaxException) {
                Result.failure(Exception("Respuesta JSON inválida desde /cmd"))
            } catch (_: MalformedJsonException) {
                Result.failure(Exception("Respuesta JSON malformada desde /cmd"))
            } catch (_: IOException) {
                Result.failure(Exception("Tiempo de espera agotado / conexión cerrada por el ESP32"))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun setFanSpeed(
        ipAddress: String,
        speed: Int
    ): Result<FanControlResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val host = extractHost(ipAddress)
                if (host.isEmpty()) return@withContext Result.failure(Exception("La dirección IP está vacía"))

                val urlString = buildFanUrl(host, speed)
                val response = apiService.setFanSpeed(urlString)
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    Result.success(body)
                } else {
                    val errorMessage = parseFanError(response.errorBody()?.string())
                        ?: "Error HTTP ${response.code()}"
                    Result.failure(Exception(errorMessage))
                }
            } catch (_: JsonSyntaxException) {
                Result.failure(Exception("Respuesta JSON inválida desde /fan"))
            } catch (_: MalformedJsonException) {
                Result.failure(Exception("Respuesta JSON malformada desde /fan"))
            } catch (_: IOException) {
                Result.failure(Exception("Tiempo de espera agotado / conexión cerrada por el ESP32"))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private fun parseMotorError(errorJson: String?): String? {
        if (errorJson.isNullOrBlank()) return null
        return try {
            Esp32NetworkClient.lenientGson
                .fromJson(errorJson, MotorCommandResponse::class.java)
                ?.message
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseFanError(errorJson: String?): String? {
        if (errorJson.isNullOrBlank()) return null
        return try {
            Esp32NetworkClient.lenientGson
                .fromJson(errorJson, FanControlResponse::class.java)
                ?.message
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchGasSensorData(ipAddress: String): Result<GasSensorResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val host = extractHost(ipAddress)
                if (host.isEmpty()) return@withContext Result.failure(Exception("La dirección IP está vacía"))

                val urlString = buildGasUrl(host)
                val response = apiService.getGasSensorData(urlString)
                val body = response.body()

                if (response.isSuccessful && body != null) {
                    Result.success(body)
                } else {
                    Result.failure(Exception("Error HTTP ${response.code()}"))
                }
            } catch (_: JsonSyntaxException) {
                Result.failure(Exception("Formato JSON inválido del sensor"))
            } catch (_: MalformedJsonException) {
                Result.failure(Exception("JSON malformado (sensor desconectado)"))
            } catch (_: IOException) {
                Result.failure(Exception("Tiempo de espera agotado / socket del ESP32 ocupado"))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
