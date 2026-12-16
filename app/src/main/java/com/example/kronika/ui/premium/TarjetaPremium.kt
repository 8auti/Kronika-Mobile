package com.example.kronika.ui.premium

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.NaranjaClaro
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoDeshabilitado
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario

private const val PREFS = "kronika_premium_promo"
private const val CLAVE_OCULTA_HASTA = "oculta_hasta"
private const val DIAS_OCULTA = 3L

/**
 * Tarjeta para invitar a Premium desde el Home. No se muestra si el usuario ya es Premium, si su aula lo incluye,
 * mientras se carga el estado, ni durante [DIAS_OCULTA] días después de que la cierra.
 */
@Composable
fun TarjetaPremium(modifier: Modifier = Modifier, vm: PremiumViewModel = viewModel()) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val abrirPremium = LocalAbrirPremium.current
    val prefs = remember { contexto.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var oculta by remember {
        mutableStateOf(System.currentTimeMillis() < prefs.getLong(CLAVE_OCULTA_HASTA, 0L))
    }

    val e = estado ?: return
    if (oculta || e.activo || e.incluidoPorInstitucion) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Superficie,
        border = BorderStroke(1.5.dp, BordeClaro),
        onClick = { abrirPremium?.invoke() }
    ) {
        Row(
            Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(NaranjaClaro),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.WorkspacePremium, null, tint = Naranja, modifier = Modifier.size(26.dp)) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Pasate a Premium", color = TextoOscuro, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Vidas infinitas y cursos de acceso anticipado",
                    color = TextoSecundario, fontSize = 13.sp
                )
            }
            IconButton(onClick = {
                prefs.edit().putLong(CLAVE_OCULTA_HASTA, System.currentTimeMillis() + DIAS_OCULTA * 24L * 60 * 60 * 1000).apply()
                oculta = true
            }) {
                Icon(Icons.Default.Close, contentDescription = "Ocultar", tint = TextoDeshabilitado, modifier = Modifier.size(20.dp))
            }
        }
    }
}
