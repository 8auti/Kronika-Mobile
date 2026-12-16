package com.example.kronika.ui.ranking.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.data.repository.FilaRanking
import com.example.kronika.ui.components.insignias.InsigniaLiga
import com.example.kronika.ui.components.insignias.LigaUi
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario

/** Tamaño de la insignia de la liga en la cabecera (chica, para que no le saque lugar al podio). */
private val ANCHO_INSIGNIA = 72.dp

/** Versión reducida de la cabecera: insignia chica + título + tiempo restante. */
@Composable
internal fun CabeceraCompacta(liga: LigaUi, terminaEn: Long) {
    Column(Modifier.fillMaxWidth().background(FondoApp)) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InsigniaLiga(liga, ancho = 60.dp)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Liga ${liga.nombre}",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextoOscuro
                        )
                    )
                    Text(
                        text = textoFinCompacto(terminaEn),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoSecundario
                        )
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(BordeClaro))
    }
}

/** Insignia + título + cuenta regresiva en una fila, subtítulo, aviso de puntos y podio. */
@Composable
internal fun CabeceraRanking(
    liga: LigaUi,
    terminaEn: Long,
    aviso: AvisoProgreso?,
    podio: List<FilaRanking>?,
    animarPodio: Boolean,
    onPerfil: (FilaRanking) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 16.dp, bottom = if (podio != null) 0.dp else 24.dp)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InsigniaLiga(liga, ancho = ANCHO_INSIGNIA, conBrillo = true)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Liga ${liga.nombre}",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextoOscuro
                        )
                    )
                    Text(
                        text = textoFin(terminaEn),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoSecundario
                        )
                    )
                }
            }
            if (aviso != null) {
                Spacer(Modifier.height(16.dp))
                AvisoProgresoPill(aviso)
            }
            if (podio != null) {
                Spacer(Modifier.height(24.dp))
                Podio(primero = podio[0], segundo = podio[1], tercero = podio[2], animar = animarPodio, onPerfil = onPerfil)
            }
        }

        // Línea que separa la cabecera de la lista (con podio, la separa la hoja redondeada)
        if (podio == null) Box(Modifier.fillMaxWidth().height(1.dp).background(BordeClaro))
    }
}

/** "termina en 5 días", "termina en 3 horas"... según cuánto falte para el cierre de la semana. */
private fun textoFin(terminaEn: Long): String {
    val falta = terminaEn - System.currentTimeMillis()
    val hora = 3_600_000L
    val dia = 24 * hora
    return when {
        falta <= 0 -> "la semana está por cerrar"
        falta < hora -> "termina en menos de 1 hora"
        falta < dia -> {
            val h = falta / hora
            "termina en $h ${if (h == 1L) "hora" else "horas"}"
        }
        else -> {
            val d = (falta + dia - 1) / dia // se redondea hacia arriba
            "termina en $d ${if (d == 1L) "día" else "días"}"
        }
    }
}

/** "72h 21m": lo que falta para el cierre de la semana, en horas y minutos (para la barra compacta). */
private fun textoFinCompacto(terminaEn: Long): String {
    val falta = (terminaEn - System.currentTimeMillis()).coerceAtLeast(0L)
    val horas = falta / 3_600_000L
    val minutos = (falta % 3_600_000L) / 60_000L
    return if (horas > 0) "${horas}h ${minutos}m" else "${minutos}m"
}