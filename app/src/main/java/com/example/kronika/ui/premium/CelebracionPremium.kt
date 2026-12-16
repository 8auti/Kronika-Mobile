package com.example.kronika.ui.premium

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.R
import com.example.kronika.data.repository.PlanPremium
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.NaranjaClaro
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import com.example.kronika.ui.theme.Verde
import com.example.kronika.ui.theme.Violeta
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Dibujo de la mascota que se ve en el cartel. Si tenés uno solo de la cara del grifo, poné acá su nombre (por ejemplo R.drawable.ic_grifo_cara).
private val MASCOTA_CELEBRACION = R.drawable.ic_splash_grifo

private const val CANTIDAD_CONFETI = 90
private const val DURACION_CONFETI_MS = 3200

private class Confeti(
    val angulo: Float,      // dirección del disparo (radianes)
    val velocidad: Float,   // px/s
    val color: Color,
    val ancho: Float,
    val alto: Float,
    val giro: Float,        // grados por segundo
    val giroInicial: Float
)

/**
 * Pantalla de agradecimiento al pasarse a Premium: un cartel con la insignia que aparece con rebote,
 * confeti que sale desde el centro y cae, y un botón para seguir.
 * [reducirAnimaciones]: sin confeti ni rebote, solo el cartel.
 */
@Composable
fun CelebracionPremium(
    plan: PlanPremium?,
    onContinuar: () -> Unit,
    reducirAnimaciones: Boolean = false
) {
    val escala = remember { Animatable(if (reducirAnimaciones) 1f else 0f) }
    val aparicion = remember { Animatable(0f) }
    val progreso = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        aparicion.animateTo(1f, tween(350))
    }
    LaunchedEffect(Unit) {
        if (!reducirAnimaciones) {
            escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
    }
    LaunchedEffect(Unit) {
        if (!reducirAnimaciones) progreso.animateTo(1f, tween(DURACION_CONFETI_MS, easing = LinearEasing))
    }

    val colores = listOf(Naranja, Violeta, Verde, Azul, Color(0xFFFFC53D))
    val particulas = remember {
        val r = Random(7)
        List(CANTIDAD_CONFETI) {
            Confeti(
                angulo = (-Math.PI.toFloat()) * (0.1f + 0.8f * r.nextFloat()), // hacia arriba, abanico
                velocidad = 500f + 900f * r.nextFloat(),
                color = colores[r.nextInt(colores.size)],
                ancho = 10f + 10f * r.nextFloat(),
                alto = 18f + 10f * r.nextFloat(),
                giro = -360f + 720f * r.nextFloat(),
                giroInicial = 360f * r.nextFloat()
            )
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f * aparicion.value))
            // absorbe los toques para que no lleguen a la pantalla de atrás
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .padding(horizontal = 32.dp)
                .alpha(aparicion.value)
                .clip(RoundedCornerShape(28.dp))
                .background(Superficie)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .scale(escala.value)
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(AzulClaro),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Azul, modifier = Modifier.size(56.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "¡Bienvenido a Premium!",
                color = TextoOscuro, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Gracias por apoyar Kronika. Ya tenés vidas infinitas y acceso anticipado a los cursos nuevos.",
                color = TextoSecundario, fontSize = 15.sp, textAlign = TextAlign.Center
            )
            if (plan != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    if (plan == PlanPremium.ANUAL) "Plan anual" else "Plan mensual",
                    color = Naranja, fontSize = 14.sp, fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = onContinuar,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Naranja, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("Empezar a aprender", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
        }

        if (!reducirAnimaciones && progreso.value < 1f) {
            Canvas(Modifier.fillMaxSize()) {
                val t = progreso.value * (DURACION_CONFETI_MS / 1000f)
                val gravedad = 1400f
                val origen = Offset(size.width / 2f, size.height * 0.42f)
                val desvanecer = (1f - ((progreso.value - 0.75f) / 0.25f)).coerceIn(0f, 1f)
                particulas.forEach { p ->
                    val x = origen.x + cos(p.angulo) * p.velocidad * t
                    val y = origen.y + sin(p.angulo) * p.velocidad * t + 0.5f * gravedad * t * t
                    rotate(p.giroInicial + p.giro * t, pivot = Offset(x, y)) {
                        drawRect(
                            color = p.color.copy(alpha = desvanecer),
                            topLeft = Offset(x - p.ancho / 2f, y - p.alto / 2f),
                            size = Size(p.ancho, p.alto)
                        )
                    }
                }
            }
        }
    }
}