package com.example.master_esp32_app.ui_layer.view_layer

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.master_esp32_app.databinding.Lesson09Esp32VideoBinding

class Lesson09Esp32VideoActivity : AppCompatActivity()
{
    private lateinit var binding: Lesson09Esp32VideoBinding
    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = Lesson09Esp32VideoBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WelcomeActivity.applyViewCompact(binding)

        WelcomeActivity.setBehaviour(
            binding,
            Lesson08Esp32WifiActivity::class.java,
            Esp32CameraControlActivity::class.java,
        )
    }
}
