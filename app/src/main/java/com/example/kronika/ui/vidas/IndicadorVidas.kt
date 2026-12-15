package com.example.kronika.ui.vidas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.ui.premium.LocalAbrirPremium
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.RojoClaro
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import kotlinx.coroutines.delay

/** Milisegundos que faltan para `proximaEn`, actualizados cada segundo (null si no hay próxima vida). */
@Composable
fun rememberMsHasta(proximaEn: Long?): Long? {
    val ms by produceState<Long?>(initialValue = null, proximaEn) {
        if (proximaEn == null) {
            value = null
            return@produceState
        }
        while (true) {
            value = (proximaEn - System.currentTimeMillis()).coerceAtLeast(0L)
            delay(1_000)
        }
    }
    return ms
}

/** 754_000 -> "12:34"; con una hora o más -> "1:02:03". */
fun formatearCuentaRegresiva(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

/**
 * Corazón con las vidas (y el tiempo para la próxima si falta alguna). Al tocarlo abre el detalle:
 * cuántas tiene, cuándo llega la próxima y qué pasa cuando llega a cero.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndicadorVidas(modifier: Modifier = Modifier, vm: VidasViewModel = viewModel()) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val e = estado ?: return
    var abierta by remember { mutableStateOf(false) }
    val restante = rememberMsHasta(e.proximaVidaEn)
    val abrirPremium = LocalAbrirPremium.current

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Superficie)
            .border(BorderStroke(1.dp, BordeClaro), RoundedCornerShape(50))
            .clickable(role = Role.Button, onClickLabel = "Ver detalle de vidas") { abierta = true }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (e.cantidad > 0 || e.infinitas) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = "Vidas",
            tint = Rojo,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            if (e.infinitas) "∞" else e.cantidad.toString(),
            color = TextoOscuro, fontSize = 16.sp, fontWeight = FontWeight.Bold
        )
        if (!e.infinitas && restante != null && e.cantidad < e.maximo) {
            Spacer(Modifier.width(8.dp))
            Text(formatearCuentaRegresiva(restante), color = TextoSecundario, fontSize = 13.sp)
        }
    }

    if (abierta) {
        ModalBottomSheet(onDismissRequest = { abierta = false }, containerColor = Superficie) {
            DetalleDeVidas(e, restante, onPremium = abrirPremium?.let { ir -> { abierta = false; ir() } })
        }
    }
}

@Composable
private fun DetalleDeVidas(e: EstadoVidasUi, restante: Long?, onPremium: (() -> Unit)?) {
    Column(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (e.infinitas) {
            Icon(Icons.Default.Favorite, null, tint = Rojo, modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(8.dp))
            Text("Vidas infinitas", color = TextoOscuro, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Tu cuenta no gasta vidas: podés equivocarte tranquilo.",
                color = TextoSecundario, fontSize = 15.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            return@Column
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(e.maximo) { i ->
                Icon(
                    if (i < e.cantidad) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = null, tint = Rojo, modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "${e.cantidad} de ${e.maximo} vidas",
            color = TextoOscuro, fontSize = 22.sp, fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))
        if (restante != null && e.cantidad < e.maximo) {
            Row(
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(RojoClaro)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Próxima vida en ", color = TextoOscuro, fontSize = 15.sp)
                Text(formatearCuentaRegresiva(restante), color = Rojo, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            }
        } else {
            Text("¡Tenés todas tus vidas!", color = TextoSecundario, fontSize = 15.sp)
        }

        Spacer(Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Dato("Perdés una vida cada vez que fallás un reto.")
            Dato("Se recuperan solas con el tiempo, aunque cierres la app.")
            Dato("Con 0 vidas no podés jugar retos, pero las lecturas siguen disponibles.")
            Dato("Con Premium las vidas son infinitas.")
        }
        if (onPremium != null) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onPremium) {
                Text("Conocé Premium", color = com.example.kronika.ui.theme.Naranja, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Dato(texto: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text("•", color = Rojo, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        Text(texto, color = TextoSecundario, fontSize = 14.sp)
    }
}

/** Texto de la pantalla de "sin vidas": cuenta regresiva hasta la próxima y qué se puede hacer mientras. */
@Composable
fun InfoSinVidas(vm: VidasViewModel = viewModel()) {
    val abrirPremium = LocalAbrirPremium.current
    val estado by vm.estado.collectAsStateWithLifecycle()
    val restante = rememberMsHasta(estado?.proximaVidaEn)
    val recuperada = (estado?.cantidad ?: 0) > 0

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            recuperada -> Text(
                "¡Recuperaste una vida! Volvé a entrar al nodo para seguir.",
                color = TextoOscuro, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
            restante != null -> {
                Text("Tu próxima vida llega en", color = TextoSecundario, fontSize = 15.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    formatearCuentaRegresiva(restante),
                    color = Rojo, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                )
            }
            else -> Text("Volvé a intentarlo cuando recuperes vidas.", color = TextoSecundario, fontSize = 15.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Mientras tanto podés avanzar con las lecturas, que no gastan vidas. " +
                    "Con Premium tenés vidas infinitas.",
            color = TextoSecundario, fontSize = 14.sp, textAlign = TextAlign.Center
        )
        if (abrirPremium != null && estado?.infinitas != true) {
            TextButton(onClick = abrirPremium) {
                Text("Conocé Premium", color = com.example.kronika.ui.theme.Naranja, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}