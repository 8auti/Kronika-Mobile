package com.example.kronika.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName

/** Bloque de un nodo de lectura: tipo "texto" (usa `texto`) o "imagen" (usa `url`). */
data class Bloque(
    val tipo: String = "",
    val texto: String = "",
    val url: String = ""
)

/**
 * Datos del jefe de un nodo de tipo "jefe".
 * Igual que la Cloud Function: la vida es `vida_total` (o `vida` si no está) y el daño por acierto
 * es `danio_por_respuesta` (o `danio`); si no hay daño definido se calcula a partir de la vida.
 */
data class Jefe(
    val nombre: String = "",
    val imagen: String = "",
    @get:PropertyName("vida") @set:PropertyName("vida")
    var vidaBruta: Any? = null,
    @get:PropertyName("vida_total") @set:PropertyName("vida_total")
    var vidaTotalBruta: Any? = null,
    @get:PropertyName("danio_por_respuesta") @set:PropertyName("danio_por_respuesta")
    var danioPorRespuestaBruto: Any? = null,
    @get:PropertyName("danio") @set:PropertyName("danio")
    var danioBruto: Any? = null
) {
    /** Vida total del jefe; 0 si falta o no es un número. */
    @get:Exclude
    val vida: Int get() = numeroComoInt(vidaTotalBruta ?: vidaBruta) ?: 0

    /** Daño por acierto si el nodo lo define (y es positivo); null si hay que calcularlo. */
    @get:Exclude
    val danioDefinido: Int? get() = numeroComoInt(danioPorRespuestaBruto ?: danioBruto)?.takeIf { it > 0 }
}

data class Nodo(
    @DocumentId val id: String = "",
    val orden: Int = 0,
    val tipo: String = "",
    val titulo: String = "",

    // La unidad del nodo puede estar guardada como "unidad_id" o como "unidadId"
    // (según quién haya creado el nodo). Se leen las dos y se usa `unidad`.
    @get:PropertyName("unidad_id") @set:PropertyName("unidad_id")
    var unidadId: String = "",
    @get:PropertyName("unidadId") @set:PropertyName("unidadId")
    var unidadIdAlt: String = "",

    val requiere: List<String> = emptyList(),   // ids de nodos que hay que completar antes
    val retos: List<Reto> = emptyList(),        // trivia, emparejar, ordenar
    val bloques: List<Bloque> = emptyList(),    // lectura
    val jefe: Jefe? = null,                     // jefe: nombre, imagen y vida
    val vidasJugador: Int = 0                   // jefe: hoy no se usa (el duelo gasta las vidas globales)
) {
    /** Id de la unidad a la que pertenece, venga como venga en Firestore. */
    @get:Exclude
    val unidad: String get() = unidadId.ifBlank { unidadIdAlt }

    @get:Exclude
    val esTrivia: Boolean get() = tipo == "trivia"
}