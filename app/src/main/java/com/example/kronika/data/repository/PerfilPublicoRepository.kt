package com.example.kronika.data.repository

import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await

/** Lo que se puede ver del perfil de otro jugador. Nunca incluye correo ni datos privados. */
data class PerfilPublico(
    val nombre: String,
    val fotoUrl: String,
    val liga: String,
    val puntos: Int,
    val racha: Int,
    val nivel: Int,
    val premium: Boolean
)

class PerfilPublicoRepository(
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance("southamerica-east1")
) {
    /** Pide al servidor el perfil público de [uid] (la function `obtenerPerfilPublico`). */
    suspend fun obtener(uid: String): PerfilPublico {
        val resultado = functions.getHttpsCallable("obtenerPerfilPublico").call(mapOf("uid" to uid)).await()
        val datos = resultado.data as? Map<*, *> ?: error("Respuesta inesperada del servidor")
        fun numero(clave: String) = (datos[clave] as? Number)?.toInt() ?: 0
        return PerfilPublico(
            nombre = datos["nombre"] as? String ?: "",
            fotoUrl = datos["fotoUrl"] as? String ?: "",
            liga = datos["liga"] as? String ?: "",
            puntos = numero("puntos"),
            racha = numero("racha"),
            nivel = numero("nivel").coerceAtLeast(1),
            premium = datos["premium"] as? Boolean ?: false
        )
    }
}
