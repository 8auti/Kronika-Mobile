package com.example.kronika.ui.nodo

import com.example.kronika.data.model.Bloque
import com.example.kronika.data.model.Reto
import com.example.kronika.data.repository.RespuestaReto

// Lógica pura de los retos: no toca Firebase ni coroutines, solo recibe datos y devuelve datos.
// Todo lo que está acá se puede probar sin levantar la app.

// ---------- Validaciones: se descartan los retos mal formados ----------

/** Emparejar: al menos 2 pares completos y sin figuras repetidas (la function exige "izquierda" únicas). */
internal fun paresValidos(reto: Reto): Boolean =
    reto.pares.size >= 2 &&
            reto.pares.all { it.izquierda.isNotBlank() && it.derecha.isNotBlank() } &&
            reto.pares.map { it.izquierda }.toSet().size == reto.pares.size

/** Ordenar: al menos 2 elementos con texto. */
internal fun ordenValido(reto: Reto): Boolean =
    reto.items.size >= 2 && reto.items.all { it.isNotBlank() }

/** Lectura: texto con contenido o imagen con url. */
internal fun bloqueValido(b: Bloque): Boolean = when (b.tipo) {
    "texto" -> b.texto.isNotBlank()
    "imagen" -> b.url.isNotBlank()
    else -> false
}

// ---------- Armado de cada reto ----------

/**
 * Arma el tablero de emparejar: la columna izquierda con las figuras en el orden guardado en la
 * base, y la derecha con las hazañas mezcladas (así la fila de cada una no delata la pareja).
 */
internal fun armarTablero(reto: Reto?): EmparejarState {
    val pares = reto?.pares.orEmpty()
    val izquierda = pares.mapIndexed { i, par -> Carta(i, par.izquierda) }
    val derecha = mezclarCartas(pares.mapIndexed { i, par -> Carta(i, par.derecha) })
    return EmparejarState(izquierda = izquierda, derecha = derecha)
}

/** Mezcla las cartas evitando que queden en el mismo orden que la columna de la izquierda. */
private fun mezclarCartas(cartas: List<Carta>): List<Carta> {
    if (cartas.size < 2) return cartas
    val original = cartas.map { it.parIndex }
    var mezcladas = cartas.shuffled()
    while (mezcladas.map { it.parIndex } == original) mezcladas = cartas.shuffled()
    return mezcladas
}

/** Mezcla los elementos de ordenar, evitando que salgan ya en el orden correcto. */
internal fun mezclarItems(items: List<String>): List<ItemOrdenar> {
    val originales = items.mapIndexed { i, texto -> ItemOrdenar(i, texto) }
    if (items.distinct().size < 2) return originales
    var mezclados = originales.shuffled()
    while (mezclados.map { it.texto } == items) mezclados = originales.shuffled()
    return mezclados
}

/** Deja el estado listo para jugar el reto `indice` (limpia lo del reto anterior). */
internal fun NodoUiState.paraReto(indice: Int): NodoUiState {
    val reto = retos.getOrNull(indice)
    // Cada reto puede ser de un tipo distinto (sobre todo en un jefe)
    val tipoDelReto = tipoDeReto(reto, tipo)
    return copy(
        indice = indice,
        turno = turno + 1,
        comprobada = false,
        trivia = TriviaState(),
        emparejar = if (tipoDelReto == TIPO_EMPAREJAR) armarTablero(reto) else EmparejarState(),
        ordenar = OrdenarState(
            items = if (tipoDelReto == TIPO_ORDENAR) mezclarItems(reto?.items.orEmpty()) else emptyList()
        )
    )
}

// ---------- Evaluación ----------

/** Trivia y ordenar. Devuelve (acertó, valor a enviar a la function) o null si todavía no se puede comprobar. */
internal fun evaluar(s: NodoUiState, reto: Reto): Pair<Boolean, Any>? = when (s.tipoReto) {
    TIPO_TRIVIA -> s.trivia.seleccion?.let { Pair(it == reto.correctaIndex, it) }
    TIPO_ORDENAR -> Pair(s.ordenElegido == reto.items, s.ordenElegido)
    else -> null
}

/**
 * Resuelve el reto actual (trivia y ordenar) y devuelve el nuevo estado: suma el acierto,
 * descuenta la vida si falló y guarda la respuesta cuando el reto queda cerrado.
 * En ordenar, un error con vidas disponibles NO cierra el reto: se puede reintentar
 * (cada intento fallido cuenta como un fallo y la function lo descuenta de las vidas).
 */
internal fun NodoUiState.comprobado(): NodoUiState {
    val reto = retoActual ?: return this
    val indiceOriginal = indicesRetos.getOrNull(indice) ?: return this
    if (comprobada) return this
    val (acerto, valor) = evaluar(this, reto) ?: return this

    val vidasNuevas = if (acerto) vidas else descontarVida(vidas, vidasInfinitas)
    val fallos = if (tipoReto == TIPO_ORDENAR && !acerto) ordenar.fallos + 1 else ordenar.fallos
    val cierraReto = acerto || tipoReto != TIPO_ORDENAR || sinVidas(vidasNuevas, vidasInfinitas)

    return copy(
        comprobada = true,
        aciertos = aciertos + if (acerto) 1 else 0,
        vidas = vidasNuevas,
        ordenar = ordenar.copy(fallos = fallos),
        // En un duelo, cada reto acertado le saca vida al jefe
        jefe = if (tipo == TIPO_JEFE && acerto) jefe.golpeado() else jefe,
        respuestas = if (cierraReto) {
            respuestas + RespuestaReto(indiceOriginal, valor, if (tipoReto == TIPO_ORDENAR) fallos else 0)
        } else {
            respuestas
        }
    )
}

/** Emparejar: dos cartas son pareja si comparten `parIndex`. */
internal fun sonPareja(a: Carta, b: Carta): Boolean = a.parIndex == b.parIndex

private fun parComoMapa(izquierda: String, derecha: String): Map<String, String> =
    mapOf("izquierda" to izquierda, "derecha" to derecha)

/** Respuesta de emparejar con todos los pares del reto (tablero completo). */
internal fun valorEmparejarCompleto(reto: Reto): List<Map<String, String>> =
    reto.pares.map { parComoMapa(it.izquierda, it.derecha) }

/** Respuesta de emparejar con los pares que alcanzó a armar (cuando se acaban las vidas a mitad del reto). */
internal fun valorEmparejarParcial(reto: Reto, emparejados: Set<Int>): List<Map<String, String>> =
    emparejados.sorted()
        .mapNotNull { reto.pares.getOrNull(it) }
        .map { parComoMapa(it.izquierda, it.derecha) }

// ---------- Vidas ----------

/** Resta una vida (sin bajar de 0). Con vidas infinitas no resta. */
internal fun descontarVida(vidas: Int, infinitas: Boolean): Int =
    if (infinitas) vidas else (vidas - 1).coerceAtLeast(0)

internal fun sinVidas(vidas: Int, infinitas: Boolean): Boolean = !infinitas && vidas <= 0

// ---------- Jefe ----------

private val TIPOS_DE_RETO = setOf(TIPO_TRIVIA, TIPO_EMPAREJAR, TIPO_ORDENAR)

/**
 * Tipo de un reto. El `tipo` explícito del reto manda; si no lo tiene, en un jefe se deduce de los
 * datos y en el resto vale el tipo del nodo. Tiene que dar lo mismo que `tipoDeReto` de la Cloud Function.
 */
internal fun tipoDeReto(reto: Reto?, tipoNodo: String): String {
    if (reto == null) return ""
    if (reto.tipo in TIPOS_DE_RETO) return reto.tipo
    if (tipoNodo != TIPO_JEFE) return tipoNodo
    return when {
        reto.pares.isNotEmpty() -> TIPO_EMPAREJAR
        reto.items.isNotEmpty() -> TIPO_ORDENAR
        else -> TIPO_TRIVIA
    }
}

/** Si un reto está bien formado según su tipo. La Cloud Function aplica las mismas reglas (retoValido). */
internal fun retoValido(reto: Reto, tipoNodo: String): Boolean = when (tipoDeReto(reto, tipoNodo)) {
    TIPO_EMPAREJAR -> paresValidos(reto)
    TIPO_ORDENAR -> ordenValido(reto)
    TIPO_TRIVIA -> reto.esValido
    else -> false
}

/**
 * Cuánta vida pierde el jefe por cada reto acertado cuando el nodo no define el daño: lo justo para
 * que acertar todos los retos VÁLIDOS lo derrote. Tiene que dar lo mismo que la Cloud Function
 * (Math.ceil(vida / cantidad de retos válidos)).
 */
internal fun danioPorAcierto(vidaJefe: Int, totalRetos: Int): Int =
    if (totalRetos > 0) kotlin.math.ceil(vidaJefe / totalRetos.toDouble()).toInt() else vidaJefe

internal fun JefeState.golpeado(): JefeState = copy(vidaActual = (vidaActual - danio).coerceAtLeast(0))

/**
 * Pasa al siguiente reto del duelo. Un reto fallado vuelve al final de la cola; si no queda
 * ninguno y el jefe sigue vivo, empieza otra vuelta con todos los retos.
 */
internal fun NodoUiState.siguienteDelDuelo(): NodoUiState {
    val actual = jefe.cola.firstOrNull()
    var cola = jefe.cola.drop(1)
    if (!esCorrecta && actual != null) cola = cola + actual
    if (cola.isEmpty()) cola = retos.indices.toList()
    return copy(jefe = jefe.copy(cola = cola)).paraReto(cola.first())
}