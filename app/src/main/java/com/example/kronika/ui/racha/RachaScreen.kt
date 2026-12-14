package com.example.kronika.ui.racha

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.Group
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.graphics.vector.Path as TrazoVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.R
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.NaranjaClaro
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoDeshabilitado
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.elegirModo
import com.example.kronika.ui.theme.TextoSecundario

// ---------- Constantes de diseño ----------

private val RachaFuego = Color(0xFFFF9700)        // naranja de la llama (más intenso que Naranja)
private val BloqueadoFondo: Color get() = Superficie   // relleno de un día que todavía no llegó
private val BloqueadoBorde: Color get() = elegirModo(Color(0xFFE9ECEF), Color(0xFF373D43))   // borde de un día que todavía no llegó

private val TAM_NODO = 76.dp       // sello + halo
private val GROSOR_HALO = 4.dp     // el halo claro que rodea al sello
private val GROSOR_HALO_TROFEO = 4.dp   // el halo que rodea al trofeo
private val TAM_LLAMA = 128.dp
private val TAM_TROFEO = 92.dp    // el glifo ocupa 75% del ícono: 92 dp + halo ≈ ancho del sello (76 dp)
private val BAJADA_TEXTO_TROFEO = 20.dp   // sube el número hasta el centro de la copa (a más valor, más arriba)

/** Cuántos días se muestran a la vez en la grilla. */
internal const val DIAS_POR_BLOQUE = 12

/** Días con premio: en la grilla se dibuja un trofeo en vez del sello. */
internal val DIAS_HITO = setOf(2, 7, 15, 30, 60, 100)

// ---------- Modelo de la grilla ----------

internal enum class EstadoDia { COMPLETADO, HOY, BLOQUEADO }

/** `hecho` solo se usa en el día de hoy: true si el nodo diario ya se completó (se muestra un check en vez de "hoy"). */
internal data class DiaRacha(val numero: Int, val estado: EstadoDia, val esHito: Boolean, val hecho: Boolean = false)

/**
 * Arma los 12 días de la grilla.
 *
 * - `racha` es la racha vigente (ya en 0 si se cortó) y `activoHoy` si ya completó un nodo hoy.
 * - El día de hoy es `racha` si ya completó un nodo hoy, o `racha + 1` si todavía no. Ese día
 *   siempre es naranja: dice "hoy" si está pendiente y lleva un check si ya se completó.
 *   Los anteriores quedan completados.
 * - Al pasar el día 12 la grilla avanza al bloque siguiente (13..24, 25..36, ...).
 */
internal fun construirDias(racha: Int, activoHoy: Boolean): List<DiaRacha> {
    val dias = racha.coerceAtLeast(0)
    val yaHechoHoy = activoHoy && dias > 0
    val diaDeHoy = if (yaHechoHoy) dias else dias + 1
    val inicio = ((diaDeHoy - 1) / DIAS_POR_BLOQUE) * DIAS_POR_BLOQUE

    return (1..DIAS_POR_BLOQUE).map { i ->
        val numero = inicio + i
        val estado = when {
            numero < diaDeHoy -> EstadoDia.COMPLETADO
            numero == diaDeHoy -> EstadoDia.HOY
            else -> EstadoDia.BLOQUEADO
        }
        DiaRacha(numero, estado, esHito = numero in DIAS_HITO, hecho = estado == EstadoDia.HOY && yaHechoHoy)
    }
}

// ---------- Pantalla ----------

/**
 * Pantalla "Mi Racha": llama con los días seguidos y la grilla de 12 días.
 * Todo el contenido hace scroll; el botón "Completar nodo diario" queda fijo abajo y lleva
 * al próximo nodo del último curso que el usuario jugó.
 */
@Composable
fun RachaScreen(
    onCompletarNodoClick: (DestinoNodo) -> Unit,
    onVolverClick: () -> Unit,
    vm: RachaViewModel = viewModel()
) {
    val perfil by vm.perfil.collectAsStateWithLifecycle()
    val destino by vm.destino.collectAsStateWithLifecycle()

    val racha = perfil?.racha ?: 0
    val completadoHoy = perfil?.activoHoy == true && racha > 0   // el nodo diario de hoy ya está hecho
    val primerNombre = perfil?.nombre.orEmpty()
    val dias = remember(racha, completadoHoy) { construirDias(racha, completadoHoy) }

    val mensaje = when {
        racha <= 0 -> "Completá un nodo hoy para empezar"
        primerNombre.isBlank() -> "¡Vas por buen camino!"
        else -> "¡Vas por buen camino, $primerNombre!"
    }

    // El fondo de la pantalla es blanco: si el contenido es corto, debajo de la grilla
    // no queda un hueco gris. La zona gris de arriba pinta su propio fondo.
    Box(Modifier.fillMaxSize().background(Superficie)) {

        // Todo el contenido hace scroll junto: llama, título y grilla.
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

            // ---- Zona gris: flecha de volver, llama y días de racha ----
            Column(Modifier.fillMaxWidth().background(FondoApp)) {
                Box(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 8.dp, top = 8.dp)) {
                    IconButton(onClick = onVolverClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextoSecundario)
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LlamaConNumero(racha)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (racha == 1) "día de racha" else "días de racha",
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 40.sp, color = TextoOscuro),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = mensaje,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextoSecundario
                        ),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(32.dp))
            }

            // ---- Borde superior redondeado de la tarjeta blanca ----
            Box(Modifier.fillMaxWidth().height(24.dp).background(FondoApp)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Superficie, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                )
            }

            // ---- Progreso ----
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp)   // 24 dp del borde + 4 = 28 dp de antes
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tu progreso",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, color = TextoOscuro)
                    )
                    Text(
                        text = "estos $DIAS_POR_BLOQUE días",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextoSecundario
                        )
                    )
                }
                Spacer(Modifier.height(28.dp))
                CuadriculaDias(dias)

                // Espacio para que la última fila pueda subir por encima del botón fijo:
                // 76 dp de la zona del botón (8 + 52 + 16) + 16 dp de aire + la barra del sistema.
                Spacer(Modifier.navigationBarsPadding().height(92.dp))
            }
        }

        // ---- Botón fijo abajo: el contenido pasa por detrás ----
        // Nodo diario: el próximo nodo del último curso jugado. Ya completado hoy → deshabilitado.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Superficie)   // tapa el contenido que pasa por detrás
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)
        ) {
            Button(
                onClick = { destino?.let(onCompletarNodoClick) },
                enabled = !completadoHoy && destino != null,
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Naranja,
                    contentColor = Color.White,
                    disabledContainerColor = GrisClaro,
                    disabledContentColor = TextoSecundario
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(
                    text = if (completadoHoy) "Ya completaste tu nodo diario" else "Completar nodo diario",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp)
                )
            }
        }
    }
}

// ---------- Secciones ----------

/** La llama grande con los días de racha en el hueco de abajo (con un borde del color del fondo). */
@Composable
private fun LlamaConNumero(dias: Int) {
    val texto = dias.toString()
    val tamano = when (texto.length) { 1 -> 40.sp; 2 -> 36.sp; else -> 28.sp }
    val estilo = MaterialTheme.typography.displaySmall.copy(
        fontSize = tamano,
        lineHeight = tamano,
        fontWeight = FontWeight.ExtraBold
    )

    Box(Modifier.size(TAM_LLAMA).semantics { contentDescription = "Racha de $dias días" }) {
        Icon(
            painter = painterResource(R.drawable.ic_fire),
            contentDescription = null,
            tint = RachaFuego,
            modifier = Modifier.fillMaxSize()
        )
        Box(Modifier.align(Alignment.BottomCenter)) {
            TextoConContorno(texto, estilo, relleno = RachaFuego, contorno = FondoApp, grosor = 3.5.dp)
        }
    }
}

/** 12 días en 4 columnas x 3 filas. */
@Composable
private fun CuadriculaDias(dias: List<DiaRacha>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        dias.chunked(4).forEach { fila ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                fila.forEach { NodoDia(it) }
            }
        }
    }
}

@Composable
private fun NodoDia(dia: DiaRacha) {
    val etiqueta = if (dia.estado == EstadoDia.HOY) "hoy" else dia.numero.toString()
    val descripcion = when (dia.estado) {
        EstadoDia.COMPLETADO -> "Día ${dia.numero}, completado"
        EstadoDia.HOY -> if (dia.hecho) "Día ${dia.numero}, hoy, completado" else "Día ${dia.numero}, hoy"
        EstadoDia.BLOQUEADO -> "Día ${dia.numero}, todavía no llegó"
    }
    val colorTexto = if (dia.estado == EstadoDia.BLOQUEADO) TextoDeshabilitado else Color.White

    Box(
        modifier = Modifier.size(TAM_NODO).semantics(mergeDescendants = true) { contentDescription = descripcion },
        contentAlignment = Alignment.Center
    ) {
        // completado = azul, hoy = naranja, todavía no llegó = gris claro
        val (halo, relleno) = when (dia.estado) {
            EstadoDia.COMPLETADO -> AzulClaro to Azul
            EstadoDia.HOY -> NaranjaClaro to Naranja
            EstadoDia.BLOQUEADO -> BloqueadoBorde to BloqueadoFondo
        }
        if (dia.esHito) {
            // Hito: un trofeo con el número adentro y el mismo halo que los sellos
            TrofeoConHalo(relleno = relleno, halo = halo)
            Box(Modifier.padding(bottom = BAJADA_TEXTO_TROFEO)) {
                EtiquetaDia(dia, etiqueta, colorTexto, tamanoCheck = 26.dp, tamanoHoy = 16.sp, tamanoNumero = 22.sp)
            }
        } else {
            SelloConHalo(relleno = relleno, halo = halo)
            EtiquetaDia(dia, etiqueta, colorTexto, tamanoCheck = 32.dp, tamanoHoy = 18.sp, tamanoNumero = 22.sp)
        }
    }
}

/** El dibujo de un vector drawable (res/drawable): los datos de su path y el tamaño de su viewport. */
private class Trazo(val datos: List<PathNode>, val ancho: Float, val alto: Float)

/** Lee el path del XML, así el dibujo vive en res/drawable y no escrito en el código. */
@Composable
private fun cargarTrazo(@DrawableRes id: Int): Trazo {
    val imagen = ImageVector.vectorResource(id)
    return remember(imagen) {
        Trazo(imagen.root.filterIsInstance<VectorPath>().first().pathData, imagen.viewportWidth, imagen.viewportHeight)
    }
}

/**
 * Sello de 8 lóbulos (ic_sello.xml): el contorno es un trazo (stroke) del color del halo alrededor del relleno.
 * El relleno mide `TAM_NODO - 2 * GROSOR_HALO` y, con el halo, el sello completo mide `TAM_NODO`.
 */
@Composable
private fun SelloConHalo(relleno: Color, halo: Color) {
    val trazo = cargarTrazo(R.drawable.ic_sello)
    val escala = (TAM_NODO - GROSOR_HALO * 2).value / trazo.ancho   // dp por unidad del vector
    val viewport = TAM_NODO.value / escala

    val painter = rememberVectorPainter(
        defaultWidth = TAM_NODO,
        defaultHeight = TAM_NODO,
        viewportWidth = viewport,
        viewportHeight = viewport
    ) { _, _ ->
        Group(
            translationX = (viewport - trazo.ancho) / 2f,
            translationY = (viewport - trazo.alto) / 2f
        ) {
            TrazoVector(
                pathData = trazo.datos,
                stroke = SolidColor(halo),
                strokeLineWidth = 2 * GROSOR_HALO.value / escala,
                strokeLineJoin = StrokeJoin.Round
            )
            TrazoVector(pathData = trazo.datos, fill = SolidColor(relleno))
        }
    }
    Image(painter = painter, contentDescription = null, modifier = Modifier.requiredSize(TAM_NODO))
}

/** Trofeo (ic_trofeo.xml) con el halo como trazo (stroke) alrededor del relleno. */
@Composable
private fun TrofeoConHalo(relleno: Color, halo: Color) {
    val trazo = cargarTrazo(R.drawable.ic_trofeo)
    val escala = TAM_TROFEO.value / trazo.ancho   // dp por unidad del vector

    val painter = rememberVectorPainter(
        defaultWidth = TAM_TROFEO,
        defaultHeight = TAM_TROFEO,
        viewportWidth = trazo.ancho,
        viewportHeight = trazo.alto
    ) { _, _ ->
        TrazoVector(
            pathData = trazo.datos,
            stroke = SolidColor(halo),
            strokeLineWidth = 2 * GROSOR_HALO_TROFEO.value / escala,
            strokeLineJoin = StrokeJoin.Round
        )
        TrazoVector(pathData = trazo.datos, fill = SolidColor(relleno))
    }
    Image(painter = painter, contentDescription = null, modifier = Modifier.requiredSize(TAM_TROFEO))
}

/** Texto con contorno: un trazo (stroke) del color del contorno y encima el relleno, con un solo texto medido. */
@Composable
private fun TextoConContorno(texto: String, estilo: TextStyle, relleno: Color, contorno: Color, grosor: Dp) {
    val medidor = rememberTextMeasurer()
    val medido = remember(texto, estilo) { medidor.measure(texto, estilo) }
    val densidad = LocalDensity.current

    Canvas(
        Modifier.size(
            with(densidad) { medido.size.width.toDp() },
            with(densidad) { medido.size.height.toDp() }
        )
    ) {
        drawText(medido, color = contorno, drawStyle = Stroke(width = grosor.toPx() * 2, join = StrokeJoin.Round))
        drawText(medido, color = relleno, drawStyle = Fill)   // explícito: si no, hereda el Stroke de arriba
    }
}

/** Lo que va en el centro del día: el número, "hoy" (nodo diario pendiente) o un check (ya completado). */
@Composable
private fun EtiquetaDia(
    dia: DiaRacha,
    etiqueta: String,
    colorTexto: Color,
    tamanoCheck: Dp,
    tamanoHoy: TextUnit,
    tamanoNumero: TextUnit
) {
    if (dia.hecho) {
        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(tamanoCheck))
    } else {
        Text(
            text = etiqueta,
            style = textoNodo(dia.estado).copy(
                color = colorTexto,
                fontSize = if (dia.estado == EstadoDia.HOY) tamanoHoy else tamanoNumero
            )
        )
    }
}

@Composable
private fun textoNodo(estado: EstadoDia) = MaterialTheme.typography.titleLarge.copy(
    fontSize = if (estado == EstadoDia.HOY) 18.sp else 22.sp,
    fontWeight = FontWeight.Bold
)