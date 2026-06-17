package com.kindu.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.kindu.R
import com.kindu.data.model.Usuario

// Adapter para la lista de voluntarios apuntados a una actividad.
// El avatar muestra las iniciales del nombre calculadas por obtenerIniciales.
class VoluntarioAdapter(
    private val listaVoluntarios: MutableList<Usuario>
) : RecyclerView.Adapter<VoluntarioAdapter.VoluntarioViewHolder>() {

    inner class VoluntarioViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvAvatar: TextView = itemView.findViewById(R.id.tvAvatarVoluntario)
        val tvNombre: TextView = itemView.findViewById(R.id.tvNombreVoluntario)
        val tvEmail: TextView = itemView.findViewById(R.id.tvEmailVoluntario)
    }

    // Infla el layout item_voluntario para cada fila de la lista.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VoluntarioViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_voluntario, parent, false)
        return VoluntarioViewHolder(view)
    }

    // Rellena nombre, email y las iniciales del avatar para el voluntario en esa posición.
    override fun onBindViewHolder(holder: VoluntarioViewHolder, position: Int) {
        val voluntario = listaVoluntarios[position]
        holder.tvNombre.text = voluntario.nombre
        holder.tvEmail.text = voluntario.email
        holder.tvAvatar.text = obtenerIniciales(voluntario.nombre)
    }

    override fun getItemCount(): Int = listaVoluntarios.size

    // Extrae la primera letra del nombre y la primera del apellido para el avatar circular.
    // Con una sola palabra devuelve solo esa inicial; sin nombre devuelve "?".
    private fun obtenerIniciales(nombre: String): String {
        val partes = nombre.trim().split(" ").filter { it.isNotBlank() }
        return when {
            partes.isEmpty() -> "?"
            partes.size == 1 -> partes[0].first().uppercase()
            else -> "${partes.first().first()}${partes.last().first()}".uppercase()
        }
    }
}
