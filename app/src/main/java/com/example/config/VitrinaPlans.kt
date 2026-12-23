package com.example.config

/**
 * Fuente única de verdad para límites y beneficios por plan de Vitrina.
 * Cambia límites, nombres o etiquetas de precio en este único archivo.
 */
enum class PlanTier(
    val wireId: String,
    val displayName: String,
    val priceLabel: String?, // Null hasta definir tarifas definitivas
    val maxProducts: Int?,
    val maxPhotosPerProduct: Int,
    val maxAiImportsPerMonth: Int?,
    val aiDailySafetyCap: Int,
    val pushOrderReminders: Boolean,
    val maxVisibleReviews: Int?,
    val canNotifyWaitlist: Boolean,
    val maxShippingZones: Int?,
    val dualCurrency: Boolean,
    val wholesaleAndCombos: Boolean,
    val flashSales: Boolean,
    val maxTrackingLinks: Int?,
    val pdfReceipts: Boolean,
    val advancedAnalytics: Boolean
) {
    FREE(
        wireId = "free",
        displayName = "Gratis",
        priceLabel = "$0",
        maxProducts = 10,
        maxPhotosPerProduct = 5,
        maxAiImportsPerMonth = 3,
        aiDailySafetyCap = 3,
        pushOrderReminders = false,
        maxVisibleReviews = 5,
        canNotifyWaitlist = false,
        maxShippingZones = 1,
        dualCurrency = false,
        wholesaleAndCombos = false,
        flashSales = false,
        maxTrackingLinks = 1,
        pdfReceipts = false,
        advancedAnalytics = false
    ),
    PRO(
        wireId = "pro",
        displayName = "Pro",
        priceLabel = null,
        maxProducts = null,
        maxPhotosPerProduct = 5,
        maxAiImportsPerMonth = null,
        aiDailySafetyCap = 40,
        pushOrderReminders = true,
        maxVisibleReviews = null,
        canNotifyWaitlist = true,
        maxShippingZones = null,
        dualCurrency = true,
        wholesaleAndCombos = true,
        flashSales = true,
        maxTrackingLinks = null,
        pdfReceipts = true,
        advancedAnalytics = true
    ),
    PRO_PLUS(
        wireId = "pro_plus",
        displayName = "Pro+",
        priceLabel = null,
        maxProducts = null,
        maxPhotosPerProduct = 5,
        maxAiImportsPerMonth = null,
        aiDailySafetyCap = 120,
        pushOrderReminders = true,
        maxVisibleReviews = null,
        canNotifyWaitlist = true,
        maxShippingZones = null,
        dualCurrency = true,
        wholesaleAndCombos = true,
        flashSales = true,
        maxTrackingLinks = null,
        pdfReceipts = true,
        advancedAnalytics = true
    );

    companion object {
        fun fromWire(raw: String?): PlanTier =
            entries.firstOrNull { it.wireId == raw } ?: FREE
    }
}

data class PlanComparisonRow(
    val feature: String,
    val freeValue: String,
    val proValue: String,
    val proPlusValue: String
)

object VitrinaPlans {
    const val MAX_IMPORT_BATCH = 20
    const val MAX_REVIEW_PHOTOS = 2
    const val STALE_RATE_DAYS = 7L

    fun tierOf(planWire: String?): PlanTier = PlanTier.fromWire(planWire)

    fun isPaid(planWire: String?): Boolean = tierOf(planWire) != PlanTier.FREE

    /** Tabla comparativa generada dinámicamente desde PlanTier. */
    fun comparisonRows(): List<PlanComparisonRow> {
        fun limitLabel(n: Int?, suffix: String = ""): String =
            if (n == null) "Ilimitado" else "$n$suffix"
        fun boolLabel(v: Boolean): String = if (v) "Incluido" else "—"

        return listOf(
            PlanComparisonRow(
                "Productos",
                limitLabel(PlanTier.FREE.maxProducts),
                limitLabel(PlanTier.PRO.maxProducts),
                limitLabel(PlanTier.PRO_PLUS.maxProducts)
            ),
            PlanComparisonRow(
                "Importación Instagram IA",
                limitLabel(PlanTier.FREE.maxAiImportsPerMonth, "/mes"),
                "Ilimitado (tope ${PlanTier.PRO.aiDailySafetyCap}/día)",
                "Ilimitado (tope ${PlanTier.PRO_PLUS.aiDailySafetyCap}/día)"
            ),
            PlanComparisonRow(
                "Recordatorios de pedidos",
                "Solo aviso interno / email",
                "Notificación + email",
                "Notificación + email"
            ),
            PlanComparisonRow(
                "Reseñas visibles",
                limitLabel(PlanTier.FREE.maxVisibleReviews),
                "Ilimitadas",
                "Ilimitadas"
            ),
            PlanComparisonRow(
                "Lista de espera (agotados)",
                "Solo contador",
                "Lista y aviso 1×1",
                "Lista y aviso 1×1"
            ),
            PlanComparisonRow(
                "Zonas de envío",
                limitLabel(PlanTier.FREE.maxShippingZones),
                "Ilimitadas",
                "Ilimitadas"
            ),
            PlanComparisonRow(
                "Moneda doble",
                boolLabel(PlanTier.FREE.dualCurrency),
                boolLabel(PlanTier.PRO.dualCurrency),
                boolLabel(PlanTier.PRO_PLUS.dualCurrency)
            ),
            PlanComparisonRow(
                "Precios por mayor y combos",
                boolLabel(PlanTier.FREE.wholesaleAndCombos),
                boolLabel(PlanTier.PRO.wholesaleAndCombos),
                boolLabel(PlanTier.PRO_PLUS.wholesaleAndCombos)
            ),
            PlanComparisonRow(
                "Ofertas flash programadas",
                boolLabel(PlanTier.FREE.flashSales),
                boolLabel(PlanTier.PRO.flashSales),
                boolLabel(PlanTier.PRO_PLUS.flashSales)
            ),
            PlanComparisonRow(
                "Enlaces rastreables + QR",
                limitLabel(PlanTier.FREE.maxTrackingLinks),
                "Ilimitados",
                "Ilimitados"
            ),
            PlanComparisonRow(
                "Comprobantes PDF",
                boolLabel(PlanTier.FREE.pdfReceipts),
                boolLabel(PlanTier.PRO.pdfReceipts),
                boolLabel(PlanTier.PRO_PLUS.pdfReceipts)
            ),
            PlanComparisonRow(
                "Estadísticas avanzadas",
                boolLabel(PlanTier.FREE.advancedAnalytics),
                boolLabel(PlanTier.PRO.advancedAnalytics),
                boolLabel(PlanTier.PRO_PLUS.advancedAnalytics)
            )
        )
    }
}
