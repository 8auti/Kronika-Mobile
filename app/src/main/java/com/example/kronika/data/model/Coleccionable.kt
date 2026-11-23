package com.example.kronika.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

/**
 * Carta del catálogo (colección "coleccionables"). Qué cartas tiene cada usuario se guarda aparte,
 * en users/{uid}.coleccionables_obtenidos (id de carta -> fecha_obtenido y origen).
 */
@IgnoreExtraProperties
data class Coleccionable(
    @DocumentId val id: String = "",
    val nombre: String = "",
    val titulo: String = "",
    val descripcion: String = "",
    @get:PropertyName("imagen_url") @set:PropertyName("imagen_url")
    var imagenUrl: String = "",
    val rareza: String = "",     // "comun" | "rara" | "legendaria"
    val activa: Boolean = true,
    val pista: String = "",      // cómo conseguirla (se muestra mientras está bloqueada)
    val coleccion: String = ""   // grupo temático, ej. "Mitología Griega" (vacío = sin grupo)
) {
    /** Lo que se muestra como nombre: `nombre`, o `titulo` si el nombre está vacío. */
    @get:Exclude
    val nombreVisible: String get() = nombre.ifBlank { titulo }
}