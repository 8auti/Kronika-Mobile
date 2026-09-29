package com.example.kronika.data.model

import com.google.firebase.firestore.DocumentId

data class Curso(
    @DocumentId val id: Int = 0,
    val nombre: String = "",
    val descripcion: String = "",
    val imagen_url: String = ""
)