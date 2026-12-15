package com.example.kronika.ui.aulas

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.model.Mensaje
import com.example.kronika.data.repository.AulaRepository
import com.example.kronika.ui.components.mensajeAmigable
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed interface MensajesUiState {
    data object Cargando : MensajesUiState
    data class Exito(val mensajes: List<Mensaje>) : MensajesUiState
    data class Error(val mensaje: String) : MensajesUiState
}

class MensajesViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val repo = AulaRepository()

    // Llegan como argumentos de navegación (ruta "aula/{aulaId}/{aulaNombre}/mensajes")
    private val aulaId: String = checkNotNull(savedStateHandle["aulaId"])
    val aulaNombre: String = savedStateHandle["aulaNombre"] ?: ""

    private val _estado = MutableStateFlow<MensajesUiState>(MensajesUiState.Cargando)
    val estado: StateFlow<MensajesUiState> = _estado.asStateFlow()

    private var trabajo: Job? = null

    init { cargar() }

    fun cargar() {
        trabajo?.cancel()
        _estado.value = MensajesUiState.Cargando
        trabajo = viewModelScope.launch {
            repo.observarMensajesDelProfesor(aulaId)
                .catch { _estado.value = MensajesUiState.Error(mensajeAmigable(it, "No pudimos cargar los mensajes.")) }
                .collect { _estado.value = MensajesUiState.Exito(it) }
        }
    }
}