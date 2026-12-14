package com.example.kronika.ui.ranking

import com.example.kronika.ui.components.insignias.InsigniaLiga
import com.example.kronika.ui.components.insignias.LigaUi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kronika.data.repository.FilaRanking
import com.example.kronika.data.repository.Ranking
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.NaranjaClaro
import com.example.kronika.ui.theme.elegirModo
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay

/** Cuántos jugadores suben a la siguiente liga (el texto del subtítulo depende de esto). */
private const val CUPOS_ASCENSO = 3

/** Alto aproximado de una fila (16 + 48 + 16 dp), para centrarla al hacer scroll hasta mi puesto. */
private val ALTO_FILA = 80.dp

/** Alto de la barra compacta SIN la barra de estado: fila de insignia (16 + 62 + 12) + línea (1), aprox. */
private val ALTO_BARRA_COMPACTA = 91.dp

/** Cuánto antes aparece la barra compacta: se muestra cuando a la cabecera grande le quedan estos dp por encima del borde de la barra. A más valor, más temprano. */
private val ADELANTO_BARRA = 80.dp

/** Fondo de la fila del usuario actual (azul claro de la referencia). */
private val FondoFilaYo: Color get() = AzulClaro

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
private fun ContenidoRanking(ranking: Ranking) {
    val liga = LigaUi.de(ranking.liga)
    val filas = ranking.filasVisibles.toList()
    val aviso = remember(filas) { avisoProgreso(filas) }

    val listState = rememberLazyListState()
    // El ítem 0 es la cabecera; las filas empiezan en el 1.
    val indiceYo = filas.indexOfFirst { it.esYo }.let { if (it >= 0) it + 1 else -1 }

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
            item { CabeceraRanking(liga, ranking.terminaEn, aviso) }
            items(filas) { fila -> FilaItem(fila) }
            item { Spacer(Modifier.height(8.dp)) }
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
    }
}

/** Versión reducida de la cabecera: insignia chica + título + tiempo restante. */
@Composable
private fun CabeceraCompacta(liga: LigaUi, terminaEn: Long) {
    Column(Modifier.fillMaxWidth().background(FondoApp)) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InsigniaLiga(liga, ancho = 60.dp)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Liga ${liga.nombre}",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextoOscuro
                        )
                    )
                    Text(
                        text = textoFinCompacto(terminaEn),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoSecundario
                        )
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(BordeClaro))
    }
}

/** Flecha, título, subtítulo, insignia con brillo, cuenta regresiva y aviso de puntos. */
@Composable
private fun CabeceraRanking(
    liga: LigaUi,
    terminaEn: Long,
    aviso: AvisoProgreso?
) {
    Column(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 16.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Liga ${liga.nombre}",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextoOscuro
                )
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Los primeros $CUPOS_ASCENSO avanzan a la próxima liga",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    color = TextoSecundario
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(24.dp))
            InsigniaLiga(liga, conBrillo = true)
            Spacer(Modifier.height(24.dp))
            Text(
                text = textoFin(terminaEn),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextoSecundario
                )
            )
            if (aviso != null) {
                Spacer(Modifier.height(16.dp))
                AvisoProgresoPill(aviso)
            }
        }

        // Línea que separa la cabecera de la lista
        Box(Modifier.fillMaxWidth().height(1.dp).background(BordeClaro))
    }
}

/** Lo que se le dice al usuario sobre su puesto: cuánto le falta para subir, o una felicitación. */
private class AvisoProgreso(val texto: String, val esPrimero: Boolean)

private fun avisoProgreso(filas: List<FilaRanking>): AvisoProgreso? {
    val yo = filas.firstOrNull { it.esYo } ?: return null
    if (yo.posicion == 1) return AvisoProgreso("¡Felicidades, vas en primer lugar!", esPrimero = true)

    // Si la fila de arriba no viene en la lista visible, no se puede calcular.
    val siguiente = filas.firstOrNull { it.posicion == yo.posicion - 1 } ?: return null
    val faltan = siguiente.puntos - yo.puntos
    val texto = when {
        faltan <= 0 -> "Un punto más y alcanzas el puesto ${siguiente.posicion}"
        faltan == 1 -> "Te falta 1 punto para alcanzar el puesto ${siguiente.posicion}"
        else -> "Te faltan $faltan puntos para alcanzar el puesto ${siguiente.posicion}"
    }
    return AvisoProgreso(texto, esPrimero = false)
}

@Composable
private fun AvisoProgresoPill(aviso: AvisoProgreso) {
    Text(
        text = aviso.texto,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (aviso.esPrimero) TextoOscuro else Azul
        ),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (aviso.esPrimero) NaranjaClaro else FondoFilaYo)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    )
}

@Composable
private fun FilaItem(fila: FilaRanking) {
    val colorPosicion = if (fila.esYo) Azul else TextoSecundario
    val colorNombre = if (fila.esYo) Azul else TextoOscuro
    val colorPuntos = if (fila.esYo) Azul else TextoSecundario

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (fila.esYo) FondoFilaYo else Color.Transparent)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${fila.posicion}",
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colorPosicion
            ),
            modifier = Modifier.width(32.dp)
        )
        AvatarRanking(fila)
        Spacer(Modifier.width(16.dp))
        Text(
            text = fila.nombre.ifBlank { "Jugador" },
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = colorNombre
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${fila.puntos}p",
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = colorPuntos
            )
        )
    }
}

/**
 * Foto del jugador. Sin foto: yo veo el ícono de persona sobre azul claro (como en el
 * diseño) y los demás la inicial de su nombre.
 */
@Composable
private fun AvatarRanking(fila: FilaRanking) {
    val fondo = if (fila.esYo) elegirModo(Color(0xFFD6E9FF), AzulClaro) else NaranjaClaro
    Box(
        modifier = Modifier.size(48.dp).clip(CircleShape).background(fondo),
        contentAlignment = Alignment.Center
    ) {
        when {
            fila.fotoUrl.isNotBlank() -> AsyncImage(
                model = fila.fotoUrl,
                contentDescription = "Foto de ${fila.nombre}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            fila.esYo -> Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = Azul,
                modifier = Modifier.size(34.dp)
            )

            else -> Text(
                text = fila.nombre.trim().firstOrNull()?.uppercase() ?: "?",
                color = TextoOscuro,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** "termina en 5 días", "termina en 3 horas"... según cuánto falte para el cierre de la semana. */
private fun textoFin(terminaEn: Long): String {
    val falta = terminaEn - System.currentTimeMillis()
    val hora = 3_600_000L
    val dia = 24 * hora
    return when {
        falta <= 0 -> "la semana está por cerrar"
        falta < hora -> "termina en menos de 1 hora"
        falta < dia -> {
            val h = falta / hora
            "termina en $h ${if (h == 1L) "hora" else "horas"}"
        }
        else -> {
            val d = (falta + dia - 1) / dia // se redondea hacia arriba
            "termina en $d ${if (d == 1L) "día" else "días"}"
        }
    }
}

/** "72h 21m": lo que falta para el cierre de la semana, en horas y minutos (para la barra compacta). */
private fun textoFinCompacto(terminaEn: Long): String {
    val falta = (terminaEn - System.currentTimeMillis()).coerceAtLeast(0L)
    val horas = falta / 3_600_000L
    val minutos = (falta % 3_600_000L) / 60_000L
    return if (horas > 0) "${horas}h ${minutos}m" else "${minutos}m"
}