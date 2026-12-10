package com.example.master_esp32_app.ui_layer.view_layer

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.master_esp32_app.databinding.ActivityMenuBinding

class MenuActivity : AppCompatActivity()
{
    private lateinit var binding: ActivityMenuBinding

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMenuBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WelcomeActivity.applyViewCompact(binding)

        binding.btnPreferences.setOnClickListener {
            val intent = Intent(this, PreferencesActivity::class.java)
            startActivity(intent)
        }

        binding.btnLesson1.setOnClickListener {
            val intent = Intent(this, Lesson01Esp32Activity::class.java)
            startActivity(intent)
        }

        binding.btnLesson2.setOnClickListener {
            val intent = Intent(this, Lesson02Esp32PinesActivity::class.java)
            startActivity(intent)
        }

        binding.btnLesson3.setOnClickListener {
            val intent = Intent(this, Lesson03ProtoboardActivity::class.java)
            startActivity(intent)
        }

        binding.btnControlInterface.setOnClickListener {
            val intent = Intent(this, Esp32CameraControlActivity::class.java)
            startActivity(intent)
        }

        binding.btnLesson4.setOnClickListener {
            val intent = Intent(this, Lesson04ElectricalCircuitActivity::class.java)
            startActivity(intent)
        }

        binding.btnLesson5.setOnClickListener {
            val intent = Intent(this, Lesson05BuzzerActivity::class.java)
            startActivity(intent)
        }

        binding.btnLesson6.setOnClickListener {
            val intent = Intent(this, Lesson06SymbologyActivity::class.java)
            startActivity(intent)
        }

        binding.btnLesson7.setOnClickListener {
            val intent = Intent(this, Lesson07SwitchActivity::class.java)
            startActivity(intent)
        }

        binding.btnLesson8.setOnClickListener {
            val intent = Intent(this, Lesson08Esp32WifiActivity::class.java)
            startActivity(intent)
        }

        binding.btnLesson9.setOnClickListener {
            val intent = Intent(this, Lesson09Esp32VideoActivity::class.java)
            startActivity(intent)
        }
    }
}
