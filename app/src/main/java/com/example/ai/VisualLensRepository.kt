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

private val ALL_PACOO_CATEGORIES = listOf(
    "Elettronica",
    "Calzature",
    "Abbigliamento",
    "Sport",
    "Casa",
    "Alimentari",
    "Bellezza",
    "Accessori",
    "Salute & Farmacia",
    "Bambini & Giochi",
    "Animali",
    "Bricolage & Giardino",
    "Libri & Cartoleria",
    "Gioielli & Orologi",
    "Ottica",
    "Auto & Moto",
    "Fiori & Piante",
    "Musica & Hobby"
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

data class MerchantProductDraft(
    val productName: String,
    val model: String,
    val category: String,
    val description: String,
    val estimatedFullPriceEur: Double,
    val suggestedOfferPriceEur: Double,
    val detectedColors: List<String>,
    val sizePreset: String,
    val suggestedSizes: List<String>,
    val tags: List<String>
) {
    fun toJsonString(): String {
        return JSONObject().apply {
            put("productName", productName)
            put("model", model)
            put("category", category)
            put("description", description)
            put("estimatedFullPriceEur", estimatedFullPriceEur)
            put("suggestedOfferPriceEur", suggestedOfferPriceEur)
            put("detectedColors", JSONArray(detectedColors))
            put("sizePreset", sizePreset)
            put("suggestedSizes", JSONArray(suggestedSizes))
            put("tags", JSONArray(tags))
        }.toString()
    }
}

interface VisualLensRepository {
    suspend fun analyzeProductPhoto(
        bitmap: Bitmap,
        languageCode: String = "it"
    ): VisualLensResult

    suspend fun generateMerchantProductDraft(
        bitmap: Bitmap,
        languageCode: String = "it"
    ): MerchantProductDraft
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
                values = ALL_PACOO_CATEGORIES,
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

    private val merchantDraftSchema: Schema = Schema.obj(
        properties = mapOf(
            "productName" to Schema.string(
                description = "Catchy commercial product title ready for a local retail store listing in Italian (e.g., 'Sneakers Nike Pegasus 41 Running', 'Giacca Antivento Urban Impermeabile')"
            ),
            "model" to Schema.string(
                description = "Concise model name or SKU/article code inferred from the item or tag (e.g., 'PEG41-BLK', 'MOKA-6TZ')"
            ),
            "category" to Schema.enumeration(
                values = ALL_PACOO_CATEGORIES,
                description = "Exact matching PACOO category"
            ),
            "description" to Schema.string(
                description = "Persuasive 2-3 sentence Italian sales description tailored for local in-store pickup, highlighting quality, immediate availability in shop, and limited-time flash offer appeal"
            ),
            "estimatedFullPriceEur" to Schema.double(
                description = "Realistic Italian retail list price in EUR (positive number, e.g. 89.90 or 129.00)"
            ),
            "suggestedOfferPriceEur" to Schema.double(
                description = "Suggested flash-offer discounted price in EUR, roughly 25% lower than estimatedFullPriceEur"
            ),
            "detectedColors" to Schema.array(
                items = Schema.string(),
                description = "1 to 3 primary colors detected in the photo, preferring these Italian names when close: Nero, Bianco, Blu Navy, Indigo, Corallo, Verde Bosco, Sabbia, Grigio Titanio"
            ),
            "sizePreset" to Schema.enumeration(
                values = listOf("none", "apparel", "shoes"),
                description = "Use 'shoes' for footwear, 'apparel' for clothing/wearables with XS-XL sizes, or 'none' for non-sized products"
            ),
            "suggestedSizes" to Schema.array(
                items = Schema.string(),
                description = "Suggested available sizes: subset of ['38','39','40','41','42','43','44','45'] for shoes, subset of ['XS','S','M','L','XL'] for apparel, or empty array for none"
            ),
            "tags" to Schema.array(
                items = Schema.string(),
                description = "4 to 6 lowercase Italian search tags (brand, material, style, occasion)"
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

    private fun merchantDraftConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = merchantDraftSchema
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

    private val primaryDraftModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = merchantDraftConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackDraftModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = merchantDraftConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun extractJsonObjectString(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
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
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(LENS_PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(LENS_TAG, "Primary model timed out after ${LENS_PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                throw e
            }
            Log.w(LENS_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(LENS_FALLBACK_TIMEOUT_MS) { block(fallback) }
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
                PACOO catalog categories are strictly: ${ALL_PACOO_CATEGORIES.joinToString(", ")}.
                Common brands in PACOO include Apple, Samsung, Sony, Garmin, Bose, JBL, Marshall, Nintendo, Dyson, Nike, Adidas, ASICS, New Balance, Salomon, Veja, The North Face, Patagonia, K-Way, Levi's, Lacoste, Ralph Lauren, De'Longhi, Bialetti, Zafferano, Smeg, Le Creuset, Acqua di Parma, La Roche-Posay, Ray-Ban, Furla, Piquadro, Eastpak, Babolat, Wilson, Manduka, Illy, Lavazza, Barilla, Parmigiano, Olio EVO.
                Respond in $langName for productTitle and visualSummary, keeping category strictly one of the enum values above.
                Include helpful Italian and English product-type keywords so similar items match reliably even if the exact brand is not in stock.
                """.trimIndent()
            )
        }

        val rawJson = runWithFallback(primaryModel, fallbackModel) { model ->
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

        val json = JSONObject(extractJsonObjectString(rawJson))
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

    override suspend fun generateMerchantProductDraft(
        bitmap: Bitmap,
        languageCode: String
    ): MerchantProductDraft {
        val prompt = content {
            image(bitmap)
            text(
                """
                Sei l'assistente AI di PACOO Local Shopping per i negozianti italiani.
                Analizza questa foto (prodotto o cartellino) e compila automaticamente una scheda prodotto pronta per essere pubblicata come offerta lampo locale in negozio.
                Regole obbligatorie:
                1. productName: nome commerciale chiaro, completo e invitante in italiano.
                2. model: modello o codice articolo sintetico (se visibile sul cartellino usalo, altrimenti creane uno pulito).
                3. category: scegli ESATTAMENTE una tra: ${ALL_PACOO_CATEGORIES.joinToString(", ")}.
                4. description: 2-3 frasi persuasive in italiano orientate al ritiro immediato in negozio (evidenzia qualità, disponibilità limitata / ultimi pezzi e convenienza dell'offerta lampo locale).
                5. estimatedFullPriceEur: stima realistica del prezzo pieno di listino in negozio in Euro (se il prezzo è visibile sul cartellino usa quello).
                6. suggestedOfferPriceEur: prezzo scontato consigliato circa -25% rispetto a estimatedFullPriceEur (arrotondato in modo commerciale, es. .90 o intero).
                7. detectedColors: 1-3 colori principali rilevati nella foto (preferisci i nomi: Nero, Bianco, Blu Navy, Indigo, Corallo, Verde Bosco, Sabbia, Grigio Titanio).
                8. sizePreset & suggestedSizes: se è una calzatura usa 'shoes' con taglie es. ['40','41','42','43']; se è abbigliamento usa 'apparel' con taglie es. ['S','M','L']; altrimenti 'none' e array vuoto.
                9. tags: 4-6 parole chiave in minuscolo utili per la ricerca locale.
                """.trimIndent()
            )
        }

        val rawJson = runWithFallback(primaryDraftModel, fallbackDraftModel) { model ->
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
            throw IllegalStateException("Risposta AI vuota. Riprova con una foto più nitida del prodotto.")
        }

        val json = JSONObject(extractJsonObjectString(rawJson))
        val rawFull = json.optDouble("estimatedFullPriceEur", 79.90).let { if (it.isNaN() || it <= 1.0) 79.90 else it }
        val fullRounded = kotlin.math.round(rawFull * 100.0) / 100.0
        val defaultOffer = kotlin.math.round(fullRounded * 0.75 * 100.0) / 100.0
        val rawOffer = json.optDouble("suggestedOfferPriceEur", defaultOffer)
        val offerRounded = if (rawOffer.isNaN() || rawOffer <= 0.5 || rawOffer >= fullRounded) {
            defaultOffer
        } else {
            kotlin.math.round(rawOffer * 100.0) / 100.0
        }

        val colorsArr = json.optJSONArray("detectedColors") ?: JSONArray()
        val sizesArr = json.optJSONArray("suggestedSizes") ?: JSONArray()
        val tagsArr = json.optJSONArray("tags") ?: JSONArray()
        val rawCat = json.optString("category").trim()
        val safeCat = if (rawCat in ALL_PACOO_CATEGORIES) rawCat else "Abbigliamento"
        val rawPreset = json.optString("sizePreset").trim().lowercase()
        val safePreset = if (rawPreset in listOf("none", "apparel", "shoes")) rawPreset else "none"

        val draft = MerchantProductDraft(
            productName = json.optString("productName").trim().ifBlank { "Prodotto in Offerta Locale" },
            model = json.optString("model").trim().ifBlank { "MOD-${(100..999).random()}" },
            category = safeCat,
            description = json.optString("description").trim().ifBlank {
                "Articolo selezionato disponibile subito in negozio. Ultimi pezzi in offerta lampo locale: passa a vederlo e ritiralo oggi stesso senza attese di spedizione."
            },
            estimatedFullPriceEur = fullRounded,
            suggestedOfferPriceEur = offerRounded,
            detectedColors = (0 until colorsArr.length()).mapNotNull { colorsArr.optString(it).trim().ifBlank { null } }.distinct().take(3),
            sizePreset = safePreset,
            suggestedSizes = (0 until sizesArr.length()).mapNotNull { sizesArr.optString(it).trim().ifBlank { null } }.distinct().take(6),
            tags = (0 until tagsArr.length()).mapNotNull { tagsArr.optString(it).trim().lowercase().ifBlank { null } }.distinct().take(6)
        )

        if (BuildConfig.DEBUG) {
            Log.d(LENS_TAG, "Merchant AI Auto-Fill: ${draft.productName} [${draft.category}] ${draft.estimatedFullPriceEur}€ -> ${draft.suggestedOfferPriceEur}€")
        }
        return draft
    }
}
