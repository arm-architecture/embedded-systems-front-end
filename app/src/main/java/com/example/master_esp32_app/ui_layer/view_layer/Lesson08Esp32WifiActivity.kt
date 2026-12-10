package com.example.master_esp32_app.ui_layer.view_layer

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.master_esp32_app.databinding.Lesson06SimbologyBinding
import com.example.master_esp32_app.databinding.Lesson07SwitchBinding
import com.example.master_esp32_app.databinding.Lesson08Esp32WifiBinding

class Lesson08Esp32WifiActivity : AppCompatActivity()
{
    private lateinit var binding: Lesson08Esp32WifiBinding
    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = Lesson08Esp32WifiBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WelcomeActivity.applyViewCompact(binding)

        WelcomeActivity.setBehaviour(
            binding,
            Lesson07SwitchActivity::class.java,
            Lesson09Esp32VideoActivity::class.java,
        )
    }
}
