package com.example.kronika.core.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.repository.UsuarioRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Rol (y si le falta unirse a una institución) del usuario con sesión iniciada (null si no hay sesión o el perfil todavía no cargó).
 * La navegación lo usa para decidir qué pestañas mostrar: un alumno ve sus aulas, el resto ve
 * el contenido general. Sigue los cambios de sesión (cerrar sesión y entrar con otra cuenta).
 */
class SesionViewModel : ViewModel() {

    private val usuarioRepo = UsuarioRepository()

    @OptIn(ExperimentalCoroutinesApi::class)
    val rol: StateFlow<String?> = uidActual()
        .flatMapLatest { uid ->
            if (uid == null) flowOf(null)
            else usuarioRepo.observarUsuario(uid).map { it?.rol }.catch { emit(null) }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * true si es un alumno cuya cuenta todavía no está en ninguna institución (`institucionId` vacío): hasta que
     * ingrese un código no puede entrar a ninguna otra pantalla. false si no le hace falta; null si no hay sesión
     * o el perfil todavía no cargó (en ese caso no se decide nada).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val requiereInstitucion: StateFlow<Boolean?> = uidActual()
        .flatMapLatest { uid ->
            if (uid == null) flowOf(null)
            else usuarioRepo.observarUsuario(uid)
                .map { u -> u?.let { it.rol == "alumno" && it.institucionId.isNullOrBlank() } }
                .catch { emit(null) }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private fun uidActual(): Flow<String?> = callbackFlow {
        val auth = FirebaseAuth.getInstance()
        val oyente = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(oyente) // emite enseguida el estado actual
        awaitClose { auth.removeAuthStateListener(oyente) }
    }
}