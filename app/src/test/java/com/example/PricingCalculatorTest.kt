package com.example

import com.example.data.CartItem
import com.example.data.OrderRecord
import com.example.data.PricingCalculator
import com.example.data.ProductCombo
import com.example.data.ProductItem
import com.example.data.WholesaleTier
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.concurrent.TimeUnit

class PricingCalculatorTest {

    @Test
    fun wholesaleTierAppliesBestQualifyingTier() {
        val product = ProductItem(
            id = "p1",
            name = "Vela",
            price = 10.0,
            wholesaleTiers = listOf(
                WholesaleTier(minQty = 3, unitPrice = 9.0).toFirestoreMap(),
                WholesaleTier(minQty = 6, unitPrice = 7.5).toFirestoreMap()
            )
        )
        assertEquals(10.0, PricingCalculator.resolveWholesaleUnitPrice(product, 10.0, 2), 0.001)
        assertEquals(9.0, PricingCalculator.resolveWholesaleUnitPrice(product, 10.0, 4), 0.001)
        assertEquals(7.5, PricingCalculator.resolveWholesaleUnitPrice(product, 10.0, 6), 0.001)
    }

    @Test
    fun comboAndWholesaleDoNotDoubleStack() {
        val product = ProductItem(
            id = "p1",
            name = "Pulsera",
            price = 10.0,
            wholesaleTiers = listOf(WholesaleTier(minQty = 3, unitPrice = 8.0).toFirestoreMap())
        )
        // Wholesale discount for 3 units = (10 - 8) * 3 = $6
        // Combo 3x$20 discount = $30 - $20 = $10 -> should pick combo only!
        val combo = ProductCombo(
            id = "c1",
            name = "Pack 3",
            productIds = listOf("p1"),
            requiredQty = 3,
            comboPrice = 20.0,
            active = true
        )
        val cart = listOf(
            CartItem(productId = "p1", name = "Pulsera", variant = "", unitPrice = 10.0, quantity = 3, photoRef = null)
        )
        val summary = PricingCalculator.calculateCartPricing(cart, listOf(product), listOf(combo), shippingFee = 5.0)
        assertEquals(30.0, summary.rawSubtotal, 0.001)
        assertEquals(0.0, summary.wholesaleDiscount, 0.001)
        assertEquals(10.0, summary.comboDiscount, 0.001)
        assertEquals("Pack 3", summary.appliedComboName)
        assertEquals(25.0, summary.finalTotal, 0.001)
    }

    @Test
    fun flashPriceOverridesRegularPriceAndSkipsWholesale() {
        val now = 1_000_000L
        val product = ProductItem(
            id = "p1",
            name = "Collar",
            price = 20.0,
            wholesaleTiers = listOf(WholesaleTier(minQty = 2, unitPrice = 18.0).toFirestoreMap()),
            flashPrice = 12.0,
            flashStartMs = now - 5_000L,
            flashEndMs = now + 60_000L
        )
        assertTrue(product.isFlashActive(now))
        assertEquals(12.0, product.resolveUnitPrice("", now), 0.001)

        val cart = listOf(CartItem("p1", "Collar", "", 12.0, 2, null))
        val summary = PricingCalculator.calculateCartPricing(cart, listOf(product), emptyList(), 0.0, now)
        assertEquals(24.0, summary.rawSubtotal, 0.001)
        assertEquals(0.0, summary.wholesaleDiscount, 0.001)
        assertEquals(24.0, summary.finalTotal, 0.001)
    }

    @Test
    fun dualCurrencyConversionAndStaleRateDetection() {
        assertEquals(400.0, PricingCalculator.convertToSecondary(10.0, 40.0)!!, 0.001)
        assertNull(PricingCalculator.convertToSecondary(10.0, 0.0))

        val now = TimeUnit.DAYS.toMillis(30)
        val sixDaysAgo = now - TimeUnit.DAYS.toMillis(6)
        val eightDaysAgo = now - TimeUnit.DAYS.toMillis(8)
        assertFalse(PricingCalculator.isRateStale(sixDaysAgo, now))
        assertTrue(PricingCalculator.isRateStale(eightDaysAgo, now))
        assertEquals(8L, PricingCalculator.rateAgeDays(eightDaysAgo, now))
    }

    @Test
    fun quietHoursOvernightAndSameDay() {
        assertTrue(PricingCalculator.isInQuietHours(22, 7, 23))
        assertTrue(PricingCalculator.isInQuietHours(22, 7, 3))
        assertFalse(PricingCalculator.isInQuietHours(22, 7, 12))
        assertTrue(PricingCalculator.isInQuietHours(13, 15, 14))
        assertFalse(PricingCalculator.isInQuietHours(13, 15, 16))
        assertFalse(PricingCalculator.isInQuietHours(10, 10, 10))
    }

    @Test
    fun averageResponseMinutesComputesOnlyRespondedOrders() {
        val base = 1_700_000_000_000L
        val o1 = OrderRecord(
            id = "1",
            createdAt = Timestamp(Date(base)),
            respondedAt = Timestamp(Date(base + TimeUnit.MINUTES.toMillis(10)))
        )
        val o2 = OrderRecord(
            id = "2",
            createdAt = Timestamp(Date(base)),
            respondedAt = Timestamp(Date(base + TimeUnit.MINUTES.toMillis(30)))
        )
        val o3 = OrderRecord(
            id = "3",
            createdAt = Timestamp(Date(base)),
            respondedAt = null
        )
        assertEquals(20L, PricingCalculator.averageResponseMinutes(listOf(o1, o2, o3)))
        assertNull(PricingCalculator.averageResponseMinutes(listOf(o3)))
    }
}
