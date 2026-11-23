package com.example.kronika.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

/** Documento de aulas/{aulaId}/mensajes. El alumno solo los lee. */
@IgnoreExtraProperties
data class Mensaje(
    @DocumentId val id: String = "",
    @get:PropertyName("autor_id") @set:PropertyName("autor_id")
    var autorId: String = "",
    @get:PropertyName("autor_nombre") @set:PropertyName("autor_nombre")
    var autorNombre: String = "",
    @get:PropertyName("autor_rol") @set:PropertyName("autor_rol")
    var autorRol: String = "",
    val texto: String = "",
    val fecha: Timestamp? = null
)