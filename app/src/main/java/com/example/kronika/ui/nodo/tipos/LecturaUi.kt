package com.example.kronika.ui.nodo.tipos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import com.example.kronika.ui.nodo.NodoUiState
import com.example.kronika.ui.nodo.componentes.BotonInferior
import com.example.kronika.ui.nodo.componentes.MarcoNodo
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoSecundario
import kotlinx.coroutines.flow.first


/**
 * Nodo de lectura: marco azul con el título, bloques de texto e imagen, y botón "Continuar".
 * El botón sigue gris hasta que el usuario llega al final del texto; si todo entra en pantalla,
 * se habilita enseguida. Una vez habilitado no vuelve a bloquearse (aunque suba a releer).
 */
@Composable
internal fun Lectura(
    estado: NodoUiState,
    onCerrar: () -> Unit,
    onTerminar: () -> Unit
) {
    val scroll = rememberScrollState()
    val tolerancia = with(LocalDensity.current) { 8.dp.roundToPx() }  // "estar abajo" admite unos píxeles de margen

    // Las imágenes cargan después de armar la pantalla y agrandan el contenido: hasta que terminen
    // (bien o con error) todavía no se sabe dónde está el final, así que no se evalúa.
    val bloques = estado.lectura.bloques
    val indicesDeImagen = bloques.withIndex()
        .filter { it.value.tipo == "imagen" && it.value.url.isNotBlank() }
        .map { it.index }
    val imagenesTerminadas = remember { mutableStateListOf<Int>() }
    val imagenesListas = indicesDeImagen.all { it in imagenesTerminadas }

    var llegoAlFinal by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(imagenesListas, llegoAlFinal) {
        if (llegoAlFinal || !imagenesListas) return@LaunchedEffect
        // Antes del primer armado `maxValue` es enorme, así que no cuenta como "final" por error
        snapshotFlow { scroll.maxValue - scroll.value <= tolerancia }.first { it }
        llegoAlFinal = true
    }

    MarcoNodo(
        estado = estado,
        titulo = estado.titulo,
        onCerrar = onCerrar,
        scroll = scroll,
        pie = { BotonInferior(texto = "Continuar", habilitado = llegoAlFinal, onClick = onTerminar) }
    ) {
        bloques.forEachIndexed { indice, bloque ->
            when (bloque.tipo) {
                "texto" -> Text(
                    text = bloque.texto,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 18.sp,
                        lineHeight = 26.sp,
                        color = TextoSecundario
                    )
                )

                "imagen" -> AsyncImage(
                    model = bloque.url,
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    onState = { carga ->
                        if (carga is AsyncImagePainter.State.Success || carga is AsyncImagePainter.State.Error) {
                            if (indice !in imagenesTerminadas) imagenesTerminadas.add(indice)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Superficie)
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
