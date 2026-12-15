package com.example.kronika.ui.vidas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.repository.ProgresoRepository
import com.example.kronika.data.repository.UsuarioRepository
import com.example.kronika.ui.nodo.VIDAS_POR_DEFECTO
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/** Lo que la interfaz necesita saber de las vidas: cuántas hay, el tope y cuándo llega la próxima. */
data class EstadoVidasUi(
    val cantidad: Int,
    val infinitas: Boolean,
    /** ms desde epoch en que se recupera la próxima vida; null si está al máximo o son infinitas. */
    val proximaVidaEn: Long?,
    val maximo: Int = VIDAS_POR_DEFECTO
)

/**
 * Vidas del usuario en tiempo real, con la regeneración pasiva sincronizada con el servidor
 * (misma idea que en CursoViewModel: mientras falte alguna vida, se vuelve a pedir cuando vence el contador).
 * Lo usan el indicador de vidas, la hoja de detalle y la pantalla de "sin vidas".
 */
class VidasViewModel(
    private val usuarioRepo: UsuarioRepository = UsuarioRepository(),
    private val progresoRepo: ProgresoRepository = ProgresoRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow<EstadoVidasUi?>(null)
    val estado: StateFlow<EstadoVidasUi?> = _estado.asStateFlow()

    init { observar() }

    private fun observar() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        viewModelScope.launch {
            usuarioRepo.observarUsuario(uid)
                .filterNotNull()
                .map { Triple(it.vidas, it.plan, it.rol) }
                .distinctUntilChanged()
                .catch { }
                .collectLatest { (vidas, plan, rol) ->
                    val infinitas = plan == "premium" || rol == "alumno"
                    _estado.update { previo ->
                        EstadoVidasUi(
                            cantidad = vidas,
                            infinitas = infinitas,
                            proximaVidaEn = previo?.proximaVidaEn?.takeIf { !infinitas && vidas < VIDAS_POR_DEFECTO }
                        )
                    }
                    if (infinitas) return@collectLatest

                    while (isActive) {
                        val sync = try {
                            progresoRepo.sincronizarVidas()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            android.util.Log.w("Vidas", "sincronizarVidas falló", e)
                            null
                        } ?: break
                        _estado.update {
                            it?.copy(
                                cantidad = sync.vidas ?: it.cantidad,
                                infinitas = sync.ilimitadas || it.infinitas,
                                proximaVidaEn = sync.proximaVidaEn
                            )
                        }
                        val proxima = sync.proximaVidaEn ?: break
                        delay(((proxima - System.currentTimeMillis()).coerceAtLeast(1_000L) + 500L).milliseconds)
                    }
                }
        }
    }
}