package com.example.master_esp32_app

import com.example.master_esp32_app.data_layer.model.Esp32StatusResponse
import com.example.master_esp32_app.data_layer.model.FanControlResponse
import com.example.master_esp32_app.data_layer.model.GasSensorResponse
import com.example.master_esp32_app.data_layer.model.MotorCommandResponse
import com.example.master_esp32_app.data_layer.network.Esp32NetworkClient
import com.example.master_esp32_app.data_layer.repository.Esp32CameraRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Esp32ApiRepositoryTest {

    @Test
    fun extractHost_stripsSchemePortAndPath() {
        assertEquals("192.168.1.50", Esp32CameraRepository.extractHost("192.168.1.50"))
        assertEquals("192.168.1.50", Esp32CameraRepository.extractHost("http://192.168.1.50:81/stream"))
        assertEquals("192.168.1.50", Esp32CameraRepository.extractHost("  https://192.168.1.50/  "))
    }

    @Test
    fun targetMacAddress_isCorrect() {
        assertEquals("f0:16:1d:41:a0:6c", Esp32CameraRepository.TARGET_ESP32_MAC)
    }

    @Test
    fun buildUrls_matchTrackedRobotEndpoints() {
        assertEquals(
            "http://192.168.1.50/cmd?dir=F&speed=200",
            Esp32CameraRepository.buildCmdUrl("192.168.1.50:81", "f", 200)
        )
        assertEquals(
            "http://192.168.1.50/cmd?dir=S",
            Esp32CameraRepository.buildCmdUrl("192.168.1.50", "invalid")
        )
        assertEquals(
            "http://192.168.1.50/fan?speed=128",
            Esp32CameraRepository.buildFanUrl("http://192.168.1.50", 128)
        )
        assertEquals(
            "http://192.168.1.50/fan?speed=255",
            Esp32CameraRepository.buildFanUrl("192.168.1.50", 999)
        )
        assertEquals(
            "http://192.168.1.50/gas",
            Esp32CameraRepository.buildGasUrl("192.168.1.50")
        )
        assertEquals(
            "http://192.168.1.50/status",
            Esp32CameraRepository.buildStatusUrl("192.168.1.50")
        )
        assertEquals(
            "http://192.168.1.50:81/stream",
            Esp32CameraRepository.buildStreamUrl("192.168.1.50", 81)
        )
    }

    @Test
    fun gasSensorResponse_calculates12BitAdcPercentageMonotonically() {
        assertEquals(0, GasSensorResponse(raw = 0).calculatePercentage())
        assertEquals(24, GasSensorResponse(raw = 1000).calculatePercentage())
        assertEquals(25, GasSensorResponse(raw = 1024).calculatePercentage())
        assertEquals(100, GasSensorResponse(raw = 4095).calculatePercentage())
    }

    @Test
    fun gson_deserializesAllEsp32Responses() {
        val gson = Esp32NetworkClient.lenientGson

        val cmd = gson.fromJson(
            """{"status":"ok","dir":"F","speed":200}""",
            MotorCommandResponse::class.java
        )
        assertEquals("ok", cmd.status)
        assertEquals("F", cmd.dir)
        assertEquals(200, cmd.speed)

        val fan = gson.fromJson(
            """{"status":"ok","requested_duty":50,"applied_duty":80}""",
            FanControlResponse::class.java
        )
        assertEquals("ok", fan.status)
        assertEquals(50, fan.requestedDuty)
        assertEquals(80, fan.appliedDuty)

        val gas = gson.fromJson(
            """{"raw":1600,"pin_v":1.29,"sensor_v":2.58,"alert":true}""",
            GasSensorResponse::class.java
        )
        assertEquals(1600, gas.raw)
        assertEquals(1.29, gas.pinV, 0.001)
        assertEquals(2.58, gas.sensorV, 0.001)
        assertTrue(gas.alert)

        val gasNormal = gson.fromJson(
            """{"raw":480,"pin_v":0.39,"sensor_v":0.78,"alert":false}""",
            GasSensorResponse::class.java
        )
        assertFalse(gasNormal.alert)

        val status = gson.fromJson(
            """{"status":"ok","ip":"192.168.1.150","rssi":-55}""",
            Esp32StatusResponse::class.java
        )
        assertEquals("ok", status.status)
        assertEquals("192.168.1.150", status.ip)
        assertEquals("192.168.1.150", status.getEffectiveIp())
        assertEquals(-55, status.rssi)
    }
}
