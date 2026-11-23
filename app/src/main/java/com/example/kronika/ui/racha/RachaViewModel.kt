package com.example.kronika.ui.racha

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.model.msHastaProximoDia
import com.example.kronika.data.repository.ProgresoRepository
import com.example.kronika.data.repository.UsuarioRepository
import com.example.kronika.ui.curso.UnidadUi
import com.example.kronika.ui.curso.proximoNodo
import com.google.firebase.auth.FirebaseAuth
import com.kronika.app.data.repository.CursoRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Date

/** Lo que la pantalla de racha muestra del usuario. */
data class RachaUi(
    val nombre: String,
    val racha: Int,          // racha vigente (0 si ya se cortó)
    val activoHoy: Boolean,  // el nodo diario de hoy ya está completado
    val esPremium: Boolean
)

/**
 * A dónde lleva "Completar nodo diario". Si `nodoId` es null no queda ningún nodo jugable en el
 * curso (ya lo completó todo) y se abre el camino del curso.
 */
data class DestinoNodo(val cursoId: String, val cursoNombre: String, val nodoId: String?)

class RachaViewModel : ViewModel() {

    private val usuarioRepo = UsuarioRepository()
    private val progresoRepo = ProgresoRepository()
    private val cursoRepo = CursoRepository()

    /**
     * La hora "de ahora", que se vuelve a emitir justo al cambiar el día. Así, si la app queda abierta
     * pasada la medianoche, la pantalla pasa sola a "todavía no completaste el nodo de hoy".
     */
    private val ahora: Flow<Date> = flow {
        while (true) {
            val ahora = Date()
            emit(ahora)
            delay(msHastaProximoDia(ahora) + 500)
        }
    }

    /** Racha, nombre y plan del usuario logueado, en tiempo real (null mientras carga o sin sesión). */
    val perfil: StateFlow<RachaUi?> = flujoDePerfil()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** El curso en el que el usuario completó un nodo por última vez (según `ultima_actividad`). */
    private val ultimoCursoJugado: Flow<String?> = progresoRepo.observarResumenPorCurso()
        .catch { emit(emptyMap()) }
        .map { resumen ->
            resumen.entries
                .filter { it.value.completados > 0 || it.value.ultimaActividad != null }
                .maxByOrNull { it.value.ultimaActividad ?: 0L }
                ?.key
        }
        .distinctUntilChanged()

    /**
     * El próximo nodo del último curso jugado. Si todavía no jugó nada, el primer curso disponible
     * (los de acceso anticipado solo cuentan para premium). Se actualiza solo al completar un nodo.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val destino: StateFlow<DestinoNodo?> = ultimoCursoJugado
        .flatMapLatest { cursoId ->
            if (cursoId != null) destinoDeCurso(cursoId) else destinoPorDefecto()
        }
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun destinoDeCurso(cursoId: String): Flow<DestinoNodo?> = combine(
        cursoRepo.observarCurso(cursoId),
        cursoRepo.observarNodos(cursoId),
        progresoRepo.observarProgreso(cursoId)
    ) { curso, nodos, progreso ->
        curso?.let {
            val unidades = it.unidades.map { u -> UnidadUi(u.id, u.orden, u.titulo) }
            DestinoNodo(cursoId, it.titulo, proximoNodo(nodos, unidades, progreso)?.id)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun destinoPorDefecto(): Flow<DestinoNodo?> = combine(
        cursoRepo.observarCursos(),
        perfil.map { it?.esPremium == true }.distinctUntilChanged()
    ) { cursos, premium ->
        cursos.firstOrNull { !(it.accesoAnticipado && !premium) }?.id
    }
        .distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(null) else destinoDeCurso(id) }

    /**
     * Reconoce si la racha de hoy ya está completada. La Cloud Function `completarNodo` actualiza
     * `racha_dias` y `fecha_ultima_actividad`; al escucharlos en vivo, la pantalla se actualiza apenas
     * se completa el primer nodo del día (y vuelve a "pendiente" al empezar un día nuevo).
     */
    private fun flujoDePerfil(): Flow<RachaUi?> {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return flowOf(null)
        return combine(usuarioRepo.observarUsuario(uid), ahora) { usuario, ahora ->
            usuario?.let {
                RachaUi(
                    nombre = it.nombre.trim().substringBefore(' '),
                    racha = it.rachaEn(ahora),
                    activoHoy = it.activoEn(ahora),
                    esPremium = it.plan == "premium"
                )
            }
        }.catch { emit(null) }
    }
}