package com.example.master_esp32_app.ui_layer.view_layer

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.master_esp32_app.databinding.Lesson06SimbologyBinding
import com.example.master_esp32_app.databinding.Lesson07SwitchBinding

class Lesson07SwitchActivity : AppCompatActivity()
{
    private lateinit var binding: Lesson07SwitchBinding
    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = Lesson07SwitchBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WelcomeActivity.applyViewCompact(binding)

        WelcomeActivity.setBehaviour(
            binding,
            Lesson06SymbologyActivity::class.java,
            Lesson08Esp32WifiActivity::class.java,
        )
    }
}
