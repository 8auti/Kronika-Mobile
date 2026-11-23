package com.example.kronika.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Respuesta a un reto, lista para mandar a la Cloud Function.
 * - reto: índice ORIGINAL del reto dentro de nodo.retos
 * - valor: trivia = opción elegida (Int) | ordenar = lista de textos en el orden elegido |
 *          emparejar = lista de {izquierda, derecha}
 * - fallos: equivocaciones durante el reto (solo emparejar: cada par mal armado)
 */
data class RespuestaReto(
    val reto: Int,
    val valor: Any,
    val fallos: Int = 0
)

/** Carta que el usuario acaba de ganar (al vencer a un jefe). */
data class CartaNueva(
    val id: String,
    val nombre: String,
    val titulo: String,
    val rareza: String,
    val descripcion: String,
    val imagenUrl: String
)

data class ResultadoNodo(
    val completado: Boolean,
    val estrellas: Int?,
    val xpGanado: Int,
    val vidas: Int?,
    val racha: Int?,
    val cartasNuevas: List<CartaNueva> = emptyList()
)

/** Estado real de las vidas, con la regeneración pasiva ya aplicada por el servidor. */
data class EstadoVidas(
    val vidas: Int?,            // null si son ilimitadas
    val ilimitadas: Boolean,
    val proximaVidaEn: Long?    // ms desde epoch; null si está al máximo o son ilimitadas
)

/** Avance del usuario en un curso: nodos completados y el último que completó. */
data class ResumenCurso(
    val completados: Int,
    val ultimoNodoId: String?,
    val ultimaActividad: Long? = null   // ms desde epoch de la última vez que completó un nodo del curso
)

data class NodoProgreso(
    val completado: Boolean,
    val estrellas: Int
)

class ProgresoRepository(
    private val functions: FirebaseFunctions =
        FirebaseFunctions.getInstance("southamerica-east1"),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun completarNodo(
        cursoId: String,
        nodoId: String,
        respuestas: List<RespuestaReto>,
        intentoId: String
    ): ResultadoNodo {
        val payload = hashMapOf(
            "cursoId" to cursoId,
            "nodoId" to nodoId,
            "intentoId" to intentoId,
            "respuestas" to respuestas.map { r ->
                hashMapOf<String, Any>(
                    "reto" to r.reto,
                    "valor" to r.valor,
                    "fallos" to r.fallos
                )
            }
        )
        val data = functions.getHttpsCallable("completarNodo")
            .call(payload).await().data as Map<*, *>

        return ResultadoNodo(
            completado = data["completado"] as? Boolean ?: false,
            estrellas = (data["estrellas"] as? Number)?.toInt(),
            xpGanado = (data["xpGanado"] as? Number)?.toInt() ?: 0,
            vidas = (data["vidas"] as? Number)?.toInt(),
            racha = (data["racha"] as? Number)?.toInt(),
            cartasNuevas = (data["coleccionablesNuevos"] as? List<*>).orEmpty().mapNotNull { crudo ->
                val carta = crudo as? Map<*, *> ?: return@mapNotNull null
                CartaNueva(
                    id = carta["id"] as? String ?: return@mapNotNull null,
                    nombre = carta["nombre"] as? String ?: "",
                    titulo = carta["titulo"] as? String ?: "",
                    rareza = carta["rareza"] as? String ?: "",
                    descripcion = carta["descripcion"] as? String ?: "",
                    imagenUrl = carta["imagen_url"] as? String ?: ""
                )
            }
        )
    }

    /** Pone al día las vidas guardadas (regeneración pasiva) y devuelve el estado real. */
    suspend fun sincronizarVidas(): EstadoVidas {
        val data = functions.getHttpsCallable("sincronizarVidas")
            .call().await().data as Map<*, *>
        return EstadoVidas(
            vidas = (data["vidas"] as? Number)?.toInt(),
            ilimitadas = data["ilimitadas"] as? Boolean ?: false,
            proximaVidaEn = (data["proximaVidaEn"] as? Number)?.toLong()
        )
    }

    /** Descuenta una vida en el servidor en el momento del error (salir del nodo no la devuelve). */
    suspend fun registrarFallo(intentoId: String) {
        functions.getHttpsCallable("registrarFallo")
            .call(hashMapOf("intentoId" to intentoId)).await()
    }

    /** Progreso del usuario en un curso: nodoId -> NodoProgreso. Vacío si todavía no hay nada. */
    fun observarProgreso(cursoId: String): Flow<Map<String, NodoProgreso>> = callbackFlow {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            trySend(emptyMap())
            close()
            return@callbackFlow
        }

        val registro = db.collection("users").document(uid)
            .collection("progreso").document(cursoId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val crudo = snap?.get("nodos") as? Map<*, *> ?: emptyMap<Any, Any>()
                val mapa = crudo.mapNotNull { (clave, valor) ->
                    val id = clave as? String ?: return@mapNotNull null
                    val datos = valor as? Map<*, *> ?: return@mapNotNull null
                    id to NodoProgreso(
                        completado = datos["completado"] as? Boolean ?: false,
                        estrellas = (datos["estrellas"] as? Number)?.toInt() ?: 0
                    )
                }.toMap()
                trySend(mapa)
            }
        awaitClose { registro.remove() }
    }

    /**
     * Resumen del usuario en cada curso, en tiempo real: cursoId -> (nodos completados, último nodo
     * completado). Vacío si no hay sesión o todavía no jugó nada.
     */
    fun observarResumenPorCurso(): Flow<Map<String, ResumenCurso>> = callbackFlow {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            trySend(emptyMap())
            close()
            return@callbackFlow
        }

        val registro = db.collection("users").document(uid)
            .collection("progreso")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val mapa = snap?.documents.orEmpty().associate { doc ->
                    val nodos = doc.get("nodos") as? Map<*, *> ?: emptyMap<Any, Any>()
                    doc.id to ResumenCurso(
                        completados = nodos.values.count { (it as? Map<*, *>)?.get("completado") == true },
                        ultimoNodoId = doc.getString("ultimo_nodo_id"),
                        ultimaActividad = doc.getTimestamp("ultima_actividad")?.toDate()?.time
                    )
                }
                trySend(mapa)
            }
        awaitClose { registro.remove() }
    }

    /**
     * Cantidad de nodos que tiene cada curso (cursoId -> total), contados directamente en
     * Firestore sin descargar los nodos. Solo es el respaldo para cursos que todavía no tienen
     * `nodos_total`. Si un curso falla (por ejemplo sin conexión), queda afuera.
     */
    suspend fun contarNodos(cursoIds: List<String>): Map<String, Int> = coroutineScope {
        cursoIds.map { id ->
            async {
                try {
                    val total = db.collection("cursos").document(id).collection("nodos")
                        .count().get(AggregateSource.SERVER).await().count
                    id to total.toInt()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
            }
        }.awaitAll().filterNotNull().toMap()
    }
}