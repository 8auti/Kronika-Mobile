package com.example.kronika.ui.curso

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.model.Nodo
import com.example.kronika.data.repository.NodoProgreso
import com.example.kronika.data.repository.ProgresoRepository
import com.example.kronika.data.repository.UsuarioRepository
import com.example.kronika.ui.components.mensajeAmigable
import com.google.firebase.auth.FirebaseAuth
import com.kronika.app.data.repository.CursoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface CursoUiState {
    data object Cargando : CursoUiState
    data class Exito(val nodos: List<Nodo>) : CursoUiState
    data class Error(val mensaje: String) : CursoUiState
}

/** Unidad lista para mostrar (id, orden y título). */
data class UnidadUi(val id: String, val orden: Int, val titulo: String)

/** Vidas del usuario para la cabecera (el alumno institucional y el plan premium no las gastan). */
data class VidasUi(val cantidad: Int, val infinitas: Boolean)

// OJO: el repo va dentro del cuerpo (no como parámetro) para que viewModel() pueda
// instanciar esta clase con SavedStateHandle.
class CursoViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val repo = CursoRepository()
    private val progresoRepo = ProgresoRepository()
    private val usuarioRepo = UsuarioRepository()

    // Llegan como argumentos de navegación (ruta "curso/{cursoId}/{cursoNombre}")
    val cursoId: String = checkNotNull(savedStateHandle["cursoId"])
    val cursoNombre: String = savedStateHandle["cursoNombre"] ?: ""

    private val _estado = MutableStateFlow<CursoUiState>(CursoUiState.Cargando)
    val estado: StateFlow<CursoUiState> = _estado.asStateFlow()

    private val _progresoListo = MutableStateFlow(false)

    /**
     * true cuando ya llegó el avance del usuario. Hasta entonces `progreso` está vacío y no se sabe
     * cuál es la próxima lección (la pantalla espera esto para posicionar la lista).
     */
    val progresoListo: StateFlow<Boolean> = _progresoListo.asStateFlow()

    /** Progreso del usuario en este curso (nodoId -> NodoProgreso), en tiempo real. */
    val progreso: StateFlow<Map<String, NodoProgreso>> =
        progresoRepo.observarProgreso(cursoId)
            .catch { emit(emptyMap()) }
            .onEach { _progresoListo.value = true }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /**
     * Unidades del curso (vienen embebidas en el documento del curso).
     * Si tu clase Unidad tiene otros nombres de campo, ajustá SOLO el map de abajo.
     */
    val unidades: StateFlow<List<UnidadUi>> =
        repo.observarCurso(cursoId)
            .map { curso ->
                curso?.unidades.orEmpty().map { UnidadUi(it.id, it.orden, it.titulo) }
            }
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Vidas del usuario, en tiempo real (null mientras carga o si no hay sesión). */
    val vidas: StateFlow<VidasUi?> = flujoDeVidas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        cargar()
        observarYSincronizarVidas()
    }

    fun cargar() {
        _estado.value = CursoUiState.Cargando
        viewModelScope.launch {
            repo.observarNodos(cursoId) // ya viene ordenado por "orden"
                .catch { _estado.value = CursoUiState.Error(mensajeAmigable(it, "No pudimos cargar el curso.")) }
                .collect { _estado.value = CursoUiState.Exito(it) }
        }
    }

    /**
     * Regeneración pasiva: pide al servidor que ponga al día las vidas guardadas y, mientras falte
     * alguna, vuelve a pedirlo cuando vence el contador. Si cambia el número de vidas guardado
     * (un fallo, una regeneración) el temporizador se reinicia. El listener de flujoDeVidas
     * refleja el cambio en la cabecera sin tocar la UI.
     */
    private fun observarYSincronizarVidas() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        viewModelScope.launch {
            usuarioRepo.observarUsuario(uid)
                .map { it?.vidas }
                .distinctUntilChanged()
                .catch { }
                .collectLatest {
                    while (isActive) {
                        val estado = try {
                            progresoRepo.sincronizarVidas()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            android.util.Log.w("Vidas", "sincronizarVidas falló", e)
                            null
                        } ?: break
                        val proxima = estado.proximaVidaEn ?: break // al máximo o ilimitadas
                        delay((proxima - System.currentTimeMillis()).coerceAtLeast(1_000L) + 500L)
                    }
                }
        }
    }

    private fun flujoDeVidas(): Flow<VidasUi?> {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return flowOf(null)
        return usuarioRepo.observarUsuario(uid)
            .map { usuario -> usuario?.let { VidasUi(it.vidas, it.plan == "premium" || it.rol == "alumno") } }
            .catch { emit(null) }
    }
}