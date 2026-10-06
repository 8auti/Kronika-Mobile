package com.example.kronika.data.repository

import com.example.kronika.data.model.Leccion
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class LeccionRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /** Lecciones de un curso: colección "lecciones" filtrada por curso_id. */
    fun observarLecciones(cursoId: String): Flow<List<Leccion>> = callbackFlow {
        val registro = db.collection("lecciones")
            .whereEqualTo("curso_id", cursoId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                // Se ordena acá para no necesitar un índice compuesto en Firestore
                val lecciones = snap?.documents.orEmpty()
                    .mapNotNull { runCatching { it.toObject(Leccion::class.java) }.getOrNull() }
                    .sortedBy { it.orden }
                trySend(lecciones)
            }
        awaitClose { registro.remove() }
    }
}