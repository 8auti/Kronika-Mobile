package com.example.kronika.ui.configuracion

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.core.notifications.RecordatorioRacha
import com.example.kronika.ui.components.EncabezadoSeccion
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario

/**
 * Sección "Recordatorios" de Configuración: interruptor del aviso diario de racha y, si está prendido,
 * la hora a la que llega. Al prenderlo pide el permiso de notificaciones (Android 13 o más).
 */
@Composable
fun SeccionRecordatorio() {
    val contexto = LocalContext.current
    var activo by remember { mutableStateOf(RecordatorioRacha.activo(contexto)) }
    var hora by remember { mutableStateOf(RecordatorioRacha.hora(contexto)) }
    var sinPermiso by remember { mutableStateOf(false) }

    fun prender() {
        RecordatorioRacha.crearCanal(contexto)
        RecordatorioRacha.setActivo(contexto, true)
        activo = true
        sinPermiso = false
    }

    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) prender() else sinPermiso = true
    }

    fun cambiar(nuevo: Boolean) {
        if (!nuevo) {
            RecordatorioRacha.setActivo(contexto, false)
            activo = false
            sinPermiso = false
        } else if (RecordatorioRacha.tienePermiso(contexto)) {
            prender()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pedirPermiso.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EncabezadoSeccion("Recordatorios")
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Superficie),
            border = BorderStroke(1.dp, BordeClaro),
            elevation = CardDefaults.cardElevation(0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Switch) { cambiar(!activo) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(AzulClaro),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.NotificationsActive, null, tint = Azul, modifier = Modifier.size(26.dp)) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Recordatorio diario", color = TextoOscuro, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Un aviso por día para que no pierdas tu racha", color = TextoSecundario, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = activo,
                        onCheckedChange = null, // lo maneja el clic de la fila
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = Azul,
                            checkedThumbColor = Color.White,
                            uncheckedTrackColor = GrisClaro,
                            uncheckedThumbColor = Color.White,
                            uncheckedBorderColor = GrisClaro
                        )
                    )
                }

                if (activo) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(BordeClaro))
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("¿A qué hora?", color = TextoOscuro, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RecordatorioRacha.HORAS_DISPONIBLES.forEach { h ->
                                val elegida = h == hora
                                Text(
                                    text = "%02d:00".format(h),
                                    color = if (elegida) Color.White else TextoOscuro,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (elegida) Naranja else GrisClaro)
                                        .clickable(role = Role.RadioButton) {
                                            hora = h
                                            RecordatorioRacha.setHora(contexto, h)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                        Text(
                            "Solo te avisamos si ese día todavía no practicaste.",
                            color = TextoSecundario, fontSize = 12.sp
                        )
                    }
                }
            }
        }
        if (sinPermiso) {
            Text(
                "Sin el permiso de notificaciones no podemos avisarte. Activalo en los ajustes del sistema, en Notificaciones de Kronika.",
                color = Rojo, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}
