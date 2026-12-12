package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.MerchantProductDraft
import com.example.ai.VisualLensResult
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Pacoo branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Pacoo", appName)
    }

    @Test
    fun `bundled PWA asset contains all core merchant and client features`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val html = context.assets.open("index.html").bufferedReader(Charsets.UTF_8).use { it.readText() }

        // 1. Magic AI Product Auto-Fill
        assertTrue(html.contains("Scatta o Carica Foto → Compila Tutto con AI"))
        assertTrue(html.contains("Analisi immagine e riconoscimento prodotto in corso..."))
        assertTrue(html.contains("window.triggerMerchantMagicAi"))
        assertTrue(html.contains("window.pacooMerchantAiFillResult"))
        assertTrue(html.contains("window.pacooMerchantAiFillError"))

        // 2. Pricing, Founders Program, 60-Day Guarantee & ROI Calculator
        assertTrue(html.contains("monthly: 29"))
        assertTrue(html.contains("monthly: 69"))
        assertFalse("Stale Gold 49€ monthly price must not remain", html.contains("monthly: 49"))
        assertTrue(html.contains("74 / \${totalSpots} posti rimasti") || html.contains("foundersSpotsLeft: 74"))
        assertTrue(html.contains("12 Mesi Platinum Gratis + 19 €/mese bloccati a vita"))
        assertTrue(html.contains("Garanzia Soddisfatto o Rimborsato 60 Giorni"))
        assertTrue(html.contains("Attiva Gold o Platinum senza rischi: se nei primi 60 giorni non ricevi almeno 10 visite o richieste di prenotazione dalla mappa di zona, ti rimborsiamo il 100% dell'abbonamento con un clic."))
        assertTrue(html.contains("Scontrino medio del tuo negozio (€):"))
        assertTrue(html.contains("window.updateMerchantRoiTicket"))

        // 3. Warehouse-clearing & 0% commission copywriting
        assertTrue(html.contains("Trasforma il fine serie e le taglie rimaste in incassi immediati in cassa – Zero commissioni sulle vendite."))
        assertTrue(html.contains("Svuota il Magazzino"))
        assertTrue(html.contains("100% Incasso in Cassa"))
        assertTrue(html.contains("10 Secondi con l'AI"))

        // 4. Existing features preserved (WebP <= 80KB, pagination, lazy loading, version 1.02)
        assertTrue(html.contains("PRODUCT_PHOTO_MAX_BYTES = 80 * 1024"))
        assertTrue(html.contains("CLIENT_PAGE_SIZE = 12"))
        assertTrue(html.contains("loading=\"lazy\""))
        assertTrue(html.contains("PACOO_SITE_VERSION = '1.02'"))
    }

    @Test
    fun `merchant AI product draft serializes cleanly to JSON`() {
        val draft = MerchantProductDraft(
            productName = "Sneakers Running Carbon",
            model = "RUN-2026",
            category = "Calzature",
            description = "Ultimi numeri disponibili subito in negozio.",
            estimatedFullPriceEur = 120.0,
            suggestedOfferPriceEur = 89.90,
            detectedColors = listOf("Nero", "Bianco"),
            sizePreset = "shoes",
            suggestedSizes = listOf("41", "42", "43"),
            tags = listOf("running", "sneakers", "ultimi-numeri")
        )
        val json = JSONObject(draft.toJsonString())
        assertEquals("Sneakers Running Carbon", json.getString("productName"))
        assertEquals("Calzature", json.getString("category"))
        assertEquals(120.0, json.getDouble("estimatedFullPriceEur"), 0.001)
        assertEquals(89.90, json.getDouble("suggestedOfferPriceEur"), 0.001)
        assertEquals("shoes", json.getString("sizePreset"))
        assertEquals(3, json.getJSONArray("suggestedSizes").length())
    }

    @Test
    fun `visual lens result serializes cleanly to JSON`() {
        val result = VisualLensResult(
            productTitle = "Giacca Urban Antivento",
            brand = "K-Way",
            model = "CLAUDE-26",
            category = "Abbigliamento",
            colors = listOf("Blu Navy"),
            keywords = listOf("giacca", "antivento", "impermeabile"),
            visualSummary = "Giacca leggera impermeabile blu navy.",
            confidence = "high"
        )
        val json = JSONObject(result.toJsonString())
        assertEquals("Giacca Urban Antivento", json.getString("productTitle"))
        assertEquals("Abbigliamento", json.getString("category"))
        assertEquals("high", json.getString("confidence"))
    }
}
