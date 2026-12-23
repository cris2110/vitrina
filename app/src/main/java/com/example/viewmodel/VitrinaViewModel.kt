package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.InstagramImportService
import com.example.config.PlanTier
import com.example.config.VitrinaPlans
import com.example.data.AiImportDraft
import com.example.data.CartItem
import com.example.data.CartStorage
import com.example.data.ImageStorageUtils
import com.example.data.OrderRecord
import com.example.data.OrderStatus
import com.example.data.ProductCombo
import com.example.data.ProductItem
import com.example.data.ProductReview
import com.example.data.ReviewStatus
import com.example.data.ShippingZone
import com.example.data.StoreProfile
import com.example.data.TrackingLink
import com.example.data.TrackingSource
import com.example.data.VitrinaExpansionRepository
import com.example.data.VitrinaRepository
import com.example.data.WaitlistEntry
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface VitrinaEvent {
    data class ShowMessage(val message: String) : VitrinaEvent
    data class OrderPlaced(val orderNumber: String, val whatsappMessage: String, val whatsappPhone: String) : VitrinaEvent
    data class ReviewTokenCreated(val buyerName: String, val productName: String, val token: String, val phone: String) : VitrinaEvent
}

class VitrinaViewModel(
    private val repository: VitrinaRepository,
    private val expansionRepo: VitrinaExpansionRepository,
    private val importService: InstagramImportService,
    private val cartStorage: CartStorage,
    val currentUserId: String
) : ViewModel() {

    val storeState: StateFlow<UiState<StoreProfile?>> = repository.observeStore(currentUserId)
        .map<StoreProfile?, UiState<StoreProfile?>> { UiState.Success(it) }
        .catch { error -> handleStreamError("store", error) { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val productsState: StateFlow<UiState<List<ProductItem>>> = repository.observeProducts(currentUserId)
        .map<List<ProductItem>, UiState<List<ProductItem>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("products", error) { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val ordersState: StateFlow<UiState<List<OrderRecord>>> = repository.observeOrders(currentUserId)
        .map<List<OrderRecord>, UiState<List<OrderRecord>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("orders", error) { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val reviewsState: StateFlow<List<ProductReview>> = expansionRepo.observeReviews(currentUserId)
        .catch { e -> Log.w(TAG, "Error observing reviews", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val waitlistState: StateFlow<List<WaitlistEntry>> = expansionRepo.observeWaitlist(currentUserId)
        .catch { e -> Log.w(TAG, "Error observing waitlist", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val shippingZonesState: StateFlow<List<ShippingZone>> = expansionRepo.observeShippingZones(currentUserId)
        .catch { e -> Log.w(TAG, "Error observing shipping zones", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val combosState: StateFlow<List<ProductCombo>> = expansionRepo.observeCombos(currentUserId)
        .catch { e -> Log.w(TAG, "Error observing combos", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val trackingLinksState: StateFlow<List<TrackingLink>> = expansionRepo.observeTrackingLinks(currentUserId)
        .catch { e -> Log.w(TAG, "Error observing tracking links", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _cartItems = MutableStateFlow(cartStorage.loadCart())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<VitrinaEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<VitrinaEvent> = _events.asSharedFlow()

    private suspend fun handleStreamError(
        tag: String,
        error: Throwable,
        emitError: suspend (UiState.Error) -> Unit
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing $tag", root)
        emitError(UiState.Error(root.localizedMessage ?: "No se pudieron cargar los datos. Intenta de nuevo."))
    }

    private fun currentMonthKey(): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    fun remainingAiImports(store: StoreProfile): Int? {
        val max = VitrinaPlans.tierOf(store.plan).maxAiImportsPerMonth ?: return null
        val used = if (store.aiImportMonth == currentMonthKey()) store.monthlyAiImports else 0
        return (max - used).coerceAtLeast(0)
    }

    fun createStore(draft: StoreProfile, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createStore(currentUserId, draft)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("¡Tu tienda ya está lista!"))
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "Error al crear la tienda."))
            }
        }
    }

    fun updateStore(updated: StoreProfile, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateStore(currentUserId, updated)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("Ajustes guardados"))
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudieron guardar los ajustes."))
            }
        }
    }

    fun adminSwitchPlan(tier: PlanTier) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.adminUpdatePlan(currentUserId, tier)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("Plan cambiado a ${tier.displayName} (Admin)"))
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo cambiar el plan."))
            }
        }
    }

    fun adminResetAiImports() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.adminResetAiImports(currentUserId)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("Cupo de importaciones IA reiniciado"))
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo reiniciar el cupo IA."))
            }
        }
    }

    fun saveProduct(product: ProductItem, onSuccess: () -> Unit = {}) {
        val products = (productsState.value as? UiState.Success)?.data.orEmpty()
        val plan = (storeState.value as? UiState.Success)?.data?.plan ?: "free"
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveProduct(currentUserId, product, products.size, plan)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(
                    VitrinaEvent.ShowMessage(if (product.id.isBlank()) "Producto agregado" else "Producto actualizado")
                )
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "Error al guardar el producto."))
            }
        }
    }

    fun deleteProduct(productId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteProduct(currentUserId, productId)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("Producto eliminado"))
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo eliminar el producto."))
            }
        }
    }

    fun duplicateProduct(product: ProductItem) {
        val products = (productsState.value as? UiState.Success)?.data.orEmpty()
        val plan = (storeState.value as? UiState.Success)?.data?.plan ?: "free"
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.duplicateProduct(currentUserId, product, products.size, plan)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("Producto duplicado"))
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo duplicar."))
            }
        }
    }

    fun seedSampleCatalog() {
        val products = (productsState.value as? UiState.Success)?.data.orEmpty()
        val plan = (storeState.value as? UiState.Success)?.data?.plan ?: "free"
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.seedSampleCatalog(currentUserId, products.size, plan)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("Se agregaron 3 productos de ejemplo"))
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudieron cargar ejemplos."))
            }
        }
    }

    fun toggleProductStock(product: ProductItem) {
        viewModelScope.launch {
            _isBusy.value = true
            val next = !product.outOfStock
            val result = repository.toggleProductStock(currentUserId, product.id, next)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(
                    VitrinaEvent.ShowMessage(if (next) "Marcado como agotado" else "Disponible de nuevo")
                )
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo actualizar el stock."))
            }
        }
    }

    fun reorderProduct(productId: String, moveUp: Boolean) {
        val list = (productsState.value as? UiState.Success)?.data.orEmpty()
        val index = list.indexOfFirst { it.id == productId }
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (index < 0 || targetIndex !in list.indices) return
        val current = list[index]
        val other = list[targetIndex]
        val firstOrder = if (current.sortOrder == other.sortOrder) index.toLong() else current.sortOrder
        val secondOrder = if (current.sortOrder == other.sortOrder) targetIndex.toLong() else other.sortOrder
        viewModelScope.launch {
            val result = repository.swapProductOrder(currentUserId, current.id, firstOrder, other.id, secondOrder)
            result.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo reordenar."))
            }
        }
    }

    suspend fun compressProductPhoto(context: Context, uri: Uri): Result<String> =
        ImageStorageUtils.compressAndSavePhoto(context, uri)

    // --- Mejora 1: Importación desde Instagram con IA ---

    suspend fun analyzeInstagramPost(
        context: Context,
        store: StoreProfile,
        caption: String,
        photoUri: Uri?
    ): Result<AiImportDraft> {
        val rem = remainingAiImports(store)
        if (rem != null && rem <= 0) {
            return Result.failure(IllegalStateException("Usaste tus importaciones IA del mes en Plan Gratis."))
        }
        val savedPhoto = if (photoUri != null) {
            ImageStorageUtils.compressAndSavePhoto(context, photoUri).getOrNull()
        } else null
        val bitmap = if (photoUri != null) {
            ImageStorageUtils.decodeBitmapForAi(context, photoUri)
        } else null
        return try {
            val res = importService.extractDraftFromPost(caption, savedPhoto, bitmap, store.currencyCode)
            if (res.isSuccess) {
                val monthKey = currentMonthKey()
                val nextCount = if (store.aiImportMonth == monthKey) store.monthlyAiImports + 1 else 1
                expansionRepo.incrementMonthlyAiImports(currentUserId, monthKey, nextCount)
            }
            res
        } finally {
            bitmap?.recycle()
        }
    }

    fun publishImportedDrafts(drafts: List<AiImportDraft>, onComplete: (Int) -> Unit) {
        val store = (storeState.value as? UiState.Success)?.data ?: return
        val existingCount = (productsState.value as? UiState.Success)?.data?.size ?: 0
        viewModelScope.launch {
            _isBusy.value = true
            var count = existingCount
            var published = 0
            var firstError: String? = null
            drafts.filter { it.approved }.forEach { draft ->
                val product = ProductItem(
                    name = draft.name.trim().take(80),
                    description = draft.description.trim().take(500),
                    price = draft.detectedPrice ?: 0.0,
                    category = draft.category,
                    tags = draft.tags,
                    variants = draft.suggestedVariants,
                    photoRefs = listOfNotNull(draft.photoRef)
                )
                val res = repository.saveProduct(currentUserId, product, count, store.plan)
                if (res.isSuccess) {
                    published++
                    count++
                } else if (firstError == null) {
                    firstError = res.exceptionOrNull()?.localizedMessage
                }
            }
            _isBusy.value = false
            val msg = when {
                published == 0 && firstError != null -> firstError ?: "No se pudieron publicar los borradores."
                firstError != null -> "$published publicados. Algunos no se guardaron: $firstError"
                published == 1 -> "1 producto publicado desde Instagram"
                else -> "$published productos publicados desde Instagram"
            }
            _events.tryEmit(VitrinaEvent.ShowMessage(msg))
            onComplete(published)
        }
    }

    // --- Carrito y pedidos ---

    fun addToCart(product: ProductItem, variant: String, quantity: Int) {
        if (product.outOfStock) return
        val selectedVariant = product.resolveVariant(variant)
        if (selectedVariant != null && !selectedVariant.isAvailable) {
            _events.tryEmit(VitrinaEvent.ShowMessage("Esta opción está agotada."))
            return
        }
        val unitPrice = product.resolveUnitPrice(variant)
        val maxStock = selectedVariant?.stock ?: 99
        val key = "${product.id}::$variant"
        val current = _cartItems.value.toMutableList()
        val idx = current.indexOfFirst { it.key == key }
        if (idx >= 0) {
            val existing = current[idx]
            current[idx] = existing.copy(
                unitPrice = unitPrice,
                quantity = (existing.quantity + quantity).coerceAtMost(maxStock.coerceAtLeast(1))
            )
        } else {
            current.add(
                CartItem(
                    productId = product.id,
                    name = product.name,
                    variant = variant,
                    unitPrice = unitPrice,
                    quantity = quantity.coerceIn(1, maxStock.coerceAtLeast(1)),
                    photoRef = product.primaryPhoto
                )
            )
        }
        updateCart(current)
        _events.tryEmit(VitrinaEvent.ShowMessage("Agregado al pedido"))
    }

    fun updateCartQuantity(itemKey: String, delta: Int) {
        val current = _cartItems.value.toMutableList()
        val idx = current.indexOfFirst { it.key == itemKey }
        if (idx < 0) return
        val nextQty = current[idx].quantity + delta
        if (nextQty <= 0) {
            current.removeAt(idx)
        } else {
            current[idx] = current[idx].copy(quantity = nextQty.coerceAtMost(99))
        }
        updateCart(current)
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        cartStorage.clear()
    }

    private fun updateCart(items: List<CartItem>) {
        _cartItems.value = items
        cartStorage.saveCart(items)
    }

    fun placeOrder(
        store: StoreProfile,
        subtotalAmount: Double,
        discountApplied: Double,
        shippingZoneName: String,
        shippingFee: Double,
        total: Double,
        buyerName: String,
        buyerWhatsapp: String,
        deliveryMethod: String,
        deliveryAddress: String,
        notes: String,
        whatsappConsent: Boolean,
        sourceChannel: String = "",
        whatsappMessageBuilder: (orderNumber: String) -> String
    ) {
        val items = _cartItems.value
        if (items.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createOrder(
                ownerId = currentUserId,
                items = items,
                subtotalAmount = subtotalAmount,
                discountApplied = discountApplied,
                shippingZoneName = shippingZoneName,
                shippingFee = shippingFee,
                total = total,
                currencyCode = store.currencyCode,
                secondaryCurrencyCode = store.secondaryCurrencyCode,
                exchangeRateUsed = store.exchangeRate,
                buyerName = buyerName,
                buyerWhatsapp = buyerWhatsapp,
                deliveryMethod = deliveryMethod,
                deliveryAddress = deliveryAddress,
                notes = notes,
                whatsappConsent = whatsappConsent,
                sourceChannel = sourceChannel
            )
            _isBusy.value = false
            result.onSuccess { orderNumber ->
                val message = whatsappMessageBuilder(orderNumber)
                clearCart()
                _events.tryEmit(VitrinaEvent.OrderPlaced(orderNumber, message, store.whatsappNumber))
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo registrar tu pedido."))
            }
        }
    }

    fun markOrderResponded(orderId: String) {
        viewModelScope.launch {
            repository.markOrderResponded(currentUserId, orderId).onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo registrar tu respuesta."))
            }
        }
    }

    fun updateOrderStatus(order: OrderRecord, newStatus: OrderStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateOrderStatus(
                ownerId = currentUserId,
                orderId = order.id,
                newStatus = newStatus,
                setResponded = order.respondedAt == null
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("Pedido marcado como ${newStatus.label}"))
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo actualizar el estado."))
            }
        }
    }

    // --- Mejora 3: Reseñas ---

    fun createReviewToken(order: OrderRecord) {
        val firstItem = order.parsedItems.firstOrNull() ?: return
        viewModelScope.launch {
            val res = expansionRepo.createReviewTokenForOrder(
                ownerId = currentUserId,
                order = order,
                productId = firstItem.productId,
                productName = firstItem.name
            )
            res.onSuccess { token ->
                _events.tryEmit(
                    VitrinaEvent.ReviewTokenCreated(
                        buyerName = order.buyerName,
                        productName = firstItem.name,
                        token = token,
                        phone = order.buyerWhatsapp
                    )
                )
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo crear el código de reseña."))
            }
        }
    }

    fun submitReview(token: String, rating: Int, comment: String, photoRefs: List<String>, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = expansionRepo.submitReviewWithToken(currentUserId, token, rating, comment, photoRefs)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("¡Gracias! Tu reseña quedó pendiente de aprobación."))
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo enviar la reseña."))
            }
        }
    }

    fun moderateReview(reviewId: String, status: ReviewStatus) {
        viewModelScope.launch {
            expansionRepo.moderateReview(currentUserId, reviewId, status).onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("Reseña marcada como ${status.label}"))
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "Error al moderar reseña."))
            }
        }
    }

    fun deleteReview(reviewId: String) {
        viewModelScope.launch {
            expansionRepo.deleteReview(currentUserId, reviewId).onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo eliminar la reseña."))
            }
        }
    }

    // --- Mejora 4: Lista de espera ---

    fun addToWaitlist(product: ProductItem, variant: String, buyerName: String, buyerWa: String, consent: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = expansionRepo.addToWaitlist(currentUserId, product, variant, buyerName, buyerWa, consent)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("Te anotamos en la lista de espera"))
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo registrar."))
            }
        }
    }

    fun markWaitlistNotified(entryId: String) {
        viewModelScope.launch {
            expansionRepo.markWaitlistNotified(currentUserId, entryId).onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo actualizar la lista de espera."))
            }
        }
    }

    // --- Mejora 7: Zonas de envío ---

    fun saveShippingZone(zone: ShippingZone, onSuccess: () -> Unit = {}) {
        val store = (storeState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = expansionRepo.saveShippingZone(
                ownerId = currentUserId,
                zone = zone,
                currentCount = shippingZonesState.value.size,
                planTier = VitrinaPlans.tierOf(store.plan)
            )
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("Zona de envío guardada"))
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo guardar la zona."))
            }
        }
    }

    fun deleteShippingZone(zoneId: String) {
        viewModelScope.launch {
            expansionRepo.deleteShippingZone(currentUserId, zoneId).onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo eliminar la zona."))
            }
        }
    }

    // --- Mejora 6: Combos ---

    fun saveCombo(combo: ProductCombo, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = expansionRepo.saveCombo(currentUserId, combo)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("Combo guardado"))
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo guardar el combo."))
            }
        }
    }

    fun deleteCombo(comboId: String) {
        viewModelScope.launch {
            expansionRepo.deleteCombo(currentUserId, comboId).onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo eliminar el combo."))
            }
        }
    }

    // --- Mejora 9: Enlaces rastreables ---

    fun createTrackingLink(label: String, source: TrackingSource, onSuccess: () -> Unit = {}) {
        val store = (storeState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = expansionRepo.createTrackingLink(
                ownerId = currentUserId,
                label = label,
                source = source,
                currentCount = trackingLinksState.value.size,
                planTier = VitrinaPlans.tierOf(store.plan)
            )
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit(VitrinaEvent.ShowMessage("Enlace rastreable creado"))
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo crear el enlace."))
            }
        }
    }

    fun recordTrackingClick(linkId: String) {
        viewModelScope.launch {
            expansionRepo.recordTrackingClick(currentUserId, linkId)
        }
    }

    fun deleteTrackingLink(linkId: String) {
        viewModelScope.launch {
            expansionRepo.deleteTrackingLink(currentUserId, linkId).onFailure { err ->
                _events.tryEmit(VitrinaEvent.ShowMessage(err.localizedMessage ?: "No se pudo eliminar el enlace."))
            }
        }
    }

    private companion object {
        const val TAG = "VitrinaVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
