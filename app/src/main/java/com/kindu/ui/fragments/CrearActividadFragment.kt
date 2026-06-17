package com.kindu.ui.fragments

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.Timestamp
import com.kindu.R
import com.kindu.data.model.Actividad
import com.kindu.data.repository.FirebaseRepository
import com.kindu.ui.MainActivity
import kotlinx.coroutines.launch
import java.util.Calendar

//Fragment que muestra la etiqueta para crear una actividad, pidiendo los datos correspondientes
class CrearActividadFragment : Fragment(R.layout.crear_actividad) {

    private var fechaSeleccionada: Calendar? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etTitulo = view.findViewById<TextInputEditText>(R.id.etTituloActividad)
        val etFecha = view.findViewById<TextInputEditText>(R.id.etFecha)
        val etDuracion = view.findViewById<TextInputEditText>(R.id.etDuracion)
        val etLugar = view.findViewById<TextInputEditText>(R.id.etLugar)
        val etCupo = view.findViewById<TextInputEditText>(R.id.etCupo)
        val etDescripcion = view.findViewById<TextInputEditText>(R.id.etDescripcion)
        val btnGuardar = view.findViewById<MaterialButton>(R.id.btnGuardarActividad)

        // DatePicker al pulsar en el campo de fecha; tras elegir la fecha se encadena un TimePicker
        etFecha.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    android.app.TimePickerDialog(
                        requireContext(),
                        { _, hour, minute ->
                            cal.set(year, month, day, hour, minute)
                            fechaSeleccionada = cal
                            etFecha.setText("%02d/%02d/%d · %02d:%02dh".format(day, month + 1, year, hour, minute))
                        },
                        cal.get(Calendar.HOUR_OF_DAY),
                        cal.get(Calendar.MINUTE),
                        true
                    ).show()
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        btnGuardar.setOnClickListener {
            val titulo = etTitulo.text.toString().trim()
            val fecha = etFecha.text.toString().trim()
            val duracion = etDuracion.text.toString().trim()
            val lugar = etLugar.text.toString().trim()
            val cupoStr = etCupo.text.toString().trim()
            val descripcion = etDescripcion.text.toString().trim()

            if (titulo.isEmpty() || fecha.isEmpty() || duracion.isEmpty() ||
                lugar.isEmpty() || cupoStr.isEmpty() || descripcion.isEmpty() ||
                fechaSeleccionada == null) {
                Toast.makeText(requireContext(), "Rellena todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Cogemos el usuario logueado (el organizador)
            val main = requireActivity() as MainActivity
            val usuario = main.usuarioActual
            if (usuario == null) {
                Toast.makeText(requireContext(), "No hay sesión iniciada", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val nueva = Actividad(
                titulo = titulo,
                ong = usuario.nombre, // AUTOMÁTICO desde el usuario logueado
                creadorUid = usuario.uid,
                fecha = fecha,
                fechaTimestamp = Timestamp(fechaSeleccionada!!.time),
                duracion = duracion,
                lugar = lugar,
                cupoActual = 0,
                cupoMaximo = cupoStr.toInt(),
                descripcion = descripcion
            )

            btnGuardar.isEnabled = false
            btnGuardar.text = "Publicando..."

            lifecycleScope.launch {
                val res = FirebaseRepository.crearActividad(nueva)
                if (res.isSuccess) {
                    Toast.makeText(requireContext(), "Actividad publicada", Toast.LENGTH_SHORT).show()
                    requireActivity().supportFragmentManager.popBackStack()
                } else {
                    Toast.makeText(
                        requireContext(),
                        "Error: ${res.exceptionOrNull()?.message}",
                        Toast.LENGTH_LONG
                    ).show()
                    btnGuardar.isEnabled = true
                    btnGuardar.text = "Publicar Actividad"
                }
            }
        }
    }
}
