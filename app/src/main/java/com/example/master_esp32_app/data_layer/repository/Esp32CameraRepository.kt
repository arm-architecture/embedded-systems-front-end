package com.example.master_esp32_app.data_layer.repository

import com.example.master_esp32_app.data_layer.model.Esp32StatusResponse
import com.example.master_esp32_app.data_layer.model.FanControlResponse
import com.example.master_esp32_app.data_layer.model.GasSensorResponse
import com.example.master_esp32_app.data_layer.model.MotorCommandResponse
import com.example.master_esp32_app.data_layer.network.Esp32NetworkClient
import com.google.gson.JsonSyntaxException
import com.google.gson.stream.MalformedJsonException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.IOException

object Esp32CameraRepository {

    const val DEFAULT_MOTOR_SPEED = 200
    const val DEFAULT_FAN_DUTY = 128
    const val DEFAULT_STREAM_PORT = 81
    const val TARGET_ESP32_MAC = "f0:16:1d:41:a0:6c"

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

    fun buildStatusUrl(ipAddress: String): String {
        val host = extractHost(ipAddress)
        return "http://$host/status"
    }

    fun buildStreamUrl(ipAddress: String, port: Int = DEFAULT_STREAM_PORT): String {
        val host = extractHost(ipAddress)
        val safePort = if (port in 1..65535) port else DEFAULT_STREAM_PORT
        return "http://$host:$safePort/stream"
    }

    fun findIpByMac(targetMac: String = TARGET_ESP32_MAC): String? {
        try {
            java.io.BufferedReader(java.io.FileReader("/proc/net/arp")).use { reader ->
                var line = reader.readLine() // header
                while (line != null) {
                    val tokens = line.split(Regex("\\s+"))
                    if (tokens.size >= 4) {
                        val ip = tokens[0]
                        val mac = tokens[3]
                        if (mac.equals(targetMac, ignoreCase = true) && ip != "0.0.0.0") {
                            return ip
                        }
                    }
                    line = reader.readLine()
                }
            }
        } catch (_: Exception) {
        }
        return null
    }

    suspend fun discoverEsp32Ip(): String? {
        return withContext(Dispatchers.IO) {
            val cachedIp = findIpByMac(TARGET_ESP32_MAC)
            if (cachedIp != null) return@withContext cachedIp

            val subnetPrefix = getLocalSubnetPrefix() ?: "192.168.1"
            coroutineScope {
                val deferreds = (1..254).map { i ->
                    async(Dispatchers.IO) {
                        val testIp = "$subnetPrefix.$i"
                        try {
                            val url = "http://$testIp/status"
                            val response = Esp32NetworkClient.okHttpClient.newCall(
                                okhttp3.Request.Builder().url(url).get().build()
                            ).execute()
                            if (response.isSuccessful) {
                                response.close()
                                return@async testIp
                            }
                            response.close()
                        } catch (_: Exception) {
                        }
                        null
                    }
                }

                for (deferred in deferreds) {
                    val foundIp = deferred.await()
                    if (foundIp != null) {
                        return@coroutineScope foundIp
                    }
                }
                null
            }
        }
    }

    private fun getLocalSubnetPrefix(): String? {
        try {
            val interfaces = java.net.NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val intf = interfaces.nextElement()
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is java.net.Inet4Address) {
                        val hostAddress = addr.hostAddress ?: continue
                        val lastDot = hostAddress.lastIndexOf('.')
                        if (lastDot > 0) {
                            return hostAddress.substring(0, lastDot)
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        return null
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

    suspend fun fetchEsp32Status(ipAddress: String): Result<Esp32StatusResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val host = extractHost(ipAddress)
                if (host.isEmpty()) return@withContext Result.failure(Exception("La dirección IP está vacía"))

                val urlString = buildStatusUrl(host)
                val response = apiService.getEsp32Status(urlString)
                val body = response.body()

                if (response.isSuccessful && body != null) {
                    Result.success(body)
                } else {
                    Result.failure(Exception("Error HTTP ${response.code()}"))
                }
            } catch (_: JsonSyntaxException) {
                Result.failure(Exception("Formato JSON inválido de estado"))
            } catch (_: MalformedJsonException) {
                Result.failure(Exception("JSON malformado en estado"))
            } catch (_: IOException) {
                Result.failure(Exception("Tiempo de espera agotado / sin conexión al ESP32"))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
