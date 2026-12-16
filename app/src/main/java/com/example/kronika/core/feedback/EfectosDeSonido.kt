package com.example.kronika.core.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.kronika.R
import java.util.concurrent.ConcurrentHashMap

/**
 * Los efectos de sonido del nodo. Cada uno corresponde a un archivo en res/raw. SIN_VIDAS suena al quedarse sin vidas
 * jugando. REVELA_* suenan al aparecer una carta del sobre, según su rareza.
 */
enum class Sonido { ACIERTO, ERROR, NODO_COMPLETADO, SIN_VIDAS, CARTA_DESBLOQUEADA, ESTRELLA,
    CARTA_DESCARTE, CARTA_OTRA_CHANCE, CARTA_CINCUENTA, CARTA_VISION,
    REVELA_COMUN, REVELA_RARA, REVELA_EPICA, REVELA_LEGENDARIA }

/**
 * Reproduce efectos cortos con SoundPool: arranca sin demora y deja sonar varios a la vez.
 * Suena por el volumen de multimedia (si está en cero, no se oye) y no pide el foco de audio,
 * así que no corta la música que el usuario esté escuchando.
 *
 * Los archivos se cargan al crear la clase; si se pide un sonido antes de que termine de
 * cargar (pasa en los primeros instantes), simplemente no suena.
 *
 * Además tiene un sonido en loop, el "suspenso" del sobre cerrado: [iniciarSuspenso], [acelerarSuspenso]
 * y [detenerSuspenso]. Si se pide antes de que termine de cargar, arranca solo apenas esté listo.
 */
class EfectosDeSonido(context: Context) {

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val ids = mutableMapOf<Sonido, Int>()
    private val cargados: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    // Estos van ANTES del init: si no, sus valores iniciales pisarían lo que asigna el init.
    // @Volatile porque el aviso de "ya cargó" llega desde otro hilo.
    @Volatile private var idSuspenso = 0
    @Volatile private var streamSuspenso = 0
    @Volatile private var suspensoPendiente = false

    init {
        pool.setOnLoadCompleteListener { _, sampleId, estado ->
            if (estado == 0) {
                cargados.add(sampleId)
                if (sampleId == idSuspenso && suspensoPendiente) iniciarSuspenso()
            }
        }
        ids[Sonido.ACIERTO] = pool.load(context, R.raw.sonido_acierto, 1)
        ids[Sonido.ERROR] = pool.load(context, R.raw.sonido_error, 1)
        ids[Sonido.NODO_COMPLETADO] = pool.load(context, R.raw.sonido_nodo_completado, 1)
        ids[Sonido.SIN_VIDAS] = pool.load(context, R.raw.sonido_sin_vidas, 1)
        ids[Sonido.CARTA_DESBLOQUEADA] = pool.load(context, R.raw.sonido_carta, 1)
        ids[Sonido.ESTRELLA] = pool.load(context, R.raw.sonido_estrella, 1)
        ids[Sonido.CARTA_DESCARTE] = pool.load(context, R.raw.sonido_carta_descarte, 1)
        ids[Sonido.CARTA_OTRA_CHANCE] = pool.load(context, R.raw.sonido_carta_otra_chance, 1)
        ids[Sonido.CARTA_CINCUENTA] = pool.load(context, R.raw.sonido_carta_cincuenta, 1)
        ids[Sonido.CARTA_VISION] = pool.load(context, R.raw.sonido_carta_vision, 1)
        ids[Sonido.REVELA_COMUN] = pool.load(context, R.raw.sonido_revela_comun, 1)
        ids[Sonido.REVELA_RARA] = pool.load(context, R.raw.sonido_revela_rara, 1)
        ids[Sonido.REVELA_EPICA] = pool.load(context, R.raw.sonido_revela_epica, 1)
        ids[Sonido.REVELA_LEGENDARIA] = pool.load(context, R.raw.sonido_revela_legendaria, 1)
        idSuspenso = pool.load(context, R.raw.sonido_suspenso, 1)
    }

    /** `velocidad` cambia el tono (1 = normal, 1.5 = una quinta más agudo). Va de 0,5 a 2. */
    fun reproducir(sonido: Sonido, velocidad: Float = 1f) {
        val id = ids[sonido] ?: return
        if (id !in cargados) return
        pool.play(id, 1f, 1f, 1, 0, velocidad.coerceIn(0.5f, 2f))
    }

    /** Arranca el loop de suspenso (sobre cerrado). Si ya está sonando no hace nada. */
    fun iniciarSuspenso() {
        if (streamSuspenso != 0) return
        if (idSuspenso in cargados) {
            suspensoPendiente = false
            streamSuspenso = pool.play(idSuspenso, VOLUMEN_SUSPENSO, VOLUMEN_SUSPENSO, 1, -1, 1f)
        } else {
            suspensoPendiente = true   // todavía no cargó: arranca cuando termine de cargar
        }
    }

    /** El suspenso se acelera un poco mientras se rasga el sobre (`avance` de 0 a 1). No hace nada si no está sonando. */
    fun acelerarSuspenso(avance: Float) {
        val s = streamSuspenso
        if (s != 0) pool.setRate(s, 1f + 0.3f * avance.coerceIn(0f, 1f))
    }

    /** Corta el loop de suspenso (y cancela un arranque pendiente). */
    fun detenerSuspenso() {
        suspensoPendiente = false
        val s = streamSuspenso
        if (s != 0) {
            pool.stop(s)
            streamSuspenso = 0
        }
    }

    /** Libera la memoria del reproductor. Después de esto no se puede volver a usar. */
    fun liberar() {
        detenerSuspenso()
        pool.release()
    }

    private companion object {
        const val VOLUMEN_SUSPENSO = 0.45f
    }
}

/** Crea los efectos mientras la pantalla está en uso y los libera cuando sale. */
@Composable
fun rememberEfectosDeSonido(): EfectosDeSonido {
    val contexto = LocalContext.current.applicationContext
    val efectos = remember { EfectosDeSonido(contexto) }
    DisposableEffect(efectos) { onDispose { efectos.liberar() } }
    return efectos
}