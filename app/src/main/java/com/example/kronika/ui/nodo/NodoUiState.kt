package com.example.kronika.ui.nodo

import com.example.kronika.data.model.Bloque
import com.example.kronika.data.model.Reto
import com.example.kronika.data.repository.RespuestaReto
import com.example.kronika.data.repository.ResultadoNodo

internal const val VIDAS_POR_DEFECTO = 5

// Tipos de nodo (coinciden con el campo "tipo" en Firestore)
const val TIPO_TRIVIA = "trivia"
const val TIPO_EMPAREJAR = "emparejar"
const val TIPO_ORDENAR = "ordenar"
const val TIPO_LECTURA = "lectura"
const val TIPO_JEFE = "jefe"

enum class FinNodo { COMPLETADA, SIN_VIDAS }

// ---------- Estado propio de cada tipo de nodo ----------

/**
 * Trivia: la opción elegida (todavía sin comprobar).
 * Las otras tres son efectos de las cartas del duelo (ver MazoDuelo.kt) y se limpian en cada reto.
 */
data class TriviaState(
    val seleccion: Int? = null,
    val descartadas: Set<Int> = emptySet(),   // opciones quitadas (Descarte, 50/50): no se pueden tocar
    val falladas: Set<Int> = emptySet(),      // opciones ya falladas con Otra chance: en rojo, no se pueden tocar
    val revelada: Boolean = false             // Visión: la correcta se ve marcada
)

/** Una carta del juego de emparejar. Dos cartas son pareja si tienen el mismo `parIndex`. */
data class Carta(val parIndex: Int, val texto: String)

/**
 * Emparejar: dos columnas. La izquierda (las figuras) está en el orden guardado en la base y
 * empieza tapada; la derecha (las hazañas) está siempre visible, mezclada.
 */
data class EmparejarState(
    val izquierda: List<Carta> = emptyList(),
    val derecha: List<Carta> = emptyList(),
    val izquierdaElegida: Int? = null,       // posición elegida en la columna izquierda (se da vuelta)
    val derechaElegida: Int? = null,         // posición elegida en la columna derecha
    val emparejados: Set<Int> = emptySet(),  // parIndex de los pares ya armados
    val bloqueado: Boolean = false,          // true mientras se muestra un par equivocado
    val fallos: Int = 0                      // pares mal armados en el reto actual
)

/** Un elemento del reto de ordenar. `id` es fijo (no cambia al moverlo de lugar). */
data class ItemOrdenar(val id: Int, val texto: String)

/** Ordenar: los elementos en el orden actual (el usuario los va arrastrando). */
data class OrdenarState(
    val items: List<ItemOrdenar> = emptyList(),
    val fallos: Int = 0                      // intentos fallidos en el reto actual (cada uno resta una vida)
)

/** Lectura: los bloques (texto / imagen) a mostrar. */
data class LecturaState(
    val bloques: List<Bloque> = emptyList()
)

/** Jefe: sus datos, cuánta vida le queda y los retos que faltan preguntarle. */
data class JefeState(
    val nombre: String = "",
    val imagen: String = "",
    val vidaTotal: Int = 0,
    val vidaActual: Int = 0,
    val danio: Int = 0,                      // lo que pierde el jefe por cada reto acertado
    val cola: List<Int> = emptyList()        // posiciones (en `retos`) de los retos que siguen; el primero es el actual
)

// ---------- Estado de toda la pantalla ----------

data class NodoUiState(
    // --- Común a todos los tipos ---
    val cargando: Boolean = true,
    val error: String? = null,
    val tipo: String = "",                                // tipo del nodo
    val titulo: String = "",
    val retos: List<Reto> = emptyList(),
    val indicesRetos: List<Int> = emptyList(),            // índice original de cada reto en nodo.retos
    val indice: Int = 0,
    val comprobada: Boolean = false, // trivia/ordenar: se apretó "Comprobar" | emparejar: tablero completo
    val aciertos: Int = 0,
    val respuestas: List<RespuestaReto> = emptyList(),
    val vidas: Int = VIDAS_POR_DEFECTO,
    val vidasInfinitas: Boolean = false,
    val fin: FinNodo? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val resultado: ResultadoNodo? = null,
    val turno: Int = 0,              // sube en cada reto que se juega (reinicia el estado local de la pantalla)

    // --- Cartas del duelo (solo en jefes) ---
    val disponibles: List<CartaEquipada> = emptyList(),   // las cartas del jugador que puede llevar
    val mazo: List<CartaEquipada> = emptyList(),          // las que eligió para este duelo
    val eligiendoMazo: Boolean = false,                   // true hasta que confirma el mazo

    // --- Propio de cada tipo ---
    val trivia: TriviaState = TriviaState(),
    val emparejar: EmparejarState = EmparejarState(),
    val ordenar: OrdenarState = OrdenarState(),
    val lectura: LecturaState = LecturaState(),
    val jefe: JefeState = JefeState()
) {
    val retoActual: Reto? get() = retos.getOrNull(indice)

    /** Tipo del reto que se está jugando. Cada reto puede ser de un tipo distinto (sobre todo en un jefe). */
    val tipoReto: String get() = retoActual?.let { tipoDeReto(it, tipo) } ?: tipo
    val esUltima: Boolean get() = indice == retos.lastIndex

    /** Hay algo para mostrar: retos (trivia/emparejar/ordenar) o bloques (lectura). */
    val hayContenido: Boolean get() = retos.isNotEmpty() || lectura.bloques.isNotEmpty()

    /** Los textos de ordenar, en el orden que dejó el usuario. */
    val ordenElegido: List<String> get() = ordenar.items.map { it.texto }

    val esCorrecta: Boolean
        get() {
            val r = retoActual ?: return false
            if (!comprobada) return false
            return when (tipoReto) {
                TIPO_ORDENAR -> ordenElegido == r.items
                TIPO_EMPAREJAR -> true   // el reto solo se resuelve al armar todas las parejas
                else -> trivia.seleccion == r.correctaIndex
            }
        }

    /** Barra de progreso: retos ya respondidos sobre el total. */
    val progreso: Float
        get() {
            if (retos.isEmpty()) return 0f
            // En ordenar, un intento fallido todavía no cierra el reto (se puede reintentar)
            val resuelto = comprobada && (tipoReto != TIPO_ORDENAR || esCorrecta)
            return (indice + if (resuelto) 1 else 0) / retos.size.toFloat()
        }
}