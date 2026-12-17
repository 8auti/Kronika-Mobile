package com.example.kronika.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Documento users/{uid}. El ID del documento es el uid de Firebase Auth.
 * Los campos de estadísticas (xp, puntos, insignias, racha, cursos) los escribe el
 * panel admin / Cloud Functions, no la app: al registrarse empiezan en 0 por defecto.
 */
@IgnoreExtraProperties
data class Usuario(
    @DocumentId val id: String = "",
    val nombre: String = "",
    val email: String = "",
    val rol: String = "usuario",     // "usuario" | "alumno" | "profesor" | "editor" | "admin"
    val institucionId: String? = null,
    val estado: String = "activo",   // "activo" | "suspendido"
    val plan: String = "gratis",     // "gratis" | "premium"
    val vidas: Int = 5,

    @get:PropertyName("foto_url") @set:PropertyName("foto_url")
    var fotoUrl: String = "",
    val xp: Int = 0,
    val puntos: Int = 0,
    val insignias: Int = 0,
    @get:PropertyName("racha_dias") @set:PropertyName("racha_dias")
    var rachaDias: Int = 0,
    // Día de la última actividad: la function recién reinicia la racha en la próxima actividad,
    // así que `rachaDias` solo no alcanza para saber si la racha sigue viva.
    @get:PropertyName("fecha_ultima_actividad") @set:PropertyName("fecha_ultima_actividad")
    var fechaUltimaActividad: Timestamp? = null,
    @get:PropertyName("cursos_completados") @set:PropertyName("cursos_completados")
    var cursosCompletados: Int = 0,
    // Mayor racha que alcanzó alguna vez (para las insignias de Progreso). La debe escribir la Cloud Function.
    @get:PropertyName("racha_maxima") @set:PropertyName("racha_maxima")
    var rachaMaxima: Int = 0,
    // Liga más alta a la que llegó: "bronce" | "plata" | "oro" | "platino" | "diamante" | "rubi". "" = ninguna.
    @get:PropertyName("liga_maxima") @set:PropertyName("liga_maxima")
    var ligaMaxima: String = ""
) {
    /**
     * Racha que hay que mostrar: la guardada si la última actividad fue hoy o ayer, 0 si pasó más
     * tiempo (la racha ya se cortó aunque el número guardado todavía no se haya reiniciado).
     * Los días se cuentan en la misma zona horaria que usa la function.
     */
    @get:Exclude
    val rachaActual: Int
        get() = rachaEn(Date())

    /** True si la última actividad fue hoy: el nodo diario de la racha ya está completado. */
    @get:Exclude
    val activoHoy: Boolean
        get() = activoEn(Date())

    /** Igual que [rachaActual] pero "a la hora" `ahora`, para recalcular cuando cambia el día. */
    fun rachaEn(ahora: Date): Int {
        val ultima = fechaUltimaActividad?.toDate() ?: return rachaDias
        val hoy = diaArgentino(ahora)
        val ayer = diaArgentino(Date(ahora.time - 24L * 3600 * 1000))
        val dia = diaArgentino(ultima)
        return if (dia == hoy || dia == ayer) rachaDias else 0
    }

    /** Igual que [activoHoy] pero "a la hora" `ahora`. */
    fun activoEn(ahora: Date): Boolean {
        val ultima = fechaUltimaActividad?.toDate() ?: return false
        return diaArgentino(ultima) == diaArgentino(ahora)
    }
}

private const val ZONA_RACHA = "America/Argentina/Buenos_Aires"

/** Milisegundos hasta que empiece el próximo día (medianoche en la zona de la racha). */
fun msHastaProximoDia(ahora: Date = Date()): Long {
    val medianoche = Calendar.getInstance(TimeZone.getTimeZone(ZONA_RACHA)).apply {
        time = ahora
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return (medianoche.timeInMillis - ahora.time).coerceAtLeast(1_000L)
}

private fun diaArgentino(fecha: Date): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone(ZONA_RACHA)
    }.format(fecha)