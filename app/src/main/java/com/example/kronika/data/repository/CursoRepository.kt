package com.kronika.app.data.repository

import com.example.kronika.data.model.Nodo
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.kronika.app.data.model.Curso
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CursoRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val cursos get() = db.collection("cursos")

    /** Cursos oficiales publicados (los de profesor viven dentro de cada aula). */
    fun observarCursos(): Flow<List<Curso>> = callbackFlow {
        val registro = cursos
            .whereEqualTo("tipo_creador", "editor")
            .whereEqualTo("publicado", true)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val lista = snap?.toObjects(Curso::class.java).orEmpty()
                    .sortedBy { it.titulo } // ya no existe "orden" en el curso
                trySend(lista)
            }
        awaitClose { registro.remove() }
    }

    /** Un curso con sus unidades (vienen embebidas en el documento). */
    fun observarCurso(cursoId: String): Flow<Curso?> = callbackFlow {
        val registro = cursos.document(cursoId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snap?.toObject(Curso::class.java))
            }
        awaitClose { registro.remove() }
    }

    /** Todos los nodos de un curso, ordenados. Ignora los documentos sin "orden" o mal formados. */
    fun observarNodos(cursoId: String): Flow<List<Nodo>> = callbackFlow {
        val registro = cursos.document(cursoId)
            .collection("nodos")
            .orderBy("orden", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val lista = snap?.documents.orEmpty().mapNotNull { doc ->
                    // Sin "orden" numérico no se muestra
                    if (doc.get("orden") !is Number) return@mapNotNull null
                    // Si el documento está mal formado, se salta en vez de romper la app
                    runCatching { doc.toObject(Nodo::class.java) }.getOrNull()
                }
                trySend(lista)
            }
        awaitClose { registro.remove() }
    }

    /** Nodos de una unidad concreta (ej. "u1"). */
    fun observarNodosDeUnidad(cursoId: String, unidadId: String): Flow<List<Nodo>> = callbackFlow {
        val registro = cursos.document(cursoId)
            .collection("nodos")
            .whereEqualTo("unidad_id", unidadId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val lista = snap?.toObjects(Nodo::class.java).orEmpty()
                    .sortedBy { it.orden }
                trySend(lista)
            }
        awaitClose { registro.remove() }
    }

    /** Solo el título de un nodo (más liviano que traer el nodo entero). */
    suspend fun obtenerTituloNodo(cursoId: String, nodoId: String): String? =
        cursos.document(cursoId)
            .collection("nodos").document(nodoId)
            .get().await()
            .getString("titulo")

    /** Lectura puntual de un nodo (útil al abrir una lección). */
    suspend fun obtenerNodo(cursoId: String, nodoId: String): Nodo? =
        cursos.document(cursoId)
            .collection("nodos").document(nodoId)
            .get().await()
            .toObject(Nodo::class.java)
}