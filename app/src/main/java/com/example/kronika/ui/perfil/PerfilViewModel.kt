package com.example.kronika.ui.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.model.Usuario
import com.example.kronika.data.repository.UsuarioRepository
import com.example.kronika.ui.components.mensajeAmigable
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed interface PerfilUiState {
    data object Cargando : PerfilUiState
    data class Exito(val usuario: Usuario) : PerfilUiState
    data class Error(val mensaje: String) : PerfilUiState
}

class PerfilViewModel(
    private val repo: UsuarioRepository = UsuarioRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow<PerfilUiState>(PerfilUiState.Cargando)
    val estado: StateFlow<PerfilUiState> = _estado.asStateFlow()

    init { cargar() }

    fun cargar() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            _estado.value = PerfilUiState.Error("No hay una sesión iniciada")
            return
        }
        _estado.value = PerfilUiState.Cargando
        viewModelScope.launch {
            repo.observarUsuario(uid)
                .catch { _estado.value = PerfilUiState.Error(mensajeAmigable(it, "No pudimos cargar tu perfil.")) }
                .collect { usuario ->
                    _estado.value =
                        if (usuario != null) PerfilUiState.Exito(usuario)
                        else PerfilUiState.Error("No se encontró tu perfil")
                }
        }
    }
}