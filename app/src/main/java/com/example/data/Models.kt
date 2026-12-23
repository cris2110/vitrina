package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StoreThemeOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val previewBg: Color,
    val previewSurface: Color,
    val isDark: Boolean,
    val cardCornerDp: Int
) {
    MINIMAL("minimal", "Minimal", "Aire limpio y moderno", Color(0xFFFFF6F2), Color(0xCCFFFFFF), false, 20),
    BOUTIQUE("boutique", "Boutique", "Editorial y elegante", Color(0xFFFBF5EE), Color(0xD6FFFDF9), false, 16),
    PASTEL("pastel", "Pastel", "Suave y encantador", Color(0xFFFFF0F5), Color(0xCCFFFFFF), false, 26),
    LUJO_OSCURO("lujo_oscuro", "Lujo oscuro", "Sofisticado y nocturno", Color(0xFF120C0D), Color(0xE02A1F20), true, 20),
    COLORIDO("colorido", "Colorido", "Vibrante y juvenil", Color(0xFFFFF8E7), Color(0xD6FFFFFF), false, 24),
    ARTESANAL("artesanal", "Artesanal", "Cálido y natural", Color(0xFFF5EFE6), Color(0xD4FDFBF7), false, 18);

    companion object {
        fun fromId(raw: String?): StoreThemeOption =
            entries.firstOrNull { it.id == raw } ?: MINIMAL
    }
}

enum class CurrencyOption(val code: String, val symbol: String, val label: String, val decimals: Int) {
    USD("USD", "$", "Dólar (USD)", 2),
    MXN("MXN", "$", "Peso mexicano (MXN)", 2),
    COP("COP", "$", "Peso colombiano (COP)", 0),
    ARS("ARS", "$", "Peso argentino (ARS)", 0),
    CLP("CLP", "$", "Peso chileno (CLP)", 0),
    PEN("PEN", "S/", "Sol peruano (PEN)", 2);

    companion object {
        fun fromCode(raw: String?): CurrencyOption =
            entries.firstOrNull { it.code == raw } ?: USD
    }
}

enum class OrderStatus(val wireValue: String, val label: String, val isTerminal: Boolean = false) {
    NUEVO("nuevo", "Nuevo"),
    CONFIRMADO("confirmado", "Confirmado"),
    PAGADO("pagado", "Pagado"),
    ENVIADO("enviado", "Enviado"),
    ENTREGADO("entregado", "Entregado", isTerminal = true),
    CANCELADO("cancelado", "Cancelado", isTerminal = true);

    companion object {
        fun fromWire(raw: String?): OrderStatus =
            entries.firstOrNull { it.wireValue == raw } ?: NUEVO
    }
}

@Keep
@IgnoreExtraProperties
data class StoreProfile(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val slug: String = "",
    val description: String = "",
    val instagramHandle: String = "",
    val whatsappNumber: String = "",
    val brandColorHex: String = "#FF6B4A",
    val themeId: String = "minimal",
    val currencyCode: String = "USD",
    val deliveryOptions: List<String> = listOf("Recoger en tienda", "Envío a domicilio"),
    val deliveryFee: Double = 0.0,
    val paymentInfo: String = "",
    val businessHours: String = "",
    val policies: String = "",
    val vacationMode: Boolean = false,
    val plan: String = "free",
    // Fase A — recordatorios de pedidos sin responder + cuota importación IA
    val reminderEnabled: Boolean = true,
    val reminderIntervals: List<Long> = listOf(15L, 30L, 60L),
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    val monthlyAiImports: Int = 0,
    val aiImportMonth: String = "",
    // Fase B — moneda doble manual y enlace de pago opcional propio
    val secondaryCurrencyCode: String = "",
    val exchangeRate: Double = 0.0,
    val rateUpdatedAtMs: Long = 0L,
    val externalPaymentLink: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ProductVariant(
    val name: String = "",
    val priceOverride: Double? = null,
    val stock: Int? = null,
    val outOfStock: Boolean = false
) {
    val isAvailable: Boolean
        get() = !outOfStock && (stock == null || stock > 0)

    fun toFirestoreMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "name" to name.trim().take(40),
            "outOfStock" to outOfStock
        )
        priceOverride?.takeIf { it >= 0.0 }?.let { map["priceOverride"] = it }
        stock?.takeIf { it >= 0 }?.let { map["stock"] = it.toLong() }
        return map
    }

    companion object {
        fun fromMap(map: Map<String, Any>): ProductVariant = ProductVariant(
            name = (map["name"] as? String).orEmpty().trim(),
            priceOverride = (map["priceOverride"] as? Number)?.toDouble(),
            stock = (map["stock"] as? Number)?.toInt(),
            outOfStock = map["outOfStock"] as? Boolean ?: false
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ProductItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val compareAtPrice: Double? = null,
    val category: String = "Otros",
    val tags: List<String> = emptyList(),
    val variants: List<String> = emptyList(),
    val variantDetails: List<Map<String, Any>> = emptyList(),
    val photoRefs: List<String> = emptyList(),
    val featured: Boolean = false,
    val outOfStock: Boolean = false,
    val sortOrder: Long = 0L,
    // Fase B — precios por mayor
    val wholesaleTiers: List<Map<String, Any>> = emptyList(),
    // Fase C — oferta flash programada (epoch ms)
    val flashPrice: Double? = null,
    val flashStartMs: Long? = null,
    val flashEndMs: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val primaryPhoto: String? get() = photoRefs.firstOrNull()
    val hasDiscount: Boolean get() = compareAtPrice != null && compareAtPrice > price

    val parsedWholesaleTiers: List<WholesaleTier>
        get() = wholesaleTiers.map(WholesaleTier::fromMap)
            .filter { it.minQty >= 2 && it.unitPrice > 0.0 }
            .sortedBy { it.minQty }

    fun isFlashActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        val fp = flashPrice ?: return false
        val start = flashStartMs ?: return false
        val end = flashEndMs ?: return false
        return fp > 0.0 && fp < price && nowMs in start..end
    }

    fun effectiveBasePrice(nowMs: Long = System.currentTimeMillis()): Double =
        if (isFlashActive(nowMs)) flashPrice ?: price else price

    val parsedVariants: List<ProductVariant>
        get() = if (variantDetails.isNotEmpty()) {
            variantDetails.map(ProductVariant::fromMap).filter { it.name.isNotBlank() }
        } else {
            variants.filter { it.isNotBlank() }.map { ProductVariant(name = it) }
        }

    fun resolveUnitPrice(variantName: String, nowMs: Long = System.currentTimeMillis()): Double {
        if (isFlashActive(nowMs)) {
            return flashPrice ?: price
        }
        if (variantName.isBlank()) return price
        return parsedVariants.firstOrNull { it.name == variantName }?.priceOverride ?: price
    }

    fun resolveVariant(variantName: String): ProductVariant? =
        parsedVariants.firstOrNull { it.name == variantName }

    val totalTrackedStock: Int?
        get() {
            val tracked = parsedVariants.mapNotNull { it.stock }
            return if (tracked.isEmpty()) null else tracked.sum()
        }
}

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val name: String = "",
    val variant: String = "",
    val quantity: Long = 1L,
    val unitPrice: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class OrderRecord(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val orderNumber: String = "",
    val buyerName: String = "",
    val buyerWhatsapp: String = "",
    val deliveryMethod: String = "",
    val deliveryAddress: String = "",
    val notes: String = "",
    val whatsappConsent: Boolean = false,
    val items: List<Map<String, Any>> = emptyList(),
    val subtotalAmount: Double = 0.0,
    val discountApplied: Double = 0.0,
    val shippingZoneName: String = "",
    val shippingFee: Double = 0.0,
    val total: Double = 0.0,
    val currencyCode: String = "USD",
    val secondaryCurrencyCode: String = "",
    val exchangeRateUsed: Double = 0.0,
    val status: String = "nuevo",
    val sourceChannel: String = "",
    val respondedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedItems: List<OrderLineItem>
        get() = items.map { map ->
            OrderLineItem(
                productId = map["productId"] as? String ?: "",
                name = map["name"] as? String ?: "",
                variant = map["variant"] as? String ?: "",
                quantity = (map["quantity"] as? Number)?.toLong() ?: 1L,
                unitPrice = (map["unitPrice"] as? Number)?.toDouble() ?: 0.0
            )
        }

    val statusEnum: OrderStatus get() = OrderStatus.fromWire(status)
    val isUnanswered: Boolean get() = statusEnum == OrderStatus.NUEVO && respondedAt == null
}

data class CartItem(
    val productId: String,
    val name: String,
    val variant: String,
    val unitPrice: Double,
    val quantity: Int,
    val photoRef: String?
) {
    val key: String get() = "$productId::$variant"
    val subtotal: Double get() = unitPrice * quantity
}
