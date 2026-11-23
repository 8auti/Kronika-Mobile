package com.example.kronika.data.repository

import com.example.kronika.data.model.Coleccionable
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private const val TAG = "Coleccion"

class ColeccionRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    /** El catálogo completo de cartas, en tiempo real. */
    fun observarCatalogo(): Flow<List<Coleccionable>> = callbackFlow {
        val registro = db.collection("coleccionables")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val lista = snap?.documents.orEmpty()
                    .mapNotNull { runCatching { it.toObject(Coleccionable::class.java) }.getOrNull() }
                trySend(lista)
            }
        awaitClose { registro.remove() }
    }

    /**
     * Las cartas que tiene el usuario, en tiempo real: idDeCarta -> momento en que la obtuvo
     * (ms desde epoch; 0 si el dato no trae fecha). Vacío si no hay sesión o no obtuvo ninguna.
     */
    fun observarObtenidos(): Flow<Map<String, Long>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyMap())
            close()
            return@callbackFlow
        }
        val registro = db.collection("users").document(uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val crudo = snap?.get("coleccionables_obtenidos") as? Map<*, *> ?: emptyMap<Any, Any>()
                val obtenidos = crudo.entries.mapNotNull { (id, valor) ->
                    val cartaId = id as? String ?: return@mapNotNull null
                    val fecha = ((valor as? Map<*, *>)?.get("fecha_obtenido") as? Timestamp)?.toDate()?.time ?: 0L
                    cartaId to fecha
                }.toMap()
                trySend(obtenidos)
            }
        awaitClose { registro.remove() }
    }
}