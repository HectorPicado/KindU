package com.kindu.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.tabs.TabLayout
import com.kindu.R
import com.kindu.data.repository.FirebaseRepository
import com.kindu.ui.fragments.LoginFragment
import com.kindu.ui.fragments.RegistroFragment

// Activity LAUNCHER de la app. Muestra un TabLayout con dos pestañas: Entrar y Crear cuenta.
// Si ya hay sesión activa al arrancar, salta directamente a MainActivity sin mostrar la UI.
class RegistroActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)

        // Si ya hay un usuario logueado, saltamos directos a MainActivity
        if (FirebaseRepository.usuarioActualUid() != null) {
            irAMain()
            return
        }

        setContentView(R.layout.activity_registro)

        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)

        // Mostramos el LoginFragment al arrancar (pestaña 0 seleccionada)
        cambiarFragmento(LoginFragment())

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> cambiarFragmento(LoginFragment())
                    1 -> cambiarFragmento(RegistroFragment())
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    // Reemplaza el Fragment mostrado en el contenedor sin animación ni backstack.
    private fun cambiarFragmento(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContenedor, fragment)
            .commit()
    }

    // Navega a MainActivity y cierra esta Activity para que no quede en el back stack.
    fun irAMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish() // Cerramos RegistroActivity para que no quede en el back stack
    }
}
