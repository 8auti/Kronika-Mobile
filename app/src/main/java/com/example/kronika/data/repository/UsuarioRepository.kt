package com.example.kronika.data.repository

import com.example.kronika.data.model.Usuario
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class UsuarioRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /** Escucha el perfil users/{uid}; emite null si el documento no existe. */
    fun observarUsuario(uid: String): Flow<Usuario?> = callbackFlow {
        val registro = db.collection("users").document(uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(runCatching { snap?.toObject(Usuario::class.java) }.getOrNull())
            }
        awaitClose { registro.remove() }
    }

    /** Cambia el nombre que se ve en la app y en el ranking. */
    suspend fun actualizarNombre(uid: String, nombre: String) {
        db.collection("users").document(uid).update("nombre", nombre).await()
    }

    /** Guarda el ícono: la imagen de una carta ("foto_url"). Vacío = volver a la inicial del nombre. */
    suspend fun actualizarFoto(uid: String, fotoUrl: String) {
        db.collection("users").document(uid).update("foto_url", fotoUrl).await()
    }
}