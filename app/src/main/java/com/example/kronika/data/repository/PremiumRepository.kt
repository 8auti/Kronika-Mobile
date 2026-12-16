package com.example.kronika.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

enum class PlanPremium(val id: String) {
    MENSUAL("mensual"), ANUAL("anual");

    companion object {
        fun desde(id: String?): PlanPremium? = values().firstOrNull { it.id == id }
    }
}

/** Cómo está la suscripción del usuario, leída de users/{uid}. */
data class EstadoPremium(
    val activo: Boolean = false,
    val plan: PlanPremium? = null,
    /** ms desde epoch en que termina (o se renueva) el período actual. */
    val hastaMs: Long? = null,
    val renueva: Boolean = true,
    /** Los alumnos de una institución ya tienen todo incluido: no compran Premium. */
    val incluidoPorInstitucion: Boolean = false
)

/**
 * Suscripción Premium. Por ahora funciona en MODO DEMOSTRACIÓN: las Cloud Functions `activarPremiumDemo`
 * y `cancelarPremiumDemo` cambian el plan sin cobrar (solo si config/premium.demo == true).
 *
 * Para cobrar de verdad con Google Play Billing, solo cambia `suscribirse` y `cancelarRenovacion`:
 * la compra se hace con BillingClient y el servidor valida el token de compra (Google Play Developer API)
 * antes de escribir plan/premium_hasta. Lo que lee la app (`observar`) no cambia.
 */
class PremiumRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance("southamerica-east1")
) {
    /** El estado de la suscripción en tiempo real. */
    fun observar(): Flow<EstadoPremium> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(EstadoPremium())
            close()
            return@callbackFlow
        }
        val registro = db.collection("users").document(uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val hasta = (snap?.get("premium_hasta") as? Timestamp)?.toDate()?.time
                trySend(
                    EstadoPremium(
                        activo = snap?.getString("plan") == "premium",
                        plan = PlanPremium.desde(snap?.getString("premium_plan")),
                        hastaMs = hasta,
                        renueva = snap?.getBoolean("premium_renueva") ?: true,
                        incluidoPorInstitucion = snap?.getString("rol") == "alumno"
                    )
                )
            }
        awaitClose { registro.remove() }
    }

    suspend fun suscribirse(plan: PlanPremium) {
        functions.getHttpsCallable("activarPremiumDemo")
            .call(hashMapOf("plan" to plan.id)).await()
    }

    /** Deja de renovar: conserva Premium hasta que termina el período ya pagado. */
    suspend fun cancelarRenovacion() {
        functions.getHttpsCallable("cancelarPremiumDemo").call().await()
    }
}
