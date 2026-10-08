package com.example.kronika.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Asignación de la paleta a los "roles" de Material 3.
// Los componentes (Button, Card, TopAppBar...) toman estos colores solos.
private val EsquemaClaro = lightColorScheme(
    primary = Naranja,
    onPrimary = Color.White,
    primaryContainer = NaranjaClaro,
    onPrimaryContainer = TextoOscuro,

    secondary = Verde,
    onSecondary = Color.White,
    secondaryContainer = VerdeClaro,
    onSecondaryContainer = TextoOscuro,

    background = FondoApp,
    onBackground = TextoOscuro,
    surface = Superficie,
    onSurface = TextoOscuro,
    surfaceVariant = GrisPista,
    onSurfaceVariant = TextoSecundario,
    outline = BordeClaro,

    error = Rojo,
    onError = Color.White,
    errorContainer = RojoClaro,
    onErrorContainer = Rojo
)

private val KronikaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

/**
 * Tema de la app. Por ahora solo modo claro: varias pantallas usan blanco fijo
 * en las cards, así que no seguimos el modo oscuro del sistema.
 */
@Composable
fun KronikaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaClaro,
        typography = KronikaTypography,
        shapes = KronikaShapes,
        content = content
    )
}