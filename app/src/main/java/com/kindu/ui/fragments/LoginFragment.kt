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

// Fragment de login, alojado en la pestaña "Entrar" de RegistroActivity.
// Valida el formato del email y deshabilita el botón durante la petición para evitar doble envío.
class LoginFragment : Fragment(R.layout.fragment_login) {

    // Configura el botón de login: valida los campos, llama a Firebase y navega a MainActivity si tiene éxito.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etEmail = view.findViewById<TextInputEditText>(R.id.etEmailLogin)
        val etPassword = view.findViewById<TextInputEditText>(R.id.etPasswordLogin)
        val btnLogin = view.findViewById<MaterialButton>(R.id.btnLogin)

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(), "Rellena email y contraseña", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(requireContext(), "Email no válido", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnLogin.isEnabled = false
            btnLogin.text = "Entrando..."

            lifecycleScope.launch {
                val loginResult = FirebaseRepository.login(email, password)
                if (loginResult.isFailure) {
                    Toast.makeText(requireContext(), "Email o contraseña incorrectos", Toast.LENGTH_SHORT).show()
                    btnLogin.isEnabled = true
                    btnLogin.text = "Entrar"
                    return@launch
                }

                // Cargamos el usuario AQUÍ, antes de abrir MainActivity
                val uid = loginResult.getOrThrow()
                val usuarioResult = FirebaseRepository.obtenerUsuario(uid)

                if (usuarioResult.isFailure) {
                    Toast.makeText(requireContext(), "Error cargando perfil", Toast.LENGTH_SHORT).show()
                    FirebaseRepository.cerrarSesion()
                    btnLogin.isEnabled = true
                    btnLogin.text = "Entrar"
                    return@launch
                }

                // Todo listo: abrimos MainActivity
                (requireActivity() as RegistroActivity).irAMain()
            }
        }
    }
}
