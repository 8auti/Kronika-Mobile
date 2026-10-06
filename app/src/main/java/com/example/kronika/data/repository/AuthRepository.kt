package com.example.kronika.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    val haySesion: Boolean get() = auth.currentUser != null

    suspend fun login(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    /** Crea la cuenta en Auth y el perfil en Firestore (users/{uid}). */
    suspend fun registrar(nombre: String, email: String, password: String) {
        val resultado = auth.createUserWithEmailAndPassword(email, password).await()
        val usuario = resultado.user ?: error("No se pudo crear el usuario")
        try {
            db.collection("users").document(usuario.uid)
                .set(
                    mapOf(
                        "nombre" to nombre,
                        "email" to email,
                        "rol" to "usuario",
                        "estado" to "activo",
                        "plan" to "gratis",
                        "vidas" to 5
                    )
                )
                .await()
        } catch (e: Exception) {
            // Si falla el perfil, deshacemos la cuenta para no dejarla a medias
            usuario.delete().await()
            throw e
        }
    }

    fun cerrarSesion() = auth.signOut()
}