package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.BuildConfig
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
import org.json.JSONArray
import org.json.JSONObject

private const val LENS_TAG = "VisualLensRepository"
private const val LENS_PRIMARY_TIMEOUT_MS = 25_000L
private const val LENS_FALLBACK_TIMEOUT_MS = 35_000L

private val LENS_TRANSIENT_STATUS = Regex("\\b(?:429|503|504)\\b")
private val LENS_NON_TRANSIENT_STATUS = Regex("\\b(?:400|401|403)\\b")
private val LENS_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class VisualLensResult(
    val productTitle: String,
    val brand: String,
    val model: String,
    val category: String,
    val colors: List<String>,
    val keywords: List<String>,
    val visualSummary: String,
    val confidence: String
) {
    fun toJsonString(): String {
        return JSONObject().apply {
            put("productTitle", productTitle)
            put("brand", brand)
            put("model", model)
            put("category", category)
            put("colors", JSONArray(colors))
            put("keywords", JSONArray(keywords))
            put("visualSummary", visualSummary)
            put("confidence", confidence)
        }.toString()
    }
}

interface VisualLensRepository {
    suspend fun analyzeProductPhoto(
        bitmap: Bitmap,
        languageCode: String = "it"
    ): VisualLensResult
}

class FirebaseVisualLensRepository : VisualLensRepository {

    private val lensSchema: Schema = Schema.obj(
        properties = mapOf(
            "productTitle" to Schema.string(
                description = "Specific commercial product name or concise item title in the requested language (e.g., 'Apple AirPods Pro 2', 'Sneakers da running Nike', 'Caffettiera Moka Bialetti')"
            ),
            "brand" to Schema.string(
                description = "Recognized brand name if visible or strongly identifiable, otherwise empty string"
            ),
            "model" to Schema.string(
                description = "Recognized model/line name if identifiable, otherwise empty string"
            ),
            "category" to Schema.enumeration(
                values = listOf(
                    "Elettronica",
                    "Calzature",
                    "Abbigliamento",
                    "Sport",
                    "Casa",
                    "Bellezza",
                    "Accessori",
                    "Alimentari"
                ),
                description = "Best matching PACOO product category"
            ),
            "colors" to Schema.array(
                items = Schema.string(),
                description = "1 to 3 primary colors of the photographed product in Italian"
            ),
            "keywords" to Schema.array(
                items = Schema.string(),
                description = "8 to 14 lowercase search keywords and synonyms in Italian and English (product type, brand, model, material, usage, similar items) for matching a local retail catalog"
            ),
            "visualSummary" to Schema.string(
                description = "One clear, concise sentence describing the photographed item in the requested language"
            ),
            "confidence" to Schema.enumeration(
                values = listOf("high", "medium", "low"),
                description = "Confidence level of visual product identification"
            )
        )
    )

    private fun lensConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = lensSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = lensConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = lensConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || LENS_NON_TRANSIENT_STATUS.containsMatchIn(msg)) {
                return false
            }
            return LENS_TRANSIENT_STATUS.containsMatchIn(msg) ||
                LENS_TRANSIENT_PHRASES.any { phrase -> phrase in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(LENS_PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(LENS_TAG, "Primary Lens model timed out after ${LENS_PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                throw e
            }
            Log.w(LENS_TAG, "Primary Lens model hit transient error; falling back", e)
        }
        return withTimeout(LENS_FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    override suspend fun analyzeProductPhoto(
        bitmap: Bitmap,
        languageCode: String
    ): VisualLensResult {
        val langName = when (languageCode.lowercase().take(2)) {
            "es" -> "Spanish"
            "pt" -> "Portuguese"
            "pl" -> "Polish"
            "ro" -> "Romanian"
            else -> "Italian"
        }

        val prompt = content {
            image(bitmap)
            text(
                """
                Act as PACOO Lens (a Google Lens-style visual shopping scanner).
                Examine the main physical product shown in this photo so we can find the exact product or visually similar alternatives inside the PACOO local retail catalog.
                PACOO catalog categories are strictly: Elettronica, Calzature, Abbigliamento, Sport, Casa, Bellezza, Accessori, Alimentari.
                Common brands in PACOO include Apple, Samsung, Sony, Garmin, Bose, JBL, Marshall, Nintendo, Dyson, Nike, Adidas, ASICS, New Balance, Salomon, Veja, The North Face, Patagonia, K-Way, Levi's, Lacoste, Ralph Lauren, De'Longhi, Bialetti, Zafferano, Smeg, Le Creuset, Acqua di Parma, La Roche-Posay, Ray-Ban, Furla, Piquadro, Eastpak, Babolat, Wilson, Manduka, Illy, Lavazza, Barilla, Parmigiano, Olio EVO.
                Respond in $langName for productTitle and visualSummary, keeping category strictly one of the 8 enum values above.
                Include helpful Italian and English product-type keywords (e.g., "cuffie", "headphones", "sneakers", "scarpe", "giacca", "zaino", "caffettiera", "occhiali", "profumo", "smartwatch", "smartphone") so similar items match reliably even if the exact brand is not in stock.
                """.trimIndent()
            )
        }

        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Analisi visiva vuota. Riprova inquadrando meglio il prodotto.")
        }

        val json = JSONObject(rawJson)
        val colorsArr = json.optJSONArray("colors") ?: JSONArray()
        val keywordsArr = json.optJSONArray("keywords") ?: JSONArray()

        val result = VisualLensResult(
            productTitle = json.optString("productTitle").ifBlank { "Prodotto rilevato" },
            brand = json.optString("brand").trim(),
            model = json.optString("model").trim(),
            category = json.optString("category").ifBlank { "Elettronica" },
            colors = (0 until colorsArr.length()).mapNotNull { colorsArr.optString(it).trim().ifBlank { null } },
            keywords = (0 until keywordsArr.length()).mapNotNull { keywordsArr.optString(it).trim().lowercase().ifBlank { null } }.distinct(),
            visualSummary = json.optString("visualSummary").trim(),
            confidence = json.optString("confidence").ifBlank { "medium" }
        )

        if (BuildConfig.DEBUG) {
            Log.d(LENS_TAG, "PACOO Lens identified: ${result.productTitle} [${result.category}] (${result.keywords.size} keywords)")
        }
        return result
    }
}
