package com.kronika.app.data.model

import com.example.kronika.data.model.Unidad
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

/**
 * Documento de la colección "cursos" en Firestore.
 * Firestore necesita valores por defecto para poder deserializar.
 */
data class Curso(
    @DocumentId val id: String = "",
    val titulo: String = "",
    val descripcion: String = "",
    @get:PropertyName("imagen_url") @set:PropertyName("imagen_url")
    var imagenUrl: String = "",
    val publicado: Boolean = false,
    @get:PropertyName("tipo_creador") @set:PropertyName("tipo_creador")
    var tipoCreador: String = "",
    @get:PropertyName("acceso_anticipado") @set:PropertyName("acceso_anticipado")
    var accesoAnticipado: Boolean = false,
    // Cantidad de nodos del curso: la mantiene la Cloud Function (mantenerNodos). 0 = todavía sin calcular.
    @get:PropertyName("nodos_total") @set:PropertyName("nodos_total")
    var nodosTotal: Int = 0,
    val unidades: List<Unidad> = emptyList(),
    val version: Int = 1
)