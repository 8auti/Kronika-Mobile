package com.example.kronika.ui.ranking

import com.example.kronika.ui.components.insignias.LigaUi
import android.content.Context

/**
 * Recuerda, en este teléfono, la última liga que vio cada usuario. Sirve para saber si acaba de
 * ascender y mostrarle la pantalla de felicitación UNA sola vez.
 */
object UltimaLigaVista {
    private const val ARCHIVO = "liga_vista"

    /**
     * Compara `ligaActual` con la última guardada para ese usuario y guarda la actual.
     * Devuelve true solo si SUBIÓ de liga. Devuelve false la primera vez (no hay nada guardado,
     * p. ej. tras reinstalar la app) y si se quedó igual o bajó.
     */
    fun ascendio(contexto: Context, uid: String, ligaActual: LigaUi): Boolean {
        val prefs = contexto.applicationContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
        val clave = "liga_$uid"
        val anterior = prefs.getString(clave, null)
            ?.let { id -> LigaUi.values().firstOrNull { it.id == id } }

        prefs.edit().putString(clave, ligaActual.id).apply()   // se guarda siempre, antes de navegar
        // El orden del enum es el orden de las ligas: BRONCE < PLATA < ORO < PLATINO < DIAMANTE < RUBI
        return anterior != null && ligaActual.ordinal > anterior.ordinal
    }
}