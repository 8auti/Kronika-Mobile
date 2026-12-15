package com.example.kronika.ui.ranking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.repository.Ranking
import com.example.kronika.data.repository.RankingRepository
import com.example.kronika.ui.components.mensajeAmigable
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface RankingUiState {
    data object Cargando : RankingUiState
    data class Exito(val ranking: Ranking) : RankingUiState
    data class Error(val mensaje: String) : RankingUiState
}

class RankingViewModel(
    private val repo: RankingRepository = RankingRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow<RankingUiState>(RankingUiState.Cargando)
    val estado: StateFlow<RankingUiState> = _estado.asStateFlow()

    init { cargar() }

    fun cargar() {
        _estado.value = RankingUiState.Cargando
        viewModelScope.launch {
            _estado.value = try {
                RankingUiState.Exito(repo.obtener())
            } catch (e: Exception) {
                android.util.Log.e("Ranking", "Falló obtenerRanking", e)
                RankingUiState.Error(mensajeDe(e))
            }
        }
    }

    private fun mensajeDe(e: Exception): String {
        val f = e as? FirebaseFunctionsException
        return when (f?.code) {
            // Mensajes que escribe la propia function (cuenta suspendida, rol sin ranking, etc.)
            FirebaseFunctionsException.Code.PERMISSION_DENIED -> f.message ?: "No tenés acceso al ranking."
            FirebaseFunctionsException.Code.FAILED_PRECONDITION ->
                "El ranking todavía se está preparando. Probá de nuevo en unos minutos."
            else -> mensajeAmigable(e, "No se pudo cargar el ranking.")
        }
    }
}