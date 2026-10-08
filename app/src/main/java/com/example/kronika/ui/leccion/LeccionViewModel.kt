package com.example.kronika.ui.leccion

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.model.Pregunta
import com.example.kronika.data.model.TipoPregunta
import com.example.kronika.data.model.Usuario
import com.example.kronika.data.repository.PreguntaRepository
import com.example.kronika.data.repository.UsuarioRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val VIDAS_POR_DEFECTO = 5

enum class FinLeccion { COMPLETADA, SIN_VIDAS }

data class LeccionUiState(
    val cargando: Boolean = true,
    val error: String? = null,
    val preguntas: List<Pregunta> = emptyList(),
    val indice: Int = 0,
    val seleccion: Int? = null,      // opción elegida (todavía sin comprobar)
    val comprobada: Boolean = false, // ya se apretó "Comprobar"
    val aciertos: Int = 0,
    val vidas: Int = VIDAS_POR_DEFECTO,
    val vidasInfinitas: Boolean = false,
    val fin: FinLeccion? = null
) {
    val preguntaActual: Pregunta? get() = preguntas.getOrNull(indice)
    val esUltima: Boolean get() = indice == preguntas.lastIndex

    val esCorrecta: Boolean
        get() {
            val p = preguntaActual ?: return false
            return comprobada && seleccion == p.respuestaCorrectaIndex
        }

    /** Barra de progreso: preguntas ya respondidas sobre el total. */
    val progreso: Float
        get() = if (preguntas.isEmpty()) 0f
        else (indice + if (comprobada) 1 else 0) / preguntas.size.toFloat()
}

// El repo va dentro del cuerpo (no como parámetro) para que viewModel() pueda
// instanciar esta clase con SavedStateHandle.
class LeccionViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val leccionId: String = checkNotNull(savedStateHandle["leccionId"])
    private val preguntaRepo = PreguntaRepository()
    private val usuarioRepo = UsuarioRepository()

    private val _estado = MutableStateFlow(LeccionUiState())
    val estado: StateFlow<LeccionUiState> = _estado.asStateFlow()

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            _estado.value = LeccionUiState(cargando = true)
            try {
                // Por ahora solo se resuelven preguntas multiple choice y bien formadas
                val preguntas = preguntaRepo.obtenerPreguntas(leccionId).filter {
                    it.tipo == TipoPregunta.MULTIPLE_CHOICE &&
                            it.respuestas.size >= 2 &&
                            it.respuestaCorrectaIndex in it.respuestas.indices
                }

                val usuario = obtenerUsuario()
                val infinitas = usuario?.plan == "premium"
                val vidas = usuario?.vidas ?: VIDAS_POR_DEFECTO

                _estado.value = LeccionUiState(
                    cargando = false,
                    preguntas = preguntas,
                    vidas = vidas,
                    vidasInfinitas = infinitas,
                    fin = if (!infinitas && vidas <= 0) FinLeccion.SIN_VIDAS else null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.value = LeccionUiState(
                    cargando = false,
                    error = e.message ?: "No se pudo cargar la lección"
                )
            }
        }
    }

    fun seleccionar(indice: Int) {
        _estado.update { if (it.comprobada || it.fin != null) it else it.copy(seleccion = indice) }
    }

    fun comprobar() {
        _estado.update { s ->
            val pregunta = s.preguntaActual
            val elegida = s.seleccion
            if (pregunta == null || elegida == null || s.comprobada) {
                s
            } else {
                val acerto = elegida == pregunta.respuestaCorrectaIndex
                s.copy(
                    comprobada = true,
                    aciertos = s.aciertos + if (acerto) 1 else 0,
                    // TODO: persistir vidas, XP y progreso (las reglas exigen una Cloud Function)
                    vidas = if (!acerto && !s.vidasInfinitas) (s.vidas - 1).coerceAtLeast(0) else s.vidas
                )
            }
        }
    }

    fun continuar() {
        _estado.update { s ->
            when {
                !s.comprobada -> s
                !s.vidasInfinitas && s.vidas <= 0 -> s.copy(fin = FinLeccion.SIN_VIDAS)
                s.esUltima -> s.copy(fin = FinLeccion.COMPLETADA)
                else -> s.copy(indice = s.indice + 1, seleccion = null, comprobada = false)
            }
        }
    }

    private suspend fun obtenerUsuario(): Usuario? {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return null
        return runCatching { usuarioRepo.observarUsuario(uid).first() }.getOrNull()
    }
}