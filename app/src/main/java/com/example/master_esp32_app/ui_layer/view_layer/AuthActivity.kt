package com.example.master_esp32_app.ui_layer.view_layer

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.master_esp32_app.databinding.ActivityAuthBinding
import com.google.firebase.auth.FirebaseAuth

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WelcomeActivity.applyViewCompact(binding)

        auth = FirebaseAuth.getInstance()

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text?.toString()?.trim() ?: ""
            val password = binding.etPassword.text?.toString()?.trim() ?: ""

            if (email.isEmpty() || password.isEmpty()) {
                binding.tvAuthStatus.text = "Por favor ingrese correo y contraseña/PIN"
                return@setOnClickListener
            }

            binding.tvAuthStatus.text = "Iniciando sesión..."
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    navigateToControlInterface()
                }
                .addOnFailureListener { e ->
                    binding.tvAuthStatus.text = "Error: ${e.localizedMessage ?: "Credenciales inválidas"}"
                }
        }

        binding.btnRegister.setOnClickListener {
            val email = binding.etEmail.text?.toString()?.trim() ?: ""
            val password = binding.etPassword.text?.toString()?.trim() ?: ""

            if (email.isEmpty() || password.length < 6) {
                binding.tvAuthStatus.text = "El correo es requerido y la contraseña debe tener al menos 6 caracteres"
                return@setOnClickListener
            }

            binding.tvAuthStatus.text = "Registrando cuenta..."
            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener { result ->
                    result.user?.sendEmailVerification()
                    binding.tvAuthStatus.text = "Cuenta creada. Se ha enviado un correo de verificación."
                }
                .addOnFailureListener { e ->
                    binding.tvAuthStatus.text = "Error al registrar: ${e.localizedMessage ?: "No se pudo crear la cuenta"}"
                }
        }

        binding.btnSendPinEmail.setOnClickListener {
            val email = binding.etEmail.text?.toString()?.trim() ?: ""
            if (email.isEmpty()) {
                binding.tvAuthStatus.text = "Ingrese su correo para enviar el PIN de recuperación"
                return@setOnClickListener
            }

            binding.tvAuthStatus.text = "Enviando PIN / enlace al correo..."
            auth.sendPasswordResetEmail(email)
                .addOnSuccessListener {
                    binding.tvAuthStatus.text = "Correo de recuperación enviado con éxito a $email"
                }
                .addOnFailureListener { e ->
                    binding.tvAuthStatus.text = "Error al enviar correo: ${e.localizedMessage ?: "Verifique el correo"}"
                }
        }
    }

    private fun navigateToControlInterface() {
        val intent = Intent(this, Esp32CameraControlActivity::class.java)
        startActivity(intent)
        finish()
    }
}
