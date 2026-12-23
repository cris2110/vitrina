package com.example

import com.example.config.VitrinaConfig
import com.example.data.CartItem
import com.example.data.WhatsAppUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppUtilsTest {

    @Test
    fun buildOrderMessage_formatsVariantsQuantitiesAndTotal() {
        val items = listOf(
            CartItem(
                productId = "p1",
                name = "Vela de lavanda",
                variant = "Grande",
                unitPrice = 12.0,
                quantity = 2,
                photoRef = null
            ),
            CartItem(
                productId = "p2",
                name = "Jabón de avena",
                variant = "",
                unitPrice = 6.0,
                quantity = 1,
                photoRef = null
            )
        )
        val message = WhatsAppUtils.buildOrderMessage(
            storeName = "Casa Vela",
            orderNumber = "V-1042",
            items = items,
            total = 30.0,
            currencyCode = "USD",
            buyerName = "Ana Pérez",
            deliveryMethod = "Envío a domicilio",
            deliveryAddress = "Av. Central 45",
            notes = "Tocar timbre"
        )
        assertTrue(message.contains("¡Hola! Quiero hacer este pedido en Casa Vela (#V-1042):"))
        assertTrue(message.contains("• 2 × Vela de lavanda (Grande) — $24"))
        assertTrue(message.contains("• 1 × Jabón de avena — $6"))
        assertTrue(message.contains("Total: $30"))
        assertTrue(message.contains("Nombre: Ana Pérez"))
        assertTrue(message.contains("Entrega: Envío a domicilio — Av. Central 45"))
        assertTrue(message.contains("Notas: Tocar timbre"))
    }

    @Test
    fun slugify_removesAccentsAndSymbols() {
        assertEquals("cafe-del-sol-boho", WhatsAppUtils.slugify("Café del Sol & Boho!"))
    }

    @Test
    fun freePlanLimits_matchSpecification() {
        assertEquals(10, VitrinaConfig.FREE_MAX_PRODUCTS)
        assertEquals(5, VitrinaConfig.FREE_MAX_PHOTOS_PER_PRODUCT)
        assertEquals(20, VitrinaConfig.MAX_VARIANTS_PER_PRODUCT)
    }

    @Test
    fun productVariants_resolvePriceAvailabilityAndTrackedStock() {
        val legacyProduct = com.example.data.ProductItem(
            name = "Bolso",
            price = 25.0,
            variants = listOf("Beige", "Negro")
        )
        assertEquals(2, legacyProduct.parsedVariants.size)
        assertEquals(25.0, legacyProduct.resolveUnitPrice("Beige"), 0.001)
        assertEquals(null, legacyProduct.totalTrackedStock)

        val richProduct = com.example.data.ProductItem(
            name = "Vela aromática",
            price = 12.0,
            variantDetails = listOf(
                mapOf("name" to "Pequeña", "stock" to 5L, "outOfStock" to false),
                mapOf("name" to "Grande", "priceOverride" to 20.5, "stock" to 0L, "outOfStock" to false),
                mapOf("name" to "XL", "priceOverride" to 28.0, "outOfStock" to true)
            )
        )
        assertEquals(3, richProduct.parsedVariants.size)
        assertEquals(12.0, richProduct.resolveUnitPrice("Pequeña"), 0.001)
        assertEquals(20.5, richProduct.resolveUnitPrice("Grande"), 0.001)
        assertEquals(true, richProduct.resolveVariant("Pequeña")?.isAvailable)
        assertEquals(false, richProduct.resolveVariant("Grande")?.isAvailable)
        assertEquals(false, richProduct.resolveVariant("XL")?.isAvailable)
        assertEquals(5, richProduct.totalTrackedStock)
    }
}
