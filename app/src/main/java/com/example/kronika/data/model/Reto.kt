package com.example.kronika.data.model

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName

/**
 * Convierte lo que venga de Firestore a Int: acepta números y números guardados como texto ("2").
 * Devuelve null si no se puede. Es la misma tolerancia que tiene la Cloud Function (aNumero).
 */
internal fun numeroComoInt(valor: Any?): Int? = when (valor) {
    is Number -> valor.toInt()
    is String -> valor.trim().toDoubleOrNull()?.toInt()
    else -> null
}

data class Par(
    val izquierda: String = "",
    val derecha: String = ""
)

data class Reto(
    val id: String = "",
    val tipo: String = "",

    @get:PropertyName("pregunta") @set:PropertyName("pregunta")
    var texto: String = "",

    @get:PropertyName("respuestas") @set:PropertyName("respuestas")
    var opciones: List<String> = emptyList(),

    // El índice de la respuesta correcta puede venir con dos nombres (el del panel y el de las
    // pruebas manuales) y como número o como texto. La function acepta las dos formas; la app también.
    @get:PropertyName("respuesta_correcta_index") @set:PropertyName("respuesta_correcta_index")
    var correctaBruta: Any? = null,
    @get:PropertyName("correcta_index") @set:PropertyName("correcta_index")
    var correctaBrutaAlt: Any? = null,

    // Para lecciones de tipo 'emparejar'
    val pares: List<Par> = emptyList(),

    // Para lecciones de tipo 'ordenar'
    val consigna: String = "",                   // ordenar: el enunciado
    val items: List<String> = emptyList(),       // ordenar: los elementos, en el orden CORRECTO
) {
    /** Índice de la opción correcta; -1 si falta o no es un número (el reto queda inválido). */
    @get:Exclude
    val correctaIndex: Int
        get() = numeroComoInt(correctaBruta ?: correctaBrutaAlt) ?: -1

    @get:Exclude
    val esValido: Boolean
        get() = texto.isNotBlank() && opciones.size >= 2 && correctaIndex in opciones.indices
}