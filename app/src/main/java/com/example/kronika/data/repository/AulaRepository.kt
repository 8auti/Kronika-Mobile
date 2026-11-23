package com.example.kronika.data.repository

import com.example.kronika.data.model.Aula
import com.example.kronika.data.model.Mensaje
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions
import com.kronika.app.data.model.Curso
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/** Respuesta de la function unirseAula. */
data class AulaUnida(val aulaId: String, val nombre: String, val yaInscripto: Boolean)

/** Todo lo que el alumno hace con sus aulas: ver en cuáles está, unirse con un código y ver sus cursos. */
class AulaRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance("southamerica-east1"),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    /**
     * Las aulas del alumno, en tiempo real: se escuchan sus inscripciones y se lee cada aula.
     * Un aula que ya no existe (o que no se pudo leer) simplemente no aparece.
     */
    fun observarMisAulas(): Flow<List<Aula>> = observarIdsDeMisAulas().map { ids ->
        coroutineScope {
            ids.map { id ->
                async { runCatching { leerAula(id) }.getOrNull() }
            }.awaitAll().filterNotNull().sortedBy { it.nombre.lowercase() }
        }
    }

    private suspend fun leerAula(aulaId: String): Aula? =
        db.collection("aulas").document(aulaId).get().await().toObject(Aula::class.java)

    private fun observarIdsDeMisAulas(): Flow<List<String>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registro = db.collection("inscripcion_aula")
            .whereEqualTo("alumno_id", uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val ids = snap?.documents.orEmpty()
                    .mapNotNull { it.getString("aula_id") }
                    .distinct()
                trySend(ids)
            }
        awaitClose { registro.remove() }
    }

    /** Cursos publicados de un aula (los que armó el profesor), ordenados por título. */
    fun observarCursosDeAula(aulaId: String): Flow<List<Curso>> = callbackFlow {
        val registro = db.collection("cursos")
            .whereEqualTo("aula_id", aulaId)
            .whereEqualTo("publicado", true)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val lista = snap?.documents.orEmpty()
                    .mapNotNull { runCatching { it.toObject(Curso::class.java) }.getOrNull() }
                    .sortedBy { it.titulo.lowercase() }
                trySend(lista)
            }
        awaitClose { registro.remove() }
    }

    /**
     * Mensajes del profesor en un aula, del más nuevo al más viejo, en tiempo real.
     * La colección también puede tener mensajes de alumnos (el foro): se descartan acá porque esta
     * pantalla es solo para leer los del profesor. Se filtra en la app (en vez de en la consulta)
     * para no necesitar un índice compuesto de Firestore.
     */
    fun observarMensajesDelProfesor(aulaId: String): Flow<List<Mensaje>> = callbackFlow {
        val registro = db.collection("aulas").document(aulaId).collection("mensajes")
            .orderBy("fecha", Query.Direction.DESCENDING)
            .limit(200)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val lista = snap?.documents.orEmpty()
                    .mapNotNull { runCatching { it.toObject(Mensaje::class.java) }.getOrNull() }
                    .filter { it.autorRol == "profesor" && it.texto.isNotBlank() }
                trySend(lista)
            }
        awaitClose { registro.remove() }
    }

    /**
     * Une al alumno a un aula con el código de invitación. La inscripción la crea el servidor
     * (la app no puede escribirla). Si el código no sirve, lanza FirebaseFunctionsException.
     */
    suspend fun unirseAula(codigo: String): AulaUnida {
        val data = functions.getHttpsCallable("unirseAula")
            .call(hashMapOf("codigo" to codigo.trim()))
            .await().data as Map<*, *>
        return AulaUnida(
            aulaId = data["aulaId"] as? String ?: "",
            nombre = data["nombre"] as? String ?: "",
            yaInscripto = data["yaInscripto"] as? Boolean ?: false
        )
    }
}