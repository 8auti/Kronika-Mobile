package com.example.kronika.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

/**
 * Documento de la colección "lecciones" (nivel superior).
 * Campos en Firestore: curso_id, creador_id, nombre, orden.
 * Se usa @PropertyName porque en Firestore los campos están en snake_case.
 */
data class Leccion(
    @DocumentId val id: String = "",
    @get:PropertyName("curso_id") @set:PropertyName("curso_id")
    var cursoId: String = "",
    @get:PropertyName("creador_id") @set:PropertyName("creador_id")
    var creadorId: String = "",
    val nombre: String = "",
    val orden: Int = 0,
    val esJefe: Boolean = false   // opcional: si no existe el campo, queda en false
)