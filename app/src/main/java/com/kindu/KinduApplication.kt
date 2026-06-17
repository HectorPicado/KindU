package com.kindu

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

// Clase de aplicación personalizada. Se instancia antes que cualquier Activity.
// Aquí se aplican ajustes globales que deben estar activos desde el arranque de la app.
class KinduApplication : Application() {
    // Configura el modo de visualización global antes de que se cree ninguna Activity.
    override fun onCreate() {
        super.onCreate()
        // Forzar modo claro siempre, ignorando el ajuste del sistema
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }
}