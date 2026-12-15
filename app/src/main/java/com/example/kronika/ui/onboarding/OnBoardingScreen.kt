package com.example.kronika.ui.onboarding

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.R
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.NaranjaClaro
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.RojoClaro
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import com.example.kronika.ui.theme.Violeta
import com.example.kronika.ui.theme.VioletaClaro
import kotlinx.coroutines.launch

private class PaginaIntro(
    val icono: ImageVector?,          // ícono de Material (o null si se usa `recurso` / el grifo)
    val colorFondo: Color,
    val colorIcono: Color,
    val titulo: String,
    val texto: String,
    val recurso: Int? = null
)

private val PAGINAS = listOf(
    PaginaIntro(
        null, NaranjaClaro, Naranja,
        "Viajá por la historia",
        "Completá nodos con preguntas, lecturas y desafíos para recorrer cada época paso a paso."
    ),
    PaginaIntro(
        Icons.Default.Favorite, RojoClaro, Rojo,
        "Cuidá tus vidas",
        "Perdés una vida cada vez que fallás un reto y se recuperan solas con el tiempo. " +
                "Si llegás a cero, las lecturas siguen disponibles."
    ),
    PaginaIntro(
        null, NaranjaClaro, Naranja,
        "Mantené tu racha",
        "Completá al menos un nodo por día para sumar días seguidos. Si faltás un día, la racha vuelve a empezar.",
        recurso = R.drawable.ic_fire
    ),
    PaginaIntro(
        Icons.Default.Style, Color(0xFFD6ECFF), Azul,
        "Juntá cartas",
        "Ganás cartas coleccionables al completar nodos. Armá tu mazo y usalo para ayudarte contra los jefes."
    ),
    PaginaIntro(
        Icons.Default.EmojiEvents, VioletaClaro, Violeta,
        "Competí en ligas",
        "Sumá XP y subí de liga, de Bronce hasta Rubí. Mirá el Ranking para ver cómo te va frente a los demás."
    )
)

/** Introducción de primer ingreso: bienvenida, vidas, racha y cartas. Se puede saltear. */
@Composable
fun OnboardingScreen(onTerminar: () -> Unit) {
    val pager = rememberPagerState(pageCount = { PAGINAS.size })
    val scope = rememberCoroutineScope()
    val ultima = pager.currentPage == PAGINAS.lastIndex

    Column(Modifier.fillMaxSize().background(FondoApp).systemBarsPadding()) {
        // "Saltar" ocupa siempre su lugar para que no se mueva el contenido
        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.CenterEnd) {
            if (!ultima) {
                TextButton(onClick = onTerminar, modifier = Modifier.padding(end = 8.dp)) {
                    Text("Saltar", color = TextoSecundario, fontSize = 15.sp)
                }
            }
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { i ->
            Pagina(PAGINAS[i])
        }

        Row(
            Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(PAGINAS.size) { i ->
                val color = animateColorAsState(if (i == pager.currentPage) Naranja else GrisClaro, label = "punto")
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (i == pager.currentPage) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(color.value)
                )
            }
        }

        Button(
            onClick = {
                if (ultima) onTerminar()
                else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Naranja, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(54.dp)
        ) {
            Text(if (ultima) "¡Empezar!" else "Siguiente", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Pagina(p: PaginaIntro) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(180.dp).clip(CircleShape).background(p.colorFondo),
            contentAlignment = Alignment.Center
        ) {
            if (p.icono != null) {
                Icon(p.icono, contentDescription = null, tint = p.colorIcono, modifier = Modifier.size(96.dp))
            } else if (p.recurso != null) {
                Icon(painterResource(p.recurso), contentDescription = null, tint = p.colorIcono, modifier = Modifier.size(96.dp))
            } else {
                Image(painterResource(R.drawable.ic_splash_grifo), contentDescription = null, modifier = Modifier.size(120.dp))
            }
        }
        Spacer(Modifier.height(36.dp))
        Text(
            p.titulo,
            color = TextoOscuro, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(p.texto, color = TextoSecundario, fontSize = 16.sp, textAlign = TextAlign.Center, lineHeight = 22.sp)
    }
}