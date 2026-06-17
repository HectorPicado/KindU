package com.kindu.ui.fragments

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.kindu.R
import com.kindu.data.repository.FirebaseRepository
import com.kindu.ui.RegistroActivity
import kotlinx.coroutines.launch

// Fragment de registro, alojado en la pestaña "Crear cuenta" de RegistroActivity.
// Solo permite crear cuentas de voluntario; los organizadores se crean manualmente en Firebase Console.
class RegistroFragment : Fragment(R.layout.fragment_registro) {

    // Valida nombre, email y contraseña, crea la cuenta en Firebase Auth y guarda el perfil en Firestore.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etNombre = view.findViewById<TextInputEditText>(R.id.etNameReg)
        val etEmail = view.findViewById<TextInputEditText>(R.id.etEmailReg)
        val etPassword = view.findViewById<TextInputEditText>(R.id.etPasswordReg)
        val btnRegister = view.findViewById<MaterialButton>(R.id.btnRegister)

        btnRegister.setOnClickListener {
            val nombre = etNombre.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            // Validaciones
            if (nombre.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(), "Rellena todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(requireContext(), "Email no válido", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password.length < 6) {
                Toast.makeText(requireContext(), "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnRegister.isEnabled = false
            btnRegister.text = "Creando cuenta..."

            lifecycleScope.launch {
                val resultado = FirebaseRepository.registrarVoluntario(email, password, nombre)

                if (resultado.isSuccess) {
                    // Esperamos a que el documento esté disponible
                    val uid = resultado.getOrThrow()
                    FirebaseRepository.obtenerUsuario(uid)

                    Toast.makeText(requireContext(), "¡Cuenta creada!", Toast.LENGTH_SHORT).show()
                    (requireActivity() as RegistroActivity).irAMain()
                } else {
                    val mensaje = resultado.exceptionOrNull()?.message ?: "Error al crear la cuenta"
                    Toast.makeText(requireContext(), mensaje, Toast.LENGTH_LONG).show()
                    btnRegister.isEnabled = true
                    btnRegister.text = "Crear cuenta"
                }
            }
        }
    }
}
