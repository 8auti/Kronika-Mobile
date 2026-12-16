package com.example.kronika.ui.ranking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.repository.PerfilPublico
import com.example.kronika.data.repository.PerfilPublicoRepository
import com.example.kronika.ui.components.mensajeAmigable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface PerfilPublicoUi {
    data object Cargando : PerfilPublicoUi
    data class Exito(val perfil: PerfilPublico) : PerfilPublicoUi
    data class Error(val mensaje: String) : PerfilPublicoUi
}

class PerfilPublicoViewModel : ViewModel() {
    private val repo = PerfilPublicoRepository()

    private val _estado = MutableStateFlow<PerfilPublicoUi>(PerfilPublicoUi.Cargando)
    val estado: StateFlow<PerfilPublicoUi> = _estado.asStateFlow()

    fun cargar(uid: String) {
        viewModelScope.launch {
            _estado.value = PerfilPublicoUi.Cargando
            _estado.value = try {
                PerfilPublicoUi.Exito(repo.obtener(uid))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PerfilPublicoUi.Error(mensajeAmigable(e, "No pudimos cargar el perfil."))
            }
        }
    }
}