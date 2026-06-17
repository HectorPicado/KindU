package com.kindu.ui.fragments

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.Timestamp
import com.kindu.R
import com.kindu.data.model.Actividad
import com.kindu.data.model.Usuario
import com.kindu.data.model.Valoracion
import com.kindu.data.repository.FirebaseRepository
import kotlinx.coroutines.launch

class ValoracionDialog(
    private val actividad: Actividad,
    private val voluntario: Usuario,
    private val valoracionExistente: Valoracion?,
    private val onValoracionGuardada: () -> Unit
) : DialogFragment() {

    private var puntuacionSeleccionada: Int = valoracionExistente?.puntuacion ?: 0
    private val estrellas = mutableListOf<ImageView>()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_valoracion, null)

        // Recogemos las estrellas
        estrellas.add(view.findViewById(R.id.estrella1))
        estrellas.add(view.findViewById(R.id.estrella2))
        estrellas.add(view.findViewById(R.id.estrella3))
        estrellas.add(view.findViewById(R.id.estrella4))
        estrellas.add(view.findViewById(R.id.estrella5))

        // Listener para cada estrella
        estrellas.forEachIndexed { index, imageView ->
            imageView.setOnClickListener {
                puntuacionSeleccionada = index + 1
                actualizarEstrellas()
            }
        }

        val etComentario = view.findViewById<TextInputEditText>(R.id.etComentario)
        val btnEnviar = view.findViewById<MaterialButton>(R.id.btnEnviarValoracion)

        // Si ya hay una valoración previa, precargamos los datos
        if (valoracionExistente != null) {
            etComentario.setText(valoracionExistente.comentario)
            btnEnviar.text = "Modificar valoración"
            actualizarEstrellas()
        }

        btnEnviar.setOnClickListener {
            if (puntuacionSeleccionada == 0) {
                Toast.makeText(requireContext(), "Selecciona al menos una estrella", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnEnviar.isEnabled = false
            val valoracion = Valoracion(
                actividadId = actividad.id,
                voluntarioUid = voluntario.uid,
                organizadorUid = actividad.creadorUid,
                nombreVoluntario = voluntario.nombre,
                puntuacion = puntuacionSeleccionada,
                comentario = etComentario.text.toString().trim(),
                fecha = Timestamp.now()
            )

            lifecycleScope.launch {
                val res = FirebaseRepository.guardarValoracion(valoracion)
                if (res.isSuccess) {
                    Toast.makeText(requireContext(), "¡Gracias por tu valoración!", Toast.LENGTH_SHORT).show()
                    onValoracionGuardada()
                    dismiss()
                } else {
                    Toast.makeText(
                        requireContext(),
                        "Error al guardar: ${res.exceptionOrNull()?.message}",
                        Toast.LENGTH_LONG
                    ).show()
                    btnEnviar.isEnabled = true
                }
            }
        }

        return AlertDialog.Builder(requireContext())
            .setView(view)
            .create()
    }


    // Pinta las estrellas según la puntuación seleccionada actual.
    private fun actualizarEstrellas() {
        estrellas.forEachIndexed { index, iv ->
            iv.setImageResource(
                if (index < puntuacionSeleccionada) R.drawable.ic_star_filled
                else R.drawable.ic_star_border
            )
        }
    }
}
