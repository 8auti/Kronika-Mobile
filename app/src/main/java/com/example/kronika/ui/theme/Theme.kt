package com.example.kronika.ui.theme

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

// Asignación de la paleta a los "roles" de Material 3.
// Los componentes (Button, Card, NavigationBar, AlertDialog...) toman estos colores solos.
//
// IMPORTANTE: se definen TAMBIÉN los roles surfaceContainer*, surfaceDim/Bright y surfaceTint.
// Si no, Material usa sus valores por defecto (los tonos lila/rosados) en la barra de
// navegación, los diálogos, los menús y los campos de texto.

// Los esquemas usan los valores FIJOS de cada paleta (no las propiedades dinámicas de Color.kt):
// se crean una sola vez y cada uno tiene que quedarse con los colores de su modo.
private val EsquemaClaro = lightColorScheme(
    primary = Naranja,
    onPrimary = Color.White,
    primaryContainer = PaletaClara.naranjaClaro,
    onPrimaryContainer = PaletaClara.texto,

    secondary = Azul,
    onSecondary = Color.White,
    secondaryContainer = PaletaClara.azulClaro,
    onSecondaryContainer = PaletaClara.texto,

    tertiary = Violeta,
    onTertiary = Color.White,
    tertiaryContainer = PaletaClara.violetaClaro,
    onTertiaryContainer = PaletaClara.texto,

    background = PaletaClara.fondo,
    onBackground = PaletaClara.texto,

    surface = PaletaClara.superficie,
    onSurface = PaletaClara.texto,
    surfaceVariant = PaletaClara.gris,
    onSurfaceVariant = PaletaClara.textoSecundario,
    surfaceTint = Color.Transparent,          // sin velo de color al elevar una card

    surfaceDim = PaletaClara.gris,
    surfaceBright = PaletaClara.superficie,
    surfaceContainerLowest = PaletaClara.superficie,
    surfaceContainerLow = PaletaClara.fondo,
    surfaceContainer = PaletaClara.superficie,       // barra de navegación
    surfaceContainerHigh = PaletaClara.superficie,   // diálogos y menús
    surfaceContainerHighest = PaletaClara.gris,      // campos de texto rellenos

    outline = PaletaClara.borde,
    outlineVariant = PaletaClara.borde,

    inverseSurface = PaletaClara.texto,
    inverseOnSurface = PaletaClara.fondo,
    inversePrimary = PaletaClara.naranjaClaro,
    scrim = Color.Black,

    error = PaletaClara.rojo,
    onError = Color.White,
    errorContainer = PaletaClara.rojoClaro,
    onErrorContainer = PaletaClara.rojo
)

private val EsquemaOscuro = darkColorScheme(
    primary = Naranja,
    onPrimary = Color.White,
    primaryContainer = PaletaOscura.naranjaClaro,
    onPrimaryContainer = PaletaOscura.texto,

    secondary = Azul,
    onSecondary = Color.White,
    secondaryContainer = PaletaOscura.azulClaro,
    onSecondaryContainer = PaletaOscura.texto,

    tertiary = Violeta,
    onTertiary = Color.White,
    tertiaryContainer = PaletaOscura.violetaClaro,
    onTertiaryContainer = PaletaOscura.texto,

    background = PaletaOscura.fondo,
    onBackground = PaletaOscura.texto,

    surface = PaletaOscura.superficie,
    onSurface = PaletaOscura.texto,
    surfaceVariant = PaletaOscura.borde,
    onSurfaceVariant = PaletaOscura.textoSecundario,
    surfaceTint = Color.Transparent,

    surfaceDim = PaletaOscura.fondo,
    surfaceBright = PaletaOscura.borde,
    surfaceContainerLowest = PaletaOscura.fondo,
    surfaceContainerLow = PaletaOscura.fondo,
    surfaceContainer = PaletaOscura.superficie,
    surfaceContainerHigh = PaletaOscura.superficie,
    surfaceContainerHighest = PaletaOscura.borde,

    outline = PaletaOscura.borde,
    outlineVariant = PaletaOscura.borde,

    inverseSurface = PaletaOscura.texto,
    inverseOnSurface = PaletaOscura.fondo,
    inversePrimary = Naranja,
    scrim = Color.Black,

    error = PaletaOscura.rojo,
    onError = Color.White,
    errorContainer = PaletaOscura.rojoClaro,
    onErrorContainer = PaletaOscura.rojo
)

private val KronikaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

/**
 * Tema de la app. Pinta el fondo de toda la ventana con el color de la app (FondoApp),
 * así ninguna pantalla muestra el fondo por defecto de Material.
 *
 * `modoOscuro` lo decide MainActivity según la preferencia del usuario (Sistema / Claro / Oscuro).
 * Además de elegir el esquema de Material, avisa a la paleta propia (PaletaApp) para que
 * FondoApp, TextoOscuro, etc. devuelvan los colores del modo activo, y ajusta los íconos de la
 * barra de estado y el fondo de la ventana.
 */
@Composable
fun KronikaTheme(
    modoOscuro: Boolean = false,
    content: @Composable () -> Unit
) {
    // Se escribe acá, antes de componer el contenido, para que los hijos ya lean el modo correcto
    // en la primera pasada (con SideEffect se vería un cuadro con la paleta anterior).
    PaletaApp.oscuro = modoOscuro

    val esquema = if (modoOscuro) EsquemaOscuro else EsquemaClaro

    val vista = LocalView.current
    if (!vista.isInEditMode) {
        SideEffect {
            val ventana = (vista.context as? Activity)?.window ?: return@SideEffect
            // Íconos de la barra de estado oscuros sobre fondo claro y claros sobre fondo oscuro
            WindowCompat.getInsetsController(ventana, vista).isAppearanceLightStatusBars = !modoOscuro
            // Evita un destello blanco detrás de las pantallas al animar o hacer overscroll
            ventana.setBackgroundDrawable(ColorDrawable(esquema.background.toArgb()))
        }
    }

    MaterialTheme(
        colorScheme = esquema,
        typography = KronikaTypography,
        shapes = KronikaShapes
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            content = content
        )
    }
}
