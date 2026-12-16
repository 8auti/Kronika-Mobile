package com.example.kronika.core.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.kronika.R
import com.google.firebase.auth.FirebaseAuth
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import androidx.core.content.edit

/**
 * Recordatorio diario para no perder la racha.
 *
 * Cómo funciona: se programa un trabajo de WorkManager para la hora elegida. Cuando corre, avisa solo si
 * el usuario todavía no practicó hoy, y al terminar programa el de mañana. Todo queda guardado en el
 * teléfono (SharedPreferences), sin tocar Firestore.
 *
 * Qué hay que llamar desde el resto de la app:
 *  - [registrarPractica] cuando el usuario termina un nodo (así no se le avisa si ya practicó hoy);
 *  - [guardarRacha] cuando se carga el perfil (para poner los días en el mensaje).
 */
object RecordatorioRacha {

    const val CANAL_ID = "recordatorio_racha"
    private const val NOMBRE_TRABAJO = "recordatorio_racha_diario"
    private const val PREFS = "kronika_recordatorio_racha"
    private const val K_ACTIVO = "activo"
    private const val K_HORA = "hora"
    private const val K_ULTIMA_PRACTICA = "ultima_practica_dia"
    private const val K_RACHA = "racha"
    private const val ID_NOTIFICACION = 4101

    /** Horas entre las que puede elegir el usuario. */
    val HORAS_DISPONIBLES = listOf(8, 13, 18, 20, 21)
    const val HORA_POR_DEFECTO = 20

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun activo(c: Context): Boolean = prefs(c).getBoolean(K_ACTIVO, false)
    fun hora(c: Context): Int = prefs(c).getInt(K_HORA, HORA_POR_DEFECTO)

    /** Prende o apaga el recordatorio y programa o cancela el trabajo. */
    fun setActivo(c: Context, activo: Boolean) {
        prefs(c).edit { putBoolean(K_ACTIVO, activo) }
        if (activo) programar(c) else cancelar(c)
    }

    fun setHora(c: Context, hora: Int) {
        prefs(c).edit { putInt(K_HORA, hora) }
        if (activo(c)) programar(c)
    }

    /** Se llama al terminar un nodo: hoy ya practicó. */
    fun registrarPractica(c: Context) {
        prefs(c).edit { putLong(K_ULTIMA_PRACTICA, diaLocal()) }
    }

    /** Se llama al cargar el perfil: guarda los días de racha para el texto del aviso. */
    fun guardarRacha(c: Context, dias: Int) {
        prefs(c).edit { putInt(K_RACHA, dias) }
    }

    internal fun yaPracticoHoy(c: Context): Boolean = prefs(c).getLong(K_ULTIMA_PRACTICA, -1L) == diaLocal()
    internal fun racha(c: Context): Int = prefs(c).getInt(K_RACHA, 0)

    /** Número de día según la hora local (para comparar "hoy" sin lío de zonas horarias). */
    private fun diaLocal(): Long {
        val ahora = System.currentTimeMillis()
        return (ahora + TimeZone.getDefault().getOffset(ahora)) / TimeUnit.DAYS.toMillis(1)
    }

    /** Programa el próximo aviso: hoy a la hora elegida si todavía no pasó, o mañana. */
    fun programar(c: Context) {
        val ahora = Calendar.getInstance()
        val proximo = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hora(c))
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= ahora.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        val espera = proximo.timeInMillis - ahora.timeInMillis
        val pedido = OneTimeWorkRequestBuilder<RecordatorioRachaWorker>()
            .setInitialDelay(espera, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(c).enqueueUniqueWork(NOMBRE_TRABAJO, ExistingWorkPolicy.REPLACE, pedido)
    }

    fun cancelar(c: Context) {
        WorkManager.getInstance(c).cancelUniqueWork(NOMBRE_TRABAJO)
    }

    fun crearCanal(c: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val canal = NotificationChannel(CANAL_ID, "Recordatorio diario", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Un aviso por día para no perder tu racha"
        }
        c.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    fun tienePermiso(c: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // se comprueba con tienePermiso() antes de llamar
    internal fun mostrar(c: Context) {
        crearCanal(c)
        val dias = racha(c)
        val texto = if (dias > 0) {
            "Llevás $dias ${if (dias == 1) "día" else "días"} seguidos. Hacé una lección hoy para mantener tu racha."
        } else {
            "Hoy es un buen día para aprender algo nuevo en Kronika."
        }
        // Al tocar el aviso se abre la app
        val abrir = c.packageManager.getLaunchIntentForPackage(c.packageName)
        val pendiente = abrir?.let {
            PendingIntent.getActivity(c, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        val notificacion = NotificationCompat.Builder(c, CANAL_ID)
            .setSmallIcon(R.drawable.ic_fire)
            .setContentTitle("No pierdas tu racha")
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(pendiente)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(c).notify(ID_NOTIFICACION, notificacion)
    }
}

/** Corre a la hora elegida: avisa si corresponde y deja programado el de mañana. */
class RecordatorioRachaWorker(contexto: Context, parametros: WorkerParameters) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result {
        val c = applicationContext
        if (!RecordatorioRacha.activo(c)) return Result.success()

        val corresponde = FirebaseAuth.getInstance().currentUser != null &&   // con la sesión iniciada
                !RecordatorioRacha.yaPracticoHoy(c) &&                        // y que todavía no practicó hoy
                RecordatorioRacha.tienePermiso(c) &&
                NotificationManagerCompat.from(c).areNotificationsEnabled()
        if (corresponde) RecordatorioRacha.mostrar(c)

        RecordatorioRacha.programar(c) // el de mañana
        return Result.success()
    }
}
