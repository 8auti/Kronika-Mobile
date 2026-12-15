package com.example.kronika.ui.curso

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.core.preferences.rememberReducirAnimaciones
import com.example.kronika.data.model.Nodo
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.TextoSecundario
import kotlin.math.sin
import kotlinx.coroutines.flow.first

@Composable
fun CursoScreen(
    onBack: () -> Unit,
    onNodoClick: (Nodo) -> Unit,
    vm: CursoViewModel = viewModel()   // mismo paquete (ui.curso): no necesita import
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val unidades by vm.unidades.collectAsStateWithLifecycle()
    val vidas by vm.vidas.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().background(FondoApp)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            BarraSuperior(titulo = vm.cursoNombre, vidas = vidas, onBack = onBack)

            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (val s = estado) {
                    CursoUiState.Cargando ->
                        CircularProgressIndicator(Modifier.align(Alignment.Center))

                    is CursoUiState.Error ->
                        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(s.mensaje)
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = vm::cargar) { Text("Reintentar") }
                        }

                    is CursoUiState.Exito ->
                        if (s.nodos.isEmpty() && unidades.isEmpty()) {
                            Text("Este curso todavía no tiene nodos", Modifier.align(Alignment.Center))
                        } else {
                            CaminoDeUnidades(s.nodos, unidades, vm, onNodoClick)
                        }
                }
            }
        }
    }
}

/** El camino del curso: unidades plegables, con los nodos en zigzag y la niebla que tapa lo que viene. */
@Composable
private fun CaminoDeUnidades(
    nodos: List<Nodo>,
    unidades: List<UnidadUi>,
    vm: CursoViewModel,
    onNodoClick: (Nodo) -> Unit
) {
    val progreso by vm.progreso.collectAsStateWithLifecycle()
    val progresoListo by vm.progresoListo.collectAsStateWithLifecycle()
    val reducirAnimaciones = rememberReducirAnimaciones()
    val listState = rememberLazyListState()

    val camino = remember(nodos, unidades) { construirCamino(nodos, unidades) }
    val estados = remember(camino, progreso) { calcularEstados(camino.ordenados, progreso) }
    // El nodo que pulsa: el primero que falta completar (ninguno si ya están todos)
    val idJugable = remember(camino, estados) { camino.nodoJugable(estados)?.id }

    // Unidades plegables: por defecto solo se despliega la unidad en curso (todas, si el curso ya terminó).
    // `invertidas` guarda las que el usuario cambió a mano.
    val unidadActualId = remember(camino, idJugable) { camino.filas.unidadEnCurso(idJugable)?.unidad?.id }
    var invertidas by rememberSaveable { mutableStateOf(setOf<String>()) }
    fun desplegada(unidadId: String) = (idJugable == null || unidadId == unidadActualId) != (unidadId in invertidas)

    val filas = remember(camino, idJugable, invertidas, unidadActualId) {
        camino.filas.conNiebla(idJugable).sinPlegadas(::desplegada)
    }

    PosicionarEnNodoJugable(listState, filas, idJugable, progresoListo, reducirAnimaciones)

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 40.dp, bottom = 24.dp)
    ) {
        items(filas, key = { it.clave }) { fila ->
            when (fila) {
                is Fila.Cabecera -> TarjetaUnidad(
                    cabecera = fila,
                    estados = estados,
                    progreso = progreso,
                    desplegada = desplegada(fila.unidad.id),
                    onAlternar = {
                        val id = fila.unidad.id
                        invertidas = if (id in invertidas) invertidas - id else invertidas + id
                    },
                    reducirAnimaciones = reducirAnimaciones
                )
                is Fila.Vacia -> UnidadVacia()
                is Fila.Niebla -> NieblaDeUnidad(fila.unidadActual, animar = !reducirAnimaciones)
                is Fila.ItemNodo -> ItemNodo(
                    posicion = fila.posicion,
                    nodo = fila.nodo,
                    estado = estados[fila.nodo.id] ?: EstadoNodo.BLOQUEADO,
                    esJugable = fila.nodo.id == idJugable,
                    animar = !reducirAnimaciones,
                    estrellas = progreso[fila.nodo.id]?.estrellas ?: 0,
                    esUltimo = fila.esUltimoDeUnidad,
                    tipoSiguiente = fila.tipoSiguiente,
                    siguienteEsUltimo = fila.siguienteEsUltimo,
                    onClick = { onNodoClick(fila.nodo) }
                )
            }
        }
    }
}

/**
 * Al entrar, acomoda la lista para que la próxima lección ya se vea (sin que el usuario tenga que buscarla).
 * Espera a que llegue el avance, y si después cambia la lección jugable (completó una) se desplaza con animación.
 */
@Composable
private fun PosicionarEnNodoJugable(
    listState: LazyListState,
    filas: List<Fila>,
    idJugable: String?,
    progresoListo: Boolean,
    reducirAnimaciones: Boolean
) {
    var yaPosicionada by remember { mutableStateOf(false) }
    LaunchedEffect(idJugable, progresoListo) {
        if (!progresoListo || idJugable == null) return@LaunchedEffect
        val indice = filas.indexOfFirst { it is Fila.ItemNodo && it.nodo.id == idJugable }
        if (indice < 0) return@LaunchedEffect

        // Hay que esperar al primer armado de la lista para conocer el alto disponible
        val alto = snapshotFlow { listState.layoutInfo.viewportSize.height }.first { it > 0 }

        // Si ya se ve entera en pantalla, no se mueve nada
        val info = listState.layoutInfo
        val visible = info.visibleItemsInfo.firstOrNull { it.index == indice }
        val yaALaVista = visible != null && visible.offset >= 0 && visible.offset + visible.size <= info.viewportEndOffset
        if (!yaALaVista) {
            // El nodo queda a un tercio de la altura: se ve él y varias lecciones que siguen
            val desfase = -(alto / 3)
            if (yaPosicionada && !reducirAnimaciones) listState.animateScrollToItem(indice, desfase)
            else listState.scrollToItem(indice, desfase)
        }
        yaPosicionada = true
    }
}

/** Arriba: flecha para volver, nombre del curso centrado y vidas a la derecha. */
@Composable
private fun BarraSuperior(
    titulo: String,
    vidas: VidasUi?,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(start = 4.dp, end = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextoSecundario)
        }
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, color = TextoSecundario),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        // Lugar fijo para las vidas: así el título queda centrado aunque todavía no carguen
        Row(
            modifier = Modifier.width(48.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (vidas != null) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Vidas",
                    tint = Rojo,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (vidas.infinitas) "∞" else vidas.cantidad.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, color = Rojo)
                )
            }
        }
    }
}