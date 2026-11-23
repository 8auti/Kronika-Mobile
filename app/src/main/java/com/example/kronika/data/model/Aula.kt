package com.example.kronika.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

/**
 * Documento de la colección "aulas". El alumno solo necesita el nombre; el código de invitación
 * (codigo_aula) y el resto de los campos se ignoran a propósito.
 */
@IgnoreExtraProperties
data class Aula(
    @DocumentId val id: String = "",
    val nombre: String = "",
    @get:PropertyName("profesor_id") @set:PropertyName("profesor_id")
    var profesorId: String = "",
    @get:PropertyName("institucion_id") @set:PropertyName("institucion_id")
    var institucionId: String = ""
)