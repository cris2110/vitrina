package com.example.data

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import com.example.config.VitrinaConfig
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class QrShareFormat(
    val id: String,
    val label: String,
    val subtitle: String,
    val widthPx: Int,
    val heightPx: Int
) {
    STORY("story", "Historia", "9:16 para Stories", 1080, 1920),
    POST("post", "Post", "4:5 para feed", 1080, 1350),
    PLAIN("plain", "Solo QR", "1:1 para imprimir", 1024, 1024)
}

object QrCodeUtils {

    private fun safeSlug(raw: String): String =
        raw.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "-").trim('-').ifBlank { "tienda" }.take(48)

    /**
     * Garantiza que los módulos oscuros del QR tengan buen contraste sobre fondo blanco para escaneo rápido.
     */
    private fun scanSafeFgColor(fgHex: String): Int {
        val parsed = try {
            Color.parseColor(fgHex)
        } catch (_: Exception) {
            Color.parseColor("#2A1614")
        }
        val lum = ColorUtils.calculateLuminance(parsed)
        return when {
            lum > 0.35 -> ColorUtils.blendARGB(parsed, Color.parseColor("#1A0E0C"), 0.58f)
            lum > 0.22 -> ColorUtils.blendARGB(parsed, Color.parseColor("#1A0E0C"), 0.32f)
            else -> parsed
        }
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512, fgHex: String = "#2A1614"): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val hints = mapOf(
                EncodeHintType.MARGIN to 2,
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val fgColor = scanSafeFgColor(fgHex)
            val bgColor = Color.WHITE
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix.get(x, y)) fgColor else bgColor
                }
            }
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Renderiza una tarjeta visual lista para compartir en Historias, Feed de Instagram o imprimir.
     */
    fun renderShareableQrCard(
        storeName: String,
        storeSlug: String,
        instagramHandle: String,
        brandHex: String,
        format: QrShareFormat,
        highContrastQr: Boolean = false
    ): Bitmap? {
        val url = VitrinaConfig.storeUrl(storeSlug)
        val displayUrl = VitrinaConfig.displayStorePath(storeSlug)
        val cleanName = storeName.trim().ifBlank { "Mi Tienda" }.take(40)
        val cleanHandle = WhatsAppUtils.cleanInstagram(instagramHandle)
        val qrHex = if (highContrastQr) "#1A0E0C" else brandHex

        if (format == QrShareFormat.PLAIN) {
            val qrSize = 860
            val qr = generateQrBitmap(url, qrSize, qrHex) ?: return null
            val out = Bitmap.createBitmap(format.widthPx, format.heightPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(Color.WHITE)
            val left = (format.widthPx - qrSize) / 2f
            val top = (format.heightPx - qrSize) / 2f - 28f
            canvas.drawBitmap(qr, left, top, Paint(Paint.FILTER_BITMAP_FLAG))

            val urlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2A1614")
                textSize = 36f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(displayUrl, format.widthPx / 2f, format.heightPx - 46f, urlPaint)
            return out
        }

        val w = format.widthPx
        val h = format.heightPx
        val isStory = format == QrShareFormat.STORY
        val baseBrand = try {
            Color.parseColor(brandHex)
        } catch (_: Exception) {
            Color.parseColor("#FF6B4A")
        }
        val topTint = ColorUtils.blendARGB(baseBrand, Color.parseColor("#1B0F10"), 0.14f)
        val bottomTint = ColorUtils.blendARGB(baseBrand, Color.parseColor("#3B1618"), 0.56f)
        val softHighlight = ColorUtils.blendARGB(baseBrand, Color.WHITE, 0.52f)

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Fondo degradado de marca
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(topTint, baseBrand, bottomTint),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Manchas suaves decorativas estilo vidrio
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(softHighlight, 58)
        }
        canvas.drawCircle(w * 0.18f, h * 0.16f, w * 0.46f, glowPaint)
        glowPaint.color = ColorUtils.setAlphaComponent(Color.WHITE, 30)
        canvas.drawCircle(w * 0.88f, h * 0.84f, w * 0.42f, glowPaint)

        // Tarjeta blanca central con sombra suave
        val cardWidth = w * 0.84f
        val cardHeight = if (isStory) h * 0.62f else h * 0.78f
        val cardLeft = (w - cardWidth) / 2f
        val cardTop = (h - cardHeight) / 2f - (if (isStory) 24f else 10f)
        val cardRect = RectF(cardLeft, cardTop, cardLeft + cardWidth, cardTop + cardHeight)
        val cardRadius = 64f

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 0, 0, 0)
        }
        val shadowRect = RectF(cardRect).apply { offset(0f, 22f) }
        canvas.drawRoundRect(shadowRect, cardRadius, cardRadius, shadowPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardPaint)

        val cx = w / 2f

        // Encabezado superior fuera de la tarjeta (en Historia)
        if (isStory) {
            val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 40f
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.08f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("CATÁLOGO DIGITAL", cx, cardTop - 84f, tagPaint)
        }

        // Monograma de marca
        val avatarRadius = if (isStory) 74f else 62f
        val avatarCy = cardTop + (if (isStory) 136f else 112f)
        val avatarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = baseBrand
        }
        canvas.drawCircle(cx, avatarCy, avatarRadius, avatarPaint)

        val initials = cleanName.take(2).uppercase().ifBlank { "VT" }
        val initColor = if (ColorUtils.calculateLuminance(baseBrand) > 0.42) Color.parseColor("#1A0E0C") else Color.WHITE
        val initPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = initColor
            textSize = if (isStory) 56f else 48f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val initBounds = Rect()
        initPaint.getTextBounds(initials, 0, initials.length, initBounds)
        canvas.drawText(initials, cx, avatarCy - initBounds.exactCenterY(), initPaint)

        // Nombre de la tienda
        val titleY = avatarCy + avatarRadius + (if (isStory) 76f else 64f)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A1614")
            textSize = if (isStory) 62f else 54f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val clippedName = if (cleanName.length > 22) cleanName.take(20) + "…" else cleanName
        canvas.drawText(clippedName, cx, titleY, titlePaint)

        // Usuario de Instagram o subtítulo
        val handleText = if (cleanHandle.isNotBlank()) "@$cleanHandle" else "Escanea y pide por WhatsApp"
        val handleY = titleY + (if (isStory) 54f else 46f)
        val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = scanSafeFgColor(brandHex)
            textSize = if (isStory) 36f else 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(handleText, cx, handleY, handlePaint)

        // QR centrado dentro de marco suave
        val qrSize = if (isStory) 560 else 490
        val qrBitmap = generateQrBitmap(url, qrSize, qrHex) ?: return null
        val qrTop = handleY + (if (isStory) 62f else 42f)
        val qrLeft = cx - qrSize / 2f
        val framePad = 24f
        val qrFrame = RectF(qrLeft - framePad, qrTop - framePad, qrLeft + qrSize + framePad, qrTop + qrSize + framePad)
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF4F1")
        }
        canvas.drawRoundRect(qrFrame, 40f, 40f, framePaint)
        val frameStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = ColorUtils.setAlphaComponent(baseBrand, 70)
        }
        canvas.drawRoundRect(qrFrame, 40f, 40f, frameStroke)
        canvas.drawBitmap(qrBitmap, qrLeft, qrTop, Paint(Paint.FILTER_BITMAP_FLAG))

        // Instrucción para escanear
        val ctaY = qrFrame.bottom + (if (isStory) 68f else 54f)
        val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4F3531")
            textSize = if (isStory) 34f else 30f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText("Apunta tu cámara para ver productos", cx, ctaY, ctaPaint)

        // Píldora con la dirección web del catálogo
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(baseBrand, 32)
        }
        val urlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = scanSafeFgColor(brandHex)
            textSize = if (isStory) 34f else 30f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val urlWidth = urlPaint.measureText(displayUrl)
        val pillHalfW = (urlWidth / 2f + 44f).coerceAtMost(cardWidth * 0.46f)
        val pillTop = ctaY + 34f
        val pillRect = RectF(cx - pillHalfW, pillTop, cx + pillHalfW, pillTop + 72f)
        canvas.drawRoundRect(pillRect, 100f, 100f, pillPaint)
        val urlBounds = Rect()
        urlPaint.getTextBounds(displayUrl, 0, displayUrl.length, urlBounds)
        canvas.drawText(displayUrl, cx, pillRect.centerY() - urlBounds.exactCenterY(), urlPaint)

        // Pie de página discreto
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 255, 255, 255)
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val footerY = cardRect.bottom + (if (isStory) 94f else 68f)
        canvas.drawText("Creado con ${VitrinaConfig.APP_NAME}", cx, footerY.coerceAtMost(h - 42f), footerPaint)

        return out
    }

    /**
     * Guarda el código QR en la galería del dispositivo mediante MediaStore (sin permisos extra en API 29+).
     */
    suspend fun saveQrToGallery(
        context: Context,
        bitmap: Bitmap,
        storeSlug: String,
        suffix: String = "qr"
    ): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val fileName = "vitrina-${safeSlug(suffix)}-${safeSlug(storeSlug)}-${System.currentTimeMillis()}.png"
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Vitrina")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("No se pudo crear el archivo QR."))

                resolver.openOutputStream(uri)?.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                } ?: return@withContext Result.failure(IllegalStateException("Error al escribir la imagen QR."))

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                Result.success(fileName)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Guarda la imagen temporalmente en cache/qr/ (cubierta por FileProvider) y abre el menú de compartir.
     */
    suspend fun shareQrImage(
        context: Context,
        bitmap: Bitmap,
        storeSlug: String,
        caption: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val qrDir = File(context.cacheDir, "qr").apply { mkdirs() }
            val outFile = File(qrDir, "vitrina-qr-${safeSlug(storeSlug)}.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                clipData = ClipData.newUri(context.contentResolver, "Código QR Vitrina", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Compartir código QR en Instagram").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
