package com.example.kronika.data.repository

import com.example.kronika.data.model.Pregunta
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class PreguntaRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /**
     * Trae las preguntas de una lección UNA sola vez (no escucha cambios:
     * el contenido no debe cambiar mientras el usuario está respondiendo).
     */
    suspend fun obtenerPreguntas(leccionId: String): List<Pregunta> =
        db.collection("lecciones")
            .document(leccionId)
            .collection("preguntas")
            .get()
            .await()
            .documents
            .mapNotNull { runCatching { it.toObject(Pregunta::class.java) }.getOrNull() }
}