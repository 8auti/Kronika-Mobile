package com.example.kronika.ui.lecciones

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.model.Leccion
import com.example.kronika.data.repository.LeccionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

sealed interface LeccionesUiState {
    data object Cargando : LeccionesUiState
    data class Exito(val lecciones: List<Leccion>) : LeccionesUiState
    data class Error(val mensaje: String) : LeccionesUiState
}

// OJO: el repo va dentro del cuerpo (no como parámetro) para que viewModel() pueda
// instanciar esta clase con SavedStateHandle.
class LeccionesViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val repo = LeccionRepository()

    // Llegan como argumentos de navegación
    val cursoId: String = checkNotNull(savedStateHandle["cursoId"])
    val cursoNombre: String = savedStateHandle["cursoNombre"] ?: ""

    private val _estado = MutableStateFlow<LeccionesUiState>(LeccionesUiState.Cargando)
    val estado: StateFlow<LeccionesUiState> = _estado.asStateFlow()

    // Placeholder: cantidad de lecciones completadas por el usuario en este curso.
    // Probá poniendo 2 para ver el camino con avance. Luego sale de Firestore.
    private val _completadas = MutableStateFlow(0)
    val completadas: StateFlow<Int> = _completadas.asStateFlow()

    init { cargar() }

    fun cargar() {
        _estado.value = LeccionesUiState.Cargando
        viewModelScope.launch {
            repo.observarLecciones(cursoId)
                .catch { _estado.value = LeccionesUiState.Error(it.message ?: "Error al cargar lecciones") }
                .collect { _estado.value = LeccionesUiState.Exito(it) }
        }
    }
}