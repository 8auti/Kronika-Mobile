package com.kronika.app.data.model

import com.google.firebase.firestore.DocumentId

/**
 * Documento de la colección "cursos" en Firestore.
 * Firestore necesita valores por defecto para poder deserializar.
 */
data class Curso(
    @DocumentId val id: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val imagenUrl: String = "",
    val tipoCreador: String = "ADMIN",      // "ADMIN" | "PROFESOR"
    val accesoAnticipado: Boolean = false,  // solo premium
    val orden: Int = 0
)