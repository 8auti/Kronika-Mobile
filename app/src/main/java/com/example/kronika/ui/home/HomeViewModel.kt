package com.kronika.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kronika.app.data.model.Curso
import com.kronika.app.data.repository.CursoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    data object Cargando : HomeUiState
    data class Exito(val cursos: List<Curso>) : HomeUiState
    data class Error(val mensaje: String) : HomeUiState
}

class HomeViewModel(
    private val repo: CursoRepository = CursoRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow<HomeUiState>(HomeUiState.Cargando)
    val estado: StateFlow<HomeUiState> = _estado.asStateFlow()

    // Placeholder: cursoId -> progreso (0f..1f). Luego sale del progreso del usuario en Firestore.
    private val _progresos = MutableStateFlow<Map<String, Float>>(emptyMap())
    val progresos: StateFlow<Map<String, Float>> = _progresos.asStateFlow()


    // Placeholder: luego sale del Usuario logueado (UsuarioPremium)
    private val _esPremium = MutableStateFlow(false)
    val esPremium: StateFlow<Boolean> = _esPremium.asStateFlow()

    init { cargarCursos() }

    fun cargarCursos() {
        _estado.value = HomeUiState.Cargando
        viewModelScope.launch {
            repo.observarCursos()
                .catch { _estado.value = HomeUiState.Error(it.message ?: "Error al cargar cursos") }
                .collect { _estado.value = HomeUiState.Exito(it) }
        }
    }
}