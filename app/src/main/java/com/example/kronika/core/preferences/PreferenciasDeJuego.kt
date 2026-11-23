package com.example.kronika.core.preferences

import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Preferencias del usuario sobre cómo se siente el juego. Se guardan en el teléfono.
 *
 * Para la pantalla de Ajustes, alcanza con conectar dos interruptores:
 *   PreferenciasDeJuego.obtener(context).setVibracionActiva(valor)
 *   PreferenciasDeJuego.obtener(context).setReducirAnimaciones(valor)
 * Todo el juego ya lee estos valores, así que el cambio se aplica al instante.
 */
class PreferenciasDeJuego private constructor(contexto: Context) {

    private val prefs: SharedPreferences =
        contexto.getSharedPreferences("preferencias_juego", Context.MODE_PRIVATE)

    private val _vibracionActiva = MutableStateFlow(prefs.getBoolean(VIBRACION, true))

    /** Si el teléfono vibra al acertar, errar, completar, etc. Por defecto sí. */
    val vibracionActiva: StateFlow<Boolean> = _vibracionActiva.asStateFlow()

    // Mientras el usuario no lo toque, sigue al sistema: si tiene desactivadas las animaciones
    // del teléfono (Accesibilidad > Quitar animaciones), la app también las reduce.
    private val _reducirAnimaciones =
        MutableStateFlow(prefs.getBoolean(REDUCIR_ANIMACIONES, sistemaSinAnimaciones(contexto)))

    /** Si se evitan las animaciones decorativas (confeti, pulsos, rebotes). Por defecto, lo que diga el sistema. */
    val reducirAnimaciones: StateFlow<Boolean> = _reducirAnimaciones.asStateFlow()

    fun setVibracionActiva(activa: Boolean) {
        prefs.edit().putBoolean(VIBRACION, activa).apply()
        _vibracionActiva.value = activa
    }

    fun setReducirAnimaciones(reducir: Boolean) {
        prefs.edit().putBoolean(REDUCIR_ANIMACIONES, reducir).apply()
        _reducirAnimaciones.value = reducir
    }

    companion object {
        private const val VIBRACION = "vibracion"
        private const val REDUCIR_ANIMACIONES = "reducir_animaciones"

        @Volatile
        private var instancia: PreferenciasDeJuego? = null

        fun obtener(contexto: Context): PreferenciasDeJuego =
            instancia ?: synchronized(this) {
                instancia ?: PreferenciasDeJuego(contexto.applicationContext).also { instancia = it }
            }

        private fun sistemaSinAnimaciones(contexto: Context): Boolean =
            Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}