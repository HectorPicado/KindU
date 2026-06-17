package com.kindu.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.kindu.R
import com.kindu.data.model.Valoracion

// Adapter para la lista de valoraciones de una actividad.
// Genera las estrellas repitiendo caracteres Unicode ★ (rellena) y ☆ (vacía).
class ValoracionAdapter(
    private val lista: MutableList<Valoracion>
) : RecyclerView.Adapter<ValoracionAdapter.ValoracionViewHolder>() {

    inner class ValoracionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvAvatar: TextView = itemView.findViewById(R.id.tvAvatarValoracion)
        val tvNombre: TextView = itemView.findViewById(R.id.tvNombreValoracion)
        val tvEstrellas: TextView = itemView.findViewById(R.id.tvEstrellasValoracion)
        val tvComentario: TextView = itemView.findViewById(R.id.tvComentarioValoracion)
    }

    // Infla el layout item_valoracion para cada fila de la lista.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ValoracionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_valoracion, parent, false)
        return ValoracionViewHolder(view)
    }

    // Rellena nombre, avatar, estrellas y comentario; oculta el comentario si está vacío.
    override fun onBindViewHolder(holder: ValoracionViewHolder, position: Int) {
        val v = lista[position]
        holder.tvNombre.text = v.nombreVoluntario
        holder.tvAvatar.text = obtenerIniciales(v.nombreVoluntario)
        // Genera algo como "★★★☆☆": tantas rellenas como puntuación y el resto vacías hasta 5
        holder.tvEstrellas.text = "★".repeat(v.puntuacion) + "☆".repeat(5 - v.puntuacion)

        if (v.comentario.isBlank()) {
            holder.tvComentario.visibility = View.GONE
        } else {
            holder.tvComentario.visibility = View.VISIBLE
            holder.tvComentario.text = v.comentario
        }
    }

    override fun getItemCount(): Int = lista.size

    // Misma lógica que en VoluntarioAdapter: genera las iniciales para el avatar circular.
    private fun obtenerIniciales(nombre: String): String {
        val partes = nombre.trim().split(" ").filter { it.isNotBlank() }
        return when {
            partes.isEmpty() -> "?"
            partes.size == 1 -> partes[0].first().uppercase()
            else -> "${partes.first().first()}${partes.last().first()}".uppercase()
        }
    }
}
