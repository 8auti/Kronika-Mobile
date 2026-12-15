package com.example.kronika.ui.nodo

import com.example.kronika.data.model.Coleccionable

/** Cuántas cartas se pueden llevar a un duelo. */
internal const val MAZO_MAXIMO = 3

internal fun mazoMaximoPara(preguntas: Int): Int = (preguntas / 3).coerceIn(1, MAZO_MAXIMO)
internal val NodoUiState.mazoMaximo: Int get() = mazoMaximoPara(retos.size)

/**
 * Lo que hace una carta en el duelo. El efecto sale de la rareza (ver [efectoDeRareza]), así que no hace
 * falta ningún dato nuevo en Firestore. El orden del enum es de menos a más fuerte.
 *
 * Todos los efectos son SOLO visuales o de reintento: lo que se manda a la Cloud Function (respuestas, daño al
 * jefe, vidas) sigue siendo lo mismo que sin cartas, así que el servidor no necesita saber que existen.
 * Por eso por ahora solo actúan en preguntas de trivia (opción múltiple).
 */
enum class EfectoCarta(
    val titulo: String,
    val descripcion: String,
    val resumen: String,              // frase corta para la hoja "Mis cartas"
    val pasivo: Boolean = false,      // se activa sola, no hay que tocarla
    val opcionesQueQuita: Int = 0
) {
    DESCARTE("Descarte", "Quita una opción incorrecta.", "Elimina 1 opción incorrecta", opcionesQueQuita = 1),
    OTRA_CHANCE("Otra chance", "Se activa sola: perdonás el primer error de una pregunta, sin perder vida.", "Se activa sola: perdona tu primer error", pasivo = true),
    CINCUENTA("50/50", "Quita dos opciones incorrectas.", "Quita 2 opciones incorrectas", opcionesQueQuita = 2),
    VISION("Visión", "Marca la opción correcta.", "Te muestra la respuesta correcta")
}

/** Misma lectura de la rareza que `Rareza.desde`, pero con texto para no depender de ese paquete. */
internal fun efectoDeRareza(rareza: String): EfectoCarta {
    val t = rareza.lowercase()
    return when {
        "legend" in t -> EfectoCarta.VISION
        "epic" in t -> EfectoCarta.CINCUENTA
        "rar" in t -> EfectoCarta.OTRA_CHANCE
        else -> EfectoCarta.DESCARTE
    }
}

/** Una carta que el jugador lleva (o puede llevar) al duelo. Se usa una sola vez. */
data class CartaEquipada(
    val id: String,
    val nombre: String,
    val imagenUrl: String,
    val efecto: EfectoCarta,
    val usada: Boolean = false,
    val rareza: String = ""            // el texto de Firestore; se lee con `Rareza.desde`
)

internal fun Coleccionable.comoEquipada() =
    CartaEquipada(id = id, nombre = nombreVisible, imagenUrl = imagenUrl, efecto = efectoDeRareza(rareza), rareza = rareza)

private fun List<CartaEquipada>.conUsada(id: String) = map { if (it.id == id) it.copy(usada = true) else it }

/**
 * El jugador toca una carta del mazo. Devuelve el estado con el efecto aplicado, o el mismo estado si no se
 * puede usar ahora (no es una trivia, ya respondió, ya se usó, o no hay nada que quitar: ahí no se gasta).
 */
internal fun NodoUiState.usandoCarta(id: String): NodoUiState {
    val carta = mazo.firstOrNull { it.id == id && !it.usada } ?: return this
    val reto = retoActual ?: return this
    if (carta.efecto.pasivo || tipoReto != TIPO_TRIVIA || comprobada || fin != null || eligiendoMazo) return this

    val nueva = when {
        carta.efecto.opcionesQueQuita > 0 -> {
            val quitadas = reto.opciones.indices
                .filter { it != reto.correctaIndex && it !in trivia.descartadas && it !in trivia.falladas }
                .shuffled()
                .take(carta.efecto.opcionesQueQuita)
            if (quitadas.isEmpty()) return this
            trivia.copy(descartadas = trivia.descartadas + quitadas)
        }
        carta.efecto == EfectoCarta.VISION -> {
            if (trivia.revelada) return this
            trivia.copy(revelada = true)
        }
        else -> return this
    }
    return copy(trivia = nueva, mazo = mazo.conUsada(id))
}

/**
 * Otra chance: si hay una sin usar y la opción elegida es incorrecta, se gasta y el error no cuenta:
 * no resta vida, no se guarda como respuesta y la opción queda tachada para volver a elegir.
 * Devuelve null si no aplica (se juega la respuesta normalmente).
 */
internal fun NodoUiState.gastandoOtraChance(opcion: Int): NodoUiState? {
    val reto = retoActual ?: return null
    val carta = mazo.firstOrNull { it.efecto == EfectoCarta.OTRA_CHANCE && !it.usada } ?: return null
    if (tipoReto != TIPO_TRIVIA || comprobada || fin != null || opcion == reto.correctaIndex) return null
    return copy(
        trivia = trivia.copy(falladas = trivia.falladas + opcion),
        mazo = mazo.conUsada(carta.id)
    )
}