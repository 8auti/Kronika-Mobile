package com.example.kronika.ui.premium

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import com.example.kronika.ui.theme.NaranjaClaro
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import com.example.kronika.R
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.data.repository.EstadoPremium
import com.example.kronika.data.repository.PlanPremium
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import com.example.kronika.ui.theme.Violeta
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Precios en pesos argentinos (de ejemplo): cambialos acá.
private const val PRECIO_MENSUAL = "$ 5.990"
private const val PRECIO_ANUAL = "$ 39.990"
private const val PRECIO_ANUAL_SIN_DESCUENTO = "$ 59.988"   // 12 x mensual
private const val PRECIO_ANUAL_POR_MES = "$ 3.333"
private const val PRECIO_ANUAL_POR_SEMANA = "$ 769"

// Imagen de fondo de la parte de arriba (ocupa toda la pantalla y se desvanece hacia abajo).
// Para usar la tuya: ponela en res/drawable (por ejemplo premium_hero.png) y cambiá esta línea por  R.drawable.premium_hero.
// El texto de arriba es blanco: conviene una imagen con colores intensos u oscuros.
private val IMAGEN_HERO = R.drawable.premium_hero_placeholder

private fun formatearFecha(ms: Long): String =
    SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale("es", "AR")).format(Date(ms))

/**
 * Pantalla de Premium: la imagen ocupa toda la pantalla y arriba van el título, el subtítulo y lo que incluye
 * (en píldoras); abajo hay un panel blanco con los planes y el botón. Si ya es Premium, en lugar de los planes
 * se ve el estado de la suscripción.
 */
@Composable
fun PremiumScreen(onBack: () -> Unit, vm: PremiumViewModel = viewModel()) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val accion by vm.accion.collectAsStateWithLifecycle()
    var elegido by rememberSaveable { mutableStateOf(PlanPremium.ANUAL) }
    var confirmando by remember { mutableStateOf(false) }
    var pidioCompra by remember { mutableStateOf(false) }
    var celebrando by rememberSaveable { mutableStateOf(false) }

    // Cuando la compra se confirma (pasa a Premium estando en esta pantalla), se muestra el agradecimiento
    LaunchedEffect(estado?.activo) {
        if (pidioCompra && estado?.activo == true) { celebrando = true; pidioCompra = false }
    }
    LaunchedEffect(accion.error) { if (accion.error != null) pidioCompra = false }

    Box(Modifier.fillMaxSize().background(FondoApp)) {
        FondoConImagen()

        val e = estado
        if (e == null) {
            CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.Center))
        } else {
            Column(Modifier.fillMaxSize()) {
                // Parte de arriba: el título queda arriba y los beneficios centrados en el espacio que sobra
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 64.dp)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Encabezado(e)
                    Box(
                        Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) { Beneficios() }
                }

                PanelInferior(
                    estado = e,
                    accion = accion,
                    elegido = elegido,
                    onElegir = { elegido = it },
                    onSuscribirse = { pidioCompra = true; vm.suscribirse(elegido) },
                    onCancelar = { confirmando = true },
                    onReactivar = { e.plan?.let(vm::suscribirse) }
                )
            }
        }

        // Flecha para volver: dentro de la imagen, fija arriba a la izquierda
        BotonVolver(onBack, Modifier.align(Alignment.TopStart))

        if (celebrando) {
            CelebracionPremium(plan = estado?.plan, onContinuar = { celebrando = false; onBack() })
        }
    }

    if (confirmando) {
        AlertDialog(
            onDismissRequest = { confirmando = false },
            title = { Text("¿Cancelar la renovación?") },
            text = { Text("Seguís con Premium hasta que termine el período que ya tenés. Después volvés al plan gratis.") },
            confirmButton = {
                TextButton(onClick = { confirmando = false; vm.limpiarError(); vm.cancelarRenovacion() }) {
                    Text("Cancelar renovación", color = Rojo)
                }
            },
            dismissButton = { TextButton(onClick = { confirmando = false }) { Text("Volver") } }
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Parte de arriba
// ---------------------------------------------------------------------------------------------

/**
 * Imagen a pantalla completa, detrás de todo, que se desvanece hacia el fondo. El fade es una máscara de
 * transparencia sobre la propia imagen (no una capa de color), así no aparece una franja grisácea.
 */
@Composable
private fun FondoConImagen() {
    Image(
        painter = painterResource(IMAGEN_HERO),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color.Black,
                        0.50f to Color.Black,
                        0.90f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
    )
}

/** Flecha redonda sobre la imagen, debajo de la barra de estado. Translúcida, para que se vea con cualquier imagen. */
@Composable
private fun BotonVolver(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .statusBarsPadding()
            .padding(start = 16.dp, top = 12.dp)
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.28f))
            .clickable(role = Role.Button, onClickLabel = "Volver", onClick = onBack),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Volver",
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}

private val SOMBRA_TEXTO = Shadow(Color(0x66000000), Offset(0f, 3f), 8f)

/** Título y subtítulo centrados, en blanco. */
@Composable
private fun Encabezado(e: EstadoPremium) {
    val yaTiene = e.activo || e.incluidoPorInstitucion
    Text(
        if (yaTiene) "Ya sos Premium" else "Desbloqueá todo el potencial de Kronika",
        style = TextStyle(
            color = Color.White, fontSize = 30.sp, lineHeight = 34.sp,
            fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, shadow = SOMBRA_TEXTO
        )
    )
    Spacer(Modifier.height(10.dp))
    Text(
        if (yaTiene) "¡Gracias por apoyar Kronika!" else "Desde solo $PRECIO_ANUAL_POR_SEMANA por semana",
        style = TextStyle(
            color = Color.White.copy(alpha = 0.92f), fontSize = 16.sp,
            textAlign = TextAlign.Center, shadow = SOMBRA_TEXTO
        )
    )
}

/** Lo que incluye, en píldoras translúcidas centradas. */
@Composable
private fun Beneficios() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Pildora(Icons.Default.Favorite, "Vidas infinitas")
        Pildora(Icons.Default.LockOpen, "Cursos de acceso anticipado")
        Pildora(Icons.Default.History, "Modo repaso de tus errores", etiqueta = "Pronto")
    }
}

@Composable
private fun Pildora(icono: ImageVector, texto: String, etiqueta: String? = null) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Superficie)
            .border(1.dp, BordeClaro, RoundedCornerShape(50))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, null, tint = Naranja, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        // Cede espacio: si no entra, se parte en dos líneas en vez de aplastar la etiqueta
        Text(
            texto, color = TextoOscuro, fontSize = 15.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (etiqueta != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                etiqueta, color = Naranja, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, softWrap = false,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(NaranjaClaro)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Panel de abajo
// ---------------------------------------------------------------------------------------------

/** Panel blanco con esquinas redondeadas arriba: los planes (o el estado), el botón principal y la aclaración. */
@Composable
private fun PanelInferior(
    estado: EstadoPremium,
    accion: AccionPremiumUi,
    elegido: PlanPremium,
    onElegir: (PlanPremium) -> Unit,
    onSuscribirse: () -> Unit,
    onCancelar: () -> Unit,
    onReactivar: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(Superficie)
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            estado.incluidoPorInstitucion -> AvisoCard(
                "Tu cuenta de aula ya incluye todo: vidas infinitas y acceso a todos los cursos."
            )
            estado.activo -> EstadoDeSuscripcion(estado)
            else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TarjetaDePlan(
                    titulo = "Mensual", subtitulo = "Para empezar",
                    precio = PRECIO_MENSUAL, precioTachado = null, insignia = null,
                    seleccionado = elegido == PlanPremium.MENSUAL
                ) { onElegir(PlanPremium.MENSUAL) }
                TarjetaDePlan(
                    titulo = "Anual", subtitulo = "$PRECIO_ANUAL_POR_MES por mes",
                    precio = PRECIO_ANUAL, precioTachado = PRECIO_ANUAL_SIN_DESCUENTO,
                    insignia = null,
                    seleccionado = elegido == PlanPremium.ANUAL
                ) { onElegir(PlanPremium.ANUAL) }
            }
        }

        if (!estado.incluidoPorInstitucion) {
            Spacer(Modifier.height(14.dp))
            accion.error?.let {
                Text(it, color = Rojo, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 8.dp))
            }
            if (estado.activo && estado.renueva) {
                OutlinedButton(
                    onClick = onCancelar,
                    enabled = !accion.procesando,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, Rojo),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Rojo),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) { Text("Cancelar renovación", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            } else {
                Button(
                    onClick = if (estado.activo) onReactivar else onSuscribirse,
                    enabled = !accion.procesando,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Naranja, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    if (accion.procesando) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(
                            if (estado.activo) "Reactivar renovación" else "Pasarme a Premium",
                            fontSize = 18.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Cancelá cuando quieras · Modo demostración: no se cobra nada",
                color = TextoSecundario, fontSize = 12.sp, textAlign = TextAlign.Center
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Planes
// ---------------------------------------------------------------------------------------------

/** Plan para elegir: círculo a la izquierda, nombre y detalle, precio a la derecha. El elegido lleva borde naranja. */
@Composable
private fun TarjetaDePlan(
    titulo: String,
    subtitulo: String,
    precio: String,
    precioTachado: String?,
    insignia: String?,
    seleccionado: Boolean,
    onClick: () -> Unit
) {
    val forma = RoundedCornerShape(20.dp)
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(forma)
                .background(Superficie)
                .border(if (seleccionado) 2.dp else 1.dp, if (seleccionado) Naranja else BordeClaro, forma)
                .selectable(selected = seleccionado, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .border(2.dp, if (seleccionado) Naranja else BordeClaro, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (seleccionado) Box(Modifier.size(14.dp).clip(CircleShape).background(Naranja))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, color = TextoOscuro, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Text(subtitulo, color = TextoSecundario, fontSize = 13.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(precio, color = TextoOscuro, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                if (precioTachado != null) {
                    Text(
                        precioTachado, color = TextoSecundario, fontSize = 12.sp,
                        textDecoration = TextDecoration.LineThrough
                    )
                }
            }
        }
        if (insignia != null) {
            Text(
                insignia,
                color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-14).dp, y = (-10).dp)
                    .clip(RoundedCornerShape(50))
                    .background(Violeta)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

/** Ya es Premium: plan y cuándo se renueva o termina. */
@Composable
private fun EstadoDeSuscripcion(estado: EstadoPremium) {
    val planTexto = when (estado.plan) {
        PlanPremium.ANUAL -> "Plan anual"
        PlanPremium.MENSUAL -> "Plan mensual"
        null -> "Premium"
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Superficie)
            .border(2.dp, Naranja, RoundedCornerShape(20.dp)).padding(18.dp)
    ) {
        Text("¡Sos Premium!", color = Naranja, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(4.dp))
        Text(planTexto, color = TextoOscuro, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        estado.hastaMs?.let { hasta ->
            Text(
                if (estado.renueva) "Se renueva el ${formatearFecha(hasta)}"
                else "Premium termina el ${formatearFecha(hasta)}",
                color = TextoSecundario, fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun AvisoCard(texto: String) {
    Text(
        texto,
        color = TextoSecundario, fontSize = 15.sp, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Superficie).padding(18.dp)
    )
}