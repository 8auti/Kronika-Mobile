package com.example.kronika.ui.components.insignias

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.Group
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.graphics.vector.Path as TrazoVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.kronika.R

/**
 * Sello de 8 lóbulos (res/drawable/ic_sello.xml) con un halo del color `halo` alrededor del relleno.
 * Es la misma técnica que usa RachaScreen (el halo es un trazo debajo del relleno), pero con tamaño
 * configurable para poder reutilizarlo en las insignias de Progreso.
 *
 * El sello completo (relleno + halo) mide `tamanio`.
 */
@Composable
fun SelloConHalo(
    relleno: Color,
    halo: Color,
    tamanio: Dp,
    modifier: Modifier = Modifier,
    grosorHalo: Dp = 4.dp
) {
    val imagen = ImageVector.vectorResource(R.drawable.ic_sello)
    val trazo = remember(imagen) { imagen.root.filterIsInstance<VectorPath>().first() }
    val anchoVector = imagen.viewportWidth
    val altoVector = imagen.viewportHeight

    val escala = (tamanio - grosorHalo * 2).value / anchoVector   // dp por unidad del vector
    val viewport = tamanio.value / escala

    val painter = rememberVectorPainter(
        defaultWidth = tamanio,
        defaultHeight = tamanio,
        viewportWidth = viewport,
        viewportHeight = viewport
    ) { _, _ ->
        Group(
            translationX = (viewport - anchoVector) / 2f,
            translationY = (viewport - altoVector) / 2f
        ) {
            TrazoVector(
                pathData = trazo.pathData,
                stroke = SolidColor(halo),
                strokeLineWidth = 2 * grosorHalo.value / escala,
                strokeLineJoin = StrokeJoin.Round
            )
            TrazoVector(pathData = trazo.pathData, fill = SolidColor(relleno))
        }
    }
    Image(painter = painter, contentDescription = null, modifier = modifier.requiredSize(tamanio))
}
