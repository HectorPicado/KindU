package com.kindu.data.model

import com.google.firebase.Timestamp

// Representa la valoración que un voluntario hace sobre una actividad pasada.
// El ID en Firestore es "actividadId_voluntarioUid", lo que garantiza una sola valoración por actividad (UPSERT).
// nombreVoluntario se guarda aquí directamente para no necesitar otra consulta a la colección usuarios.
data class Valoracion(
    var id: String = "",
    val actividadId: String = "",
    val voluntarioUid: String = "",
    val organizadorUid: String = "",
    val nombreVoluntario: String = "",
    val puntuacion: Int = 0,
    val comentario: String = "",
    val fecha: Timestamp? = null
)
