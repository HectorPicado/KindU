package com.kindu.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.kindu.R
import com.kindu.data.model.Usuario
import com.kindu.data.repository.FirebaseRepository
import com.kindu.ui.fragments.AgendaFragment
import com.kindu.ui.fragments.CrearActividadFragment
import com.kindu.ui.fragments.HistorialFragment
import com.kindu.ui.fragments.InicioFragment
import com.kindu.ui.fragments.PerfilFragment
import kotlinx.coroutines.launch

// Activity principal, visible después del login. Gestiona la barra de navegación inferior,
// el FAB para crear actividades (solo organizadores) y el Fragment activo en pantalla.
// El rol del usuario (cargado desde Firestore) determina qué elementos de la UI están visibles.
class MainActivity : AppCompatActivity() {

    var usuarioActual: Usuario? = null
    val rolUsuario: String get() = usuarioActual?.rol ?: "voluntario"

    private lateinit var btnInicio: Button
    private lateinit var btnCentral: Button
    private lateinit var btnPerfil: Button
    private lateinit var fabCrearAlerta: FloatingActionButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)

        // Seguridad: si llega aquí sin sesión, lo mandamos a RegistroActivity
        val uid = FirebaseRepository.usuarioActualUid()
        if (uid == null) {
            volverALogin()
            return
        }

        setContentView(R.layout.activity_main)

        fabCrearAlerta = findViewById(R.id.fabCrearAlerta)
        btnInicio = findViewById(R.id.btnNavInicio)
        btnCentral = findViewById(R.id.btnNavCentral)
        btnPerfil = findViewById(R.id.btnNavPerfil)

        // Cargamos los datos del usuario (incluido el rol) y configuramos la UI
        cargarUsuarioYConfigurar(uid, savedInstanceState == null)

        supportFragmentManager.addOnBackStackChangedListener {
            comprobarBotonFlotante()
        }

        btnInicio.setOnClickListener {
            cambiarFragmento(InicioFragment())
            actualizarBotones(btnInicio)
        }

        btnCentral.setOnClickListener {
            if (rolUsuario == "organizador") {
                cambiarFragmento(HistorialFragment())
            } else {
                cambiarFragmento(AgendaFragment())
            }
            actualizarBotones(btnCentral)
        }

        btnPerfil.setOnClickListener {
            cambiarFragmento(PerfilFragment())
            actualizarBotones(btnPerfil)
        }

        fabCrearAlerta.setOnClickListener {
            supportFragmentManager.beginTransaction()
                .replace(R.id.mainFragmentContainer, CrearActividadFragment())
                .addToBackStack(null)
                .commit()
        }
    }

    // Carga el perfil del usuario desde Firestore y configura la UI según su rol.
    // Si la carga falla (usuario inexistente o error de red), cierra sesión y vuelve al login.
    private fun cargarUsuarioYConfigurar(uid: String, navegarAInicio: Boolean = true) {
        lifecycleScope.launch {
            val res = FirebaseRepository.obtenerUsuario(uid)
            if (res.isSuccess) {
                usuarioActual = res.getOrThrow()
                configurarUIPorRol()
                if (navegarAInicio) {
                    cambiarFragmento(InicioFragment())
                    actualizarBotones(btnInicio)
                }
            } else {
                FirebaseRepository.cerrarSesion()
                volverALogin()
            }
        }
    }


    // Cierra la sesión en Firebase Auth, limpia el usuario en memoria y navega al login.
    fun cerrarSesion() {
        FirebaseRepository.cerrarSesion()
        usuarioActual = null
        volverALogin()
    }

    // Navega a RegistroActivity cerrando esta Activity para que no quede en el back stack.
    private fun volverALogin() {
        startActivity(Intent(this, RegistroActivity::class.java))
        finish()
    }

    // Muestra u oculta el FAB y cambia el texto del botón central en función del rol del usuario.
    private fun configurarUIPorRol() {
        if (rolUsuario == "organizador") {
            fabCrearAlerta.visibility = View.VISIBLE
            btnCentral.text = "Historial"
        } else {
            fabCrearAlerta.visibility = View.GONE
            btnCentral.text = "Agenda"
        }
    }

    // Reemplaza el Fragment activo y recalcula la visibilidad del FAB según el Fragment que queda.
    private fun cambiarFragmento(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.mainFragmentContainer, fragment)
            .commit()

        if (fragment is InicioFragment && rolUsuario == "organizador") {
            fabCrearAlerta.visibility = View.VISIBLE
        } else {
            fabCrearAlerta.visibility = View.GONE
        }
    }

    // Sincroniza la visibilidad del FAB con el Fragment actualmente visible.
    // Se llama desde el listener del back stack para que el FAB reaparezca al volver a InicioFragment.
    private fun comprobarBotonFlotante() {
        val fragmentActual = supportFragmentManager.findFragmentById(R.id.mainFragmentContainer)
        if (fragmentActual is InicioFragment && rolUsuario == "organizador") {
            fabCrearAlerta.visibility = View.VISIBLE
        } else {
            fabCrearAlerta.visibility = View.GONE
        }
    }

    // Marca como seleccionado el botón pulsado y desselecciona los otros dos.
    // El estado isSelected activa el selector de color definido en el drawable barra_navegacion.
    private fun actualizarBotones(botonSeleccionado: Button) {
        btnInicio.isSelected = false
        btnCentral.isSelected = false
        btnPerfil.isSelected = false
        botonSeleccionado.isSelected = true
    }
}
