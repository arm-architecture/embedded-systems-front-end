package com.example.master_esp32_app.ui_layer.view_layer

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.example.master_esp32_app.databinding.ActivityPreferencesBinding

class PreferencesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPreferencesBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityPreferencesBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WelcomeActivity.applyViewCompact(binding)

        val currentLocales = AppCompatDelegate.getApplicationLocales()
        if (!currentLocales.isEmpty) {
            val lang = currentLocales.get(0)?.language
            if (lang == "es") {
                binding.rbSpanish.isChecked = true
            } else {
                binding.rbEnglish.isChecked = true
            }
        } else {
            binding.rbSpanish.isChecked = true
        }

        binding.btnSavePreferences.setOnClickListener {
            val selectedTag = if (binding.rbSpanish.isChecked) "es" else "en"
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(selectedTag))
            finish()
        }
    }
}
