package com.example.kronika.ui.premium

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.repository.EstadoPremium
import com.example.kronika.data.repository.PlanPremium
import com.example.kronika.data.repository.PremiumRepository
import com.example.kronika.ui.components.mensajeAmigable
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AccionPremiumUi(val procesando: Boolean = false, val error: String? = null)

class PremiumViewModel(
    private val repo: PremiumRepository = PremiumRepository()
) : ViewModel() {

    /** null mientras carga. */
    val estado: StateFlow<EstadoPremium?> = repo.observar()
        .catch { emit(EstadoPremium()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _accion = MutableStateFlow(AccionPremiumUi())
    val accion: StateFlow<AccionPremiumUi> = _accion.asStateFlow()

    fun suscribirse(plan: PlanPremium) = ejecutar("No pudimos activar Premium. Probá de nuevo.") {
        repo.suscribirse(plan)
    }

    fun cancelarRenovacion() = ejecutar("No pudimos cancelar la renovación. Probá de nuevo.") {
        repo.cancelarRenovacion()
    }

    fun limpiarError() { _accion.value = AccionPremiumUi() }

    private fun ejecutar(textoPorDefecto: String, bloque: suspend () -> Unit) {
        if (_accion.value.procesando) return
        _accion.value = AccionPremiumUi(procesando = true)
        viewModelScope.launch {
            try {
                bloque()
                _accion.value = AccionPremiumUi()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Los mensajes que escribe la propia function (por ejemplo "modo demostración desactivado") se muestran tal cual
                val deServidor = (e as? FirebaseFunctionsException)?.takeIf {
                    it.code == FirebaseFunctionsException.Code.FAILED_PRECONDITION ||
                        it.code == FirebaseFunctionsException.Code.PERMISSION_DENIED ||
                        it.code == FirebaseFunctionsException.Code.INVALID_ARGUMENT
                }?.message
                _accion.value = AccionPremiumUi(error = deServidor ?: mensajeAmigable(e, textoPorDefecto))
            }
        }
    }
}
