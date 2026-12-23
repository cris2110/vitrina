package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.text.Normalizer
import java.text.NumberFormat
import java.util.Locale

object WhatsAppUtils {

    fun slugify(input: String): String {
        val normalized = Normalizer.normalize(input.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return normalized
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(50)
            .ifBlank { "mi-tienda" }
    }

    fun cleanPhone(raw: String): String = raw.filter { it.isDigit() }

    fun cleanInstagram(raw: String): String = raw.trim().removePrefix("@").trim()

    fun formatMoney(amount: Double, currencyCode: String): String {
        val option = CurrencyOption.fromCode(currencyCode)
        val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-419"))
        if (option.decimals == 0 || amount % 1.0 == 0.0) {
            nf.minimumFractionDigits = 0
            nf.maximumFractionDigits = 0
        } else {
            nf.minimumFractionDigits = 2
            nf.maximumFractionDigits = 2
        }
        return "${option.symbol}${nf.format(amount)}"
    }

    /**
     * Genera el mensaje exacto de pedido para WhatsApp según la especificación de Vitrina.
     */
    fun buildOrderMessage(
        storeName: String,
        orderNumber: String,
        items: List<CartItem>,
        total: Double,
        currencyCode: String,
        buyerName: String,
        deliveryMethod: String,
        deliveryAddress: String,
        notes: String,
        shippingZoneName: String = "",
        shippingFee: Double = 0.0,
        discountApplied: Double = 0.0,
        secondaryCurrencyCode: String = "",
        exchangeRateUsed: Double = 0.0
    ): String {
        val sb = StringBuilder()
        sb.append("¡Hola! Quiero hacer este pedido en $storeName (#$orderNumber):\n")
        items.forEach { item ->
            val variantSuffix = if (item.variant.isNotBlank()) " (${item.variant})" else ""
            sb.append("• ${item.quantity} × ${item.name}$variantSuffix — ${formatMoney(item.subtotal, currencyCode)}\n")
        }
        if (discountApplied > 0.0) {
            sb.append("Descuento combo/mayoreo: -${formatMoney(discountApplied, currencyCode)}\n")
        }
        if (shippingFee > 0.0) {
            val zLabel = if (shippingZoneName.isNotBlank()) " ($shippingZoneName)" else ""
            sb.append("Envío$zLabel: ${formatMoney(shippingFee, currencyCode)}\n")
        }
        sb.append("Total: ${formatMoney(total, currencyCode)}")
        if (secondaryCurrencyCode.isNotBlank() && exchangeRateUsed > 0.0) {
            sb.append(" (aprox. ${formatMoney(total * exchangeRateUsed, secondaryCurrencyCode)})")
        }
        sb.append("\nNombre: ${buyerName.trim()}\n")
        sb.append("Entrega: $deliveryMethod")
        if (deliveryAddress.isNotBlank()) {
            sb.append(" — ${deliveryAddress.trim()}")
        }
        if (notes.isNotBlank()) {
            sb.append("\nNotas: ${notes.trim()}")
        }
        return sb.toString()
    }

    fun buildProductInquiryMessage(
        storeName: String,
        product: ProductItem,
        selectedVariant: String,
        currencyCode: String
    ): String {
        val variantPart = if (selectedVariant.isNotBlank()) " en opción \"$selectedVariant\"" else ""
        val unitPrice = product.resolveUnitPrice(selectedVariant)
        return "¡Hola $storeName! Me interesa *${product.name}*$variantPart (${formatMoney(unitPrice, currencyCode)}). ¿Está disponible?"
    }

    fun buildStatusReplyMessage(
        storeName: String,
        order: OrderRecord,
        externalPaymentLink: String = ""
    ): String {
        val header = "Hola ${order.buyerName}, te escribimos de $storeName sobre tu pedido #${order.orderNumber} (${formatMoney(order.total, order.currencyCode)})."
        val body = when (order.statusEnum) {
            OrderStatus.NUEVO -> "¡Gracias por tu pedido! En un momento lo revisamos y te confirmamos disponibilidad y datos de pago."
            OrderStatus.CONFIRMADO -> {
                if (externalPaymentLink.isNotBlank()) {
                    "Tu pedido fue confirmado. Puedes pagar de forma directa aquí: $externalPaymentLink"
                } else {
                    "Tu pedido fue confirmado. Aquí te compartimos los datos para realizar el pago y coordinar tu entrega."
                }
            }
            OrderStatus.PAGADO -> "¡Confirmamos tu pago! Ya estamos preparando tu pedido con mucho cariño."
            OrderStatus.ENVIADO -> "Tu pedido ya va en camino. ¡Avísanos cuando lo recibas!"
            OrderStatus.ENTREGADO -> "Tu pedido fue entregado. ¡Muchas gracias por apoyar a $storeName!"
            OrderStatus.CANCELADO -> "Tu pedido fue cancelado. Si necesitas ayuda o quieres retomarlo, escríbenos por aquí."
        }
        return "$header $body"
    }

    fun buildWaitlistNotifyMessage(storeName: String, entry: WaitlistEntry): String {
        val variantPart = if (entry.variant.isNotBlank()) " (${entry.variant})" else ""
        return "¡Hola ${entry.buyerName}! Te avisamos de $storeName que ya volvió a estar disponible *${entry.productName}*$variantPart. ¿Te lo apartamos?"
    }

    fun buildReviewInviteMessage(storeName: String, buyerName: String, productName: String, token: String): String {
        return "¡Hola $buyerName! Gracias por tu compra de *$productName* en $storeName. Si te encantó, déjanos tu reseña verificada usando este código de un solo uso: *$token*."
    }

    fun openWhatsApp(context: Context, phoneDigits: String, message: String) {
        val cleaned = cleanPhone(phoneDigits)
        val encoded = Uri.encode(message)
        val url = if (cleaned.isNotBlank()) {
            "https://wa.me/$cleaned?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "No encontramos WhatsApp o un navegador para abrir el enlace.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun openInstagram(context: Context, handle: String) {
        val cleaned = cleanInstagram(handle)
        if (cleaned.isBlank()) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/$cleaned")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No se pudo abrir Instagram.", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "Compartir enlace de tu tienda") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No se pudo abrir el menú para compartir.", Toast.LENGTH_SHORT).show()
        }
    }
}
