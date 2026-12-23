package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.config.VitrinaConfig
import com.example.data.AiImportDraft
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "InstagramImportAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

/**
 * Extrae borradores estructurados de productos desde texto e imagen de una publicación
 * usando Firebase AI Logic (sin API key en cliente, con App Check y failover automático).
 */
class InstagramImportService {

    private val draftSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Nombre comercial corto del producto en español"),
            "description" to Schema.string(description = "Descripción atractiva y fiel al texto/foto sin inventar datos"),
            "detectedPrice" to Schema.double(
                description = "Precio numérico exacto mencionado en el texto o imagen; null si no aparece",
                nullable = true
            ),
            "category" to Schema.string(
                description = "Una categoría sugerida (Velas, Joyería, Ropa, Accesorios, Cosméticos, Pastelería, Decoración, Plantas, Otros)"
            ),
            "suggestedVariants" to Schema.array(
                items = Schema.string(),
                description = "Tallas, colores o presentaciones explícitamente mencionadas"
            ),
            "tags" to Schema.array(
                items = Schema.string(),
                description = "Etiquetas breves relevantes (máximo 3, ej. Nuevo, Oferta, Más vendido)"
            ),
            "reviewFlags" to Schema.array(
                items = Schema.string(),
                description = "Lista de datos faltantes o dudosos que el vendedor debe revisar (ej. Precio no indicado, Stock no indicado, Materiales no confirmados)"
            )
        ),
        optionalProperties = listOf("detectedPrice")
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = draftSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun extractDraftFromPost(
        caption: String,
        photoRef: String?,
        bitmap: Bitmap?,
        currencyCode: String
    ): Result<AiImportDraft> {
        return try {
            val cleanCaption = caption.trim()
            require(cleanCaption.isNotEmpty() || bitmap != null) {
                "Pega el texto de la publicación o selecciona una imagen."
            }

            val instruction = buildString {
                append("Eres un asistente para vendedores de Instagram en Latinoamérica. ")
                append("Convierte esta publicación en un borrador de producto para un catálogo digital (moneda de la tienda: $currencyCode). ")
                append("REGLAS ESTRICTAS: NUNCA inventes precios, medidas, materiales, tallas ni stock. ")
                append("Si el precio no aparece claramente, deja detectedPrice en null y agrega 'Precio' a reviewFlags. ")
                append("Si faltan tallas/colores, materiales, medidas o stock, agrega el elemento faltante a reviewFlags. ")
                append("Categorías sugeridas: ${VitrinaConfig.defaultCategories.joinToString(", ")}. ")
                if (cleanCaption.isNotBlank()) {
                    append("\n\nTexto de la publicación:\n$cleanCaption")
                } else {
                    append("\n\nNo se incluyó texto; analiza únicamente la imagen.")
                }
            }

            val promptContent = content {
                if (bitmap != null) {
                    image(bitmap)
                }
                text(instruction)
            }

            val rawJson = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("La IA devolvió una respuesta vacía."))
            }

            val json = JSONObject(rawJson)
            val name = json.optString("name").trim().ifBlank { "Producto sin título" }.take(80)
            val description = json.optString("description").trim().take(500)
            val detectedPrice = if (json.has("detectedPrice") && !json.isNull("detectedPrice")) {
                json.optDouble("detectedPrice").takeIf { !it.isNaN() && it >= 0.0 }
            } else {
                null
            }
            val category = json.optString("category").trim()
                .takeIf { it in VitrinaConfig.defaultCategories } ?: "Otros"

            val variants = json.optJSONArray("suggestedVariants")?.let { arr ->
                (0 until arr.length()).mapNotNull { idx ->
                    arr.optString(idx).trim().takeIf { it.isNotEmpty() }?.take(40)
                }.distinct().take(10)
            }.orEmpty()

            val tags = json.optJSONArray("tags")?.let { arr ->
                (0 until arr.length()).mapNotNull { idx ->
                    arr.optString(idx).trim().takeIf { it in VitrinaConfig.productTagOptions }
                }.distinct().take(3)
            }.orEmpty()

            val flags = json.optJSONArray("reviewFlags")?.let { arr ->
                (0 until arr.length()).mapNotNull { idx ->
                    arr.optString(idx).trim().takeIf { it.isNotEmpty() }
                }.distinct().take(6)
            }.orEmpty().toMutableList()

            if (detectedPrice == null && flags.none { it.contains("precio", ignoreCase = true) }) {
                flags.add(0, "Precio no detectado")
            }

            Result.success(
                AiImportDraft(
                    id = UUID.randomUUID().toString(),
                    caption = cleanCaption,
                    photoRef = photoRef,
                    name = name,
                    description = description,
                    detectedPrice = detectedPrice,
                    category = category,
                    suggestedVariants = variants,
                    tags = tags,
                    reviewFlags = flags,
                    approved = true
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI import timed out", e)
            Result.failure(IllegalStateException("La importación tardó demasiado. Intenta de nuevo."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI import failed", e)
            Result.failure(e)
        }
    }
}
