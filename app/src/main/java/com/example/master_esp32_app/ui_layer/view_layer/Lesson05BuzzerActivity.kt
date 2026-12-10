package com.example.master_esp32_app.ui_layer.view_layer

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.master_esp32_app.databinding.Lesson05BuzzerBinding

class Lesson05BuzzerActivity : AppCompatActivity()
{
    private lateinit var binding: Lesson05BuzzerBinding

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = Lesson05BuzzerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WelcomeActivity.applyViewCompact(binding)

        WelcomeActivity.setBehaviour(
            binding,
            Lesson04ElectricalCircuitActivity::class.java,
            Lesson06SymbologyActivity::class.java,
        )
    }
}
