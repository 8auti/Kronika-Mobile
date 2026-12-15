package com.example.kronika.ui.aulas

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.repository.AulaRepository
import com.example.kronika.data.repository.ProgresoRepository
import com.example.kronika.data.repository.ResumenCurso
import com.example.kronika.ui.components.mensajeAmigable
import com.kronika.app.data.model.Curso
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AulaUiState {
    data object Cargando : AulaUiState
    data class Exito(val cursos: List<Curso>) : AulaUiState
    data class Error(val mensaje: String) : AulaUiState
}

// OJO: los repos van dentro del cuerpo (no como parámetro) para que viewModel() pueda
// instanciar esta clase con SavedStateHandle.
class AulaViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val repo = AulaRepository()
    private val progresoRepo = ProgresoRepository()

    // Llegan como argumentos de navegación (ruta "aula/{aulaId}/{aulaNombre}")
    val aulaId: String = checkNotNull(savedStateHandle["aulaId"])
    val aulaNombre: String = savedStateHandle["aulaNombre"] ?: ""

    private val _estado = MutableStateFlow<AulaUiState>(AulaUiState.Cargando)
    val estado: StateFlow<AulaUiState> = _estado.asStateFlow()

    private val _cursos = MutableStateFlow<List<Curso>>(emptyList())

    // Respaldo para cursos que todavía no traen `nodos_total` (lo mantiene la Cloud Function)
    private val _conteoRespaldo = MutableStateFlow<Map<String, Int>>(emptyMap())

    private val resumen: StateFlow<Map<String, ResumenCurso>> =
        progresoRepo.observarResumenPorCurso()
            .catch { emit(emptyMap()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Avance del alumno en cada curso del aula (cursoId -> 0f..1f). */
    val progresos: StateFlow<Map<String, Float>> =
        combine(_cursos, _conteoRespaldo, resumen) { cursos, respaldo, avance ->
            cursos.associate { curso ->
                val total = if (curso.nodosTotal > 0) curso.nodosTotal else respaldo[curso.id] ?: 0
                val hechos = avance[curso.id]?.completados ?: 0
                curso.id to if (total > 0) (hechos / total.toFloat()).coerceIn(0f, 1f) else 0f
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private var trabajo: Job? = null

    init { cargar() }

    fun cargar() {
        trabajo?.cancel()
        _estado.value = AulaUiState.Cargando
        trabajo = viewModelScope.launch {
            repo.observarCursosDeAula(aulaId)
                .catch { _estado.value = AulaUiState.Error(mensajeAmigable(it, "No pudimos cargar los cursos del aula.")) }
                .collect { cursos ->
                    _cursos.value = cursos
                    _estado.value = AulaUiState.Exito(cursos)
                    contarNodosQueFaltan(cursos)
                }
        }
    }

    private fun contarNodosQueFaltan(cursos: List<Curso>) {
        val faltan = cursos
            .filter { it.nodosTotal <= 0 && it.id !in _conteoRespaldo.value }
            .map { it.id }
        if (faltan.isEmpty()) return
        viewModelScope.launch {
            _conteoRespaldo.value = _conteoRespaldo.value + progresoRepo.contarNodos(faltan)
        }
    }
}