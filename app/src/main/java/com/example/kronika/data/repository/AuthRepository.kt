package com.example.kronika.data.repository

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await

/** La contraseña actual que escribió el usuario no coincide con la de su cuenta. */
class ContrasenaActualIncorrectaException : Exception("La contraseña actual no es correcta")

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance("southamerica-east1")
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
        reautenticar(actual)
        auth.currentUser!!.updatePassword(nueva).await()
    }

    /** Manda el correo de Firebase con el enlace para elegir una contraseña nueva. */
    suspend fun enviarRecuperacion(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    /**
     * Elimina la cuenta y todos sus datos: reverifica la contraseña, refresca el token y llama a la
     * Cloud Function `eliminarCuenta` (borra Firestore y el usuario de Auth). Después cierra sesión.
     */
    suspend fun eliminarCuenta(contrasena: String) {
        reautenticar(contrasena)
        auth.currentUser!!.getIdToken(true).await()
        functions.getHttpsCallable("eliminarCuenta").call().await()
        auth.signOut()
    }

    fun cerrarSesion() = auth.signOut()

    /** Vuelve a validar la contraseña; si no coincide lanza [ContrasenaActualIncorrectaException]. */
    private suspend fun reautenticar(contrasena: String) {
        val usuario = auth.currentUser ?: error("No hay una sesión iniciada")
        val email = usuario.email ?: error("Tu cuenta no tiene un correo asociado")
        try {
            usuario.reauthenticate(EmailAuthProvider.getCredential(email, contrasena)).await()
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            throw ContrasenaActualIncorrectaException()
        }
    }
}