package com.example.kronika.data.repository

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/** La contraseña actual que escribió el usuario no coincide con la de su cuenta. */
class ContrasenaActualIncorrectaException : Exception("La contraseña actual no es correcta")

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

    /**
     * Cambia la contraseña de la cuenta. Firebase pide una sesión reciente para esto, así que primero
     * se vuelve a verificar la contraseña actual.
     */
    suspend fun cambiarContrasena(actual: String, nueva: String) {
        val usuario = auth.currentUser ?: error("No hay una sesión iniciada")
        val email = usuario.email ?: error("Tu cuenta no tiene un correo asociado")
        try {
            usuario.reauthenticate(EmailAuthProvider.getCredential(email, actual)).await()
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            throw ContrasenaActualIncorrectaException()
        }
        usuario.updatePassword(nueva).await()
    }

    fun cerrarSesion() = auth.signOut()
}