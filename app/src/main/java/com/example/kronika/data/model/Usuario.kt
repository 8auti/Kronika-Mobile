package com.example.kronika.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

/**
 * Documento users/{uid}. El ID del documento es el uid de Firebase Auth.
 * Los campos de estadísticas (xp, puntos, insignias, racha, cursos) los escribe el
 * panel admin / Cloud Functions, no la app: al registrarse empiezan en 0 por defecto.
 */
data class Usuario(
    @DocumentId val id: String = "",
    val nombre: String = "",
    val email: String = "",
    val rol: String = "usuario",     // "usuario" | "alumno" | "profesor" | "editor" | "admin"
    val estado: String = "activo",   // "activo" | "baneado"
    val plan: String = "gratis",     // "gratis" | "premium"
    val vidas: Int = 5,

    @get:PropertyName("foto_url") @set:PropertyName("foto_url")
    var fotoUrl: String = "",
    val xp: Int = 0,
    val puntos: Int = 0,
    val insignias: Int = 0,
    @get:PropertyName("racha_dias") @set:PropertyName("racha_dias")
    var rachaDias: Int = 0,
    @get:PropertyName("cursos_completados") @set:PropertyName("cursos_completados")
    var cursosCompletados: Int = 0
)