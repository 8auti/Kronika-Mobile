package com.example.kronika.ui.ranking.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.data.repository.FilaRanking
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.Verde
import kotlinx.coroutines.delay

/** Colores de las medallitas del podio. */
private val ColorOro = Color(0xFFF5B301)
private val ColorPlata = Color(0xFFA9B1BE)
private val ColorBronce = Color(0xFFC27C3E)

/** Podio con los tres primeros: el 1.º al centro y más alto, el 2.º a la izquierda y el 3.º a la derecha. */
@Composable
internal fun Podio(
    primero: FilaRanking,
    segundo: FilaRanking,
    tercero: FilaRanking,
    animar: Boolean,
    onPerfil: (FilaRanking) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PuestoPodio(segundo, onPerfil = onPerfil, puesto = 2, animar = animar, retrasoMs = 150, modifier = Modifier.weight(1f))
        PuestoPodio(primero, onPerfil = onPerfil, puesto = 1, animar = animar, retrasoMs = 350, modifier = Modifier.weight(1f))
        PuestoPodio(tercero, onPerfil = onPerfil, puesto = 3, animar = animar, retrasoMs = 0, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PuestoPodio(
    fila: FilaRanking,
    onPerfil: (FilaRanking) -> Unit,
    puesto: Int,
    animar: Boolean,
    retrasoMs: Int,
    modifier: Modifier = Modifier
) {
    // Entrada: el escalón sube desde atrás de la hoja y después el avatar aparece con un rebote
    val subida = remember { Animatable(if (animar) 0f else 1f) }
    val avatarEscala = remember { Animatable(if (animar) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animar) {
            delay(retrasoMs.toLong())
            subida.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(Unit) {
        if (animar) {
            delay(retrasoMs + 350L)
            avatarEscala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
    }
    val esPrimero = puesto == 1
    val tamanoAvatar = if (esPrimero) 84.dp else 68.dp
    val altoBloque = when (puesto) { 1 -> 190.dp; 2 -> 160.dp; else -> 136.dp }
    val medalla = when (puesto) { 1 -> ColorOro; 2 -> ColorPlata; else -> ColorBronce }
    val forma = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    val solape = tamanoAvatar * 0.3f          // cuánto del avatar se monta sobre el escalón
    val profundidadV = 34.dp                  // hasta dónde baja la "V" de arriba del escalón

    Box(
        modifier
            .height(altoBloque + tamanoAvatar - solape)
            .clickable(role = Role.Button, onClickLabel = "Ver perfil de ${fila.nombre}") { onPerfil(fila) }
    ) {
        // Escalón: cuerpo con degradado y una "V" más marcada arriba (solapa), como un sobre
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(altoBloque)
                .graphicsLayer {
                    translationY = (1f - subida.value) * (altoBloque.toPx() + 24.dp.toPx())
                    alpha = subida.value
                }
                .clip(forma)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            medalla.copy(alpha = if (esPrimero) 0.34f else 0.18f),
                            medalla.copy(alpha = if (esPrimero) 0.06f else 0.03f)
                        )
                    )
                )
                .border(1.dp, medalla.copy(alpha = if (esPrimero) 0.5f else 0.28f), forma)
                .drawBehind {
                    val v = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width / 2f, profundidadV.toPx())
                        close()
                    }
                    drawPath(v, medalla.copy(alpha = if (esPrimero) 0.30f else 0.16f))
                }
        ) {
            // Número del puesto, en la punta de la "V"
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = profundidadV - 14.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(medalla),
                contentAlignment = Alignment.Center
            ) { Text("$puesto", color = Color(0xFF1A1A1A), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold) }

            Column(
                Modifier.align(Alignment.TopCenter).padding(top = profundidadV + 20.dp, start = 6.dp, end = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = fila.nombre.ifBlank { "Jugador" },
                        color = if (fila.esYo) Azul else TextoOscuro,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    // Flechita verde: los tres primeros suben de liga
                    Icon(
                        Icons.Default.ArrowUpward,
                        contentDescription = "Sube de liga",
                        tint = Verde,
                        modifier = Modifier.padding(start = 2.dp).size(15.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                // Puntos en una píldora del color de la medalla, para que se destaquen
                Text(
                    text = "${fila.puntos}p",
                    color = if (fila.esYo) Azul else TextoOscuro,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(medalla.copy(alpha = if (esPrimero) 0.40f else 0.28f))
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                )
            }
        }

        // Avatar con su aro de color, montado sobre el borde de arriba del escalón
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .size(tamanoAvatar)
                .graphicsLayer {
                    scaleX = avatarEscala.value
                    scaleY = avatarEscala.value
                    alpha = avatarEscala.value.coerceIn(0f, 1f)
                }
                .clip(CircleShape)
                .border(3.dp, medalla, CircleShape)
        ) { AvatarRanking(fila, tamanoAvatar) }
    }
}