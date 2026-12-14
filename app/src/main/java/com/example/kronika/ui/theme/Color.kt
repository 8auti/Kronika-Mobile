package com.example.kronika.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

// ============================================================
//  PALETA DE KRONIKA — mismos valores que en Figma.
//  Cambiá los valores acá y se actualiza toda la app.
//  Las pantallas importan estos nombres: no escriban Color(0x...) a mano.
//
//  MODO OSCURO: los colores "de superficie" (fondos, bordes, textos y los tintes claros) son
//  propiedades que devuelven el valor del modo activo. Se usan igual que antes (`FondoApp`,
//  `TextoOscuro`...), en cualquier lado (composables, Canvas, etc.), y como leen un estado
//  de Compose, al cambiar de modo la pantalla se redibuja sola.
//  Los colores de marca (Naranja, Azul, Violeta) se mantienen iguales en ambos modos.
// ============================================================

/** Modo activo. Lo actualiza KronikaTheme; nadie más debería escribirlo. */
internal object PaletaApp {
    var oscuro by mutableStateOf(false)
}

/** Los colores que cambian según el modo. */
internal class Paleta(
    val fondo: Color,
    val superficie: Color,
    val borde: Color,
    val gris: Color,
    val texto: Color,
    val textoSecundario: Color,
    val textoDeshabilitado: Color,
    val naranjaClaro: Color,
    val azulClaro: Color,
    val violetaClaro: Color,
    val verde: Color,
    val verdeClaro: Color,
    val rojo: Color,
    val rojoClaro: Color
)

internal val PaletaClara = Paleta(
    fondo = Color(0xFFF8F9FA),               // Figma: bg-light
    superficie = Color(0xFFFFFFFF),          // Figma: card-light
    borde = Color(0xFFDEE2E6),               // Figma: border-light
    gris = Color(0xFFDEE2E6),                // pistas de barras, botón deshabilitado, estrellas vacías
    texto = Color(0xFF212529),               // Figma: text-light-primary
    textoSecundario = Color(0xFF6C757D),     // Figma: text-light-secondary
    textoDeshabilitado = Color(0xFFADB5BD),
    naranjaClaro = Color(0xFFFFE6B5),        // Figma: Primary-Light
    azulClaro = Color(0xFFB3DAFF),           // Figma: Blue-Light
    violetaClaro = Color(0xFFCCB4FF),        // Figma: Purple-Light
    verde = Color(0xFF2D912D),               // Figma: Green
    verdeClaro = Color(0xFFCEEFCE),          // Figma: Green-Light
    rojo = Color(0xFFB5282D),                // Figma: Red
    rojoClaro = Color(0xFFFBCDCF)            // Figma: Red-Light
)

internal val PaletaOscura = Paleta(
    fondo = Color(0xFF212529),               // Figma: bg-dark
    superficie = Color(0xFF2B3035),          // Figma: card-dark
    borde = Color(0xFF373D43),               // Figma: border-dark
    gris = Color(0xFF41484F),                // un poco más claro que el borde, para que la pista se vea sobre las cards
    texto = Color(0xFFF8F9FA),               // Figma: text-dark-primary
    textoSecundario = Color(0xFFADB5BD),     // Figma: text-dark-secondary
    textoDeshabilitado = Color(0xFF6C757D),
    // Tintes: versiones oscuras para que el color de marca encima siga leyéndose
    naranjaClaro = Color(0xFF4A3615),
    azulClaro = Color(0xFF1C3B5A),
    violetaClaro = Color(0xFF3A2766),
    // Verde y rojo se aclaran un poco para tener contraste sobre fondo oscuro
    verde = Color(0xFF45B545),
    verdeClaro = Color(0xFF1F3F28),
    rojo = Color(0xFFE5484D),
    rojoClaro = Color(0xFF4A2024)
)

/** Para colores que solo existen en una pantalla: uno para cada modo. */
internal fun elegirModo(claro: Color, oscuro: Color): Color = if (PaletaApp.oscuro) oscuro else claro

private val actual: Paleta get() = if (PaletaApp.oscuro) PaletaOscura else PaletaClara

// ---- Marca (iguales en claro y oscuro) ----
val Naranja = Color(0xFFF5A93C)          // Figma: Primary — botones principales, nodo actual
val Azul = Color(0xFF2797FF)             // Figma: Blue — unidades, etiquetas, nodos completados
val Violeta = Color(0xFF7A3FF7)          // Figma: Purple

// ---- Tintes claros de la marca (en oscuro pasan a tonos oscuros) ----
val NaranjaClaro: Color get() = actual.naranjaClaro
val AzulClaro: Color get() = actual.azulClaro
val VioletaClaro: Color get() = actual.violetaClaro

// ---- Estados ----
val Verde: Color get() = actual.verde            // progreso, correcto
val VerdeClaro: Color get() = actual.verdeClaro
val Rojo: Color get() = actual.rojo              // vidas, incorrecto
val RojoClaro: Color get() = actual.rojoClaro

// ---- Texto ----
val TextoOscuro: Color get() = actual.texto                       // el texto principal (en modo oscuro es claro)
val TextoSecundario: Color get() = actual.textoSecundario
val TextoDeshabilitado: Color get() = actual.textoDeshabilitado

// ---- Fondos y bordes ----
val FondoApp: Color get() = actual.fondo               // fondo de todas las pantallas
val Superficie: Color get() = actual.superficie        // cards
val BordeClaro: Color get() = actual.borde             // bordes de cards
val GrisClaro: Color get() = actual.gris               // pistas de barras, botón deshabilitado, estrellas vacías
val GrisPista: Color get() = GrisClaro                 // nombre anterior, se mantiene para no romper otras pantallas

// ---- Colores puntuales (de la cabecera anterior) ----
val AmarilloCabecera: Color get() = NaranjaClaro
val BordeCabecera = Color(0xFFF8D675)    // no existe en Figma: se mantiene hasta rediseñar esa cabecera
