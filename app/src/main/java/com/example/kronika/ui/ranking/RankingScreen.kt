package com.example.kronika.ui.ranking

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.data.repository.FilaRanking
import com.example.kronika.data.repository.Ranking
import com.example.kronika.ui.components.insignias.LigaUi
import com.example.kronika.ui.ranking.componentes.BarraMiPuesto
import com.example.kronika.ui.ranking.componentes.BordeHoja
import com.example.kronika.ui.ranking.componentes.CabeceraCompacta
import com.example.kronika.ui.ranking.componentes.CabeceraRanking
import com.example.kronika.ui.ranking.componentes.FilaItem
import com.example.kronika.ui.ranking.componentes.HojaPerfilPublico
import com.example.kronika.ui.ranking.componentes.avisoProgreso
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoSecundario
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay

/** Alto aproximado de una fila (16 + 48 + 16 dp), para centrarla al hacer scroll hasta mi puesto. */
private val ALTO_FILA = 80.dp

/** Alto de la barra compacta SIN la barra de estado: fila de insignia (16 + 62 + 12) + línea (1), aprox. */
private val ALTO_BARRA_COMPACTA = 91.dp

/** Cuánto antes aparece la barra compacta: se muestra cuando a la cabecera grande le quedan estos dp por encima del borde de la barra. A más valor, más temprano. */
private val ADELANTO_BARRA = 80.dp

/** `onBack` ya no se usa (se quitó la flecha); se deja para no tocar la navegación. El gesto/botón atrás del sistema sigue funcionando. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun RankingScreen(
    onBack: () -> Unit,
    /** Se llama una sola vez cuando el usuario acaba de subir de liga (recibe la liga nueva). */
    onAscenso: (LigaUi) -> Unit = {},
    vm: RankingViewModel = viewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()

    when (val s = estado) {
        RankingUiState.Cargando -> Box(
            Modifier.fillMaxSize().background(FondoApp),
            contentAlignment = Alignment.Center
        ) { CircularProgressIndicator() }

        is RankingUiState.Error -> Column(
            modifier = Modifier.fillMaxSize().background(FondoApp).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(s.mensaje, color = TextoSecundario, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Button(onClick = vm::cargar) { Text("Reintentar") }
        }

        is RankingUiState.Exito -> {
            val contexto = LocalContext.current
            // ¿Subió de liga desde la última vez que la vio? Solo se dispara cuando cambia la liga.
            LaunchedEffect(s.ranking.liga) {
                val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@LaunchedEffect
                val liga = LigaUi.de(s.ranking.liga)
                if (UltimaLigaVista.ascendio(contexto, uid, liga)) onAscenso(liga)
            }
            ContenidoRanking(s.ranking)
        }
    }
}

@Composable
private fun ContenidoRanking(ranking: Ranking, reducirAnimaciones: Boolean = false) {
    // El podio se anima solo la primera vez que se ve (no cada vez que se vuelve a subir el scroll)
    var animarEntrada by rememberSaveable { mutableStateOf(true) }
    // Jugador cuyo perfil se está mirando (null = ninguno)
    var seleccionada by remember { mutableStateOf<FilaRanking?>(null) }
    LaunchedEffect(Unit) { delay(2500); animarEntrada = false }
    val liga = LigaUi.de(ranking.liga)
    val filas = ranking.filasVisibles.toList()
    val aviso = remember(filas) { avisoProgreso(filas) }

    // Podio: puestos 1, 2 y 3. Solo si vienen los tres; si no, la lista queda como antes.
    val podio = remember(filas) {
        val top = (1..3).map { p -> filas.firstOrNull { it.posicion == p } }
        if (top.all { it != null }) top.filterNotNull() else null
    }
    val filasLista = remember(filas, podio) { if (podio != null) filas.filter { it.posicion > 3 } else filas }

    val listState = rememberLazyListState()
    // El ítem 0 es la cabecera; con podio el 1 es el borde redondeado de la hoja y las filas empiezan en el 2.
    val primerIndiceFila = if (podio != null) 2 else 1
    val indiceYo = filasLista.indexOfFirst { it.esYo }.let { if (it >= 0) it + primerIndiceFila else -1 }

    val densidad = LocalDensity.current
    val altoFilaPx = with(densidad) { ALTO_FILA.toPx() }
    val altoBarraPx = with(densidad) {
        (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + ALTO_BARRA_COMPACTA).toPx()
    }
    val umbralBarraPx = altoBarraPx + with(densidad) { ADELANTO_BARRA.toPx() }

    // La barra compacta aparece cuando a la cabecera grande le queda poco por mostrar
    // (un poco antes de quedar del todo detrás de la barra, ver ADELANTO_BARRA).
    val barraCompacta by remember(listState, umbralBarraPx) {
        derivedStateOf {
            val info = listState.layoutInfo
            val cabecera = info.visibleItemsInfo.firstOrNull { it.index == 0 }
            // visibleItemsInfo viene vacío en el primer frame: ahí todavía no hay que mostrarla.
            info.visibleItemsInfo.isNotEmpty() &&
                    (cabecera == null || cabecera.offset + cabecera.size <= umbralBarraPx)
        }
    }

    // Mi fila (si está en la lista y no en el podio) y si ahora mismo se ve en pantalla
    val yo = remember(filas) { filas.firstOrNull { it.esYo } }
    val miFilaFueraDePantalla by remember(listState, indiceYo) {
        derivedStateOf {
            val visibles = listState.layoutInfo.visibleItemsInfo
            indiceYo >= 0 && visibles.isNotEmpty() && visibles.none { it.index == indiceYo }
        }
    }

    // Al entrar: si mi fila no se ve completa, se baja hasta ella y se deja en el centro
    // de la zona visible (la que queda debajo de la barra compacta).
    LaunchedEffect(ranking) {
        if (indiceYo < 0) return@LaunchedEffect
        delay(600) // un momento para ver la cabecera antes de que baje
        val info = listState.layoutInfo
        val fila = info.visibleItemsInfo.firstOrNull { it.index == indiceYo }
        val yaSeVe = fila != null &&
                fila.offset >= info.viewportStartOffset &&
                fila.offset + fila.size <= info.viewportEndOffset
        if (!yaSeVe) {
            val alturaVista = info.viewportEndOffset - info.viewportStartOffset
            val margen = (altoBarraPx + (alturaVista - altoBarraPx - altoFilaPx) / 2f).toInt()
            listState.animateScrollToItem(indiceYo, scrollOffset = -margen)
        }
    }

    Box(Modifier.fillMaxSize().background(FondoApp)) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item { CabeceraRanking(liga, ranking.terminaEn, aviso, podio, animarEntrada && !reducirAnimaciones, onPerfil = { seleccionada = it }) }
            if (podio != null) item { BordeHoja() }
            items(filasLista) { fila -> FilaItem(fila, fondo = if (podio != null) Superficie else Color.Transparent, onClick = { seleccionada = fila }) }
            item { Spacer(Modifier.fillMaxWidth().height(8.dp).background(if (podio != null) Superficie else Color.Transparent)) }
        }

        // Barra fija arriba: la lista pasa por detrás.
        AnimatedVisibility(
            visible = barraCompacta,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150))
        ) {
            CabeceraCompacta(liga, ranking.terminaEn)
        }

        // Mi puesto, fijo abajo, cuando mi fila quedó fuera de la pantalla
        AnimatedVisibility(
            visible = miFilaFueraDePantalla && yo != null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150))
        ) {
            if (yo != null) BarraMiPuesto(yo, onClick = { seleccionada = yo })
        }
    }

    seleccionada?.takeIf { it.uid.isNotBlank() }?.let { fila ->
        HojaPerfilPublico(fila = fila, onCerrar = { seleccionada = null })
    }
}