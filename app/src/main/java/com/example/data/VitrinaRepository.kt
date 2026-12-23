package com.example.data

import com.example.config.PlanTier
import com.example.config.VitrinaAdmin
import com.example.config.VitrinaConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class VitrinaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireOwnerId(expectedOwnerId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para guardar cambios.")
        check(uid == expectedOwnerId) { "La sesión activa cambió. Vuelve a intentar." }
        return uid
    }

    private fun storeDoc(ownerId: String) = db.collection("stores").document(ownerId)
    private fun productsCol(ownerId: String) = storeDoc(ownerId).collection("products")
    private fun ordersCol(ownerId: String) = storeDoc(ownerId).collection("orders")

    fun observeStore(ownerId: String): Flow<StoreProfile?> =
        storeDoc(ownerId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(StoreProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                logFlowErrorIfActive(ownerId, error, OperationType.GET, "stores/$ownerId")
                throw error
            }

    fun observeProducts(ownerId: String): Flow<List<ProductItem>> =
        productsCol(ownerId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ProductItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<ProductItem> { it.sortOrder }.thenByDescending { it.createdAt?.seconds ?: 0L })
            }
            .catch { error ->
                logFlowErrorIfActive(ownerId, error, OperationType.LIST, "stores/$ownerId/products")
                throw error
            }

    fun observeOrders(ownerId: String): Flow<List<OrderRecord>> =
        ordersCol(ownerId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logFlowErrorIfActive(ownerId, error, OperationType.LIST, "stores/$ownerId/orders")
                throw error
            }

    private fun logFlowErrorIfActive(ownerId: String, error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == ownerId) {
            handleFirestoreError(toLog, op, path)
        }
    }

    suspend fun createStore(ownerId: String, draft: StoreProfile): Result<Unit> {
        val path = "stores/$ownerId"
        return try {
            val uid = requireOwnerId(ownerId)
            val name = draft.name.trim().take(60)
            require(name.length >= 2) { "Escribe un nombre de tienda de al menos 2 caracteres." }
            val slug = WhatsAppUtils.slugify(draft.slug.ifBlank { name }).take(60)
            val phone = WhatsAppUtils.cleanPhone(draft.whatsappNumber).take(20)
            require(phone.length >= 7) { "Ingresa un número de WhatsApp válido con código de país." }
            val deliveryOpts = draft.deliveryOptions.filter { it.isNotBlank() }.take(5)
                .ifEmpty { listOf("Recoger en tienda", "Envío a domicilio") }

            val currentUser = auth.currentUser
            val initialPlan = if (VitrinaAdmin.isAdmin(currentUser?.email, currentUser?.isEmailVerified == true)) {
                PlanTier.PRO_PLUS.wireId
            } else {
                PlanTier.FREE.wireId
            }

            val payload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "name" to name,
                "slug" to slug,
                "description" to draft.description.trim().take(280).ifBlank { null },
                "instagramHandle" to WhatsAppUtils.cleanInstagram(draft.instagramHandle).take(40),
                "whatsappNumber" to phone,
                "brandColorHex" to draft.brandColorHex.ifBlank { VitrinaConfig.DEFAULT_BRAND_COLOR_HEX },
                "themeId" to StoreThemeOption.fromId(draft.themeId).id,
                "currencyCode" to CurrencyOption.fromCode(draft.currencyCode).code,
                "deliveryOptions" to deliveryOpts,
                "deliveryFee" to draft.deliveryFee.coerceIn(0.0, 1_000_000.0),
                "paymentInfo" to draft.paymentInfo.trim().take(400).ifBlank { null },
                "businessHours" to draft.businessHours.trim().take(200).ifBlank { null },
                "policies" to draft.policies.trim().take(500).ifBlank { null },
                "vacationMode" to draft.vacationMode,
                "plan" to initialPlan,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            storeDoc(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStore(ownerId: String, updated: StoreProfile): Result<Unit> {
        val path = "stores/$ownerId"
        return try {
            val uid = requireOwnerId(ownerId)
            val name = updated.name.trim().take(60)
            require(name.length >= 2) { "El nombre de la tienda debe tener al menos 2 caracteres." }
            val slug = WhatsAppUtils.slugify(updated.slug.ifBlank { name }).take(60)
            val phone = WhatsAppUtils.cleanPhone(updated.whatsappNumber).take(20)
            require(phone.length >= 7) { "Ingresa un WhatsApp válido con código de país." }
            val deliveryOpts = updated.deliveryOptions.filter { it.isNotBlank() }.take(5)
                .ifEmpty { listOf("Recoger en tienda", "Envío a domicilio") }

            val updates = mapOf(
                "name" to name,
                "slug" to slug,
                "description" to updated.description.trim().take(280),
                "instagramHandle" to WhatsAppUtils.cleanInstagram(updated.instagramHandle).take(40),
                "whatsappNumber" to phone,
                "brandColorHex" to updated.brandColorHex.ifBlank { VitrinaConfig.DEFAULT_BRAND_COLOR_HEX },
                "themeId" to StoreThemeOption.fromId(updated.themeId).id,
                "currencyCode" to CurrencyOption.fromCode(updated.currencyCode).code,
                "deliveryOptions" to deliveryOpts,
                "deliveryFee" to updated.deliveryFee.coerceIn(0.0, 1_000_000.0),
                "paymentInfo" to updated.paymentInfo.trim().take(400),
                "businessHours" to updated.businessHours.trim().take(200),
                "policies" to updated.policies.trim().take(500),
                "vacationMode" to updated.vacationMode,
                "reminderEnabled" to updated.reminderEnabled,
                "reminderIntervals" to updated.reminderIntervals.filter { it > 0L }.distinct().take(5),
                "quietStartHour" to updated.quietStartHour.coerceIn(0, 23),
                "quietEndHour" to updated.quietEndHour.coerceIn(0, 23),
                "secondaryCurrencyCode" to updated.secondaryCurrencyCode.trim().uppercase().take(4),
                "exchangeRate" to updated.exchangeRate.coerceIn(0.0, 1_000_000.0),
                "rateUpdatedAtMs" to updated.rateUpdatedAtMs.coerceAtLeast(0L),
                "externalPaymentLink" to updated.externalPaymentLink.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            storeDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdatePlan(ownerId: String, tier: PlanTier): Result<Unit> {
        val path = "stores/$ownerId"
        return try {
            val uid = requireOwnerId(ownerId)
            val user = auth.currentUser
            check(VitrinaAdmin.isAdmin(user?.email, user?.isEmailVerified == true)) {
                "Solo la cuenta administradora verificada puede cambiar de plan."
            }
            storeDoc(uid).update(
                mapOf(
                    "plan" to tier.wireId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResetAiImports(ownerId: String): Result<Unit> {
        val path = "stores/$ownerId"
        return try {
            val uid = requireOwnerId(ownerId)
            val user = auth.currentUser
            check(VitrinaAdmin.isAdmin(user?.email, user?.isEmailVerified == true)) {
                "Solo la cuenta administradora verificada puede reiniciar el cupo IA."
            }
            storeDoc(uid).update(
                mapOf(
                    "monthlyAiImports" to 0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(
        ownerId: String,
        product: ProductItem,
        currentCount: Int,
        plan: String
    ): Result<String> {
        val isNew = product.id.isBlank()
        val ref = if (isNew) productsCol(ownerId).document() else productsCol(ownerId).document(product.id)
        return try {
            val uid = requireOwnerId(ownerId)
            val isFreePlan = plan == "free"
            if (isNew && isFreePlan && currentCount >= VitrinaConfig.FREE_MAX_PRODUCTS) {
                return Result.failure(
                    IllegalStateException("Llegaste al límite de ${VitrinaConfig.FREE_MAX_PRODUCTS} productos del Plan Gratis.")
                )
            }
            val name = product.name.trim().take(80)
            require(name.isNotEmpty()) { "Escribe el nombre del producto." }
            require(product.price >= 0.0) { "El precio debe ser mayor o igual a 0." }
            val maxPhotos = VitrinaConfig.MAX_PHOTOS_PER_PRODUCT
            val photoRefs = product.photoRefs.filter { it.isNotBlank() }.distinct().take(maxPhotos)
            val cleanTags = product.tags.filter { it.isNotBlank() }.distinct().take(5)
            val parsedList = product.parsedVariants
                .filter { it.name.isNotBlank() }
                .distinctBy { it.name.lowercase() }
                .take(VitrinaConfig.MAX_VARIANTS_PER_PRODUCT)
            val cleanVariants = parsedList.map { it.name.take(40) }
            val cleanVariantMaps = parsedList.map { it.toFirestoreMap() }
            val category = product.category.trim().take(40).ifBlank { "Otros" }

            val wholesaleMaps = product.parsedWholesaleTiers.take(8).map { it.toFirestoreMap() }
            val flashValid = product.flashPrice != null && product.flashPrice > 0.0 &&
                product.flashStartMs != null && product.flashEndMs != null && product.flashEndMs > product.flashStartMs

            if (isNew) {
                val payload = mutableMapOf<String, Any?>(
                    "ownerId" to uid,
                    "name" to name,
                    "description" to product.description.trim().take(500).ifBlank { null },
                    "price" to product.price.coerceIn(0.0, 100_000_000.0),
                    "compareAtPrice" to product.compareAtPrice?.takeIf { it > product.price }?.coerceIn(0.0, 100_000_000.0),
                    "category" to category,
                    "tags" to cleanTags,
                    "variants" to cleanVariants,
                    "variantDetails" to cleanVariantMaps,
                    "wholesaleTiers" to wholesaleMaps,
                    "flashPrice" to if (flashValid) product.flashPrice else null,
                    "flashStartMs" to if (flashValid) product.flashStartMs else null,
                    "flashEndMs" to if (flashValid) product.flashEndMs else null,
                    "photoRefs" to photoRefs,
                    "featured" to product.featured,
                    "outOfStock" to product.outOfStock,
                    "sortOrder" to currentCount.coerceIn(0, 100_000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "name" to name,
                    "description" to product.description.trim().take(500),
                    "price" to product.price.coerceIn(0.0, 100_000_000.0),
                    "category" to category,
                    "tags" to cleanTags,
                    "variants" to cleanVariants,
                    "variantDetails" to cleanVariantMaps,
                    "wholesaleTiers" to wholesaleMaps,
                    "photoRefs" to photoRefs,
                    "featured" to product.featured,
                    "outOfStock" to product.outOfStock,
                    "sortOrder" to product.sortOrder.toInt().coerceIn(0, 100_000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val compareAt = product.compareAtPrice
                if (compareAt != null && compareAt > product.price) {
                    updates["compareAtPrice"] = compareAt.coerceIn(0.0, 100_000_000.0)
                } else {
                    updates["compareAtPrice"] = FieldValue.delete()
                }
                val fp = product.flashPrice
                val fs = product.flashStartMs
                val fe = product.flashEndMs
                if (fp != null && fp > 0.0 && fs != null && fe != null && fe > fs) {
                    updates["flashPrice"] = fp
                    updates["flashStartMs"] = fs
                    updates["flashEndMs"] = fe
                } else {
                    updates["flashPrice"] = FieldValue.delete()
                    updates["flashStartMs"] = FieldValue.delete()
                    updates["flashEndMs"] = FieldValue.delete()
                }
                ref.update(updates).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun toggleProductStock(ownerId: String, productId: String, outOfStock: Boolean): Result<Unit> {
        val path = "stores/$ownerId/products/$productId"
        return try {
            val uid = requireOwnerId(ownerId)
            require(productId.isNotBlank())
            productsCol(uid).document(productId).update(
                mapOf(
                    "outOfStock" to outOfStock,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun swapProductOrder(
        ownerId: String,
        firstId: String,
        firstOrder: Long,
        secondId: String,
        secondOrder: Long
    ): Result<Unit> {
        val path = "stores/$ownerId/products/$firstId"
        return try {
            val uid = requireOwnerId(ownerId)
            val batch = db.batch()
            batch.update(
                productsCol(uid).document(firstId),
                mapOf("sortOrder" to secondOrder.toInt().coerceIn(0, 100_000), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                productsCol(uid).document(secondId),
                mapOf("sortOrder" to firstOrder.toInt().coerceIn(0, 100_000), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(ownerId: String, productId: String): Result<Unit> {
        val path = "stores/$ownerId/products/$productId"
        return try {
            val uid = requireOwnerId(ownerId)
            require(productId.isNotBlank())
            productsCol(uid).document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun duplicateProduct(
        ownerId: String,
        source: ProductItem,
        currentCount: Int,
        plan: String
    ): Result<String> {
        val copy = source.copy(
            id = "",
            name = "${source.name} (copia)".take(80),
            createdAt = null,
            updatedAt = null
        )
        return saveProduct(ownerId, copy, currentCount, plan)
    }

    suspend fun seedSampleCatalog(ownerId: String, currentCount: Int, plan: String): Result<Unit> {
        val candleVariants = listOf(
            ProductVariant(name = "Pequeña 120g", priceOverride = 12.0, stock = 10),
            ProductVariant(name = "Grande 240g", priceOverride = 18.0, stock = 5)
        )
        val earringVariants = listOf(
            ProductVariant(name = "Dorado 18k", stock = 7),
            ProductVariant(name = "Plateado", stock = 4),
            ProductVariant(name = "Oro rosa", stock = 0, outOfStock = true)
        )
        val toteVariants = listOf(
            ProductVariant(name = "Coral", stock = 6),
            ProductVariant(name = "Arena", stock = 3)
        )
        val samples = listOf(
            ProductItem(
                name = "Vela de lavanda artesanal",
                description = "Cera de soya 100% natural en frasco de vidrio esmerilado con tapa de madera. Ideal para relajar tu espacio.",
                price = 12.0,
                compareAtPrice = 15.0,
                category = "Velas",
                tags = listOf("Más vendido", "Oferta"),
                variants = candleVariants.map { it.name },
                variantDetails = candleVariants.map { it.toFirestoreMap() },
                photoRefs = listOf("bundled:candle", "bundled:linen"),
                featured = true
            ),
            ProductItem(
                name = "Aretes dorados orgánicos",
                description = "Argollas esculpidas con baño de oro 18k. Ligeras e hipoalergénicas para uso diario.",
                price = 18.0,
                category = "Joyería",
                tags = listOf("Nuevo"),
                variants = earringVariants.map { it.name },
                variantDetails = earringVariants.map { it.toFirestoreMap() },
                photoRefs = listOf("bundled:earrings", "bundled:candle"),
                featured = true
            ),
            ProductItem(
                name = "Tote bag de lino coral",
                description = "Bolso amplio en mezcla de lino y algodón orgánico color coral suave. Costuras reforzadas.",
                price = 24.0,
                compareAtPrice = 29.0,
                category = "Accesorios",
                tags = listOf("Oferta"),
                variants = toteVariants.map { it.name },
                variantDetails = toteVariants.map { it.toFirestoreMap() },
                photoRefs = listOf("bundled:linen"),
                featured = false
            )
        )
        var count = currentCount
        for (sample in samples) {
            val res = saveProduct(ownerId, sample, count, plan)
            if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Error al crear ejemplos."))
            count++
        }
        return Result.success(Unit)
    }

    suspend fun createOrder(
        ownerId: String,
        items: List<CartItem>,
        subtotalAmount: Double,
        discountApplied: Double,
        shippingZoneName: String,
        shippingFee: Double,
        total: Double,
        currencyCode: String,
        secondaryCurrencyCode: String,
        exchangeRateUsed: Double,
        buyerName: String,
        buyerWhatsapp: String,
        deliveryMethod: String,
        deliveryAddress: String,
        notes: String,
        whatsappConsent: Boolean,
        sourceChannel: String = ""
    ): Result<String> {
        val ref = ordersCol(ownerId).document()
        return try {
            val uid = requireOwnerId(ownerId)
            require(buyerName.trim().isNotEmpty()) { "Escribe tu nombre para registrar el pedido." }
            require(whatsappConsent) { "Acepta ser contactado por WhatsApp para continuar." }
            require(items.isNotEmpty()) { "Tu carrito está vacío." }
            val orderNumber = "V-${Random.nextInt(1000, 9999)}"

            val itemMaps = items.map { item ->
                mapOf(
                    "productId" to item.productId,
                    "name" to item.name,
                    "variant" to item.variant,
                    "quantity" to item.quantity.toLong(),
                    "unitPrice" to item.unitPrice
                )
            }

            val payload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "orderNumber" to orderNumber,
                "buyerName" to buyerName.trim().take(80),
                "buyerWhatsapp" to WhatsAppUtils.cleanPhone(buyerWhatsapp).take(25).ifBlank { null },
                "deliveryMethod" to deliveryMethod.trim().take(60),
                "deliveryAddress" to deliveryAddress.trim().take(240).ifBlank { null },
                "notes" to notes.trim().take(400).ifBlank { null },
                "whatsappConsent" to true,
                "items" to itemMaps,
                "subtotalAmount" to subtotalAmount.coerceIn(0.0, 1_000_000_000.0),
                "discountApplied" to discountApplied.coerceIn(0.0, 1_000_000_000.0),
                "shippingZoneName" to shippingZoneName.trim().take(80).ifBlank { null },
                "shippingFee" to shippingFee.coerceIn(0.0, 1_000_000.0),
                "total" to total.coerceIn(0.0, 1_000_000_000.0),
                "currencyCode" to CurrencyOption.fromCode(currencyCode).code,
                "secondaryCurrencyCode" to secondaryCurrencyCode.trim().uppercase().take(4).ifBlank { null },
                "exchangeRateUsed" to exchangeRateUsed.takeIf { it > 0.0 },
                "sourceChannel" to sourceChannel.trim().take(40).ifBlank { null },
                "status" to OrderStatus.NUEVO.wireValue,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            ref.set(payload).await()
            Result.success(orderNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun markOrderResponded(ownerId: String, orderId: String): Result<Unit> {
        val path = "stores/$ownerId/orders/$orderId"
        return try {
            val uid = requireOwnerId(ownerId)
            require(orderId.isNotBlank())
            ordersCol(uid).document(orderId).update(
                mapOf(
                    "respondedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(ownerId: String, orderId: String, newStatus: OrderStatus, setResponded: Boolean = false): Result<Unit> {
        val path = "stores/$ownerId/orders/$orderId"
        return try {
            val uid = requireOwnerId(ownerId)
            require(orderId.isNotBlank())
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.wireValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (setResponded) {
                updates["respondedAt"] = FieldValue.serverTimestamp()
            }
            ordersCol(uid).document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
