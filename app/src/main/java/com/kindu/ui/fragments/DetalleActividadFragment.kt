package com.kindu.ui.fragments

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.firebase.Timestamp
import com.kindu.R
import com.kindu.data.model.Actividad
import com.kindu.data.model.Usuario
import com.kindu.data.model.Valoracion
import com.kindu.data.repository.FirebaseRepository
import com.kindu.ui.MainActivity
import com.kindu.ui.adapters.ValoracionAdapter
import com.kindu.ui.adapters.VoluntarioAdapter
import kotlinx.coroutines.launch

// Fragment que muestra el detalle completo de una actividad y un botón de acción contextual.
// El botón cambia de texto y comportamiento según el rol y el origen del fragment (bundle flags:
// viene_de_historial, viene_de_activo, viene_de_historial_voluntario).
class DetalleActividadFragment : Fragment(R.layout.fragment_detalle_actividad) {

    private var actividad: Actividad? = null
    private var vieneDeHistorial = false
    private var vieneDeActivo = false
    private var vieneDeHistorialVoluntario = false

    private lateinit var voluntarioAdapter: VoluntarioAdapter
    private val listaVoluntarios = mutableListOf<Usuario>()

    private lateinit var valoracionAdapter: ValoracionAdapter
    private val listaValoraciones = mutableListOf<Valoracion>()

    private var viewRoot: View? = null

    // Lee el bundle, rellena los campos de texto y lanza la configuración del botón y las listas.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewRoot = view

        @Suppress("DEPRECATION")
        actividad = arguments?.getParcelable("actividad_pulsada")
        vieneDeHistorial = arguments?.getBoolean("viene_de_historial", false) == true
        vieneDeActivo = arguments?.getBoolean("viene_de_activo", false) == true
        vieneDeHistorialVoluntario = arguments?.getBoolean("viene_de_historial_voluntario", false) == true

        val act = actividad ?: return

        // Rellenamos los campos visuales
        view.findViewById<TextView>(R.id.tvTituloDetalle).text = act.titulo
        view.findViewById<TextView>(R.id.tvOngDetalle).text = act.ong
        val fechaTexto = if (act.fechaTimestamp != null) {
            java.text.SimpleDateFormat("dd/MM/yyyy · HH:mm'h'", java.util.Locale("es", "ES"))
                .format(act.fechaTimestamp.toDate())
        } else {
            act.fecha
        }
        view.findViewById<TextView>(R.id.tvFechaDetalle).text = fechaTexto
        view.findViewById<TextView>(R.id.tvDuracionActividad).text = "Duración: ${act.duracion}"
        view.findViewById<TextView>(R.id.tvCupoDetalle).text =
            "${act.cupoActual}/${act.cupoMaximo} plazas"
        view.findViewById<TextView>(R.id.tvDescripcionDetalle).text = act.descripcion

        val tvLugar = view.findViewById<TextView>(R.id.tvLugarDetalle)
        tvLugar.text = act.lugar
        tvLugar.setOnClickListener { abrirEnGoogleMaps(act.lugar) }

        val rolUsuario = (requireActivity() as MainActivity).rolUsuario
        val btnAccion = view.findViewById<MaterialButton>(R.id.btnApuntarse)

        // Configuración del botón según rol y origen
        configurarBoton(rolUsuario, act, btnAccion)

        // Si es organizador, mostramos voluntarios apuntados
        if (rolUsuario == "organizador") {
            configurarRecyclerVoluntarios(view)
            cargarVoluntarios(view, act.id)
        }

        // Las valoraciones siempre se muestran (todos las pueden ver)
        configurarRecyclerValoraciones(view)
        cargarValoraciones(view, act.id)

        btnAccion.setOnClickListener {
            manejarClickBoton(rolUsuario, act, btnAccion)
        }
    }


    // Decide qué texto, color y visibilidad tiene el botón según el contexto.
    private fun configurarBoton(rolUsuario: String, act: Actividad, btn: MaterialButton) {
        val esActividadPasada = act.fechaTimestamp != null &&
                act.fechaTimestamp.compareTo(Timestamp.now()) < 0

        when {
            // Organizador en histórico: sin botón
            rolUsuario == "organizador" && vieneDeHistorial -> {
                btn.visibility = View.GONE
                requireView().findViewById<View>(R.id.bottomActionContainer).visibility = View.GONE
            }
            // Organizador en inicio: editar (placeholder)
            rolUsuario == "organizador" -> {
                btn.text = "Editar Actividad"
            }
            // Voluntario en su historial: valorar
            rolUsuario == "voluntario" && vieneDeHistorialVoluntario -> {
                btn.text = "Cargando..."
                btn.isEnabled = false
                cargarEstadoBotonValorar(btn, act)
            }
            // Voluntario en su agenda: cancelar
            rolUsuario == "voluntario" && vieneDeActivo -> {
                btn.text = "Cancelar Inscripción"
                btn.setBackgroundColor(android.graphics.Color.RED)
            }
            // Voluntario viendo actividad pasada en otro contexto: ocultar
            rolUsuario == "voluntario" && esActividadPasada -> {
                btn.visibility = View.GONE
                requireView().findViewById<View>(R.id.bottomActionContainer).visibility = View.GONE
            }
            // Voluntario en inicio con actividad futura: apuntarse
            else -> {
                btn.text = "Apuntarse a la actividad"
            }
        }
    }


    // Comprueba si el voluntario ya valoró esta actividad. Si ya valoró, oculta el botón.
    private fun cargarEstadoBotonValorar(btn: MaterialButton, act: Actividad) {
        val uid = FirebaseRepository.usuarioActualUid() ?: return
        lifecycleScope.launch {
            val res = FirebaseRepository.obtenerValoracionDeVoluntario(act.id, uid)
            if (res.isSuccess) {
                val valoracion = res.getOrThrow()
                if (valoracion == null) {
                    btn.text = "Valorar actividad"
                    btn.isEnabled = true
                } else {
                    btn.visibility = View.GONE
                    requireView().findViewById<View>(R.id.bottomActionContainer).visibility = View.GONE
                }
            } else {
                btn.text = "Valorar actividad"
                btn.isEnabled = true
            }
        }
    }

    // Ejecuta la acción correcta al pulsar el botón: apuntarse, cancelar, abrir valoración o editar.
    private fun manejarClickBoton(rolUsuario: String, act: Actividad, btn: MaterialButton) {
        val uid = FirebaseRepository.usuarioActualUid()
        if (uid == null) {
            Toast.makeText(requireContext(), "No hay sesión", Toast.LENGTH_SHORT).show()
            return
        }

        // Voluntario en historial: abrir diálogo de valoración
        if (rolUsuario == "voluntario" && vieneDeHistorialVoluntario) {
            abrirDialogoValoracion(act)
            return
        }

        // Organizador: editar (placeholder)
        if (rolUsuario == "organizador") {
            Toast.makeText(requireContext(), "Editar actividad: próximamente", Toast.LENGTH_SHORT).show()
            return
        }

        // Voluntario: apuntarse o cancelar
        btn.isEnabled = false
        lifecycleScope.launch {
            val resultado = if (vieneDeActivo) {
                FirebaseRepository.cancelarInscripcion(act.id, uid)
            } else {
                FirebaseRepository.apuntarseAActividad(act.id, uid)
            }

            if (resultado.isSuccess) {
                val mensaje = if (vieneDeActivo) "Inscripción cancelada" else "¡Te has apuntado!"
                Toast.makeText(requireContext(), mensaje, Toast.LENGTH_SHORT).show()
                requireActivity().supportFragmentManager.popBackStack()
            } else {
                Toast.makeText(
                    requireContext(),
                    resultado.exceptionOrNull()?.message ?: "Error desconocido",
                    Toast.LENGTH_LONG
                ).show()
                btn.isEnabled = true
            }
        }
    }

    // Carga la valoración previa del voluntario y abre el ValoracionDialog.
    // El callback onValoracionGuardada recarga las valoraciones y el estado del botón al cerrar.
    private fun abrirDialogoValoracion(act: Actividad) {
        val main = requireActivity() as MainActivity
        val usuario = main.usuarioActual ?: return

        lifecycleScope.launch {
            val res = FirebaseRepository.obtenerValoracionDeVoluntario(act.id, usuario.uid)
            val valoracionExistente = if (res.isSuccess) res.getOrNull() else null

            val dialog = ValoracionDialog(
                actividad = act,
                voluntario = usuario,
                valoracionExistente = valoracionExistente,
                onValoracionGuardada = {
                    // Tras guardar, recargamos las valoraciones y el estado del botón
                    viewRoot?.let { v ->
                        cargarValoraciones(v, act.id)
                        val btn = v.findViewById<MaterialButton>(R.id.btnApuntarse)
                        cargarEstadoBotonValorar(btn, act)
                    }
                }
            )
            dialog.show(parentFragmentManager, "valoracion_dialog")
        }
    }

    // Inicializa el RecyclerView de voluntarios con su adapter (solo se llama si el usuario es organizador).
    private fun configurarRecyclerVoluntarios(view: View) {
        val recycler = view.findViewById<RecyclerView>(R.id.recyclerVoluntarios)
        voluntarioAdapter = VoluntarioAdapter(listaVoluntarios)
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = voluntarioAdapter
    }

    // Consulta a Firestore los voluntarios apuntados y los muestra en la lista; si no hay ninguno, muestra un texto.
    private fun cargarVoluntarios(view: View, actividadId: String) {
        val tvTitulo = view.findViewById<TextView>(R.id.tvTituloVoluntarios)
        val tvSinVoluntarios = view.findViewById<TextView>(R.id.tvSinVoluntarios)
        val recycler = view.findViewById<RecyclerView>(R.id.recyclerVoluntarios)

        tvTitulo.visibility = View.VISIBLE

        lifecycleScope.launch {
            val resultado = FirebaseRepository.obtenerVoluntariosDeActividad(actividadId)
            if (resultado.isSuccess) {
                val voluntarios = resultado.getOrThrow()
                listaVoluntarios.clear()
                listaVoluntarios.addAll(voluntarios)
                voluntarioAdapter.notifyDataSetChanged()

                if (voluntarios.isEmpty()) {
                    tvSinVoluntarios.visibility = View.VISIBLE
                    recycler.visibility = View.GONE
                } else {
                    tvSinVoluntarios.visibility = View.GONE
                    recycler.visibility = View.VISIBLE
                }
            }
        }
    }

    // Inicializa el RecyclerView de valoraciones con su adapter.
    private fun configurarRecyclerValoraciones(view: View) {
        val recycler = view.findViewById<RecyclerView>(R.id.recyclerValoraciones)
        valoracionAdapter = ValoracionAdapter(listaValoraciones)
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = valoracionAdapter
    }

    // Carga las valoraciones de la actividad. Si la actividad es futura, oculta toda la sección.
    // El voluntario ve solo la suya; el organizador ve todas las de esa actividad.
    private fun cargarValoraciones(view: View, actividadId: String) {
        val tvTitulo = view.findViewById<TextView>(R.id.tvTituloValoraciones)
        val tvSinVal = view.findViewById<TextView>(R.id.tvSinValoraciones)
        val recycler = view.findViewById<RecyclerView>(R.id.recyclerValoraciones)

        val act = actividad ?: return
        val esPasada = act.fechaTimestamp != null &&
                act.fechaTimestamp.compareTo(Timestamp.now()) < 0

        if (!esPasada) {
            tvTitulo.visibility = View.GONE
            tvSinVal.visibility = View.GONE
            recycler.visibility = View.GONE
            return
        }

        val rolUsuario = (requireActivity() as MainActivity).rolUsuario

        // Cambiamos el título según el rol
        tvTitulo.text = if (rolUsuario == "voluntario" && vieneDeHistorialVoluntario) {
            "Mi valoración"
        } else {
            "Valoraciones"
        }
        tvTitulo.visibility = View.VISIBLE

        lifecycleScope.launch {
            val valoraciones: List<Valoracion> = if (rolUsuario == "voluntario" && vieneDeHistorialVoluntario) {
                // Solo carga la del voluntario actual
                val uid = FirebaseRepository.usuarioActualUid() ?: return@launch
                val res = FirebaseRepository.obtenerValoracionDeVoluntario(actividadId, uid)
                if (res.isSuccess) {
                    listOfNotNull(res.getOrNull())
                } else {
                    emptyList()
                }
            } else {
                // El organizador ve todas
                val res = FirebaseRepository.obtenerValoracionesDeActividad(actividadId)
                if (res.isSuccess) res.getOrThrow() else emptyList()
            }

            listaValoraciones.clear()
            listaValoraciones.addAll(valoraciones)
            valoracionAdapter.notifyDataSetChanged()

            if (valoraciones.isEmpty()) {
                tvSinVal.text = if (rolUsuario == "voluntario" && vieneDeHistorialVoluntario) {
                    "Aún no has valorado esta actividad"
                } else {
                    "Aún no hay valoraciones"
                }
                tvSinVal.visibility = View.VISIBLE
                recycler.visibility = View.GONE
            } else {
                tvSinVal.visibility = View.GONE
                recycler.visibility = View.VISIBLE
            }
        }
    }

    // Lanza Google Maps con la dirección de la actividad. Si Maps no está instalado muestra un Toast.
    private fun abrirEnGoogleMaps(direccion: String) {
        // geo:0,0?q= es el esquema URI que entiende Google Maps para buscar por texto de dirección
        val uri = Uri.parse("geo:0,0?q=${Uri.encode(direccion)}")
        val mapIntent = Intent(Intent.ACTION_VIEW, uri)
        mapIntent.setPackage("com.google.android.apps.maps")
        try {
            startActivity(mapIntent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(
                requireContext(),
                "No tienes instalada la aplicación de Google Maps",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Anula viewRoot para que los callbacks de las corrutinas activas no accedan a la vista destruida.
    override fun onDestroyView() {
        super.onDestroyView()
        viewRoot = null
    }
}
