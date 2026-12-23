package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

data class WholesaleTier(
    val minQty: Int = 2,
    val unitPrice: Double = 0.0
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "minQty" to minQty.coerceIn(2, 10000).toLong(),
        "unitPrice" to unitPrice.coerceIn(0.0, 100_000_000.0)
    )

    companion object {
        fun fromMap(map: Map<String, Any>): WholesaleTier = WholesaleTier(
            minQty = (map["minQty"] as? Number)?.toInt() ?: 2,
            unitPrice = (map["unitPrice"] as? Number)?.toDouble() ?: 0.0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ProductCombo(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val description: String = "",
    val productIds: List<String> = emptyList(),
    val requiredQty: Int = 3,
    val comboPrice: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShippingZone(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val fee: Double = 0.0,
    val estimatedTime: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class ReviewStatus(val wireValue: String, val label: String) {
    PENDING("pendiente", "Pendiente"),
    APPROVED("aprobada", "Publicada"),
    HIDDEN("oculta", "Oculta");

    companion object {
        fun fromWire(raw: String?): ReviewStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class ProductReview(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val productId: String = "",
    val productName: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val token: String = "",
    val buyerName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val photoRefs: List<String> = emptyList(),
    val status: String = "pendiente",
    val verifiedPurchase: Boolean = true,
    val tokenUsed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: ReviewStatus get() = ReviewStatus.fromWire(status)
}

@Keep
@IgnoreExtraProperties
data class WaitlistEntry(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val productId: String = "",
    val productName: String = "",
    val variant: String = "",
    val buyerName: String = "",
    val buyerWhatsapp: String = "",
    val consent: Boolean = false,
    val notified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class TrackingSource(val wireValue: String, val label: String) {
    INSTAGRAM("instagram", "Instagram"),
    TIKTOK("tiktok", "TikTok"),
    WHATSAPP("whatsapp", "WhatsApp"),
    FACEBOOK("facebook", "Facebook"),
    QR_LOCAL("qr", "QR local");

    companion object {
        fun fromWire(raw: String?): TrackingSource =
            entries.firstOrNull { it.wireValue == raw } ?: INSTAGRAM
    }
}

@Keep
@IgnoreExtraProperties
data class TrackingLink(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val label: String = "",
    val source: String = "instagram",
    val clicks: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val sourceEnum: TrackingSource get() = TrackingSource.fromWire(source)
}

data class AiImportDraft(
    val id: String,
    val caption: String,
    val photoRef: String?,
    val name: String,
    val description: String,
    val detectedPrice: Double?,
    val category: String,
    val suggestedVariants: List<String>,
    val tags: List<String>,
    val reviewFlags: List<String>,
    val approved: Boolean = true
)
