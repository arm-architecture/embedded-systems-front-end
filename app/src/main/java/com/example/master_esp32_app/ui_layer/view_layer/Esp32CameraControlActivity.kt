package com.example.master_esp32_app.ui_layer.view_layer

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.webkit.WebSettings
import android.webkit.WebViewClient
import android.widget.SeekBar
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.master_esp32_app.R
import com.example.master_esp32_app.data_layer.model.GasSensorResponse
import com.example.master_esp32_app.data_layer.repository.Esp32CameraRepository
import com.example.master_esp32_app.databinding.ActivityCameraControlBinding
import com.example.master_esp32_app.ui_layer.view_layer.WelcomeActivity.Companion.applyViewCompact
import com.example.master_esp32_app.ui_layer.viewmodel_layer.Esp32CameraViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class Esp32CameraControlActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCameraControlBinding
    private val viewModel: Esp32CameraViewModel by viewModels()

    private var currentBlinkState: BlinkState = BlinkState.NONE
    private var isDraggingFanSeekBar = false

    private enum class BlinkState { NONE, SLOW, FAST }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityCameraControlBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyViewCompact(binding)

        setupWebView()
        setupListeners()
        observeViewModel()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        binding.webViewCamera.apply {
            webViewClient = WebViewClient()
            settings.javaScriptEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.domStorageEnabled = true
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
        }
    }

    private fun setupListeners() {
        binding.etIpAddress.addTextChangedListener { text ->
            text?.toString()?.let { viewModel.updateIpAddress(it) }
        }

        binding.etStreamPort.addTextChangedListener { text ->
            text?.toString()?.toIntOrNull()?.let { viewModel.updateStreamPort(it) }
        }

        binding.btnConnectStream.setOnClickListener {
            viewModel.toggleStream()
        }

        binding.btnCheckStatus.setOnClickListener {
            viewModel.fetchStatus()
        }

        binding.btnRefreshGas.setOnClickListener {
            viewModel.refreshGasSensor()
        }

        binding.btnGetBackToMainMenu.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            val intent = Intent(this, MenuActivity::class.java)
            startActivity(intent)
            finish()
        }

        // Controles de motor con HTTP GET /cmd?dir=<F|B|L|R|S>&speed=<0..255> al presionar / soltar
        setupPressReleaseListener(
            view = binding.btnForward,
            onPress = { viewModel.sendMotorCommand("F") },
            onRelease = { viewModel.sendMotorCommand("S") }
        )

        setupPressReleaseListener(
            view = binding.btnBackward,
            onPress = { viewModel.sendMotorCommand("B") },
            onRelease = { viewModel.sendMotorCommand("S") }
        )

        setupPressReleaseListener(
            view = binding.btnLeft,
            onPress = { viewModel.sendMotorCommand("L") },
            onRelease = { viewModel.sendMotorCommand("S") }
        )

        setupPressReleaseListener(
            view = binding.btnRight,
            onPress = { viewModel.sendMotorCommand("R") },
            onRelease = { viewModel.sendMotorCommand("S") }
        )

        binding.seekBarMotorSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                binding.tvMotorSpeedValue.text = getString(R.string.control_motor_speed_label, progress)
                if (fromUser) {
                    viewModel.updateMotorSpeed(progress)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        // Controles PWM del ventilador con HTTP GET /fan?speed=<0..255>
        binding.btnToggleFan.setOnClickListener {
            viewModel.toggleFan()
        }

        binding.seekBarFanSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                updateFanDutyText(progress)
                if (fromUser && progress == 0) {
                    viewModel.setFanDuty(0)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                isDraggingFanSeekBar = true
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                isDraggingFanSeekBar = false
                val duty = seekBar?.progress ?: return
                viewModel.setFanDuty(duty)
            }
        })

        @SuppressLint("ClickableViewAccessibility")
        binding.seekBarFanSpeed.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                isDraggingFanSeekBar = false
                val progress = (v as SeekBar).progress
                viewModel.setFanDuty(progress)
            }
            false
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupPressReleaseListener(
        view: View,
        onPress: () -> Unit,
        onRelease: () -> Unit
    ) {
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    onPress()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    onRelease()
                    true
                }
                else -> false
            }
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.ipAddress.collect { savedIp ->
                        if (savedIp.isNotEmpty() && binding.etIpAddress.text.toString() != savedIp) {
                            binding.etIpAddress.setText(savedIp)
                        }
                        if (viewModel.streamUrl.value.isNullOrEmpty()) {
                            updateSourceBanner(savedIp, viewModel.streamPort.value, null)
                        }
                    }
                }

                launch {
                    viewModel.streamPort.collect { savedPort ->
                        val portStr = savedPort.toString()
                        if (binding.etStreamPort.text.toString() != portStr) {
                            binding.etStreamPort.setText(portStr)
                        }
                        if (viewModel.streamUrl.value.isNullOrEmpty()) {
                            updateSourceBanner(viewModel.ipAddress.value, savedPort, null)
                        }
                    }
                }

                launch {
                    viewModel.streamUrl.collect { streamUrl ->
                        updateSourceBanner(viewModel.ipAddress.value, viewModel.streamPort.value, streamUrl)

                        if (!streamUrl.isNullOrEmpty()) {
                            binding.tvStreamPlaceholder.visibility = View.GONE
                            loadMjpegStream(streamUrl)
                        } else {
                            binding.tvStreamPlaceholder.visibility = View.VISIBLE
                            binding.webViewCamera.loadUrl("about:blank")
                        }
                    }
                }

                launch {
                    viewModel.isStreaming.collect { isStreaming ->
                        if (isStreaming) {
                            binding.btnConnectStream.text = getString(R.string.control_stop_stream)
                            binding.btnConnectStream.backgroundTintList =
                                ColorStateList.valueOf(Color.parseColor("#4CAF50"))
                        } else {
                            binding.btnConnectStream.text = getString(R.string.control_start_stream)
                            binding.btnConnectStream.backgroundTintList =
                                ColorStateList.valueOf(Color.parseColor("#F44336"))
                        }
                    }
                }

                launch {
                    viewModel.commandStatus.collect { status ->
                        binding.tvApiStatus.text = status
                    }
                }

                launch {
                    viewModel.motorSpeed.collect { speed ->
                        if (binding.seekBarMotorSpeed.progress != speed) {
                            binding.seekBarMotorSpeed.progress = speed
                        }
                        binding.tvMotorSpeedValue.text = getString(R.string.control_motor_speed_label, speed)
                    }
                }

                launch {
                    viewModel.fanAppliedDuty.collect { appliedDuty ->
                        if (!isDraggingFanSeekBar && binding.seekBarFanSpeed.progress != appliedDuty) {
                            binding.seekBarFanSpeed.progress = appliedDuty
                        }
                        updateFanDutyText(appliedDuty)
                        binding.btnToggleFan.text = if (appliedDuty > 0) {
                            getString(R.string.control_fan_off)
                        } else {
                            getString(R.string.control_fan_on)
                        }
                    }
                }

                launch {
                    viewModel.gasSensorLevel.collect { level ->
                        updateGasSensorUI(level, viewModel.gasSensorData.value)
                    }
                }

                launch {
                    viewModel.gasSensorData.collect { data ->
                        updateGasSensorUI(viewModel.gasSensorLevel.value, data)
                    }
                }

                launch {
                    viewModel.esp32StatusData.collect { statusResponse ->
                        val currentIp = viewModel.ipAddress.value
                        val currentPort = viewModel.streamPort.value
                        val effectiveIp = statusResponse?.getEffectiveIp()?.takeIf { it.isNotBlank() } ?: currentIp

                        if (statusResponse != null) {
                            val ip = statusResponse.getEffectiveIp()
                            if (ip.isNotBlank() && binding.etIpAddress.text.toString() != ip) {
                                binding.etIpAddress.setText(ip)
                                updateSourceBanner(ip, currentPort, viewModel.streamUrl.value)
                            }
                            binding.tvTopStatusInfo.text = getString(
                                R.string.control_top_status_format,
                                effectiveIp.ifEmpty { "192.168.1.100" },
                                statusResponse.status.ifEmpty { "ok" },
                                statusResponse.rssi
                            )
                        } else {
                            binding.tvTopStatusInfo.text = getString(
                                R.string.control_top_status_format,
                                effectiveIp.ifEmpty { "192.168.1.100" },
                                "Conectando...",
                                0
                            )
                        }
                        binding.tvTopEndpointsInfo.text = getString(
                            R.string.control_top_endpoints_format,
                            effectiveIp.ifEmpty { "192.168.1.100" },
                            currentPort
                        )
                    }
                }
            }
        }
    }

    private fun updateSourceBanner(ip: String, port: Int, streamUrl: String?) {
        val displayUrl = if (!streamUrl.isNullOrEmpty()) {
            streamUrl.removePrefix("http://")
        } else {
            val host = Esp32CameraRepository.extractHost(ip)
            if (host.isNotEmpty()) {
                "$host:$port/stream"
            } else {
                ""
            }
        }
        binding.tvStatusMessage.text = if (displayUrl.isNotEmpty()) {
            getString(R.string.control_source_prefix, displayUrl)
        } else {
            getString(R.string.control_awaiting_ip)
        }
    }

    private fun updateFanDutyText(duty: Int) {
        binding.tvFanDutyValue.text = if (duty <= 0) {
            getString(R.string.control_fan_duty_off)
        } else {
            getString(R.string.control_fan_duty_active, duty)
        }
    }

    private fun updateGasSensorUI(level: Int, data: GasSensorResponse?) {
        val clampedLevel = level.coerceIn(0, 100)
        binding.tvGasSensorPercentage.text = "$clampedLevel%"
        binding.progressBarGasSensor.progress = clampedLevel

        if (data != null) {
            val alertLabel = if (data.alert) {
                getString(R.string.control_gas_status_alert)
            } else {
                getString(R.string.control_gas_status_normal)
            }
            binding.tvGasTelemetry.text = getString(
                R.string.control_gas_telemetry_format,
                data.raw,
                data.pinV,
                data.sensorV,
                alertLabel
            )
            binding.tvGasTelemetry.setTextColor(
                if (data.alert) Color.parseColor("#D32F2F") else Color.parseColor("#555555")
            )
        } else {
            binding.tvGasTelemetry.text = getString(R.string.control_gas_telemetry_placeholder)
            binding.tvGasTelemetry.setTextColor(Color.parseColor("#555555"))
        }

        val isAlert = data?.alert == true
        val (color, blinkState) = when {
            isAlert || clampedLevel > 50 -> Color.parseColor("#F44336") to BlinkState.FAST
            clampedLevel in 33..50 -> Color.parseColor("#FF9800") to BlinkState.SLOW
            clampedLevel in 16..32 -> Color.parseColor("#FFC107") to BlinkState.NONE
            else -> Color.parseColor("#4CAF50") to BlinkState.NONE
        }

        binding.progressBarGasSensor.progressTintList = ColorStateList.valueOf(color)
        updateBlinkingAnimation(blinkState)
    }

    private fun updateBlinkingAnimation(targetState: BlinkState) {
        if (currentBlinkState == targetState) return
        currentBlinkState = targetState

        binding.progressBarGasSensor.clearAnimation()

        when (targetState) {
            BlinkState.NONE -> {
                binding.progressBarGasSensor.alpha = 1.0f
            }
            BlinkState.SLOW, BlinkState.FAST -> {
                val animDuration = if (targetState == BlinkState.FAST) 300L else 600L
                val anim = AlphaAnimation(1.0f, 0.2f).apply {
                    duration = animDuration
                    repeatMode = Animation.REVERSE
                    repeatCount = Animation.INFINITE
                }
                binding.progressBarGasSensor.startAnimation(anim)
            }
        }
    }

    private fun loadMjpegStream(url: String) {
        val mjpegHtml = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    body {
                        margin: 0;
                        padding: 0;
                        background-color: #000;
                        display: flex;
                        justify-content: center;
                        align-items: center;
                        height: 100vh;
                        overflow: hidden;
                    }
                    img {
                        width: 100%;
                        height: 100%;
                        object-fit: contain;
                    }
                </style>
            </head>
            <body>
                <img src="$url" alt="Transmisión ESP32" />
            </body>
            </html>
        """.trimIndent()
        binding.webViewCamera.loadDataWithBaseURL(null, mjpegHtml, "text/html", "UTF-8", null)
    }

    override fun onPause() {
        super.onPause()
        binding.webViewCamera.stopLoading()
        binding.webViewCamera.loadUrl("about:blank")
    }

    override fun onResume() {
        super.onResume()
        val currentStreamUrl = viewModel.streamUrl.value
        if (!currentStreamUrl.isNullOrEmpty()) {
            loadMjpegStream(currentStreamUrl)
        }
    }

    override fun onDestroy() {
        FirebaseAuth.getInstance().signOut()
        binding.progressBarGasSensor.clearAnimation()
        binding.webViewCamera.stopLoading()
        binding.webViewCamera.loadUrl("about:blank")
        binding.webViewCamera.destroy()
        super.onDestroy()
    }
}
