package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Genera comprobantes PDF nativos con aviso claro "No es factura fiscal"
 * y los comparte vía FileProvider (WhatsApp o selector del sistema).
 */
object PdfReceiptGenerator {

    suspend fun generateAndShareReceipt(
        context: Context,
        store: StoreProfile,
        order: OrderRecord
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val file = generatePdfFile(context, store, order)
            withContext(Dispatchers.Main) {
                sharePdf(context, file, order.orderNumber)
            }
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun generatePdfFile(context: Context, store: StoreProfile, order: OrderRecord): File {
        val pageWidth = 595 // A4 width in pt
        val pageHeight = 842
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val brandInt = try {
            Color.parseColor(store.brandColorHex)
        } catch (_: Exception) {
            Color.parseColor("#FF6B4A")
        }

        // Franja superior con color de marca
        val headerPaint = Paint().apply { color = brandInt }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 110f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(230, 255, 255, 255)
            textSize = 13f
        }
        canvas.drawText(store.name.ifBlank { "Vitrina" }, 36f, 52f, titlePaint)
        canvas.drawText("Comprobante de pedido #${order.orderNumber}", 36f, 78f, subtitlePaint)
        if (store.instagramHandle.isNotBlank()) {
            canvas.drawText("@${store.instagramHandle}", 36f, 96f, subtitlePaint)
        }

        // Aviso fiscal obligatorio
        val noticeBg = Paint().apply { color = Color.parseColor("#FEF3C7") }
        canvas.drawRoundRect(36f, 128f, pageWidth - 36f, 162f, 10f, 10f, noticeBg)
        val noticeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#92400E")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("DOCUMENTO INFORMATIVO — Este comprobante NO es una factura fiscal.", 48f, 149f, noticeText)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7A5A55")
            textSize = 11.5f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A1614")
            textSize = 12.5f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A1614")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E5DCD9")
            strokeWidth = 1f
        }

        var y = 192f
        val dateStr = order.createdAt?.toDate()?.let {
            SimpleDateFormat("d 'de' MMMM yyyy, HH:mm", Locale.forLanguageTag("es-419")).format(it)
        } ?: "Fecha registrada en Vitrina"

        canvas.drawText("Fecha: $dateStr", 36f, y, labelPaint); y += 20f
        canvas.drawText("Cliente: ${order.buyerName}", 36f, y, boldPaint); y += 18f
        if (order.buyerWhatsapp.isNotBlank()) {
            canvas.drawText("WhatsApp: ${order.buyerWhatsapp}", 36f, y, bodyPaint); y += 18f
        }
        val deliveryDesc = if (order.shippingZoneName.isNotBlank()) {
            "${order.deliveryMethod} (${order.shippingZoneName})"
        } else order.deliveryMethod
        canvas.drawText("Entrega: $deliveryDesc", 36f, y, bodyPaint); y += 18f
        if (order.deliveryAddress.isNotBlank()) {
            canvas.drawText("Dirección: ${order.deliveryAddress.take(78)}", 36f, y, bodyPaint); y += 18f
        }
        if (order.notes.isNotBlank()) {
            canvas.drawText("Notas: ${order.notes.take(78)}", 36f, y, bodyPaint); y += 18f
        }

        y += 10f
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint); y += 22f
        canvas.drawText("ARTÍCULO", 36f, y, labelPaint)
        canvas.drawText("CANT.", 370f, y, labelPaint)
        canvas.drawText("IMPORTE", 470f, y, labelPaint)
        y += 10f
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint); y += 22f

        order.parsedItems.forEach { item ->
            if (y > 700f) return@forEach
            val variantPart = if (item.variant.isNotBlank()) " (${item.variant})" else ""
            val label = "${item.name}$variantPart".take(48)
            canvas.drawText(label, 36f, y, bodyPaint)
            canvas.drawText("${item.quantity}", 378f, y, bodyPaint)
            canvas.drawText(
                WhatsAppUtils.formatMoney(item.unitPrice * item.quantity, order.currencyCode),
                470f,
                y,
                bodyPaint
            )
            y += 22f
        }

        y += 8f
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint); y += 22f

        val subtotal = if (order.subtotalAmount > 0.0) order.subtotalAmount else order.total - order.shippingFee + order.discountApplied
        canvas.drawText("Subtotal", 340f, y, labelPaint)
        canvas.drawText(WhatsAppUtils.formatMoney(subtotal, order.currencyCode), 470f, y, bodyPaint); y += 18f

        if (order.discountApplied > 0.0) {
            canvas.drawText("Descuento (combo/mayoreo)", 300f, y, labelPaint)
            canvas.drawText("-${WhatsAppUtils.formatMoney(order.discountApplied, order.currencyCode)}", 470f, y, bodyPaint); y += 18f
        }
        if (order.shippingFee > 0.0) {
            canvas.drawText("Envío", 340f, y, labelPaint)
            canvas.drawText(WhatsAppUtils.formatMoney(order.shippingFee, order.currencyCode), 470f, y, bodyPaint); y += 18f
        }

        y += 6f
        val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandInt
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("TOTAL", 340f, y, totalPaint)
        canvas.drawText(WhatsAppUtils.formatMoney(order.total, order.currencyCode), 460f, y, totalPaint); y += 22f

        if (order.secondaryCurrencyCode.isNotBlank() && order.exchangeRateUsed > 0.0) {
            val secTotal = order.total * order.exchangeRateUsed
            canvas.drawText(
                "Equivalente ref. (${order.secondaryCurrencyCode}, tasa ${order.exchangeRateUsed}): ${WhatsAppUtils.formatMoney(secTotal, order.secondaryCurrencyCode)}",
                36f,
                y,
                labelPaint
            )
            y += 20f
        }

        y += 24f
        if (store.paymentInfo.isNotBlank()) {
            canvas.drawText("Datos de pago: ${store.paymentInfo.take(80)}", 36f, y, labelPaint); y += 18f
        }
        if (store.policies.isNotBlank()) {
            canvas.drawText("Políticas: ${store.policies.take(80)}", 36f, y, labelPaint); y += 18f
        }

        canvas.drawText("Generado con Vitrina · No es factura fiscal", 36f, pageHeight - 36f, labelPaint)

        doc.finishPage(page)

        val dir = File(context.cacheDir, "receipts").apply { if (!exists()) mkdirs() }
        val outFile = File(dir, "comprobante-${order.orderNumber}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    private fun sharePdf(context: Context, file: File, orderNumber: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Comprobante de pedido #$orderNumber (no es factura fiscal).")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            val chooser = Intent.createChooser(intent, "Compartir comprobante PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No hay app disponible para compartir PDF.", Toast.LENGTH_SHORT).show()
        }
    }
}
