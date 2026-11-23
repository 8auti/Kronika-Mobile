package com.example.kronika.ui.progreso

import com.example.kronika.data.model.Usuario
import com.example.kronika.ui.components.insignias.LigaUi

/** Días de racha que dan una insignia. El orden es el que se muestra en pantalla. */
val HitosRacha = listOf(2, 7, 15, 30, 50, 100)

data class LogroRacha(val dias: Int, val obtenido: Boolean)
data class LogroLiga(val liga: LigaUi, val obtenido: Boolean)

data class Logros(val rachas: List<LogroRacha>, val ligas: List<LogroLiga>) {
    val rachasObtenidas: Int get() = rachas.count { it.obtenido }
    val ligasObtenidas: Int get() = ligas.count { it.obtenido }
}

/**
 * Qué logros tiene el usuario.
 * - Rachas: una insignia por cada hito que alcanzó alguna vez. Usa `racha_maxima` si la Cloud Function
 *   la escribe; mientras no exista, se apoya en la racha vigente (puede subestimar rachas pasadas).
 * - Ligas: se obtienen todas hasta `liga_maxima` inclusive (si llegó a Plata, tiene también Bronce).
 *   El orden es el del enum LigaUi.
 */
fun calcularLogros(usuario: Usuario?): Logros {
    val mejorRacha = maxOf(usuario?.rachaMaxima ?: 0, usuario?.rachaActual ?: 0)
    val idLiga = usuario?.ligaMaxima.orEmpty().trim().lowercase()
    // No se usa LigaUi.de(): ese devuelve BRONCE si el id no existe, y acá "" significa "ninguna liga"
    val ligaMaxima = LigaUi.values().firstOrNull { it.id == idLiga }?.ordinal ?: -1

    return Logros(
        rachas = HitosRacha.map { LogroRacha(it, obtenido = mejorRacha >= it) },
        ligas = LigaUi.values().map { LogroLiga(it, obtenido = it.ordinal <= ligaMaxima) }
    )
}
