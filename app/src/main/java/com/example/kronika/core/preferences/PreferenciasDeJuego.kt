package com.example.kronika.core.preferences

import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.core.content.edit

/**
 * Preferencias del usuario sobre cómo se siente el juego. Se guardan en el teléfono.
 *
 * La pantalla de Configuración las cambia con:
 *   setVibracionActiva(valor), setSonidoActivo(valor), setReducirAnimaciones(valor), setModoTema(modo)
 * Todo el juego ya lee estos valores, así que el cambio se aplica al instante.
 */

/** Cómo se ve la app: igual que el teléfono, siempre claro o siempre oscuro. */
enum class ModoTema { SISTEMA, CLARO, OSCURO }

class PreferenciasDeJuego private constructor(contexto: Context) {

    private val prefs: SharedPreferences =
        contexto.getSharedPreferences("preferencias_juego", Context.MODE_PRIVATE)

    private val _vibracionActiva = MutableStateFlow(prefs.getBoolean(VIBRACION, true))

    /** Si el teléfono vibra al acertar, errar, completar, etc. Por defecto sí. */
    val vibracionActiva: StateFlow<Boolean> = _vibracionActiva.asStateFlow()

    private val _tamanoFuente = MutableStateFlow(TamanoFuente.desde(prefs.getString(TAMANO_FUENTE, null)))
    val tamanoFuente: StateFlow<TamanoFuente> = _tamanoFuente.asStateFlow()

    fun setTamanoFuente(tamano: TamanoFuente) {
        prefs.edit { putString(TAMANO_FUENTE, tamano.name) }
        _tamanoFuente.value = tamano
    }

    private val _sonidoActivo = MutableStateFlow(prefs.getBoolean(SONIDO, true))

    /** Si suenan los efectos (acierto, error, nodo completado, cartas...). Por defecto sí. */
    val sonidoActivo: StateFlow<Boolean> = _sonidoActivo.asStateFlow()

    private val _modoTema = MutableStateFlow(leerModoTema())

    /** Tema de la app. Por defecto sigue al teléfono. */
    val modoTema: StateFlow<ModoTema> = _modoTema.asStateFlow()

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

    fun setSonidoActivo(activo: Boolean) {
        prefs.edit { putBoolean(SONIDO, activo) }
        _sonidoActivo.value = activo
    }

    fun setModoTema(modo: ModoTema) {
        prefs.edit { putString(MODO_TEMA, modo.name) }
        _modoTema.value = modo
    }

    private fun leerModoTema(): ModoTema =
        ModoTema.entries.firstOrNull { it.name == prefs.getString(MODO_TEMA, null) } ?: ModoTema.SISTEMA

    fun setReducirAnimaciones(reducir: Boolean) {
        prefs.edit { putBoolean(REDUCIR_ANIMACIONES, reducir) }
        _reducirAnimaciones.value = reducir
    }

    companion object {
        private const val VIBRACION = "vibracion"
        private const val REDUCIR_ANIMACIONES = "reducir_animaciones"
        private const val SONIDO = "sonido"
        private const val MODO_TEMA = "modo_tema"
        private const val TAMANO_FUENTE = "tamano_fuente"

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