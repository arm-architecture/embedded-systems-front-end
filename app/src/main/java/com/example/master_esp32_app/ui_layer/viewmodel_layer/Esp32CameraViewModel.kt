package com.example.master_esp32_app.ui_layer.viewmodel_layer

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.master_esp32_app.data_layer.model.Esp32StatusResponse
import com.example.master_esp32_app.data_layer.model.GasSensorResponse
import com.example.master_esp32_app.data_layer.repository.Esp32CameraRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class Esp32CameraViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = Esp32CameraRepository

    private val prefs = application.getSharedPreferences("esp32_network_prefs", Context.MODE_PRIVATE)

    private val initialIp = prefs.getString("KEY_IP_ADDRESS", "192.168.1.100") ?: "192.168.1.100"
    private val initialPort = prefs.getInt("KEY_STREAM_PORT", Esp32CameraRepository.DEFAULT_STREAM_PORT)
    private val initialMotorSpeed = prefs.getInt("KEY_MOTOR_SPEED", Esp32CameraRepository.DEFAULT_MOTOR_SPEED)

    private val _ipAddress = MutableStateFlow(initialIp)
    val ipAddress: StateFlow<String> = _ipAddress.asStateFlow()

    private val _streamPort = MutableStateFlow(initialPort)
    val streamPort: StateFlow<Int> = _streamPort.asStateFlow()

    private val _streamUrl = MutableStateFlow<String?>(null)
    val streamUrl: StateFlow<String?> = _streamUrl.asStateFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _commandStatus = MutableStateFlow("Listo")
    val commandStatus: StateFlow<String> = _commandStatus.asStateFlow()

    private val _motorSpeed = MutableStateFlow(initialMotorSpeed.coerceIn(0, 255))
    val motorSpeed: StateFlow<Int> = _motorSpeed.asStateFlow()

    private val _fanRequestedDuty = MutableStateFlow(Esp32CameraRepository.DEFAULT_FAN_DUTY)
    val fanRequestedDuty: StateFlow<Int> = _fanRequestedDuty.asStateFlow()

    private val _fanAppliedDuty = MutableStateFlow(Esp32CameraRepository.DEFAULT_FAN_DUTY)
    val fanAppliedDuty: StateFlow<Int> = _fanAppliedDuty.asStateFlow()

    private var lastNonZeroFanDuty: Int = Esp32CameraRepository.DEFAULT_FAN_DUTY

    private val _gasSensorLevel = MutableStateFlow(0)
    val gasSensorLevel: StateFlow<Int> = _gasSensorLevel.asStateFlow()

    private val _gasSensorData = MutableStateFlow<GasSensorResponse?>(null)
    val gasSensorData: StateFlow<GasSensorResponse?> = _gasSensorData.asStateFlow()

    private val _esp32StatusData = MutableStateFlow<Esp32StatusResponse?>(null)
    val esp32StatusData: StateFlow<Esp32StatusResponse?> = _esp32StatusData.asStateFlow()

    private var gasPollingJob: Job? = null
    private var motorCommandJob: Job? = null
    private var fanCommandJob: Job? = null

    init {
        startGasSensorPolling()
        fetchStatus()
    }

    fun updateIpAddress(ip: String) {
        val trimmed = ip.trim()
        if (_ipAddress.value == trimmed) return
        _ipAddress.value = trimmed
        prefs.edit().putString("KEY_IP_ADDRESS", trimmed).apply()
    }

    fun updateStreamPort(port: Int) {
        val safePort = if (port in 1..65535) port else Esp32CameraRepository.DEFAULT_STREAM_PORT
        if (_streamPort.value == safePort) return
        _streamPort.value = safePort
        prefs.edit().putInt("KEY_STREAM_PORT", safePort).apply()
    }

    fun updateMotorSpeed(speed: Int) {
        val clamped = speed.coerceIn(0, 255)
        if (_motorSpeed.value == clamped) return
        _motorSpeed.value = clamped
        prefs.edit().putInt("KEY_MOTOR_SPEED", clamped).apply()
    }

    fun toggleStream() {
        val host = repository.extractHost(_ipAddress.value)
        if (host.isBlank()) {
            _commandStatus.value = "Ingresa la dirección IP"
            return
        }

        if (_isStreaming.value) {
            _isStreaming.value = false
            _streamUrl.value = null
            _commandStatus.value = "Transmisión detenida"
        } else {
            val url = repository.buildStreamUrl(host, _streamPort.value)
            _streamUrl.value = url
            _isStreaming.value = true
            _commandStatus.value = "Transmitiendo desde $url"
            refreshGasSensor()
        }
    }

    fun startGasSensorPolling() {
        gasPollingJob?.cancel()
        gasPollingJob = viewModelScope.launch {
            while (isActive) {
                try {
                    fetchGasSensorData(reportErrors = false)
                } catch (_: Exception) {
                    // Ignorar advertencias de sondeo transitorias
                }
                delay(10_000L) // Coincide con GAS_REPORT_INTERVAL_US (10s) en el ESP32
            }
        }
    }

    fun refreshGasSensor() {
        viewModelScope.launch {
            _commandStatus.value = "Leyendo sensor de gas MQ-2..."
            fetchGasSensorData(reportErrors = true)
        }
    }

    fun fetchStatus() {
        viewModelScope.launch {
            _commandStatus.value = "Buscando ESP32 en la LAN por MAC (${Esp32CameraRepository.TARGET_ESP32_MAC})..."
            var targetIp = repository.findIpByMac()
            if (targetIp.isNullOrBlank()) {
                _commandStatus.value = "Escaneando red local por ARP para MAC f0:16:1d:41:a0:6c..."
                targetIp = repository.discoverEsp32Ip()
            }

            val queryIp = targetIp?.takeIf { it.isNotBlank() } ?: _ipAddress.value
            if (targetIp != null && targetIp != _ipAddress.value) {
                updateIpAddress(targetIp)
            }

            _commandStatus.value = "Consultando /status en $queryIp..."
            val result = repository.fetchEsp32Status(queryIp)
            result.onSuccess { response ->
                _esp32StatusData.value = response
                val ip = response.getEffectiveIp().ifBlank { queryIp }
                _commandStatus.value = "ESP32 encontrado en IP: $ip (MAC: ${Esp32CameraRepository.TARGET_ESP32_MAC})"
            }.onFailure { err ->
                _commandStatus.value = "Error al consultar /status en $queryIp: ${err.localizedMessage ?: "Desconocido"}"
            }
        }
    }

    private suspend fun fetchGasSensorData(reportErrors: Boolean) {
        val host = repository.extractHost(_ipAddress.value)
        if (host.isBlank()) {
            if (reportErrors) _commandStatus.value = "Ingresa la dirección IP"
            return
        }

        val result = repository.fetchGasSensorData(host)
        result.onSuccess { response ->
            _gasSensorData.value = response
            _gasSensorLevel.value = response.calculatePercentage()
            if (reportErrors) {
                val alertaTexto = if (response.alert) "SÍ" else "NO"
                _commandStatus.value = "Gas actualizado: ADC=${response.raw}, alerta=$alertaTexto"
            }
        }.onFailure { err ->
            if (reportErrors) {
                _commandStatus.value = "Error al leer gas: ${err.localizedMessage ?: "Error desconocido"}"
            }
        }
    }

    fun sendMotorCommand(dir: String, speedOverride: Int? = null) {
        val normalizedDir = dir.trim().uppercase()
        val effectiveSpeed = if (normalizedDir == "S") null else (speedOverride ?: _motorSpeed.value)

        motorCommandJob?.cancel()
        motorCommandJob = viewModelScope.launch {
            val result = repository.sendMotorCommand(_ipAddress.value, normalizedDir, effectiveSpeed)
            result.onSuccess { resp ->
                _commandStatus.value = if (resp.dir == "S") {
                    "Motores detenidos"
                } else {
                    "Motor ${resp.dir} a PWM ${resp.speed}"
                }
            }.onFailure { err ->
                _commandStatus.value = "Error en motores: ${err.localizedMessage ?: "Error desconocido"}"
            }
        }
    }

    fun setFanDuty(duty: Int) {
        val clamped = duty.coerceIn(0, 255)
        fanCommandJob?.cancel()
        fanCommandJob = viewModelScope.launch {
            _commandStatus.value = "Ajustando PWM del ventilador a $clamped..."
            val result = repository.setFanSpeed(_ipAddress.value, clamped)
            result.onSuccess { resp ->
                _fanRequestedDuty.value = resp.requestedDuty
                _fanAppliedDuty.value = resp.appliedDuty
                if (resp.appliedDuty > 0) {
                    lastNonZeroFanDuty = resp.appliedDuty
                }
                _commandStatus.value = if (resp.appliedDuty == 0) {
                    "Ventilador APAGADO"
                } else {
                    "Ventilador PWM: ${resp.appliedDuty}/255"
                }
            }.onFailure { err ->
                _commandStatus.value = "Error en ventilador: ${err.localizedMessage ?: "Error desconocido"}"
            }
        }
    }

    fun toggleFan() {
        val nextDuty = if (_fanAppliedDuty.value > 0) {
            0
        } else {
            if (lastNonZeroFanDuty > 0) lastNonZeroFanDuty else 128
        }
        setFanDuty(nextDuty)
    }

    override fun onCleared() {
        gasPollingJob?.cancel()
        motorCommandJob?.cancel()
        fanCommandJob?.cancel()
        super.onCleared()
    }
}
