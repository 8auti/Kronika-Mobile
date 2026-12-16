package com.example.kronika.ui.ranking.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.data.repository.FilaRanking
import com.example.kronika.data.repository.PerfilPublico
import com.example.kronika.ui.components.AvatarUsuario
import com.example.kronika.ui.components.BannerPerfil
import com.example.kronika.ui.components.insignias.InsigniaLiga
import com.example.kronika.ui.components.insignias.LigaUi
import com.example.kronika.ui.ranking.PerfilPublicoUi
import com.example.kronika.ui.ranking.PerfilPublicoViewModel
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario

private val ALTO_BANNER = 84.dp
private val TAM_AVATAR = 96.dp

/**
 * Hoja que se abre al tocar a un jugador del ranking: banner, avatar, nombre, su liga y unas estadísticas.
 * Lo que ya se conoce de la fila (nombre y foto) se ve enseguida; el resto llega del servidor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaPerfilPublico(
    fila: FilaRanking,
    onCerrar: () -> Unit,
    vm: PerfilPublicoViewModel = viewModel(key = "perfil_publico_${fila.uid}")
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(fila.uid) { vm.cargar(fila.uid) }

    val perfil = (estado as? PerfilPublicoUi.Exito)?.perfil

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        containerColor = Superficie,
        dragHandle = null
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            // ----- Banner + avatar -----
            Box(Modifier.fillMaxWidth().height(ALTO_BANNER + TAM_AVATAR / 2)) {
                BannerPerfil(esPremium = perfil?.premium == true, modifier = Modifier.fillMaxWidth().height(ALTO_BANNER))
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .size(TAM_AVATAR)
                        .clip(CircleShape)
                        .background(Superficie)
                        .padding(4.dp)
                ) {
                    AvatarUsuario(
                        fotoUrl = perfil?.fotoUrl ?: fila.fotoUrl,
                        nombre = fila.nombre,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = fila.nombre.ifBlank { "Jugador" },
                    color = TextoOscuro,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                when (val e = estado) {
                    PerfilPublicoUi.Cargando -> Box(
                        Modifier.fillMaxWidth().height(120.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp) }

                    is PerfilPublicoUi.Error -> Column(
                        Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(e.mensaje, color = TextoSecundario, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { vm.cargar(fila.uid) }) { Text("Reintentar") }
                    }

                    is PerfilPublicoUi.Exito -> DatosDelPerfil(e.perfil)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun DatosDelPerfil(perfil: PerfilPublico) {
    val liga = LigaUi.de(perfil.liga)
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        InsigniaLiga(liga, ancho = 28.dp)
        Spacer(Modifier.width(8.dp))
        Text("Liga ${liga.nombre}", color = TextoSecundario, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
    Spacer(Modifier.height(18.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Dato("${perfil.nivel}", "Nivel", Modifier.weight(1f))
        Dato("${perfil.racha}", if (perfil.racha == 1) "día de racha" else "días de racha", Modifier.weight(1f))
        Dato("${perfil.puntos}", "puntos esta semana", Modifier.weight(1f))
    }
}

@Composable
private fun Dato(valor: String, etiqueta: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GrisClaro)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(valor, color = TextoOscuro, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(2.dp))
        Text(etiqueta, color = TextoSecundario, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}
