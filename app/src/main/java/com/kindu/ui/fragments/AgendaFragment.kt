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
import com.kindu.ui.adapters.ActividadAdapter

// Fragment que muestra las actividades futuras en las que el voluntario está inscrito (su agenda personal).
// Se actualiza en tiempo real: una cancelación de inscripción desaparece del listado de inmediato.
class AgendaFragment : Fragment(R.layout.fragment_agenda) {

    private lateinit var adapter: ActividadAdapter
    private val listaActivo = mutableListOf<Actividad>()
    private var listener: ListenerRegistration? = null

    // Configura el RecyclerView y abre el listener de actividades activas del voluntario.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerViewAgenda)
        val tvSinAgenda = view.findViewById<TextView>(R.id.tvSinAgenda)

        adapter = ActividadAdapter(listaActivo) { actividadSeleccionada ->
            val fragmentDetalle = DetalleActividadFragment()
            val bundle = Bundle().apply {
                putParcelable("actividad_pulsada", actividadSeleccionada)
                putBoolean("viene_de_activo", true)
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
        if (uid == null) {
            Toast.makeText(requireContext(), "No hay sesión iniciada", Toast.LENGTH_SHORT).show()
            return
        }

        listener = FirebaseRepository.escucharActivasDeVoluntario(
            uidVoluntario = uid,
            onCambio = { nuevasActividades ->
                listaActivo.clear()
                listaActivo.addAll(nuevasActividades)
                adapter.notifyDataSetChanged()
                tvSinAgenda.visibility = if (nuevasActividades.isEmpty()) View.VISIBLE else View.GONE
            },
            onError = { error ->
                Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Cancela el listener para no recibir más actualizaciones tras destruir la vista.
    override fun onDestroyView() {
        super.onDestroyView()
        listener?.remove()
    }
}
