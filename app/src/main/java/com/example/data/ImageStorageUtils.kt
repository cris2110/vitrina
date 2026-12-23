package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageStorageUtils {
    private const val PHOTOS_DIR = "product_photos"
    private const val MAX_DIMENSION = 1024

    val bundledPhotoOptions: List<Pair<String, String>> = listOf(
        "bundled:candle" to "Vela",
        "bundled:earrings" to "Joyería",
        "bundled:linen" to "Bolso"
    )

    fun resolveDrawableRes(photoRef: String?): Int? = when (photoRef) {
        "bundled:candle" -> R.drawable.img_product_candle
        "bundled:earrings" -> R.drawable.img_product_earrings
        "bundled:linen" -> R.drawable.img_product_linen
        else -> null
    }

    fun resolveCoilModel(photoRef: String?): Any? {
        if (photoRef.isNullOrBlank()) return null
        val drawableRes = resolveDrawableRes(photoRef)
        if (drawableRes != null) return drawableRes
        if (photoRef.startsWith("http://") || photoRef.startsWith("https://")) return photoRef
        val file = File(photoRef)
        return if (file.exists()) file else null
    }

    /**
     * Comprime y recorta la foto seleccionada (Photo Picker) en formato WebP 4:5 dentro de filesDir.
     * No requiere permisos de almacenamiento y mantiene cada imagen liviana.
     */
    suspend fun compressAndSavePhoto(context: Context, sourceUri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(sourceUri)
                    ?: return@withContext Result.failure(IllegalStateException("No se pudo leer la imagen."))
                val original = inputStream.use { BitmapFactory.decodeStream(it) }
                    ?: return@withContext Result.failure(IllegalStateException("Formato de imagen inválido."))

                val cropped = cropToFourFive(original)
                val scaled = scaleDown(cropped, MAX_DIMENSION)

                val dir = File(context.filesDir, PHOTOS_DIR).apply { if (!exists()) mkdirs() }
                val ext = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) "webp" else "jpg"
                val outFile = File(dir, "prod_${UUID.randomUUID()}.$ext")

                FileOutputStream(outFile).use { fos ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        scaled.compress(Bitmap.CompressFormat.WEBP_LOSSY, 82, fos)
                    } else {
                        scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos)
                    }
                }

                if (scaled !== cropped) scaled.recycle()
                if (cropped !== original) cropped.recycle()
                original.recycle()

                Result.success(outFile.absolutePath)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun cropToFourFive(src: Bitmap): Bitmap {
        val targetRatio = 4f / 5f
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        return if (srcRatio > targetRatio) {
            val newW = (src.height * targetRatio).toInt().coerceAtLeast(1)
            val x = ((src.width - newW) / 2).coerceAtLeast(0)
            Bitmap.createBitmap(src, x, 0, newW, src.height)
        } else {
            val newH = (src.width / targetRatio).toInt().coerceAtLeast(1)
            val y = ((src.height - newH) / 2).coerceAtLeast(0)
            Bitmap.createBitmap(src, 0, y, src.width, newH)
        }
    }

    private fun scaleDown(src: Bitmap, maxDim: Int): Bitmap {
        val largest = maxOf(src.width, src.height)
        if (largest <= maxDim) return src
        val ratio = maxDim.toFloat() / largest.toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    suspend fun decodeBitmapForAi(context: Context, sourceUri: Uri, maxDim: Int = 960): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val stream = context.contentResolver.openInputStream(sourceUri) ?: return@withContext null
                val raw = stream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
                val scaled = scaleDown(raw, maxDim)
                if (scaled !== raw) raw.recycle()
                scaled
            } catch (_: Exception) {
                null
            }
        }
}
