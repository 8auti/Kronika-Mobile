package com.example.kronika.ui.curso

import androidx.compose.runtime.getValue
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.data.repository.NodoProgreso
import com.example.kronika.ui.components.Nubes
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.TextoSecundario
import com.example.kronika.ui.theme.elegirModo

private val FondoBloqueada: Color get() = elegirModo(Color(0xFF98A1AB), Color(0xFF495057))   // tarjeta de la unidad que falta desbloquear
private val FranjaBloqueada: Color get() = elegirModo(Color(0xFFB8C0C8), Color(0xFF5C646C))
private val ColorNubes: Color get() = elegirModo(Color(0xFFD5DDE8), Color(0xFF343A40))
private val BordeNubes: Color get() = elegirModo(Color(0xFFAEBBCC), Color(0xFF6C757D))
private val ALTO_NUBES_ARRIBA = 140.dp
private val ALTO_AVISO = 160.dp   // tramo que se desvanece, con el candado y el texto

/**
 * Tarjeta azul de la unidad: "Unidad N", su nombre, las estrellas ganadas y un anillo con los nodos
 * completados. La franja clara de abajo le da relieve.
 */
@Composable
internal fun TarjetaUnidad(
    cabecera: Fila.Cabecera,
    estados: Map<String, EstadoNodo>,
    progreso: Map<String, NodoProgreso>,
    desplegada: Boolean,
    onAlternar: () -> Unit,
    reducirAnimaciones: Boolean
) {
    val bloqueada = cabecera.bloqueada
    val total = cabecera.nodoIds.size
    val completados = cabecera.nodoIds.count { estados[it] == EstadoNodo.COMPLETADO }
    val estrellasGanadas = cabecera.nodoIds.sumOf { if (estados[it] == EstadoNodo.COMPLETADO) progreso[it]?.estrellas ?: 0 else 0 }
    val estrellasPosibles = cabecera.nodosConEstrellas * 3

    val forma = RoundedCornerShape(20.dp)

    Box(Modifier.fillMaxWidth().padding(horizontal = 15.dp)) {
        Box(Modifier.matchParentSize().padding(top = 6.dp).background(if (bloqueada) FranjaBloqueada else AzulClaro, forma))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
                .clip(forma)
                .clickable(enabled = !bloqueada, onClick = onAlternar)
                .background(if (bloqueada) FondoBloqueada else Azul)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Unidad ${cabecera.numero}",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 28.sp, color = Color.White)
                )
                Text(
                    text = cabecera.unidad.titulo,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, color = Color.White),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!bloqueada && estrellasPosibles > 0) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.25f))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$estrellasGanadas/$estrellasPosibles",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, color = Color.White)
                        )
                    }
                }
            }
            if (bloqueada) {
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Default.Lock, contentDescription = "Unidad bloqueada", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(32.dp))
            } else if (total > 0) {
                Spacer(Modifier.width(12.dp))
                AnilloDeProgreso(completados, total, reducirAnimaciones)
            }
            if (!bloqueada) {
                val giro by animateFloatAsState(
                    targetValue = if (desplegada) 180f else 0f,
                    animationSpec = if (reducirAnimaciones) snap() else tween(250),
                    label = "flechaUnidad"
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = if (desplegada) "Plegar unidad" else "Desplegar unidad",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp).graphicsLayer { rotationZ = giro }
                )
            }
        }
    }
    Spacer(Modifier.height(35.dp))
}

/** Anillo blanco que se va llenando con los nodos completados; el número va en el centro. */
@Composable
private fun AnilloDeProgreso(completados: Int, total: Int, reducirAnimaciones: Boolean) {
    val meta = if (total > 0) (completados / total.toFloat()).coerceIn(0f, 1f) else 0f
    val progreso by animateFloatAsState(
        targetValue = meta,
        animationSpec = if (reducirAnimaciones) snap() else tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "anilloUnidad"
    )

    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val grosor = 6.dp.toPx()
            val tamano = Size(size.width - grosor, size.height - grosor)
            val inicio = Offset(grosor / 2, grosor / 2)
            drawArc(
                color = Color.White.copy(alpha = 0.3f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = inicio,
                size = tamano,
                style = Stroke(width = grosor)
            )
            if (progreso > 0f) {
                drawArc(
                    color = Color.White,
                    startAngle = -90f,
                    sweepAngle = 360f * progreso,
                    useCenter = false,
                    topLeft = inicio,
                    size = tamano,
                    style = Stroke(width = grosor, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = "$completados/$total",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, color = Color.White)
        )
    }
}

/**
 * Niebla de nubes que tapa lo que viene después de la próxima unidad, con un aviso de qué falta para abrirlo.
 * Arriba lleva el borde de nubes y abajo se disuelve como neblina, así no queda un corte seco.
 */
@Composable
internal fun NieblaDeUnidad(unidadActual: Int, animar: Boolean) {
    val neblina = Brush.verticalGradient(
        0f to ColorNubes,
        0.6f to ColorNubes,
        1f to ColorNubes.copy(alpha = 0f)
    )
    Column(Modifier.fillMaxWidth()) {
        Nubes(
            color = ColorNubes,
            colorBorde = BordeNubes,
            animar = animar,
            modifier = Modifier
                .fillMaxWidth()
                .height(ALTO_NUBES_ARRIBA)
                // Solo se recorta por abajo (para que el relleno no invada la neblina); arriba las crestas
                // pueden asomar unos dp fuera de la caja cuando flotan
                .drawWithContent {
                    clipRect(top = -16.dp.toPx()) { this@drawWithContent.drawContent() }
                }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(ALTO_AVISO)
                .background(neblina)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = TextoSecundario, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Completá la Unidad $unidadActual para seguir avanzando",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, color = TextoSecundario),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun UnidadVacia() {
    Text(
        text = "Esta unidad todavía no tiene nodos",
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp, color = TextoSecundario),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
    )
}