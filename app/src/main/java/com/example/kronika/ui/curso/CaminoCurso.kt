package com.example.kronika.ui.curso

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import com.example.kronika.data.model.Nodo
import com.example.kronika.data.repository.NodoProgreso
import com.example.kronika.ui.components.Nubes
import com.example.kronika.ui.nodo.TIPO_LECTURA
import kotlin.math.sin

/** Estado de un nodo del camino según el progreso guardado. */
internal enum class EstadoNodo { COMPLETADO, ACTUAL, BLOQUEADO }

internal sealed interface Fila {
    val clave: String

    data class Cabecera(
        val unidad: UnidadUi,
        val numero: Int,
        val nodoIds: List<String>,
        val nodosConEstrellas: Int,      // las lecturas no dan estrellas
        val bloqueada: Boolean = false   // la unidad que sigue a la en curso: se ve, pero no se puede abrir
    ) : Fila {
        override val clave get() = "unidad_${unidad.id}"
    }

    /** Unidad que existe en el curso pero todavía no tiene nodos. */
    data class Vacia(val unidadId: String) : Fila {
        override val clave get() = "vacia_$unidadId"
    }

    /** `posicion` es el lugar global del nodo en el curso (sirve para la onda y para el desbloqueo). */
    data class ItemNodo(
        val nodo: Nodo,
        val posicion: Int,
        val esUltimoDeUnidad: Boolean,
        val unidadId: String?,
        val tipoSiguiente: String?,          // tipo del nodo que sigue en su unidad (null si es el último)
        val siguienteEsUltimo: Boolean       // el que sigue cierra la unidad (el camino llega derecho a él)
    ) : Fila {
        override val clave get() = nodo.id
    }

    /** Nubes que tapan lo que viene después de la unidad siguiente. `unidadActual` es el número de la unidad en curso. */
    data class Niebla(val unidadActual: Int) : Fila {
        override val clave get() = "niebla"
    }
}

internal class Camino(val filas: List<Fila>, val ordenados: List<Nodo>)

/**
 * Agrupa los nodos por unidad: unidades por `orden`, y dentro de cada una los nodos por `orden`.
 * El `orden` de los nodos solo se compara dentro de su unidad (puede reiniciarse en cada una).
 * Todas las unidades del curso se muestran, tengan nodos o no.
 * Los nodos cuya unidad no existe van al final, sin cabecera.
 */
internal fun construirCamino(nodos: List<Nodo>, unidades: List<UnidadUi>): Camino {
    val filas = mutableListOf<Fila>()
    val ordenados = mutableListOf<Nodo>()

    fun agregarGrupo(unidad: UnidadUi?, numero: Int, grupo: List<Nodo>) {
        val ordenado = grupo.sortedBy { it.orden }
        if (unidad != null) filas += Fila.Cabecera(unidad, numero, ordenado.map { it.id }, ordenado.count { it.tipo != TIPO_LECTURA })
        if (ordenado.isEmpty()) {
            if (unidad != null) filas += Fila.Vacia(unidad.id)
            return
        }
        ordenado.forEachIndexed { i, nodo ->
            filas += Fila.ItemNodo(
                nodo, ordenados.size,
                esUltimoDeUnidad = i == ordenado.lastIndex,
                unidadId = unidad?.id,
                tipoSiguiente = ordenado.getOrNull(i + 1)?.tipo,
                siguienteEsUltimo = i + 1 == ordenado.lastIndex
            )
            ordenados += nodo
        }
    }

    // `unidad` acepta tanto "unidad_id" como "unidadId" de Firestore
    val porUnidad = nodos.groupBy { it.unidad }
    unidades.sortedBy { it.orden }.forEachIndexed { i, unidad ->
        agregarGrupo(unidad, i + 1, porUnidad[unidad.id].orEmpty())
    }

    val conocidas = unidades.map { it.id }.toSet()
    agregarGrupo(null, 0, nodos.filter { it.unidad !in conocidas })

    return Camino(filas, ordenados)
}

/**
 * Estado de cada nodo según el progreso guardado.
 * - Completado: marcado como completado en el progreso.
 * - Actual (desbloqueado): todos sus `requiere` completados; si no tiene `requiere`,
 *   se desbloquea al completar el nodo anterior (en el orden del camino, cruzando unidades).
 * - Bloqueado: el resto.
 */
internal fun calcularEstados(
    nodos: List<Nodo>,
    progreso: Map<String, NodoProgreso>
): Map<String, EstadoNodo> {
    val ids = nodos.map { it.id }.toSet()
    fun hecho(id: String) = progreso[id]?.completado == true

    return nodos.mapIndexed { i, nodo ->
        val estado = when {
            hecho(nodo.id) -> EstadoNodo.COMPLETADO
            else -> {
                // Un prerrequisito borrado no bloquea (igual que en la function)
                val requisitos = nodo.requiere.filter { it in ids }
                val desbloqueado =
                    if (requisitos.isNotEmpty()) requisitos.all(::hecho)
                    else i == 0 || hecho(nodos[i - 1].id)
                if (desbloqueado) EstadoNodo.ACTUAL else EstadoNodo.BLOQUEADO
            }
        }
        nodo.id to estado
    }.toMap()
}

/** El primer nodo que falta completar (null si ya están todos). */
internal fun Camino.nodoJugable(estados: Map<String, EstadoNodo>): Nodo? =
    ordenados.firstOrNull { estados[it.id] == EstadoNodo.ACTUAL }

/** El próximo nodo jugable de un curso: el mismo que la pantalla del curso marca como "actual"; lo usa la pantalla de racha. */
internal fun proximoNodo(
    nodos: List<Nodo>,
    unidades: List<UnidadUi>,
    progreso: Map<String, NodoProgreso>
): Nodo? {
    val camino = construirCamino(nodos, unidades)
    return camino.nodoJugable(calcularEstados(camino.ordenados, progreso))
}

/** La unidad que contiene al nodo jugable (null si ya no queda ninguno). */
internal fun List<Fila>.unidadEnCurso(idJugable: String?): Fila.Cabecera? =
    if (idJugable == null) null else firstOrNull { it is Fila.Cabecera && idJugable in it.nodoIds } as Fila.Cabecera?

/**
 * Corta el camino en la unidad en la que está el usuario: se ve esa unidad completa, la tarjeta de la
 * siguiente (bloqueada) y después una niebla de nubes que tapa todo lo demás.
 * Si el curso ya terminó o la unidad en curso es la última, se muestra todo.
 */
internal fun List<Fila>.conNiebla(idJugable: String?): List<Fila> {
    val actual = unidadEnCurso(idJugable) ?: return this
    val siguiente = (indexOf(actual) + 1 until size).firstOrNull { this[it] is Fila.Cabecera } ?: return this
    return subList(0, siguiente) + (this[siguiente] as Fila.Cabecera).copy(bloqueada = true) + Fila.Niebla(actual.numero)
}

/** Deja afuera los nodos de las unidades plegadas (las cabeceras siempre se ven). */
internal fun List<Fila>.sinPlegadas(desplegada: (String) -> Boolean): List<Fila> = filter { f ->
    when (f) {
        is Fila.ItemNodo -> f.unidadId == null || desplegada(f.unidadId)
        is Fila.Vacia -> desplegada(f.unidadId)
        else -> true
    }
}