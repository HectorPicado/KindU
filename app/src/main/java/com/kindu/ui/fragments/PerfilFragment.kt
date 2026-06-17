package com.kindu.ui.fragments

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintSet
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.kindu.R
import com.kindu.data.repository.FirebaseRepository
import com.kindu.ui.MainActivity
import kotlinx.coroutines.launch

// Fragment de perfil: muestra nombre, email, avatar con iniciales y estadísticas del usuario.
// El contenido varía según el rol: voluntario (actividades realizadas + botón historial)
// u organizador (actividades publicadas + voluntarios atendidos).
class PerfilFragment : Fragment(R.layout.fragment_perfil) {

    // Carga los datos del usuario desde MainActivity y construye la UI adaptada a su rol.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvAvatar = view.findViewById<TextView>(R.id.tvAvatarPerfil)
        val tvNombre = view.findViewById<TextView>(R.id.tvNombrePerfil)
        val tvEmail = view.findViewById<TextView>(R.id.tvEmailPerfil)
        val btnCerrarSesion = view.findViewById<MaterialButton>(R.id.btnCerrarSesion)
        val btnVerHistorial = view.findViewById<MaterialButton>(R.id.btnVerHistorial)

        val cardEstadisticas = view.findViewById<androidx.constraintlayout.widget.ConstraintLayout>(R.id.cardEstadisticas)
        val tvEst1Numero = view.findViewById<TextView>(R.id.tvEstadistica1Numero)
        val tvEst1Label = view.findViewById<TextView>(R.id.tvEstadistica1Label)
        val tvEst2Numero = view.findViewById<TextView>(R.id.tvEstadistica2Numero)
        val tvEst2Label = view.findViewById<TextView>(R.id.tvEstadistica2Label)
        val divisor = view.findViewById<View>(R.id.divisorVertical)

        val main = requireActivity() as MainActivity
        val usuario = main.usuarioActual

        if (usuario == null) {
            tvNombre.text = "Sin sesión"
            tvEmail.text = ""
            tvAvatar.text = "?"
            return
        }

        tvNombre.text = usuario.nombre
        tvEmail.text = usuario.email
        tvAvatar.text = obtenerIniciales(usuario.nombre)

        if (usuario.rol == "voluntario") {
            tvEst1Label.text = "Actividades realizadas"
            btnVerHistorial.visibility = View.VISIBLE
            centrarPrimeraEstadistica(cardEstadisticas)

            lifecycleScope.launch {
                val res = FirebaseRepository.contarActividadesRealizadasVoluntario(usuario.uid)
                if (res.isSuccess) {
                    tvEst1Numero.text = res.getOrThrow().toString()
                }
            }

        } else {
            tvEst1Label.text = "Actividades publicadas"
            tvEst2Numero.visibility = View.VISIBLE
            tvEst2Label.visibility = View.VISIBLE
            divisor.visibility = View.VISIBLE
            btnVerHistorial.visibility = View.GONE

            lifecycleScope.launch {
                val resPub = FirebaseRepository.contarActividadesPublicadasOrganizador(usuario.uid)
                if (resPub.isSuccess) {
                    tvEst1Numero.text = resPub.getOrThrow().toString()
                }
                val resVol = FirebaseRepository.contarVoluntariosAtendidosOrganizador(usuario.uid)
                if (resVol.isSuccess) {
                    tvEst2Numero.text = resVol.getOrThrow().toString()
                }
            }
        }

        btnVerHistorial.setOnClickListener {
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.mainFragmentContainer, HistorialVoluntarioFragment())
                .addToBackStack(null)
                .commit()
        }

        btnCerrarSesion.setOnClickListener {
            main.cerrarSesion()
        }
    }


    // Modifica las constraints para que la estadística 1 ocupe toda la tarjeta.
    // Usado cuando el usuario es voluntario y solo hay una métrica.
    private fun centrarPrimeraEstadistica(card: androidx.constraintlayout.widget.ConstraintLayout) {
        val set = ConstraintSet()
        set.clone(card)

        // Hacer que la estadística 1 vaya de inicio a fin del card
        set.connect(R.id.tvEstadistica1Numero, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)
        set.connect(R.id.tvEstadistica1Label, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)

        set.applyTo(card)
    }

    // Extrae las iniciales del nombre para el avatar circular (misma lógica que en los adapters).
    private fun obtenerIniciales(nombre: String): String {
        val partes = nombre.trim().split(" ").filter { it.isNotBlank() }
        return when {
            partes.isEmpty() -> "?"
            partes.size == 1 -> partes[0].first().uppercase()
            else -> "${partes.first().first()}${partes.last().first()}".uppercase()
        }
    }
}
