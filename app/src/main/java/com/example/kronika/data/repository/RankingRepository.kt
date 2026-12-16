package com.example.kronika.data.repository

import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await

/** Una fila de la tabla de la liga. */
data class FilaRanking(
    val posicion: Int,
    val nombre: String,
    val fotoUrl: String,
    val puntos: Int,
    val esYo: Boolean,
    val uid: String = ""
)

/** Lo que devuelve la function obtenerRanking. */
data class Ranking(
    val liga: String,               // "bronce" | "plata" | "oro" | "platino" | "diamante"
    val terminaEn: Long,            // ms desde epoch en que cierra la semana
    val participantes: List<FilaRanking>,
    val yo: FilaRanking
) {
    /** La tabla a mostrar: si el usuario quedó fuera del top, su fila se agrega al final. */
    val filasVisibles: List<FilaRanking>
        get() = if (participantes.any { it.esYo }) participantes else participantes + yo
}

class RankingRepository(
    private val functions: FirebaseFunctions =
        FirebaseFunctions.getInstance("southamerica-east1")
) {
    suspend fun obtener(): Ranking {
        val data = functions.getHttpsCallable("obtenerRanking")
            .call().await().data as? Map<*, *> ?: error("Respuesta vacía")

        return Ranking(
            liga = data["liga"] as? String ?: "bronce",
            terminaEn = (data["terminaEn"] as? Number)?.toLong() ?: 0L,
            participantes = (data["participantes"] as? List<*>).orEmpty().mapNotNull(::fila),
            yo = fila(data["yo"]) ?: error("Falta mi posición")
        )
    }

    private fun fila(crudo: Any?): FilaRanking? {
        val m = crudo as? Map<*, *> ?: return null
        return FilaRanking(
            posicion = (m["posicion"] as? Number)?.toInt() ?: return null,
            nombre = m["nombre"] as? String ?: "",
            fotoUrl = m["fotoUrl"] as? String ?: "",
            puntos = (m["puntos"] as? Number)?.toInt() ?: 0,
            esYo = m["esYo"] as? Boolean ?: false,
            uid = m["uid"] as? String ?: ""   // lo manda obtenerRanking para abrir el perfil del jugador
        )
    }
}