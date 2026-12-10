package com.example.master_esp32_app.ui_layer.view_layer

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewbinding.ViewBinding
import com.example.master_esp32_app.R
import com.example.master_esp32_app.databinding.ActivityWelcomeBinding
import kotlin.jvm.java

class WelcomeActivity : AppCompatActivity()
{
    private lateinit var binding: ActivityWelcomeBinding

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityWelcomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyViewCompact(binding)

        binding.btnLetBegin.setOnClickListener {
            val intent = Intent(this, Lesson01Esp32Activity::class.java)
            startActivity(intent)
        }
    }

    // Método estático para cambiar de ventana
    companion object
    {
        @JvmStatic
        fun applyViewCompact(binding: ViewBinding)
        {
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
                insets
            }
        }

        @JvmStatic
        fun applyViewCompact(rootView: View)
        {
            ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
                insets
            }
        }

        @JvmStatic
        fun setBehaviour(
            externalBinding: ViewBinding,
            backActivityClass: Class<out Activity>,
            nextActivityClass: Class<out Activity>
        ) {
            val contextActivity = externalBinding.root.context as? Activity ?: return

            val ivMenuIcon = externalBinding.root.findViewById<View>(R.id.ivMenuIcon)
            ivMenuIcon?.setOnClickListener {
                contextActivity.startActivity(
                    Intent(
                        contextActivity,
                        MenuActivity::class.java
                    )
                )
            }

            val btnBack = externalBinding.root.findViewById<View>(R.id.btnBack)
            btnBack?.setOnClickListener {
                contextActivity.startActivity(
                    Intent(
                        contextActivity,
                        backActivityClass
                    )
                )
            }

            val btnNext = externalBinding.root.findViewById<View>(R.id.btnNext)
            btnNext?.setOnClickListener {
                contextActivity.startActivity(
                    Intent(
                        contextActivity,
                        nextActivityClass
                    )
                )
            }
        }
    }
}
