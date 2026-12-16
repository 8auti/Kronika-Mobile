package com.example.kronika.ui.components

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.kronika.core.notifications.RecordatorioRacha

/**
 * Lo que necesita la campanita de las cabeceras: si el recordatorio diario está prendido y cómo alternarlo.
 * Es el mismo ajuste que el de Configuración (comparten [RecordatorioRacha]).
 */
class ControlRecordatorio(val activo: Boolean, val alternar: () -> Unit)

/**
 * Crea el control de la campanita. Al prenderlo pide el permiso de notificaciones si hace falta (Android 13+)
 * y muestra un aviso breve con lo que pasó.
 */
@Composable
fun rememberControlRecordatorio(): ControlRecordatorio {
    val contexto = LocalContext.current
    var activo by remember { mutableStateOf(RecordatorioRacha.activo(contexto)) }

    fun avisar(texto: String) = Toast.makeText(contexto, texto, Toast.LENGTH_SHORT).show()

    fun prender() {
        RecordatorioRacha.crearCanal(contexto)
        RecordatorioRacha.setActivo(contexto, true)
        activo = true
        avisar("Recordatorio diario activado a las %02d:00".format(RecordatorioRacha.hora(contexto)))
    }

    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) prender()
        else avisar("Sin el permiso de notificaciones no podemos avisarte")
    }

    return ControlRecordatorio(
        activo = activo,
        alternar = {
            when {
                activo -> {
                    RecordatorioRacha.setActivo(contexto, false)
                    activo = false
                    avisar("Recordatorio diario desactivado")
                }
                RecordatorioRacha.tienePermiso(contexto) -> prender()
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                    pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    )
}
