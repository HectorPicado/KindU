package com.kindu.data.model

import android.os.Parcelable
import com.google.firebase.Timestamp
import kotlinx.parcelize.Parcelize

// Representa una actividad de voluntariado publicada por un organizador.
// Implementa Parcelable para pasarla entre fragments con un Bundle sin volver a consultar Firestore.
// fecha es el texto legible para la UI; fechaTimestamp es el Timestamp real para filtrar y ordenar.
@Parcelize
data class Actividad(
    var id: String = "",
    val titulo: String = "",
    val ong: String = "",
    val creadorUid: String = "",
    val fecha: String = "",
    val fechaTimestamp: Timestamp? = null,
    val duracion: String = "",
    val lugar: String = "",
    val cupoActual: Int = 0,
    val cupoMaximo: Int = 0,
    val descripcion: String = ""
) : Parcelable
