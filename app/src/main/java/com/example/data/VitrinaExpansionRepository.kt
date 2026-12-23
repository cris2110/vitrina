package com.example.data

import com.example.config.PlanTier
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Repositorio dedicado para las colecciones de las Fases A, B y C:
 * reseñas, lista de espera, zonas de envío, combos y enlaces rastreables.
 */
class VitrinaExpansionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireOwnerId(expectedOwnerId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para continuar.")
        check(uid == expectedOwnerId) { "La sesión activa cambió. Vuelve a intentar." }
        return uid
    }

    private fun storeDoc(ownerId: String) = db.collection("stores").document(ownerId)
    private fun reviewsCol(ownerId: String) = storeDoc(ownerId).collection("reviews")
    private fun waitlistCol(ownerId: String) = storeDoc(ownerId).collection("waitlist")
    private fun zonesCol(ownerId: String) = storeDoc(ownerId).collection("shippingZones")
    private fun combosCol(ownerId: String) = storeDoc(ownerId).collection("combos")
    private fun trackingCol(ownerId: String) = storeDoc(ownerId).collection("trackingLinks")

    fun observeReviews(ownerId: String): Flow<List<ProductReview>> =
        reviewsCol(ownerId).snapshots().map { snap ->
            snap.toObjects(ProductReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeWaitlist(ownerId: String): Flow<List<WaitlistEntry>> =
        waitlistCol(ownerId).snapshots().map { snap ->
            snap.toObjects(WaitlistEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeShippingZones(ownerId: String): Flow<List<ShippingZone>> =
        zonesCol(ownerId).snapshots().map { snap ->
            snap.toObjects(ShippingZone::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy<ShippingZone> { it.sortOrder }.thenBy { it.name })
        }

    fun observeCombos(ownerId: String): Flow<List<ProductCombo>> =
        combosCol(ownerId).snapshots().map { snap ->
            snap.toObjects(ProductCombo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeTrackingLinks(ownerId: String): Flow<List<TrackingLink>> =
        trackingCol(ownerId).snapshots().map { snap ->
            snap.toObjects(TrackingLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.clicks }
        }

    // --- Reseñas (Mejora 3) ---

    suspend fun createReviewTokenForOrder(ownerId: String, order: OrderRecord, productId: String, productName: String): Result<String> {
        return try {
            val uid = requireOwnerId(ownerId)
            val token = UUID.randomUUID().toString().replace("-", "").take(10).uppercase()
            val ref = reviewsCol(uid).document()
            val payload = mapOf(
                "ownerId" to uid,
                "productId" to productId,
                "productName" to productName.take(80),
                "orderId" to order.id,
                "orderNumber" to order.orderNumber.take(20),
                "token" to token,
                "buyerName" to order.buyerName.ifBlank { "Cliente" }.take(80),
                "rating" to 5,
                "comment" to "",
                "photoRefs" to emptyList<String>(),
                "status" to ReviewStatus.PENDING.wireValue,
                "verifiedPurchase" to true,
                "tokenUsed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitReviewWithToken(
        ownerId: String,
        token: String,
        rating: Int,
        comment: String,
        photoRefs: List<String>
    ): Result<Unit> {
        return try {
            val uid = requireOwnerId(ownerId)
            val cleanToken = token.trim().uppercase()
            require(cleanToken.length >= 6) { "Ingresa el código de reseña válido." }
            val query = reviewsCol(uid).whereEqualTo("token", cleanToken).get().await()
            val doc = query.documents.firstOrNull()
                ?: return Result.failure(IllegalArgumentException("No encontramos ese código de reseña."))
            if (doc.getBoolean("tokenUsed") == true) {
                return Result.failure(IllegalStateException("Este código ya fue utilizado una vez."))
            }
            doc.reference.update(
                mapOf(
                    "rating" to rating.coerceIn(1, 5),
                    "comment" to comment.trim().take(500),
                    "photoRefs" to photoRefs.distinct().take(2),
                    "status" to ReviewStatus.PENDING.wireValue,
                    "tokenUsed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun moderateReview(ownerId: String, reviewId: String, status: ReviewStatus): Result<Unit> {
        return try {
            val uid = requireOwnerId(ownerId)
            reviewsCol(uid).document(reviewId).update(
                mapOf(
                    "status" to status.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteReview(ownerId: String, reviewId: String): Result<Unit> {
        return try {
            val uid = requireOwnerId(ownerId)
            reviewsCol(uid).document(reviewId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Lista de espera (Mejora 4) ---

    suspend fun addToWaitlist(
        ownerId: String,
        product: ProductItem,
        variant: String,
        buyerName: String,
        buyerWhatsapp: String,
        consent: Boolean
    ): Result<Unit> {
        return try {
            val uid = requireOwnerId(ownerId)
            require(consent) { "Debes aceptar recibir el aviso por WhatsApp." }
            val cleanPhone = WhatsAppUtils.cleanPhone(buyerWhatsapp)
            require(cleanPhone.length >= 7) { "Ingresa un WhatsApp válido con código de país." }
            val existing = waitlistCol(uid)
                .whereEqualTo("productId", product.id)
                .whereEqualTo("buyerWhatsapp", cleanPhone)
                .get()
                .await()
            if (existing.documents.any { it.getString("variant").orEmpty() == variant && it.getBoolean("notified") != true }) {
                return Result.failure(IllegalStateException("Ya estás anotado en la lista de espera de este artículo."))
            }
            val payload = mapOf(
                "ownerId" to uid,
                "productId" to product.id,
                "productName" to product.name.take(80),
                "variant" to variant.take(40),
                "buyerName" to buyerName.trim().ifBlank { "Cliente" }.take(80),
                "buyerWhatsapp" to cleanPhone.take(25),
                "consent" to true,
                "notified" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            waitlistCol(uid).document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markWaitlistNotified(ownerId: String, entryId: String): Result<Unit> {
        return try {
            val uid = requireOwnerId(ownerId)
            waitlistCol(uid).document(entryId).update(
                mapOf(
                    "notified" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Zonas de envío (Mejora 7) ---

    suspend fun saveShippingZone(
        ownerId: String,
        zone: ShippingZone,
        currentCount: Int,
        planTier: PlanTier
    ): Result<Unit> {
        return try {
            val uid = requireOwnerId(ownerId)
            val isNew = zone.id.isBlank()
            val max = planTier.maxShippingZones
            if (isNew && max != null && currentCount >= max) {
                return Result.failure(IllegalStateException("Tu plan ${planTier.displayName} permite $max zona de envío."))
            }
            val name = zone.name.trim().take(60)
            require(name.length >= 2) { "Escribe el nombre de la zona (ej. Centro, Norte)." }
            require(zone.fee >= 0.0) { "El costo no puede ser negativo." }
            val ref = if (isNew) zonesCol(uid).document() else zonesCol(uid).document(zone.id)
            if (isNew) {
                ref.set(
                    mapOf(
                        "ownerId" to uid,
                        "name" to name,
                        "fee" to zone.fee.coerceIn(0.0, 1_000_000.0),
                        "estimatedTime" to zone.estimatedTime.trim().take(60),
                        "active" to zone.active,
                        "sortOrder" to currentCount.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to name,
                        "fee" to zone.fee.coerceIn(0.0, 1_000_000.0),
                        "estimatedTime" to zone.estimatedTime.trim().take(60),
                        "active" to zone.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteShippingZone(ownerId: String, zoneId: String): Result<Unit> {
        return try {
            val uid = requireOwnerId(ownerId)
            zonesCol(uid).document(zoneId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Combos (Mejora 6) ---

    suspend fun saveCombo(ownerId: String, combo: ProductCombo): Result<Unit> {
        return try {
            val uid = requireOwnerId(ownerId)
            val name = combo.name.trim().take(80)
            require(name.length >= 2) { "Escribe el nombre del combo." }
            require(combo.requiredQty >= 2) { "El combo requiere al menos 2 artículos." }
            require(combo.comboPrice > 0.0) { "Ingresa un precio válido para el combo." }
            val isNew = combo.id.isBlank()
            val ref = if (isNew) combosCol(uid).document() else combosCol(uid).document(combo.id)
            if (isNew) {
                ref.set(
                    mapOf(
                        "ownerId" to uid,
                        "name" to name,
                        "description" to combo.description.trim().take(200),
                        "productIds" to combo.productIds.distinct().take(20),
                        "requiredQty" to combo.requiredQty.coerceIn(2, 100).toLong(),
                        "comboPrice" to combo.comboPrice.coerceIn(0.01, 100_000_000.0),
                        "active" to combo.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to name,
                        "description" to combo.description.trim().take(200),
                        "productIds" to combo.productIds.distinct().take(20),
                        "requiredQty" to combo.requiredQty.coerceIn(2, 100).toLong(),
                        "comboPrice" to combo.comboPrice.coerceIn(0.01, 100_000_000.0),
                        "active" to combo.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCombo(ownerId: String, comboId: String): Result<Unit> {
        return try {
            val uid = requireOwnerId(ownerId)
            combosCol(uid).document(comboId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Enlaces rastreables (Mejora 9) ---

    suspend fun createTrackingLink(
        ownerId: String,
        label: String,
        source: TrackingSource,
        currentCount: Int,
        planTier: PlanTier
    ): Result<Unit> {
        return try {
            val uid = requireOwnerId(ownerId)
            val max = planTier.maxTrackingLinks
            if (max != null && currentCount >= max) {
                return Result.failure(IllegalStateException("Tu plan ${planTier.displayName} permite $max enlace rastreable."))
            }
            val cleanLabel = label.trim().take(60)
            require(cleanLabel.length >= 2) { "Escribe un nombre corto para el enlace." }
            trackingCol(uid).document().set(
                mapOf(
                    "ownerId" to uid,
                    "label" to cleanLabel,
                    "source" to source.wireValue,
                    "clicks" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordTrackingClick(ownerId: String, linkId: String): Result<Unit> {
        return try {
            val uid = requireOwnerId(ownerId)
            trackingCol(uid).document(linkId).update(
                mapOf(
                    "clicks" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteTrackingLink(ownerId: String, linkId: String): Result<Unit> {
        return try {
            val uid = requireOwnerId(ownerId)
            trackingCol(uid).document(linkId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Cuota mensual IA (Mejora 1) ---

    suspend fun incrementMonthlyAiImports(ownerId: String, monthKey: String, newCount: Int): Result<Unit> {
        return try {
            val uid = requireOwnerId(ownerId)
            storeDoc(uid).update(
                mapOf(
                    "aiImportMonth" to monthKey,
                    "monthlyAiImports" to newCount.coerceAtLeast(0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
