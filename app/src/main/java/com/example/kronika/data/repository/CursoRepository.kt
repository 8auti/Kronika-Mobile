package com.kronika.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.kronika.app.data.model.Curso
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class CursoRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /** Cursos oficiales (los de profesor viven dentro de cada aula). */
    fun observarCursos(): Flow<List<Curso>> = callbackFlow {
        val registro = db.collection("cursos")
            .whereEqualTo("tipo_creador", "editor")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val cursos = snap?.toObjects(Curso::class.java).orEmpty()
                    .sortedBy { it.orden }
                trySend(cursos)
            }
        awaitClose { registro.remove() }
    }
}