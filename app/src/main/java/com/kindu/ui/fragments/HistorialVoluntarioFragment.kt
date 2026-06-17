package com.kindu.ui.fragments

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.kindu.R
import com.kindu.data.model.Actividad
import com.kindu.data.repository.FirebaseRepository
import com.kindu.ui.adapters.HistorialVoluntarioAdapter
import kotlinx.coroutines.launch

// Fragment con el historial personal del voluntario: actividades pasadas en las que participó.
// Además de cargar las actividades, obtiene qué IDs ya fueron valoradas para mostrar la píldora de estado.
class HistorialVoluntarioFragment : Fragment(R.layout.fragment_historial_voluntario) {

    private lateinit var adapter: HistorialVoluntarioAdapter
    private val listaHistorial = mutableListOf<Actividad>()
    private val valoradas = mutableSetOf<String>()

    // Carga el historial y las valoraciones en secuencia (corrutina suspendida) y actualiza el adapter.
    // Ambas consultas a Firestore van dentro del mismo launch para no necesitar callbacks anidados.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerHistorialVoluntario)
        val tvVacio = view.findViewById<TextView>(R.id.tvHistorialVacio)

        adapter = HistorialVoluntarioAdapter(listaHistorial, valoradas) { actividadSeleccionada ->
            val fragmentDetalle = DetalleActividadFragment()
            val bundle = Bundle().apply {
                putParcelable("actividad_pulsada", actividadSeleccionada)
                putBoolean("viene_de_historial_voluntario", true)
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
            Toast.makeText(requireContext(), "No hay sesión", Toast.LENGTH_SHORT).show()
            return
        }

        // Cargamos historial + actividades valoradas en paralelo
        lifecycleScope.launch {
            val resHist = FirebaseRepository.obtenerHistorialVoluntario(uid)
            val resVal = FirebaseRepository.obtenerActividadesValoradas(uid)

            if (resHist.isSuccess) {
                val actividades = resHist.getOrThrow()
                listaHistorial.clear()
                listaHistorial.addAll(actividades)

                if (resVal.isSuccess) {
                    valoradas.clear()
                    valoradas.addAll(resVal.getOrThrow())
                }

                adapter.notifyDataSetChanged()

                if (actividades.isEmpty()) {
                    tvVacio.text = "No hay ninguna actividad en tu historial"
                    tvVacio.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                } else {
                    tvVacio.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                }
            } else {
                tvVacio.text = "No se pudo cargar el historial"
                tvVacio.visibility = View.VISIBLE
                recyclerView.visibility = View.GONE
            }
        }
    }
}
