package com.example.kronika.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName

/** Tipos de pregunta que la app sabe resolver. Para sumar uno: agregarlo acá y en LeccionScreen. */
enum class TipoPregunta {
    MULTIPLE_CHOICE,
    DESCONOCIDO;

    companion object {
        fun desde(valor: String): TipoPregunta =
            values().firstOrNull { it.name.equals(valor, ignoreCase = true) } ?: DESCONOCIDO
    }
}

/**
 * Documento de lecciones/{leccionId}/preguntas/{preguntaId}.
 * Campos en Firestore: pregunta, respuestas (array), respuesta_correcta_index, tipo_pregunta.
 */
data class Pregunta(
    @DocumentId val id: String = "",
    val pregunta: String = "",
    val respuestas: List<String> = emptyList(),
    @get:PropertyName("respuesta_correcta_index") @set:PropertyName("respuesta_correcta_index")
    var respuestaCorrectaIndex: Int = 0,
    @get:PropertyName("tipo_pregunta") @set:PropertyName("tipo_pregunta")
    var tipoPregunta: String = ""
) {
    @get:Exclude
    val tipo: TipoPregunta get() = TipoPregunta.desde(tipoPregunta)
}