package com.example.kronika.ui.components.insignias

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.R
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.NaranjaClaro
import com.example.kronika.ui.theme.Violeta
import com.example.kronika.ui.theme.VioletaClaro

/** Una insignia bloqueada se ve apagada pero con su color, para que se note qué viene. */
private const val ALFA_BLOQUEADA = 0.35f

// ============================================================
//  RACHA: sello de 8 lóbulos + llama + cantidad de días
//  (la insignia de liga es InsigniaLiga, en ui/components)
// ============================================================

private class PaletaRacha(val relleno: Color, val halo: Color, val llama: Color)

private val RachaFuego = Color(0xFFFF9700)   // la misma llama de RachaScreen

private fun paletaDe(dias: Int): PaletaRacha = when {
    dias >= 100 -> PaletaRacha(Color(0xFFE6EEFF), Color(0xFFA9C4FF), Color(0xFF7FA6FF))
    dias >= 50 -> PaletaRacha(Color(0xFFE2D4FF), VioletaClaro, Violeta)
    dias >= 30 -> PaletaRacha(Color(0xFFD6EBFF), Color(0xFF8EC5FF), Azul)
    else -> PaletaRacha(NaranjaClaro, Naranja, RachaFuego)
}

@Composable
fun InsigniaRacha(
    dias: Int,
    obtenida: Boolean,
    modifier: Modifier = Modifier,
    tamanio: Dp = 84.dp
) {
    val paleta = paletaDe(dias)
    val estiloNumero = MaterialTheme.typography.titleMedium.copy(fontSize = (tamanio.value * 0.22f).sp)

    Box(
        modifier = modifier.size(tamanio).alpha(if (obtenida) 1f else ALFA_BLOQUEADA),
        contentAlignment = Alignment.Center
    ) {
        SelloConHalo(relleno = paleta.relleno, halo = paleta.halo, tamanio = tamanio)

        Icon(
            painter = painterResource(R.drawable.ic_fire),
            contentDescription = null,
            tint = paleta.llama,
            modifier = Modifier.size(tamanio * 0.46f).padding(bottom = tamanio * 0.06f)
        )

        // Número blanco con contorno del color del halo: primero el trazo, encima el relleno
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = tamanio * 0.03f)) {
            Text(
                text = "$dias",
                style = estiloNumero.copy(
                    color = paleta.halo,
                    drawStyle = Stroke(width = tamanio.value * 0.09f, join = StrokeJoin.Round)
                )
            )
            Text(text = "$dias", style = estiloNumero.copy(color = Color.White))
        }
    }
}
