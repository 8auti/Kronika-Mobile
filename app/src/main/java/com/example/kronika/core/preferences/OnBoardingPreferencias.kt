package com.example.kronika.core.preferences

import android.content.Context
import androidx.core.content.edit

/**
 * Recuerda en este teléfono qué cuentas ya vieron la introducción, para mostrarla una sola vez por cuenta.
 * Vive en su propio archivo de preferencias para no tocar PreferenciasDeJuego.
 */
object OnboardingPreferencias {
    private const val ARCHIVO = "onboarding"

    fun visto(contexto: Context, uid: String?): Boolean =
        contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).getBoolean(clave(uid), false)

    fun marcarVisto(contexto: Context, uid: String?) {
        contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit {
            putBoolean(
                clave(uid),
                true
            )
        }
    }

    private fun clave(uid: String?) = "visto_${uid.orEmpty()}"
}