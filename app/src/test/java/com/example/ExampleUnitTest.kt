package com.example

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Local JVM verification tests covering PACOO PWA asset integrity, pricing,
 * AI auto-fill handlers, guarantee copy, and warehouse-clearing messaging.
 */
class ExampleUnitTest {

    private fun loadIndexHtml(): String {
        val candidates = listOf(
            File("../index.html"),
            File("index.html"),
            File("src/main/assets/index.html")
        )
        val file = candidates.firstOrNull { it.exists() && it.isFile }
            ?: error("index.html not found in expected paths: ${candidates.map { it.absolutePath }}")
        return file.readText(Charsets.UTF_8)
    }

    @Test
    fun `pwa html contains valid magic AI photo autofill flow`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("Scatta o Carica Foto → Compila Tutto con AI"))
        assertTrue(html.contains("Analisi immagine e riconoscimento prodotto in corso..."))
        assertTrue(html.contains("window.triggerMerchantMagicAi"))
        assertTrue(html.contains("window.handleMagicAiPhotoFile"))
        assertTrue(html.contains("window.pacooMerchantAiPhotoReady"))
        assertTrue(html.contains("window.pacooMerchantAiFillResult"))
        assertTrue(html.contains("window.pacooMerchantAiFillError"))
        assertTrue(html.contains("window.pacooMerchantAiCancelled"))
        assertTrue(html.contains("generateItalianEan13()"))
    }

    @Test
    fun `pwa html enforces updated pricing founders program 60 day guarantee and ROI calculator`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("monthly: 29"))
        assertTrue(html.contains("monthly: 69"))
        assertFalse("Stale Gold 49€ monthly price must not remain", html.contains("monthly: 49"))
        assertFalse("Stale Gold 49 € display string must not remain", html.contains("Valore 49 €"))
        assertTrue(html.contains("foundersSpotsLeft: 74"))
        assertTrue(html.contains("12 Mesi Platinum Gratis + 19 €/mese bloccati a vita"))
        assertTrue(html.contains("Garanzia Soddisfatto o Rimborsato 60 Giorni"))
        assertTrue(
            html.contains(
                "Attiva Gold o Platinum senza rischi: se nei primi 60 giorni non ricevi almeno 10 visite o richieste di prenotazione dalla mappa di zona, ti rimborsiamo il 100% dell'abbonamento con un clic."
            )
        )
        assertTrue(html.contains("Scontrino medio del tuo negozio (€):"))
        assertTrue(html.contains("window.updateMerchantRoiTicket"))
        assertTrue(html.contains("data-roi-preset="))
    }

    @Test
    fun `pwa html enforces warehouse clearing copywriting and preserves performance features`() {
        val html = loadIndexHtml()
        assertTrue(
            html.contains(
                "Trasforma il fine serie e le taglie rimaste in incassi immediati in cassa – Zero commissioni sulle vendite."
            )
        )
        assertTrue(
            html.contains(
                "Non regalare margine ai marketplace online: metti in offerta lampo i prodotti fermi a scaffale, attira i clienti del quartiere direttamente in negozio e riporta il prezzo al listino in automatico allo scadere del timer."
            )
        )
        assertTrue(html.contains("Svuota il Magazzino"))
        assertTrue(html.contains("100% Incasso in Cassa"))
        assertTrue(html.contains("10 Secondi con l'AI"))
        assertTrue(html.contains("PRODUCT_PHOTO_MAX_BYTES = 80 * 1024"))
        assertTrue(html.contains("CLIENT_PAGE_SIZE = 12"))
        assertTrue(html.contains("loading=\"lazy\""))
        assertTrue(html.contains("PACOO_SITE_VERSION = '1.02'"))
    }

    @Test
    fun `all 18 categories have dedicated shops catalog pools and products`() {
        val html = loadIndexHtml()
        val expectedCategories = listOf(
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

        val seedShopsStart = html.indexOf("function createSeedShops()")
        val capitalsStart = html.indexOf("const ITALIAN_CAPITALS = [", seedShopsStart)
        val seedShopsBlock = html.substring(seedShopsStart, capitalsStart)

        val templatesStart = html.indexOf("const CAPITAL_SHOP_TEMPLATES = [")
        val poolStart = html.indexOf("const REAL_CATALOG_POOL = {", templatesStart)
        val templatesBlock = html.substring(templatesStart, poolStart)

        val genShopsStart = html.indexOf("function generateItalianCapitalsShops()", poolStart)
        val poolBlock = html.substring(poolStart, genShopsStart)

        val seedProductsStart = html.indexOf("function createSeedProducts()")
        val stateStart = html.indexOf("// 2. PERSISTENT & RUNTIME STATE", seedProductsStart)
        val seedProductsBlock = html.substring(seedProductsStart, stateStart)

        for (cat in expectedCategories) {
            assertTrue("POPULAR_CATEGORIES missing $cat", html.contains("id: '$cat'"))
            assertTrue("createSeedShops missing Rome shop for $cat", seedShopsBlock.contains("category: '$cat'"))
            assertTrue("CAPITAL_SHOP_TEMPLATES missing archetype for $cat", templatesBlock.contains("category: '$cat'"))
            assertTrue(
                "REAL_CATALOG_POOL missing entries for $cat",
                poolBlock.contains("$cat: [") || poolBlock.contains("'$cat': [")
            )
            assertTrue("createSeedProducts missing Rome products for $cat", seedProductsBlock.contains("category: '$cat'"))
        }
    }

    @Test
    fun `homepage optimizes header founders cta hyperlocal map trust badges and adaptive logo`() {
        val html = loadIndexHtml()
        // 1. Header cleanup + Gold/Orange Merchant Founders CTA
        assertFalse("Duplicated LOCAL SHOPPING ITALIA must be removed", html.contains("LOCAL SHOPPING ITALIA"))
        assertTrue(html.contains("PACOO – Pensaci Tuuu! • Offerte nei negozi vicini a te"))
        assertTrue(html.contains("id=\"header-merchant-founders-cta\""))
        assertTrue(html.contains("Hai un negozio? 1 Anno Gratis"))
        assertTrue(html.contains("pacoo-founders-cta"))
        assertTrue(html.contains("window.openMerchantFoundersCta"))

        // 2. Hyper-local neighborhood map + quick zone selector (stop empty map)
        assertFalse("Old generic 20-capoluoghi subtitle must be replaced", html.contains("Esplora i negozi nei 20 capoluoghi italiani"))
        assertTrue(html.contains("Offerte Lampo nel tuo Quartiere"))
        assertTrue(html.contains("Usa GPS"))
        assertTrue(html.contains("Scegli zona:"))
        assertTrue(html.contains("Roma Prati"))
        assertTrue(html.contains("Roma Centro"))
        assertTrue(html.contains("Roma San Giovanni"))
        assertTrue(html.contains("Milano"))
        assertTrue(html.contains("Bologna"))
        assertTrue(html.contains("window.selectQuickZone"))

        // 3. 3 immediate trust micro-badges below search bar
        assertTrue(html.contains("Prodotti reali disponibili oggi in negozio"))
        assertTrue(html.contains("Nessun pagamento online: blocchi l'offerta e paghi in cassa"))
        assertTrue(html.contains("Prezzi verificati con timer di scadenza"))

        // 4. Adaptive logo with object-contain and clean rounded corners
        assertTrue(html.contains("id=\"pacoo-header-logo\""))
        assertTrue(html.contains("object-contain rounded-xl"))
        assertTrue(html.contains("mix-blend-mode: multiply"))
    }

    @Test
    fun `superadmin panel marks generated fake shops with staff-only tag and filters`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("function isGeneratedFakeShop(shop)"))
        assertTrue(html.contains("function renderSuperAdminFakeShopBadge(shop)"))
        assertTrue(html.contains("if (!state.isSuperAdmin || state.mode !== 'superadmin' || !shop) return '';"))
        assertTrue(html.contains("🤖 Fake Generato"))
        assertTrue(html.contains("✅ Reale"))
        assertTrue(html.contains("🤖 Fake Generati"))
        assertTrue(html.contains("✅ Solo Reali"))
    }

    @Test
    fun `merchant backoffice demo sandbox and social proof live in dedicated merchant screen with slim home cta`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("const DEMO_MERCHANT_SHOP_ID = 'shop-demo-sandbox';"))
        // Streamlined merchant entry strip on Client Home (heavy card & social proof moved out of Home)
        assertTrue(html.contains("id=\"home-merchant-slim-cta\""))
        assertTrue(html.contains("id=\"home-open-merchant-area-btn\""))
        assertFalse("Heavy merchant demo card must be removed from Client Home", html.contains("id=\"home-merchant-demo-card\""))
        assertFalse("Merchant social proof must not clutter Client Home", html.contains("renderSocialProofSection(false)"))
        // Full demo, tier guide, and merchant social proof live in dedicated Area Rivenditori screen
        assertTrue(html.contains("id=\"merchant-home-demo-card\""))
        assertTrue(html.contains("id=\"merchant-home-launch-demo-btn\""))
        assertTrue(html.contains("id=\"merchant-demo-sandbox-banner\""))
        assertTrue(html.contains("renderSocialProofSection(true)"))
        assertTrue(html.contains("function renderDemoTierFunctionsGuide("))
        assertTrue(html.contains("merchant-demo-tier-matrix"))
        assertTrue(html.contains("merchant-home-demo-tiers"))
        assertTrue(html.contains("window.setMerchantDemoTier"))
        assertTrue(html.contains("window.toggleMerchantDemoTierGuide"))
        assertTrue(html.contains("window.launchMerchantDemo"))
        assertTrue(html.contains("window.exitMerchantDemo"))
        assertTrue(html.contains("window.convertMerchantDemoToRegister"))
        assertTrue(html.contains("Boutique Demo PACOO • Prova Backoffice"))
    }

    @Test
    fun `merchant merch studio includes all 6 redesigned 2026 templates print themes trust badges and founders sheet`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("id=\"merchant-merch-studio\""))
        assertTrue(html.contains("id: 'poster'"))
        assertTrue(html.contains("id: 'shelf_tags'"))
        assertTrue(html.contains("id: 'tent'"))
        assertTrue(html.contains("id: 'flyers'"))
        assertTrue(html.contains("id: 'window'"))
        assertTrue(html.contains("id: 'b2b_founders'"))
        assertTrue(html.contains("MERCH_PRINT_THEMES"))
        assertTrue(html.contains("pacoo_ocean"))
        assertTrue(html.contains("flash_amber"))
        assertTrue(html.contains("minimal_ink"))
        assertTrue(html.contains("window.setMerchantMerchTheme"))
        assertTrue(html.contains("window.toggleMerchantMerchOption"))
        assertTrue(html.contains("window.toggleMerchantMerchPreviewFit"))
        assertTrue(html.contains("6 Cartellini Svuota-Magazzino"))
        assertTrue(html.contains("Scheda Passaparola & Fondatori"))
        assertTrue(html.contains("Stampa Kit Completo (6 Fogli A4)"))
    }

    @Test
    fun `superadmin panel provides realtime site backup zip and gemini ai studio master prompt log`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("id=\"sa-tab-backup\""))
        assertTrue(html.contains("id=\"superadmin-backup-panel\""))
        assertTrue(html.contains("id=\"sa-download-backup-zip-btn\""))
        assertTrue(html.contains("const PACOO_PROMPT_HISTORY_LOG = ["))
        assertTrue(html.contains("function buildPacooPromptChangelogText()"))
        assertTrue(html.contains("function buildPacooMasterRebuildPrompt()"))
        assertTrue(html.contains("function buildZipBlobFromEntries("))
        assertTrue(html.contains("function renderSuperAdminBackup()"))
        assertTrue(html.contains("window.downloadSuperAdminBackupZip"))
        assertTrue(html.contains("window.pacooBackupZipResult"))
        assertTrue(html.contains("PROMPT_COMPLETO_GEMINI_AI_STUDIO.txt"))
        assertTrue(html.contains("PROMPT_CHANGELOG.log"))
    }

    @Test
    fun `pwa html script tags are properly paired and closed`() {
        val html = loadIndexHtml()
        val openScripts = Regex("<script\\b").findAll(html).count()
        val closeScripts = Regex("</script>").findAll(html).count()
        assertTrue("Expected at least 1 script block", openScripts > 0)
        assertTrue("Unbalanced <script> tags: open=$openScripts close=$closeScripts", openScripts == closeScripts)
        assertTrue(html.contains("</html>"))
    }
}
