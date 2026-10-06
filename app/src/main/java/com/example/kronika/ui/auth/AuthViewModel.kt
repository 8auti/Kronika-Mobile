package com.example.kronika.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.repository.AuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val cargando: Boolean = false,
    val error: String? = null
)

class AuthViewModel(
    private val repo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow(AuthUiState())
    val estado: StateFlow<AuthUiState> = _estado.asStateFlow()

    fun login(email: String, password: String, onExito: () -> Unit) {
        if (!emailValido(email) || password.isBlank()) {
            _estado.value = AuthUiState(error = "Ingresá un email válido y tu contraseña")
            return
        }
        ejecutar(onExito) { repo.login(email.trim(), password) }
    }

    fun registrar(nombre: String, email: String, password: String, onExito: () -> Unit) {
        when {
            nombre.isBlank() ->
                _estado.value = AuthUiState(error = "Ingresá tu nombre")
            !emailValido(email) ->
                _estado.value = AuthUiState(error = "El email no es válido")
            password.length < 6 ->
                _estado.value = AuthUiState(error = "La contraseña debe tener al menos 6 caracteres")
            else ->
                ejecutar(onExito) { repo.registrar(nombre.trim(), email.trim(), password) }
        }
    }

    private fun ejecutar(onExito: () -> Unit, accion: suspend () -> Unit) {
        viewModelScope.launch {
            _estado.value = AuthUiState(cargando = true)
            try {
                accion()
                _estado.value = AuthUiState()
                onExito()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.value = AuthUiState(error = mensajeDe(e))
            }
        }
    }

    private fun emailValido(email: String) =
        Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

    private fun mensajeDe(e: Exception): String = when (e) {
        is FirebaseAuthInvalidCredentialsException -> "Email o contraseña incorrectos"
        is FirebaseAuthInvalidUserException -> "Email o contraseña incorrectos"
        is FirebaseAuthUserCollisionException -> "Ya existe una cuenta con ese email"
        is FirebaseAuthWeakPasswordException -> "La contraseña es demasiado débil"
        is FirebaseNetworkException -> "Sin conexión. Revisá tu internet"
        else -> e.message ?: "Ocurrió un error inesperado"
    }
}