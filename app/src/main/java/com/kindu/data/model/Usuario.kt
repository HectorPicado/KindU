package com.kindu.data.model

// Representa un usuario de la app. El rol puede ser "voluntario" (se registra desde la app)
// o "organizador" (solo se crea manualmente desde Firebase Console, nunca desde la app).
data class Usuario(
    val uid: String = "",
    val email: String = "",
    val nombre: String = "",
    val rol: String = "voluntario" // "voluntario" o "organizador"
)
