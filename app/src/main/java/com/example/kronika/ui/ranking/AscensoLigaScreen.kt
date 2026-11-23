package com.example.kronika.ui.ranking

import com.example.kronika.ui.components.insignias.InsigniaLiga
import com.example.kronika.ui.components.insignias.LigaUi
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.core.preferences.rememberReducirAnimaciones
import com.example.kronika.ui.components.Rayos
import kotlinx.coroutines.delay

// ---------- Constantes de diseño ----------

/** La insignia y el centro de los rayos van al 34.5 % del alto de la pantalla. */
private const val CENTRO_Y = 0.345f

private val ANCHO_INSIGNIA = 122.dp

/**
 * "estás entre el X% de jugadores" según la liga a la que se ascendió.
 * Solo están los datos de las referencias (Oro y Diamante); para las demás ligas la línea
 * no se muestra hasta que agregues el porcentaje real aquí.
 */
private val PORCENTAJE_POR_LIGA: Map<LigaUi, String> = mapOf(
    LigaUi.ORO to "15%",
    LigaUi.DIAMANTE to "0.5%"
    // LigaUi.PLATA to "...", LigaUi.PLATINO to "..."
)

// ---------- Pantalla ----------

/**
 * Pantalla de felicitación al ascender de liga. Todos los colores salen de `liga.fondo`
 * (la liga a la que se SUBIÓ), así que funciona para cualquier liga sin tocar nada.
 *
 * Los rayos del fondo son el componente compartido `ui.components.Rayos`.
 *
 * @param liga la liga nueva.
 * @param onVerLigaClick lo que pasa al tocar "Ver Liga" (y también con el botón atrás).
 * @param porcentaje texto del percentil ("15%"); si es null no se muestra la línea.
 */
@Composable
fun AscensoLigaScreen(
    liga: LigaUi,
    onVerLigaClick: () -> Unit,
    modifier: Modifier = Modifier,
    porcentaje: String? = PORCENTAJE_POR_LIGA[liga]
) {
    // Atrás = lo mismo que "Ver Liga": no se deja a medias una pantalla de celebración.
    BackHandler(onBack = onVerLigaClick)

    // Si el usuario pidió menos animaciones (o el sistema las tiene apagadas): todo aparece de una,
    // los rayos quedan quietos y la insignia no brilla.
    val reducir = rememberReducirAnimaciones()

    val fondo = liga.fondo
    val abajo = lerp(fondo, Color.White, 0.93f)   // casi blanco, con un tinte de la liga

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            // Color pleno arriba (hasta ~40 % del alto) y se aclara hacia abajo
            .background(Brush.verticalGradient(0f to fondo, 0.4f to fondo, 1f to abajo))
    ) {
        val centroY = maxHeight * CENTRO_Y

        Rayos(
            Modifier.fillMaxSize(),
            origen = Offset(0.5f, CENTRO_Y),
            duracionGiroMs = if (reducir) 0 else 90_000   // una vuelta cada 90 s
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // El centro del heptágono queda a 0.513 * ancho de su borde superior.
            Spacer(Modifier.height(centroY - ANCHO_INSIGNIA * 0.513f))

            Aparece(animar = !reducir, retrasoMs = 150, escalaInicial = 0.3f, rebote = true) {
                InsigniaLiga(liga, ancho = ANCHO_INSIGNIA, conBrillo = !reducir)
            }

            Spacer(Modifier.height(14.dp))
            Aparece(animar = !reducir, retrasoMs = 550, desplazamiento = 12.dp) {
                Text(
                    text = "Liga ${liga.nombre}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
            }

            Spacer(Modifier.height(38.dp))
            Aparece(animar = !reducir, retrasoMs = 750, desplazamiento = 16.dp) {
                Text(
                    text = "¡Ascendiste de Liga!",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }

            if (porcentaje != null) {
                Spacer(Modifier.height(20.dp))
                Aparece(animar = !reducir, retrasoMs = 950, desplazamiento = 16.dp) {
                    Text(
                        text = "estás entre el $porcentaje de jugadores",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.9f)
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Aparece(animar = !reducir, retrasoMs = 1200, desplazamiento = 24.dp) {
                Button(
                    onClick = onVerLigaClick,
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = fondo,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(52.dp)
                ) {
                    Text(
                        text = "Ver Liga",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(26.dp))
        }
    }
}

// ---------- Piezas ----------

/**
 * Anima la entrada de su contenido (aparece, sube un poco y/o crece) tras `retrasoMs`.
 * Usa graphicsLayer, así el layout no se mueve mientras anima. Con `animar = false` no anima.
 */
@Composable
private fun Aparece(
    animar: Boolean,
    retrasoMs: Int,
    modifier: Modifier = Modifier,
    escalaInicial: Float = 1f,
    desplazamiento: Dp = 0.dp,
    rebote: Boolean = false,
    content: @Composable () -> Unit
) {
    if (!animar) {
        Box(modifier) { content() }
        return
    }

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(retrasoMs.toLong())
        visible = true
    }

    val progreso by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (rebote) {
            spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        } else {
            tween<Float>(durationMillis = 550, easing = FastOutSlowInEasing)
        },
        label = "aparece"
    )
    val desplazamientoPx = with(LocalDensity.current) { desplazamiento.toPx() }

    Box(
        modifier.graphicsLayer {
            alpha = progreso.coerceIn(0f, 1f)
            val escala = escalaInicial + (1f - escalaInicial) * progreso   // con rebote pasa de 1 y vuelve
            scaleX = escala
            scaleY = escala
            translationY = (1f - progreso) * desplazamientoPx
        }
    ) { content() }
}

// ---------- Previews ----------

@Preview(showBackground = true, widthDp = 402, heightDp = 874)
@Composable
private fun PreviewAscensoDiamante() = AscensoLigaScreen(LigaUi.DIAMANTE, onVerLigaClick = {})

@Preview(showBackground = true, widthDp = 402, heightDp = 874)
@Composable
private fun PreviewAscensoOro() = AscensoLigaScreen(LigaUi.ORO, onVerLigaClick = {})

@Preview(showBackground = true, widthDp = 402, heightDp = 874)
@Composable
private fun PreviewAscensoPlatino() = AscensoLigaScreen(LigaUi.PLATINO, onVerLigaClick = {})