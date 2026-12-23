package com.example.data

import com.example.config.VitrinaPlans
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

data class CartPricingSummary(
    val rawSubtotal: Double,
    val wholesaleDiscount: Double,
    val comboDiscount: Double,
    val appliedComboName: String?,
    val shippingFee: Double,
    val finalTotal: Double
) {
    val totalDiscount: Double get() = wholesaleDiscount + comboDiscount
    val netSubtotal: Double get() = (rawSubtotal - totalDiscount).coerceAtLeast(0.0)
}

/**
 * Cálculo puro de precios por mayor, combos, ofertas flash, moneda doble,
 * zonas de envío y métricas de tiempo de respuesta (testeable en JVM).
 */
object PricingCalculator {

    fun resolveWholesaleUnitPrice(product: ProductItem, baseUnitPrice: Double, totalQtyForProduct: Int): Double {
        val tiers = product.parsedWholesaleTiers
        if (tiers.isEmpty() || totalQtyForProduct < 2) return baseUnitPrice
        val bestTier = tiers.filter { totalQtyForProduct >= it.minQty }.maxByOrNull { it.minQty }
        return if (bestTier != null && bestTier.unitPrice < baseUnitPrice) bestTier.unitPrice else baseUnitPrice
    }

    fun calculateCartPricing(
        cartItems: List<CartItem>,
        products: List<ProductItem>,
        combos: List<ProductCombo>,
        shippingFee: Double,
        nowMs: Long = System.currentTimeMillis()
    ): CartPricingSummary {
        val productMap = products.associateBy { it.id }
        val qtyByProduct = cartItems.groupBy { it.productId }.mapValues { (_, list) -> list.sumOf { it.quantity } }

        var rawSubtotal = 0.0
        var wholesaleDiscount = 0.0
        cartItems.forEach { item ->
            val product = productMap[item.productId]
            val baseUnit = product?.resolveUnitPrice(item.variant, nowMs) ?: item.unitPrice
            val lineRaw = baseUnit * item.quantity
            rawSubtotal += lineRaw
            if (product != null && !product.isFlashActive(nowMs)) {
                val qtyAll = qtyByProduct[item.productId] ?: item.quantity
                val tierUnit = resolveWholesaleUnitPrice(product, baseUnit, qtyAll)
                if (tierUnit < baseUnit) {
                    wholesaleDiscount += (baseUnit - tierUnit) * item.quantity
                }
            }
        }

        // Mejor combo aplicable según cantidad de artículos elegibles en el carrito
        var bestComboDiscount = 0.0
        var bestComboName: String? = null
        combos.filter { it.active && it.requiredQty >= 2 && it.comboPrice > 0.0 }.forEach { combo ->
            val matchingLines = cartItems.filter { item ->
                combo.productIds.isEmpty() || combo.productIds.contains(item.productId)
            }
            val matchingQty = matchingLines.sumOf { it.quantity }
            val sets = matchingQty / combo.requiredQty
            if (sets > 0) {
                val avgUnit = matchingLines.sumOf { line ->
                    val resolved = productMap[line.productId]?.resolveUnitPrice(line.variant, nowMs) ?: line.unitPrice
                    resolved * line.quantity
                } / matchingQty.coerceAtLeast(1)
                val regularSetPrice = avgUnit * combo.requiredQty
                val savingsPerSet = (regularSetPrice - combo.comboPrice).coerceAtLeast(0.0)
                val totalSavings = savingsPerSet * sets
                if (totalSavings > bestComboDiscount) {
                    bestComboDiscount = totalSavings
                    bestComboName = combo.name
                }
            }
        }

        // Evita doble descuento excesivo: aplica el mayor entre mayoreo y combo
        val useCombo = bestComboDiscount > wholesaleDiscount
        val effectiveWholesale = if (useCombo) 0.0 else wholesaleDiscount
        val effectiveCombo = if (useCombo) bestComboDiscount else 0.0
        val cleanShipping = shippingFee.coerceAtLeast(0.0)
        val finalTotal = (rawSubtotal - effectiveWholesale - effectiveCombo).coerceAtLeast(0.0) + cleanShipping

        return CartPricingSummary(
            rawSubtotal = rawSubtotal,
            wholesaleDiscount = effectiveWholesale,
            comboDiscount = effectiveCombo,
            appliedComboName = if (useCombo) bestComboName else null,
            shippingFee = cleanShipping,
            finalTotal = finalTotal
        )
    }

    fun convertToSecondary(amount: Double, exchangeRate: Double): Double? {
        if (exchangeRate <= 0.0) return null
        return amount * exchangeRate
    }

    fun isRateStale(rateUpdatedAtMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (rateUpdatedAtMs <= 0L) return false
        val ageDays = TimeUnit.MILLISECONDS.toDays((nowMs - rateUpdatedAtMs).coerceAtLeast(0L))
        return ageDays >= VitrinaPlans.STALE_RATE_DAYS
    }

    fun rateAgeDays(rateUpdatedAtMs: Long, nowMs: Long = System.currentTimeMillis()): Long {
        if (rateUpdatedAtMs <= 0L) return 0L
        return TimeUnit.MILLISECONDS.toDays((nowMs - rateUpdatedAtMs).coerceAtLeast(0L))
    }

    fun formatCountdown(endsAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val remainingMs = (endsAtMs - nowMs).coerceAtLeast(0L)
        if (remainingMs == 0L) return "Finalizada"
        val totalSeconds = remainingMs / 1000L
        val days = totalSeconds / 86400L
        val hours = (totalSeconds % 86400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (days > 0) {
            "${days}d ${hours}h ${minutes}m"
        } else {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        }
    }

    fun elapsedMinutes(createdAtMs: Long?, nowMs: Long = System.currentTimeMillis()): Long {
        if (createdAtMs == null || createdAtMs <= 0L) return 0L
        return ((nowMs - createdAtMs).coerceAtLeast(0L)) / 60_000L
    }

    fun averageResponseMinutes(orders: List<OrderRecord>): Long? {
        val deltas = orders.mapNotNull { order ->
            val created = order.createdAt?.toDate()?.time ?: return@mapNotNull null
            val responded = order.respondedAt?.toDate()?.time ?: return@mapNotNull null
            if (responded >= created) (responded - created) / 60_000L else null
        }
        return if (deltas.isEmpty()) null else deltas.average().toLong()
    }

    fun isInQuietHours(quietStartHour: Int, quietEndHour: Int, hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Boolean {
        val start = quietStartHour.coerceIn(0, 23)
        val end = quietEndHour.coerceIn(0, 23)
        if (start == end) return false
        return if (start > end) {
            hourOfDay >= start || hourOfDay < end
        } else {
            hourOfDay in start until end
        }
    }
}
