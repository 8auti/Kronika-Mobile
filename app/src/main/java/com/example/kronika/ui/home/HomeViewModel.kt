package com.kronika.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.repository.ProgresoRepository
import com.example.kronika.data.repository.ResumenCurso
import com.example.kronika.data.repository.UsuarioRepository
import com.example.kronika.ui.components.mensajeAmigable
import com.google.firebase.auth.FirebaseAuth
import com.kronika.app.data.model.Curso
import com.kronika.app.data.repository.CursoRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    data object Cargando : HomeUiState
    data class Exito(val cursos: List<Curso>) : HomeUiState
    data class Error(val mensaje: String) : HomeUiState
}

/** Lo que el Home muestra del usuario: cómo saludarlo, si es premium y su racha de días vigente. */
data class PerfilHome(val nombre: String, val esPremium: Boolean, val racha: Int)

class HomeViewModel(
    private val repo: CursoRepository = CursoRepository(),
    private val usuarioRepo: UsuarioRepository = UsuarioRepository(),
    private val progresoRepo: ProgresoRepository = ProgresoRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow<HomeUiState>(HomeUiState.Cargando)
    val estado: StateFlow<HomeUiState> = _estado.asStateFlow()

    private val _cursos = MutableStateFlow<List<Curso>>(emptyList())

    // Respaldo: cuántos nodos tiene cada curso, contados con una consulta. Solo se usa para los cursos
    // que todavía no tienen `nodos_total` (ese campo lo mantiene la Cloud Function mantenerNodos).
    private val _conteoRespaldo = MutableStateFlow<Map<String, Int>>(emptyMap())

    /** Avance del usuario en cada curso (nodos completados y último nodo), en tiempo real. */
    private val resumen: StateFlow<Map<String, ResumenCurso>> =
        progresoRepo.observarResumenPorCurso()
            .catch { emit(emptyMap()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /**
     * Avance del usuario en cada curso (cursoId -> 0f..1f): nodos completados / nodos del curso.
     * El total sale de `nodos_total` del propio curso, así que se actualiza solo si el curso cambia.
     */
    val progresos: StateFlow<Map<String, Float>> = combine(_cursos, _conteoRespaldo, resumen) { cursos, respaldo, avance ->
        cursos.associate { curso ->
            val total = if (curso.nodosTotal > 0) curso.nodosTotal else respaldo[curso.id] ?: 0
            val hechos = avance[curso.id]?.completados ?: 0
            curso.id to if (total > 0) (hechos / total.toFloat()).coerceIn(0f, 1f) else 0f
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    // nodoId -> título, para no volver a pedir el mismo nodo
    private val cacheTitulos = mutableMapOf<String, String>()

    /** Título de la última lección completada en cada curso (cursoId -> título), si se pudo leer. */
    val ultimaLeccion: StateFlow<Map<String, String>> = resumen
        .map { avance ->
            coroutineScope {
                avance.mapNotNull { (cursoId, datos) ->
                    datos.ultimoNodoId?.let { nodoId ->
                        async { tituloDe(cursoId, nodoId)?.let { cursoId to it } }
                    }
                }.awaitAll().filterNotNull().toMap()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Nombre, plan y racha del usuario logueado, en tiempo real (null mientras carga o si no hay sesión). */
    val perfil: StateFlow<PerfilHome?> = flujoDePerfil()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Los cursos de acceso anticipado se desbloquean para usuarios premium. */
    val esPremium: StateFlow<Boolean> = perfil
        .map { it?.esPremium == true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private var trabajoCursos: Job? = null

    init { cargarCursos() }

    fun cargarCursos() {
        trabajoCursos?.cancel() // evita dos escuchas a la vez si se reintenta
        _estado.value = HomeUiState.Cargando
        trabajoCursos = viewModelScope.launch {
            repo.observarCursos()
                .catch { _estado.value = HomeUiState.Error(mensajeAmigable(it, "No pudimos cargar los cursos.")) }
                .collect { cursos ->
                    _cursos.value = cursos
                    _estado.value = HomeUiState.Exito(cursos)
                    contarNodosQueFaltan(cursos)
                }
        }
    }

    /** Respaldo: cuenta los nodos solo de los cursos que todavía no traen `nodos_total` (en paralelo). */
    private fun contarNodosQueFaltan(cursos: List<Curso>) {
        val faltan = cursos
            .filter { it.nodosTotal <= 0 && it.id !in _conteoRespaldo.value }
            .map { it.id }
        if (faltan.isEmpty()) return
        viewModelScope.launch {
            val contados = progresoRepo.contarNodos(faltan)
            _conteoRespaldo.value = _conteoRespaldo.value + contados
        }
    }

    private suspend fun tituloDe(cursoId: String, nodoId: String): String? =
        cacheTitulos[nodoId] ?: runCatching { repo.obtenerTituloNodo(cursoId, nodoId) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?.also { cacheTitulos[nodoId] = it }

    private fun flujoDePerfil(): Flow<PerfilHome?> {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return flowOf(null)
        return usuarioRepo.observarUsuario(uid)
            .map { usuario ->
                usuario?.let { PerfilHome(it.nombre, it.plan == "premium", it.rachaActual) }
            }
            .catch { emit(null) }
    }
}