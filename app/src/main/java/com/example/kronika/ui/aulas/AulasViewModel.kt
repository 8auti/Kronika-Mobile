package com.example.kronika.ui.aulas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.model.Aula
import com.example.kronika.data.repository.AulaRepository
import com.example.kronika.ui.components.mensajeAmigable
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed interface AulasUiState {
    data object Cargando : AulasUiState
    data class Exito(val aulas: List<Aula>) : AulasUiState
    data class Error(val mensaje: String) : AulasUiState
}

/** Estado del diálogo "Unirme con un código". */
sealed interface UnirseUiState {
    data object Inactivo : UnirseUiState
    data object Enviando : UnirseUiState
    data class Error(val mensaje: String) : UnirseUiState
    data class Listo(val aulaId: String, val nombre: String) : UnirseUiState
}

class AulasViewModel : ViewModel() {

    private val repo = AulaRepository()

    private val _estado = MutableStateFlow<AulasUiState>(AulasUiState.Cargando)
    val estado: StateFlow<AulasUiState> = _estado.asStateFlow()

    private val _estadoUnirse = MutableStateFlow<UnirseUiState>(UnirseUiState.Inactivo)
    val estadoUnirse: StateFlow<UnirseUiState> = _estadoUnirse.asStateFlow()

    private var trabajo: Job? = null

    init { cargar() }

    fun cargar() {
        trabajo?.cancel() // evita dos escuchas a la vez si se reintenta
        _estado.value = AulasUiState.Cargando
        trabajo = viewModelScope.launch {
            repo.observarMisAulas()
                .catch { _estado.value = AulasUiState.Error(mensajeAmigable(it, "No pudimos cargar tus aulas.")) }
                .collect { _estado.value = AulasUiState.Exito(it) }
        }
    }

    fun unirse(codigo: String) {
        if (_estadoUnirse.value is UnirseUiState.Enviando) return
        if (codigo.isBlank()) {
            _estadoUnirse.value = UnirseUiState.Error("Ingresá el código que te dio tu profesor.")
            return
        }
        _estadoUnirse.value = UnirseUiState.Enviando
        viewModelScope.launch {
            _estadoUnirse.value = try {
                val aula = repo.unirseAula(codigo)
                UnirseUiState.Listo(aula.aulaId, aula.nombre)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("Aulas", "unirseAula falló", e)
                UnirseUiState.Error(mensajeDeError(e))
            }
        }
    }

    /** Vuelve el diálogo a su estado inicial (al cerrarlo o después de unirse). */
    fun reiniciarUnirse() { _estadoUnirse.value = UnirseUiState.Inactivo }

    /**
     * Los errores que el servidor redactó para el alumno ("No encontramos un aula con ese código.",
     * "Demasiados intentos...") se muestran tal cual; cualquier otro (sin conexión, función caída)
     * recibe un mensaje genérico.
     */
    private fun mensajeDeError(e: Exception): String {
        val generico = "No pudimos unirte al aula. Revisá tu conexión e intentá de nuevo."
        val f = e as? FirebaseFunctionsException ?: return generico
        val deServidor = when (f.code) {
            FirebaseFunctionsException.Code.NOT_FOUND,
            FirebaseFunctionsException.Code.PERMISSION_DENIED,
            FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED,
            FirebaseFunctionsException.Code.INVALID_ARGUMENT,
            FirebaseFunctionsException.Code.FAILED_PRECONDITION -> true
            else -> false
        }
        // Si la function no está desplegada, el mensaje es solo el nombre del código ("NOT_FOUND")
        return if (deServidor) f.message?.takeIf { it != f.code.name } ?: generico else generico
    }
}