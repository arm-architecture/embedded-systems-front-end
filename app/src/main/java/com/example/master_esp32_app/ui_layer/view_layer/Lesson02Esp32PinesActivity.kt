package com.example.master_esp32_app.ui_layer.view_layer

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.master_esp32_app.databinding.Lesson02Esp32PinesBinding
import com.example.master_esp32_app.ui_layer.view_layer.WelcomeActivity.Companion.applyViewCompact
import kotlin.jvm.java

class Lesson02Esp32PinesActivity : AppCompatActivity() {

    private lateinit var binding: Lesson02Esp32PinesBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = Lesson02Esp32PinesBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyViewCompact(binding)

        WelcomeActivity.setBehaviour(
            binding,
            Lesson01Esp32Activity::class.java,
            Lesson03ProtoboardActivity::class.java
        )
    }
}