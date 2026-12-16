package com.example.kronika.core.feedback

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.kronika.core.preferences.PreferenciasDeJuego
import com.example.kronika.core.preferences.rememberPreferencias

/**
 * Vibraciones del juego. Tiene tres usos:
 *
 * - `vibrar(sonido)`: cada evento (el mismo enum `Sonido`) tiene su patrón.
 * - `pulso(intensidad)`: un pulso corto cuya fuerza se elige (0..1). Llamado cada poco con una intensidad
 *   mayor, da una vibración continua que crece (por ejemplo, mientras se rasga el sobre).
 * - `explosion()`: golpe fuerte con réplicas que se apagan (al abrirse el sobre). `cancelar()` corta
 *   lo que esté vibrando.
 *
 * No vibra si el usuario la desactivó en PreferenciasDeJuego ni si el teléfono no puede.
 * Necesita <uses-permission android:name="android.permission.VIBRATE" /> en el manifiesto.
 */
class Vibracion(contexto: Context, private val preferencias: PreferenciasDeJuego) {

    private val vibrador: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            contexto.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            contexto.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    // Algunos teléfonos no pueden variar la intensidad (solo prender y apagar)
    private val controlaIntensidad =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrador?.hasAmplitudeControl() == true

    // Pares (tiempos en ms, intensidad 0..255): pausa, golpe, pausa, golpe...
    private fun patron(sonido: Sonido): Pair<LongArray, IntArray> = when (sonido) {
        Sonido.ACIERTO -> longArrayOf(0, 18) to intArrayOf(0, 90)
        Sonido.ERROR -> longArrayOf(0, 40, 60, 70) to intArrayOf(0, 160, 0, 255)
        Sonido.ESTRELLA -> longArrayOf(0, 25) to intArrayOf(0, 130)
        Sonido.SIN_VIDAS -> longArrayOf(0, 260) to intArrayOf(0, 255)
        Sonido.NODO_COMPLETADO ->
            longArrayOf(0, 30, 70, 40, 70, 50, 70, 160) to intArrayOf(0, 90, 0, 140, 0, 190, 0, 255)
        Sonido.CARTA_DESBLOQUEADA ->
            longArrayOf(0, 20, 40, 20, 40, 20, 40, 120) to intArrayOf(0, 100, 0, 130, 0, 160, 0, 230)
        Sonido.CARTA_DESCARTE -> longArrayOf(0, 25) to intArrayOf(0, 110)
        Sonido.CARTA_CINCUENTA -> longArrayOf(0, 20, 60, 20) to intArrayOf(0, 110, 0, 110)
        Sonido.CARTA_OTRA_CHANCE -> longArrayOf(0, 60, 40, 30) to intArrayOf(0, 200, 0, 120)
        Sonido.CARTA_VISION -> longArrayOf(0, 20, 40, 20, 40, 60) to intArrayOf(0, 80, 0, 110, 0, 160)
        // Revelado del sobre: cuanto más rara la carta, más fuerte y más larga la vibración
        Sonido.REVELA_COMUN -> longArrayOf(0, 25) to intArrayOf(0, 110)
        Sonido.REVELA_RARA -> longArrayOf(0, 30, 50, 40) to intArrayOf(0, 120, 0, 170)
        Sonido.REVELA_EPICA -> longArrayOf(0, 40, 50, 50, 50, 90) to intArrayOf(0, 130, 0, 190, 0, 255)
        Sonido.REVELA_LEGENDARIA ->
            longArrayOf(0, 50, 40, 60, 40, 80, 40, 240) to intArrayOf(0, 140, 0, 190, 0, 230, 0, 255)
    }

    /** El vibrador, solo si el usuario quiere vibración y el teléfono puede. */
    private fun disponible(): Vibrator? {
        if (!preferencias.vibracionActiva.value) return null
        return vibrador?.takeIf { it.hasVibrator() }
    }

    @RequiresPermission(Manifest.permission.VIBRATE)
    fun vibrar(sonido: Sonido) {
        val (tiempos, intensidades) = patron(sonido)
        reproducirPatron(tiempos, intensidades)
    }

    /**
     * Un pulso corto. `intensidad` va de 0 a 1. Cada llamada reemplaza a la anterior, así que repetirla
     * cada ~45 ms con una intensidad creciente se siente como una sola vibración que se intensifica.
     */
    @RequiresPermission(Manifest.permission.VIBRATE)
    fun pulso(intensidad: Float, duracionMs: Long = 50L) {
        val v = disponible() ?: return
        val i = intensidad.coerceIn(0f, 1f)

        // Asi no explota si no tiene permiso
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val efecto = if (controlaIntensidad) {
                    // Por debajo de ~40 casi no se siente, por eso el piso
                    VibrationEffect.createOneShot(duracionMs, (40 + 215 * i).toInt())
                } else {
                    // Sin control de intensidad se imita variando cuánto dura el pulso
                    VibrationEffect.createOneShot((10 + 40 * i).toLong(), VibrationEffect.DEFAULT_AMPLITUDE)
                }
                v.vibrate(efecto)
            } else {
                @Suppress("DEPRECATION")
                v.vibrate((10 + 40 * i).toLong())
            }
        } catch (e: SecurityException) {
            android.util.Log.w("Vibracion", "No se pudo vibrar: ${e.message}")
        }
    }

    /** Golpe fuerte seguido de réplicas que se van apagando: la explosión al abrirse el sobre. */
    @RequiresPermission(Manifest.permission.VIBRATE)
    fun explosion() = reproducirPatron(TIEMPOS_EXPLOSION, INTENSIDADES_EXPLOSION)

    /** Corta lo que esté vibrando. Funciona aunque el usuario haya desactivado la vibración. */
    @RequiresPermission(Manifest.permission.VIBRATE)
    fun cancelar() {
        try {
            vibrador?.cancel()
        } catch (e: SecurityException) {
            android.util.Log.w("Vibracion", "No se pudo cancelar: ${e.message}")
        }
    }

    @RequiresPermission(Manifest.permission.VIBRATE)
    private fun reproducirPatron(tiempos: LongArray, intensidades: IntArray) {
        val v = disponible() ?: return

        // Asi no explota si no tiene permiso
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(tiempos, intensidades, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(tiempos, -1)
            }
        } catch (e: SecurityException) {
            android.util.Log.w("Vibracion", "No se pudo vibrar: ${e.message}")
        }
    }

    private companion object {
        //                                   espera, golpe, pausa, golpe, pausa, golpe, pausa, golpe
        val TIEMPOS_EXPLOSION = longArrayOf(0, 60, 40, 90, 50, 160, 40, 120)
        val INTENSIDADES_EXPLOSION = intArrayOf(0, 255, 0, 210, 0, 140, 0, 70)
    }
}

@Composable
fun rememberVibracion(): Vibracion {
    val contexto = LocalContext.current.applicationContext
    val preferencias = rememberPreferencias()
    return remember { Vibracion(contexto, preferencias) }
}