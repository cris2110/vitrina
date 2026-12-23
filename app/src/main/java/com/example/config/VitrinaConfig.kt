package com.example.config

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Archivo central de configuración de Vitrina.
 * Cambia el nombre comercial, dominio público y límites de planes en un solo lugar.
 */
object VitrinaConfig {
    const val APP_NAME = "Vitrina"
    const val PUBLIC_DOMAIN = "vitrina.app"
    const val FREE_MAX_PRODUCTS = 10
    const val MAX_PHOTOS_PER_PRODUCT = 5
    const val MAX_VARIANTS_PER_PRODUCT = 20
    const val FREE_MAX_PHOTOS_PER_PRODUCT = 5
    const val PRO_MAX_PHOTOS_PER_PRODUCT = 5
    const val DEFAULT_CURRENCY_CODE = "USD"
    const val DEFAULT_BRAND_COLOR_HEX = "#FF6B4A"

    val variantPresets: List<Pair<String, List<String>>> = listOf(
        "Tallas" to listOf("XS", "S", "M", "L", "XL"),
        "Tamaños" to listOf("Pequeña", "Mediana", "Grande"),
        "Colores" to listOf("Negro", "Blanco", "Coral", "Dorado")
    )

    fun storeUrl(slug: String): String = "https://$PUBLIC_DOMAIN/t/${slug.ifBlank { "tu-tienda" }}"
    fun displayStorePath(slug: String): String = "$PUBLIC_DOMAIN/t/${slug.ifBlank { "tu-tienda" }}"

    val brandColorSwatches: List<Pair<String, String>> = listOf(
        "#FF6B4A" to "Coral Vitrina",
        "#E11D48" to "Frambuesa",
        "#7C3AED" to "Lavanda",
        "#0EA5E9" to "Cielo",
        "#10B981" to "Esmeralda",
        "#D97706" to "Ámbar",
        "#1F2937" to "Grafito",
        "#9A3412" to "Terracota",
    )

    val defaultCategories: List<String> = listOf(
        "Velas",
        "Joyería",
        "Ropa",
        "Accesorios",
        "Cosméticos",
        "Pastelería",
        "Decoración",
        "Plantas",
        "Otros"
    )

    val productTagOptions: List<String> = listOf(
        "Nuevo",
        "Oferta",
        "Más vendido"
    )

    val defaultDeliveryOptions: List<String> = listOf(
        "Recoger en tienda",
        "Envío a domicilio",
        "Envío a convenir"
    )

    fun parseHexColor(hex: String, fallback: Color = Color(0xFFFF6B4A)): Color {
        return try {
            val clean = hex.trim().removePrefix("#")
            if (clean.length == 6) {
                Color(android.graphics.Color.parseColor("#$clean"))
            } else {
                fallback
            }
        } catch (_: IllegalArgumentException) {
            fallback
        }
    }

    /**
     * Calcula la relación de contraste WCAG 2.1 entre dos colores opacos (1.0 a 21.0).
     */
    fun contrastRatio(foreground: Color, background: Color): Float {
        val l1 = foreground.luminance()
        val l2 = background.luminance()
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    /**
     * Ajusta el color de marca cuando se usa como texto/icono para garantizar contraste WCAG AA (>= 5.0:1)
     * tanto sobre tarjetas oscuras (aclara Grafito, Terracota, Lavanda, etc.) como claras.
     */
    fun readableAccent(color: Color, isDark: Boolean): Color {
        val surface = if (isDark) Color(0xFF251B1A) else Color(0xFFFFFBF9)
        if (contrastRatio(color, surface) >= 5.0f) return color
        val target = if (isDark) Color(0xFFFFF8F5) else Color(0xFF23110F)
        var step = 0.12f
        while (step <= 1.0f) {
            val candidate = lerp(color, target, step)
            if (contrastRatio(candidate, surface) >= 5.0f) return candidate
            step += 0.08f
        }
        return target
    }

    /**
     * Elige tinta clara u oscura con la mayor relación de contraste WCAG sobre un fondo sólido.
     */
    fun contrastContentColor(background: Color): Color {
        val darkInk = Color(0xFF1A0E0C)
        val whiteContrast = contrastRatio(Color.White, background)
        val darkContrast = contrastRatio(darkInk, background)
        return if (darkContrast >= whiteContrast) darkInk else Color.White
    }
}
