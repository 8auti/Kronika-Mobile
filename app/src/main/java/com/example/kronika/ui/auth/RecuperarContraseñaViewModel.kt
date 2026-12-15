package com.example.kronika.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.repository.AuthRepository
import com.example.kronika.ui.components.mensajeAmigable
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecuperarUiState(
    val cargando: Boolean = false,
    val enviado: Boolean = false,
    val error: String? = null
)

class RecuperarContrasenaViewModel(
    private val repo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado.asStateFlow()

    fun enviar(email: String) {
        val limpio = email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(limpio).matches()) {
            _estado.update { it.copy(error = "Ingresá un email válido") }
            return
        }
        _estado.update { RecuperarUiState(cargando = true) }
        viewModelScope.launch {
            try {
                repo.enviarRecuperacion(limpio)
                _estado.value = RecuperarUiState(enviado = true)
            } catch (e: FirebaseAuthInvalidUserException) {
                // Por seguridad no se revela si el email existe o no: se muestra el mismo éxito
                _estado.value = RecuperarUiState(enviado = true)
            } catch (e: Exception) {
                _estado.value = RecuperarUiState(
                    error = mensajeAmigable(e, "No pudimos enviar el correo. Probá de nuevo.")
                )
            }
        }
    }

    fun reiniciar() { _estado.value = RecuperarUiState() }
}