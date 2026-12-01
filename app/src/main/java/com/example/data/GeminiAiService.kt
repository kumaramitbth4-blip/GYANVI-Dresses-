package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiAiService"
const val GEMINI_DEFAULT_MODEL = "gemini-3.8-flash"
private const val GEMINI_TIMEOUT_MS = 60_000L
private const val MAX_INLINE_IMAGE_DIM_PX = 1024

sealed interface GeminiUiState {
    data object Idle : GeminiUiState
    data object Loading : GeminiUiState
    data class Streaming(val text: String) : GeminiUiState
    data class Success(val text: String) : GeminiUiState
    data class Error(val message: String) : GeminiUiState
}

data class GeneratedProductCopy(
    val description: String,
    val highlights: List<String>,
    val stylingTip: String
) {
    fun toFormattedProductDescription(): String {
        val bullets = highlights.filter { it.isNotBlank() }.joinToString("\n") { "• $it" }
        return buildString {
            append(description.trim())
            if (bullets.isNotBlank()) {
                append("\n\nKey Highlights:\n")
                append(bullets)
            }
            if (stylingTip.isNotBlank()) {
                append("\n\nStyle Tip: ")
                append(stylingTip.trim())
            }
        }
    }
}

object GeminiAiService {
    private val stylistModel by lazy {
        Firebase.ai.generativeModel(modelName = GEMINI_DEFAULT_MODEL)
    }

    private val productCopySchema = Schema.obj(
        properties = mapOf(
            "description" to Schema.string(
                description = "Engaging 2-3 sentence e-commerce product description for an Indian fashion boutique"
            ),
            "highlights" to Schema.array(
                items = Schema.string(),
                description = "3 concise bullet highlights covering fabric, fit, and occasion"
            ),
            "stylingTip" to Schema.string(
                description = "1 short styling or pairing suggestion for footwear or jewellery"
            )
        ),
        optionalProperties = listOf("stylingTip")
    )

    private val productCopyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GEMINI_DEFAULT_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = productCopySchema
            }
        )
    }

    fun buildStylistPrompt(
        userQuestion: String,
        storeName: String,
        catalogProducts: List<ProductEntity>,
        preferredLanguage: String = "English"
    ): String {
        val catalogLines = catalogProducts
            .filter { it.status == "ACTIVE" }
            .take(15)
            .joinToString("\n") { p ->
                "- ${p.name} | Cat: ${p.categoryName}/${p.subcategoryName} | Color: ${p.colourName} | Fabric: ${p.fabricMaterial} | Price: ₹${p.price.toInt()} | Sizes: ${p.sizeName}"
            }

        return buildString {
            appendLine("You are the personal AI Fashion Stylist for $storeName, an Indian ethnic & modern clothing boutique.")
            appendLine("Answer helpfully, concisely, and warmly. Match the customer's language style (Hindi/Hinglish/English; preferred app language: $preferredLanguage).")
            appendLine("When recommending dresses, prioritize matching items from our live catalog below with exact price in ₹ and color/size options.")
            if (catalogLines.isNotBlank()) {
                appendLine()
                appendLine("Live Store Catalog:")
                appendLine(catalogLines)
            }
            appendLine()
            appendLine("Customer Question:")
            appendLine(userQuestion.trim())
        }
    }

    fun streamStylistAdvice(prompt: String, image: Bitmap?): Flow<String> {
        val inputContent = content {
            if (image != null) {
                image(image)
            }
            text(prompt)
        }
        return stylistModel.generateContentStream(inputContent)
            .mapNotNull { chunk -> chunk.text?.takeIf { it.isNotEmpty() } }
    }

    suspend fun generateStructuredProductCopy(
        name: String,
        category: String,
        subcategory: String,
        colour: String,
        fabric: String,
        priceInr: Double
    ): GeneratedProductCopy {
        val prompt = buildString {
            appendLine("Write compelling boutique product copy for an Indian apparel marketplace.")
            appendLine("Product Name: ${name.trim()}")
            appendLine("Category: $category / $subcategory")
            appendLine("Colour: ${colour.ifBlank { "Classic" }}")
            appendLine("Fabric: ${fabric.ifBlank { "Rayon" }}")
            appendLine("Price: ₹${priceInr.toInt()}")
        }

        val response = withTimeout(GEMINI_TIMEOUT_MS) {
            productCopyModel.generateContent(prompt)
        }
        val jsonString = response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Model returned an empty JSON response.")

        val json = JSONObject(jsonString)
        val description = json.getString("description")
        val highlightsArray = json.optJSONArray("highlights")
        val highlights = if (highlightsArray != null) {
            (0 until highlightsArray.length()).mapNotNull { idx ->
                highlightsArray.optString(idx).takeIf { it.isNotBlank() }
            }
        } else {
            emptyList()
        }
        val stylingTip = json.optString("stylingTip", "")
        return GeneratedProductCopy(
            description = description,
            highlights = highlights,
            stylingTip = stylingTip
        )
    }

    suspend fun decodeScaledBitmapForGemini(context: Context, uri: Uri): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val srcW = bounds.outWidth
                val srcH = bounds.outHeight
                if (srcW <= 0 || srcH <= 0) return@withContext null

                var sampleSize = 1
                while (srcW / sampleSize > MAX_INLINE_IMAGE_DIM_PX || srcH / sampleSize > MAX_INLINE_IMAGE_DIM_PX) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext null

                val maxSide = maxOf(decoded.width, decoded.height)
                if (maxSide <= MAX_INLINE_IMAGE_DIM_PX) {
                    decoded
                } else {
                    val scale = MAX_INLINE_IMAGE_DIM_PX.toFloat() / maxSide.toFloat()
                    val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                    val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode picked image for Gemini", e)
                null
            }
        }
}
