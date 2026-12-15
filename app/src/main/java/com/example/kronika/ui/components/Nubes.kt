package com.example.kronika.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** Un lóbulo de nube: `x` es fracción del ancho; `y` y `r` son fracciones del alto. */
private class Lobulo(val x: Float, val y: Float, val r: Float)

/** Capa de atrás: más alta y más clara. */
private val CAPA_TRASERA = listOf(
    Lobulo(0.03f, 0.38f, 0.40f), Lobulo(0.19f, 0.30f, 0.38f), Lobulo(0.36f, 0.54f, 0.30f),
    Lobulo(0.52f, 0.64f, 0.26f), Lobulo(0.68f, 0.52f, 0.31f), Lobulo(0.84f, 0.32f, 0.40f),
    Lobulo(1.00f, 0.42f, 0.40f)
)

/** Capa de adelante: dos montones en las esquinas y una bajada en el medio. */
private val CAPA_DELANTERA = listOf(
    Lobulo(0.00f, 0.62f, 0.36f), Lobulo(0.14f, 0.55f, 0.34f), Lobulo(0.28f, 0.78f, 0.28f),
    Lobulo(0.45f, 0.95f, 0.22f), Lobulo(0.60f, 0.92f, 0.22f), Lobulo(0.74f, 0.76f, 0.29f),
    Lobulo(0.88f, 0.55f, 0.35f), Lobulo(1.00f, 0.62f, 0.36f)
)

/**
 * Nubes de dibujo animado pegadas al borde de abajo: dos capas (la de atrás más clara) con un contorno
 * más claro, que suben y bajan muy despacio en sentido contrario. No intercepta toques.
 *
 * Ponele el alto desde afuera (por ejemplo `Modifier.fillMaxWidth().height(170.dp)`) y alineala abajo.
 * `color` es el de la capa de adelante; lo demás se deriva de él, así que sirve sobre cualquier fondo.
 * Con `animar = false` quedan quietas.
 */
@Composable
internal fun Nubes(
    color: Color,
    modifier: Modifier = Modifier,
    animar: Boolean = true,
    colorBorde: Color? = null   // si es null, se deriva de `color` (más claro)
) {
    val transicion = rememberInfiniteTransition(label = "nubes")
    val flote = transicion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floteNubes"
    )

    Canvas(modifier) {
        // Se lee aquí dentro: las nubes se mueven sin recomponer
        val f = if (animar) flote.value * 2f - 1f else 0f   // -1..1
        val borde = colorBorde ?: lerp(color, Color.White, 0.28f)
        val grosor = 2.5.dp.toPx()

        capa(CAPA_TRASERA, lerp(color, Color.White, 0.12f), borde, grosor, dy = f * 3.dp.toPx(), baseDesde = 0.9f)
        capa(CAPA_DELANTERA, color, borde, grosor, dy = -f * 4.dp.toPx(), baseDesde = 0.86f)
    }
}

private fun DrawScope.capa(
    lobulos: List<Lobulo>,
    relleno: Color,
    borde: Color,
    grosorBorde: Float,
    dy: Float,
    baseDesde: Float
) {
    val w = size.width
    val h = size.height
    // 1) contorno: los mismos círculos, un poco más grandes. Se pintan todos antes que los rellenos,
    //    así solo asoma el borde de afuera del conjunto y no los cruces internos.
    lobulos.forEach { drawCircle(borde, it.r * h + grosorBorde, Offset(it.x * w, it.y * h + dy)) }
    // 2) relleno
    lobulos.forEach { drawCircle(relleno, it.r * h, Offset(it.x * w, it.y * h + dy)) }
    // 3) base: tapa cualquier hueco entre los círculos y el borde de abajo
    drawRect(relleno, Offset(0f, h * baseDesde + dy), Size(w, h))
}