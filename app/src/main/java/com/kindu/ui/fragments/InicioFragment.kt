package com.kindu.ui.fragments

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.ListenerRegistration
import com.kindu.R
import com.kindu.data.model.Actividad
import com.kindu.data.repository.FirebaseRepository
import com.kindu.ui.MainActivity
import com.kindu.ui.adapters.ActividadAdapter

// Fragment principal que muestra las actividades disponibles con actualización en tiempo real.
// El organizador ve solo las que él creó; el voluntario ve todas menos las que ya tiene reservadas o están llenas.
class InicioFragment : Fragment(R.layout.fragment_inicio) {

    private lateinit var adapter: ActividadAdapter
    private val listaActividades = mutableListOf<Actividad>()
    private var listenerActividades: ListenerRegistration? = null
    private var listenerReservas: ListenerRegistration? = null

    private var todasLasActivas = listOf<Actividad>()
    private var idsReservadas = emptySet<String>()
    private var rolUsuario: String = ""

    private lateinit var tvSinActividades: TextView

    // Configura el RecyclerView y arranca los listeners de Firestore según el rol del usuario.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerViewInicio)
        tvSinActividades = view.findViewById(R.id.tvSinActividades)
        rolUsuario = (requireActivity() as MainActivity).rolUsuario

        adapter = ActividadAdapter(listaActividades) { actividadSeleccionada ->
            val fragmentDetalle = DetalleActividadFragment()
            val bundle = Bundle().apply {
                putParcelable("actividad_pulsada", actividadSeleccionada)
            }
            fragmentDetalle.arguments = bundle

            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.mainFragmentContainer, fragmentDetalle)
                .addToBackStack(null)
                .commit()
        }

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        val uid = FirebaseRepository.usuarioActualUid()

        if (rolUsuario == "organizador" && uid != null) {
            listenerActividades = FirebaseRepository.escucharActividadesActivasDeOrganizador(
                uidOrganizador = uid,
                onCambio = { nuevasActividades ->
                    listaActividades.clear()
                    listaActividades.addAll(nuevasActividades)
                    adapter.notifyDataSetChanged()
                    tvSinActividades.visibility = if (nuevasActividades.isEmpty()) View.VISIBLE else View.GONE
                },
                onError = { error ->
                    Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            )
        } else {
            listenerActividades = FirebaseRepository.escucharActividadesActivas(
                onCambio = { nuevasActividades ->
                    todasLasActivas = nuevasActividades
                    actualizarLista()
                },
                onError = { error ->
                    Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            )

            if (uid != null) {
                listenerReservas = FirebaseRepository.escucharIdsReservadasDeVoluntario(
                    uidVoluntario = uid,
                    onCambio = { nuevosIds ->
                        idsReservadas = nuevosIds
                        actualizarLista()
                    },
                    onError = { error ->
                        Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }

    // Filtra actividades con hueco y no reservadas por el voluntario; actualiza el adapter y el mensaje vacío.
    // Se llama desde los dos listeners (actividades y reservas) para mantenerse siempre sincronizado.
    private fun actualizarLista() {
        val filtradas = todasLasActivas.filter { it.cupoActual < it.cupoMaximo && it.id !in idsReservadas }
        listaActividades.clear()
        listaActividades.addAll(filtradas)
        adapter.notifyDataSetChanged()
        tvSinActividades.visibility = if (filtradas.isEmpty()) View.VISIBLE else View.GONE
    }

    // Elimina los listeners de Firestore para no recibir más callbacks sobre una vista ya destruida.
    override fun onDestroyView() {
        super.onDestroyView()
        listenerActividades?.remove()
        listenerReservas?.remove()
    }
}
