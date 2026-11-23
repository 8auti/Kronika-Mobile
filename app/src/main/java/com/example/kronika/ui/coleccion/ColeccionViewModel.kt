package com.example.kronika.ui.coleccion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.model.Coleccionable
import com.example.kronika.data.model.Usuario
import com.example.kronika.data.repository.ColeccionRepository
import com.example.kronika.data.repository.ProgresoRepository
import com.example.kronika.data.repository.ResumenCurso
import com.example.kronika.data.repository.UsuarioRepository
import com.google.firebase.auth.FirebaseAuth
import com.kronika.app.data.model.Curso
import com.kronika.app.data.repository.CursoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Un curso con el avance del usuario (0f..1f). */
data class CursoConAvance(val curso: Curso, val progreso: Float) {
    val completo: Boolean get() = progreso >= 1f
}

/** Cursos que el usuario ya empezó (los más recientes primero) y cuántos terminó. */
data class AvanceCursos(val enCurso: List<CursoConAvance>, val terminados: Int)

/** Una carta del catálogo y si el usuario la tiene. */
data class ItemColeccion(val carta: Coleccionable, val obtenida: Boolean, val fecha: Long)

/** La colección del usuario: primero las que tiene (las más nuevas arriba) y después las que le faltan. */
data class ColeccionUi(val items: List<ItemColeccion>) {
    val obtenidas: List<ItemColeccion> get() = items.filter { it.obtenida }
    val total: Int get() = items.size
}

class ColeccionViewModel : ViewModel() {

    private val cursoRepo = CursoRepository()
    private val usuarioRepo = UsuarioRepository()
    private val progresoRepo = ProgresoRepository()
    private val coleccionRepo = ColeccionRepository()

    // ---------- Usuario (XP) ----------
    val usuario: StateFlow<Usuario?> = flujoDeUsuario()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ---------- Cursos y avance ----------
    private val cursos: StateFlow<List<Curso>> = cursoRepo.observarCursos()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val resumen: StateFlow<Map<String, ResumenCurso>> = progresoRepo.observarResumenPorCurso()
        .catch { emit(emptyMap()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    // Respaldo: nodos de los cursos que todavía no traen `nodos_total` (lo mantiene la Cloud Function)
    private val conteoRespaldo = MutableStateFlow<Map<String, Int>>(emptyMap())

    private data class Calculo(val curso: Curso, val progreso: Float, val hechos: Int)

    /**
     * "Cursos terminados" sale de acá (cursos al 100%) y no del campo cursos_completados del usuario,
     * porque nada lo actualiza al completar nodos.
     */
    val avance: StateFlow<AvanceCursos> =
        combine(cursos, conteoRespaldo, resumen) { listaCursos, respaldo, datos ->
            val calculos = listaCursos.map { curso ->
                val total = if (curso.nodosTotal > 0) curso.nodosTotal else respaldo[curso.id] ?: 0
                val hechos = datos[curso.id]?.completados ?: 0
                val progreso = if (total > 0) (hechos / total.toFloat()).coerceIn(0f, 1f) else 0f
                Calculo(curso, progreso, hechos)
            }
            AvanceCursos(
                enCurso = calculos
                    .filter { it.hechos > 0 }
                    .sortedByDescending { datos[it.curso.id]?.ultimaActividad ?: 0L }
                    .map { CursoConAvance(it.curso, it.progreso) },
                terminados = calculos.count { it.progreso >= 1f }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AvanceCursos(emptyList(), 0))

    // ---------- Coleccionables ----------
    /** null mientras carga. Las cartas obtenidas se muestran aunque ya no estén activas; las que faltan, solo si están activas. */
    val coleccion: StateFlow<ColeccionUi?> = combine(
        coleccionRepo.observarCatalogo().catch { emit(emptyList()) },
        coleccionRepo.observarObtenidos().catch { emit(emptyMap()) }
    ) { catalogo, obtenidos ->
        val items = catalogo.mapNotNull { carta ->
            val fecha = obtenidos[carta.id]
            when {
                fecha != null -> ItemColeccion(carta, obtenida = true, fecha = fecha)
                carta.activa -> ItemColeccion(carta, obtenida = false, fecha = 0L)
                else -> null
            }
        }
        ColeccionUi(
            items.sortedWith(
                compareByDescending<ItemColeccion> { it.obtenida }
                    .thenByDescending { it.fecha }
                    .thenBy { it.carta.nombreVisible.lowercase() }
            )
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch { cursos.collect { contarNodosQueFaltan(it) } }
    }

    private fun contarNodosQueFaltan(lista: List<Curso>) {
        val faltan = lista.filter { it.nodosTotal <= 0 && it.id !in conteoRespaldo.value }.map { it.id }
        if (faltan.isEmpty()) return
        viewModelScope.launch {
            conteoRespaldo.value = conteoRespaldo.value + progresoRepo.contarNodos(faltan)
        }
    }

    private fun flujoDeUsuario(): Flow<Usuario?> {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return flowOf(null)
        return usuarioRepo.observarUsuario(uid).catch { emit(null) }
    }
}