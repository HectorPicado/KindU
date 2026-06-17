package com.kindu.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.kindu.R
import com.kindu.data.model.Actividad

// Adapter para mostrar tarjetas de actividad en un RecyclerView.
// Recibe onActividadClick para notificar al fragment qué actividad pulsó el usuario.
class ActividadAdapter(
    private val listaActividades: MutableList<Actividad>,
    private val onActividadClick: (Actividad) -> Unit
) : RecyclerView.Adapter<ActividadAdapter.ActividadViewHolder>() {

    inner class ActividadViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitulo: TextView = itemView.findViewById(R.id.tvTituloActividad)
        val tvOng: TextView = itemView.findViewById(R.id.tvNombreOng)
        val tvFecha: TextView = itemView.findViewById(R.id.tvFechaHora)
        val tvDuracion: TextView = itemView.findViewById(R.id.tvDuracionActividad)
        val tvLugar: TextView = itemView.findViewById(R.id.tvLugar)
        val tvCupo: TextView = itemView.findViewById(R.id.tvCupo)

        init {
            itemView.setOnClickListener {
                // bindingAdapterPosition es más seguro que adapterPosition cuando hay animaciones en el RecyclerView
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val actividadPulsada = listaActividades[position]
                    onActividadClick(actividadPulsada)
                }
            }
        }
    }

    // Infla el layout item_actividad y lo envuelve en un ViewHolder listo para reutilizar.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActividadViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_actividad, parent, false)
        return ActividadViewHolder(view)
    }

    // Rellena los TextViews de la tarjeta con los datos de la actividad en esa posición.
    override fun onBindViewHolder(holder: ActividadViewHolder, position: Int) {
        val actividad = listaActividades[position]

        holder.tvTitulo.text = actividad.titulo
        holder.tvOng.text = actividad.ong
        holder.tvFecha.text = actividad.fecha
        holder.tvDuracion.text = "Duración estimada: ${actividad.duracion}"
        holder.tvLugar.text = actividad.lugar
        holder.tvCupo.text = "${actividad.cupoActual}/${actividad.cupoMaximo}"
    }

    override fun getItemCount(): Int {
        return listaActividades.size
    }
}
