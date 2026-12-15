package com.example.kronika.ui.configuracion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.repository.AuthRepository
import com.example.kronika.data.repository.ContrasenaActualIncorrectaException
import com.example.kronika.ui.components.mensajeAmigable
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EliminarCuentaUiState(
    val cargando: Boolean = false,
    val error: String? = null
)

class EliminarCuentaViewModel(
    private val repo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow(EliminarCuentaUiState())
    val estado: StateFlow<EliminarCuentaUiState> = _estado.asStateFlow()

    /** Si sale bien llama a [onEliminada] (la sesión ya quedó cerrada). */
    fun eliminar(contrasena: String, onEliminada: () -> Unit) {
        if (contrasena.isBlank()) {
            _estado.value = EliminarCuentaUiState(error = "Ingresá tu contraseña para confirmar")
            return
        }
        _estado.value = EliminarCuentaUiState(cargando = true)
        viewModelScope.launch {
            try {
                repo.eliminarCuenta(contrasena)
                _estado.value = EliminarCuentaUiState()
                onEliminada()
            } catch (e: Exception) {
                val texto = when (e) {
                    is ContrasenaActualIncorrectaException -> "La contraseña es incorrecta"
                    is FirebaseAuthInvalidUserException -> "Esta cuenta ya no existe"
                    is FirebaseTooManyRequestsException -> "Demasiados intentos. Esperá un momento y probá de nuevo."
                    else -> mensajeAmigable(e, "No pudimos eliminar la cuenta. Probá de nuevo.")
                }
                _estado.value = EliminarCuentaUiState(error = texto)
            }
        }
    }

    fun limpiarError() { _estado.value = EliminarCuentaUiState() }
}