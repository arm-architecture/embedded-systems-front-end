package com.example.master_esp32_app.ui_layer.view_layer

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.master_esp32_app.databinding.Lesson04ElectricalCircuitBinding

class Lesson04ElectricalCircuitActivity : AppCompatActivity()
{
    private lateinit var binding: Lesson04ElectricalCircuitBinding

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = Lesson04ElectricalCircuitBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WelcomeActivity.applyViewCompact(binding)

        WelcomeActivity.setBehaviour(
            binding,
            Lesson03ProtoboardActivity::class.java,
            Lesson05BuzzerActivity::class.java,
        )
    }
}
