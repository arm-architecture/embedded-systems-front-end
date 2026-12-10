package com.example.master_esp32_app.ui_layer.view_layer

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.master_esp32_app.databinding.Lesson01Esp32Binding
import com.example.master_esp32_app.ui_layer.view_layer.WelcomeActivity.Companion.applyViewCompact

class Lesson01Esp32Activity : AppCompatActivity()
{
    private lateinit var binding: Lesson01Esp32Binding

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = Lesson01Esp32Binding.inflate(layoutInflater)
        setContentView(binding.root)
        applyViewCompact(binding)

        WelcomeActivity.setBehaviour(
            binding,
            WelcomeActivity::class.java,
            Lesson02Esp32PinesActivity::class.java
        )
    }
}
