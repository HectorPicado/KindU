package com.kindu.ui.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.kindu.R
import com.kindu.data.model.Actividad

// Adapter para el historial personal del voluntario.
// Muestra una píldora "Valorada" (azul) o "No valorada" (rojo) según si el ID de la actividad
// está en el Set valoradas recibido como parámetro.
class HistorialVoluntarioAdapter(
    private val listaActividades: MutableList<Actividad>,
    private val valoradas: MutableSet<String>,  // IDs de actividades ya valoradas
    private val onActividadClick: (Actividad) -> Unit
) : RecyclerView.Adapter<HistorialVoluntarioAdapter.HistorialViewHolder>() {

    inner class HistorialViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitulo: TextView = itemView.findViewById(R.id.tvTituloActividad)
        val tvOng: TextView = itemView.findViewById(R.id.tvNombreOng)
        val tvFecha: TextView = itemView.findViewById(R.id.tvFechaHora)
        val tvLugar: TextView = itemView.findViewById(R.id.tvLugar)
        val tvEstado: TextView = itemView.findViewById(R.id.tvEstadoValoracion)

        init {
            itemView.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onActividadClick(listaActividades[pos])
                }
            }
        }
    }

    // Infla el layout item_actividad_historial, que incluye la píldora de estado de valoración.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistorialViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_actividad_historial, parent, false)
        return HistorialViewHolder(view)
    }

    // Rellena los datos de la actividad y pinta la píldora de estado según si ya fue valorada o no.
    override fun onBindViewHolder(holder: HistorialViewHolder, position: Int) {
        val actividad = listaActividades[position]

        holder.tvTitulo.text = actividad.titulo
        holder.tvOng.text = actividad.ong
        holder.tvFecha.text = actividad.fecha
        holder.tvLugar.text = actividad.lugar

        // backgroundTintList cambia el color del fondo del drawable sin reemplazar el shape
        if (valoradas.contains(actividad.id)) {
            holder.tvEstado.text = "Valorada"
            holder.tvEstado.backgroundTintList = android.content.res.ColorStateList.valueOf(
                androidx.core.content.ContextCompat.getColor(holder.itemView.context, R.color.logo_primary_blue)
            )
        } else {
            holder.tvEstado.text = "No valorada"
            holder.tvEstado.backgroundTintList = android.content.res.ColorStateList.valueOf(
                Color.parseColor("#C62828") // rojo
            )
        }
    }

    override fun getItemCount(): Int = listaActividades.size
}
