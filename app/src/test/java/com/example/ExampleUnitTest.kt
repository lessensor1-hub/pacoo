package com.example

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Local JVM verification tests covering PACOO PWA asset integrity, deep UI cleanup,
 * accessible pricing (0€ / 9,90€ / 14,90€), Nominatim address search, Clodio Sport seed,
 * inventory credibility & post-visit survey, and SuperAdmin Stats Real/Fake + Period filters.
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
    fun `pwa html enforces new accessible pricing removes ROI calculator and keeps founders promo`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("monthly: 0"))
        assertTrue(html.contains("monthly: 9.9"))
        assertTrue(html.contains("monthly: 14.9"))
        assertTrue(html.contains("maxProducts: 3"))
        assertTrue(html.contains("maxProducts: 25"))
        assertTrue(html.contains("maxProducts: 100"))
        assertTrue(html.contains("Pack START / GOLD"))
        assertTrue(html.contains("Pack PRO / PLATINUM"))
        assertTrue(html.contains("Top Partner"))
        assertTrue(html.contains("foundersSpotsLeft: 74"))
        assertTrue(html.contains("Garanzia Soddisfatto o Rimborsato 60 Giorni"))
        // ROI calculator must be completely removed
        assertFalse("ROI calculator function must be removed", html.contains("function renderMerchantRoiCalculator"))
        assertFalse("ROI calculator handler must be removed", html.contains("window.updateMerchantRoiTicket"))
        assertFalse("Stale 29€ Gold monthly price must not remain in PLANS", html.contains("monthly: 29"))
        assertFalse("Stale 69€ Platinum monthly price must not remain in PLANS", html.contains("monthly: 69"))
    }

    @Test
    fun `pwa html preserves performance features and version`() {
        val html = loadIndexHtml()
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
    fun `header cleanup removes tagline moves stefano to floating fab and uses modal contacts and faq`() {
        val html = loadIndexHtml()
        // Centered logo in clean header (no tagline clutter inside <header>)
        assertTrue(html.contains("id=\"pacoo-header-logo\""))
        val headerStart = html.indexOf("<header")
        val headerEnd = html.indexOf("</header>", headerStart)
        assertTrue("Header tag must exist", headerStart > 0 && headerEnd > headerStart)
        val headerBlock = html.substring(headerStart, headerEnd)
        assertFalse("Header must stay clean without Pensaci Tuuu text", headerBlock.contains("Pensaci Tuuu"))
        // Floating bottom-right Stefano live-chat FAB
        assertTrue(html.contains("id=\"stefano-floating-fab\""))
        // Compact header merchant button, no repetitive body merchant box on Home
        assertTrue(html.contains("id=\"header-merchant-founders-cta\""))
        assertFalse("Repetitive Home merchant body strip must be removed", html.contains("id=\"home-merchant-slim-cta\""))
        assertFalse("Heavy merchant demo card must not appear on Home", html.contains("id=\"home-merchant-demo-card\""))
        // Footer opens modal popups for Contatti, FAQ & mandatory IT/EU legal disclosures
        assertTrue(html.contains("id=\"footer-open-contacts-btn\""))
        assertTrue(html.contains("id=\"footer-open-faq-btn\""))
        assertTrue(html.contains("id=\"home-footer-legal-links\""))
        assertTrue(html.contains("id=\"footer-open-privacy-btn\""))
        assertTrue(html.contains("id=\"footer-open-cookies-btn\""))
        assertTrue(html.contains("id=\"footer-open-terms-btn\""))
        assertTrue(html.contains("id=\"footer-open-odr-btn\""))
        assertTrue(html.contains("id=\"footer-open-about-btn\""))
        assertTrue(html.contains("type === 'pacoo_contacts'"))
        assertTrue(html.contains("type === 'pacoo_faq'"))
        assertTrue(html.contains("window.submitPacooModalContact"))
    }

    @Test
    fun `client view uses 2 essential tabs Home and Prodotti with Nominatim address search and compact categories`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("clientTab: 'home'"))
        assertTrue(html.contains("id=\"home-map-address-input\""))
        assertTrue(html.contains("Inserisci indirizzo, via o quartiere..."))
        assertTrue(html.contains("nominatim.openstreetmap.org/search"))
        assertTrue(html.contains("window.searchMapAddressNominatim"))
        assertTrue(html.contains("window.selectNominatimPlace"))
        assertTrue(html.contains("Usa la mia posizione GPS"))
        assertTrue(html.contains("pacoo-pin-top-partner"))
        assertTrue(html.contains("id=\"bottom-nav-btn-\${it.id}\""))
    }

    @Test
    fun `inventory credibility stock quantity weekly reminder and post-visit survey are implemented`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("STOCK_VERIFY_STALE_DAYS = 10"))
        assertTrue(html.contains("✓ Disponibilità confermata questa settimana"))
        assertTrue(html.contains("Da verificare"))
        assertTrue(html.contains("Affidabilità Magazzino:"))
        assertTrue(html.contains("id=\"editor-stock-qty-input\""))
        assertTrue(html.contains("id=\"btn-reserve-product-in-store\""))
        assertTrue(html.contains("window.reserveProductInStore"))
        assertTrue(html.contains("type === 'product_reservation'"))
        assertTrue(html.contains("id=\"btn-simulate-post-visit-email\""))
        assertTrue(html.contains("type === 'post_visit_survey'"))
        assertTrue(html.contains("Hai trovato il prodotto disponibile in negozio?"))
        assertTrue(html.contains("Il prezzo corrispondeva a quello indicato su PACOO?"))
        assertTrue(html.contains("Valutazione esperienza in negozio"))
        assertTrue(html.contains("window.submitPostVisitSurvey"))
        assertTrue(html.contains("type === 'merchant_weekly_check'"))
        assertTrue(html.contains("I tuoi prodotti su PACOO sono ancora disponibili in negozio?"))
        assertTrue(html.contains("✓ Sì, tutto confermato"))
        assertTrue(html.contains("✏️ Aggiorna ora"))
        assertTrue(html.contains("window.confirmMerchantWeeklyStock"))
        assertTrue(html.contains("window.simulateMerchantStockOverdue"))
        assertTrue(html.contains("window.adjustProductStockQty"))
    }

    @Test
    fun `clodio sport is configured as primary realistic seed and backoffice demo shop`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("Clodio Sport"))
        assertTrue(html.contains("Piazzale Clodio"))
        assertTrue(html.contains("clodiosport"))
        assertTrue(html.contains("Clodio Sport (Demo Backoffice)"))
        assertTrue(html.contains("const DEMO_MERCHANT_SHOP_ID = 'shop-demo-sandbox';"))
        assertTrue(html.contains("id=\"merchant-home-demo-card\""))
        assertTrue(html.contains("id=\"merchant-home-launch-demo-btn\""))
        assertTrue(html.contains("window.launchMerchantDemo"))
        assertTrue(html.contains("window.setMerchantDemoTier"))
    }

    @Test
    fun `superadmin panel marks fake shops and supports real-fake and period filtering in stats`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("function isGeneratedFakeShop(shop)"))
        assertTrue(html.contains("function renderSuperAdminFakeShopBadge(shop)"))
        assertTrue(html.contains("if (!state.isSuperAdmin || state.mode !== 'superadmin' || !shop) return '';"))
        assertTrue(html.contains("🤖 Fake Generato"))
        assertTrue(html.contains("✅ Reale"))
        // SuperAdmin Stats source & period filters
        assertTrue(html.contains("id=\"sa-stats-filter-bar\""))
        assertTrue(html.contains("id=\"sa-stats-src-all\""))
        assertTrue(html.contains("id=\"sa-stats-src-real\""))
        assertTrue(html.contains("id=\"sa-stats-src-fake\""))
        assertTrue(html.contains("id=\"sa-stats-date-from\""))
        assertTrue(html.contains("id=\"sa-stats-date-to\""))
        assertTrue(html.contains("window.setSuperAdminStatsSource"))
        assertTrue(html.contains("window.setSuperAdminStatsPeriod"))
        assertTrue(html.contains("window.setSuperAdminStatsDateRange"))
        assertTrue(html.contains("window.resetSuperAdminStatsFilters"))
    }

    @Test
    fun `merchant merch studio includes all 6 redesigned 2026 templates print themes and founders sheet`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("id=\"merchant-merch-studio\""))
        assertTrue(html.contains("id: 'poster'"))
        assertTrue(html.contains("id: 'shelf_tags'"))
        assertTrue(html.contains("id: 'tent'"))
        assertTrue(html.contains("id: 'flyers'"))
        assertTrue(html.contains("id: 'window'"))
        assertTrue(html.contains("id: 'b2b_founders'"))
        assertTrue(html.contains("MERCH_PRINT_THEMES"))
        assertTrue(html.contains("Stampa Kit Completo (6 Fogli A4)"))
    }

    @Test
    fun `superadmin panel provides realtime site backup zip and updated gemini ai studio master prompt log`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("id=\"sa-tab-backup\""))
        assertTrue(html.contains("id=\"superadmin-backup-panel\""))
        assertTrue(html.contains("id=\"sa-download-backup-zip-btn\""))
        assertTrue(html.contains("const PACOO_PROMPT_HISTORY_LOG = ["))
        assertTrue(html.contains("function buildPacooPromptChangelogText()"))
        assertTrue(html.contains("function buildPacooMasterRebuildPrompt()"))
        assertTrue(html.contains("function buildZipBlobFromEntries("))
        assertTrue(html.contains("window.downloadSuperAdminBackupZip"))
        assertTrue(html.contains("PROMPT_COMPLETO_GEMINI_AI_STUDIO.txt"))
        assertTrue(html.contains("PROMPT_CHANGELOG.log"))
        assertTrue(html.contains("step: 17"))
        assertTrue(html.contains("step: 18"))
        assertTrue(html.contains("step: 19"))
        assertTrue(html.contains("step: 20"))
        assertTrue(html.contains("step: 21"))
        assertTrue(html.contains("step: 22"))
        assertTrue(html.contains("step: 23"))
    }

    @Test
    fun `app is optimized for iPhone Duo cover screen and unfolded dual-screen foldable posture`() {
        val html = loadIndexHtml()
        // Apple PWA & Dynamic Island / 4-edge safe-area insets + 100dvh
        assertTrue(html.contains("name=\"apple-mobile-web-app-capable\" content=\"yes\""))
        assertTrue(html.contains("name=\"apple-mobile-web-app-status-bar-style\" content=\"black-translucent\""))
        assertTrue(html.contains("rel=\"apple-touch-icon\""))
        assertTrue(html.contains("--safe-left: env(safe-area-inset-left, 0px);"))
        assertTrue(html.contains("--safe-right: env(safe-area-inset-right, 0px);"))
        assertTrue(html.contains("min-height: 100dvh;"))
        assertTrue(html.contains("touch-action: manipulation;"))

        // Dual-pane unfolded iPhone Duo layout + CSS Viewport Segments hinge awareness + live reflow
        assertTrue(html.contains(".pacoo-duo-home-grid"))
        assertTrue(html.contains("pacoo-duo-pane-left"))
        assertTrue(html.contains("pacoo-duo-pane-right"))
        assertTrue(html.contains("@media (horizontal-viewport-segments: 2)"))
        assertTrue(html.contains("env(viewport-segment-left 1 0)"))
        assertTrue(html.contains("function syncIphoneDuoPosture("))
        assertTrue(html.contains("window.addEventListener('orientationchange'"))

        // PWA manifest must allow any orientation for unfolded iPhone Duo book mode
        val manifestFile = listOf(File("../manifest.json"), File("manifest.json")).firstOrNull { it.exists() }
        assertTrue("manifest.json must exist", manifestFile != null)
        val manifestText = manifestFile!!.readText(Charsets.UTF_8)
        assertTrue("manifest.json must support any orientation", manifestText.contains("\"orientation\": \"any\""))

        // AndroidManifest must support resizeable foldable transitions without reloading WebView
        val androidManifestFile = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        ).firstOrNull { it.exists() }
        assertTrue("AndroidManifest.xml must exist", androidManifestFile != null)
        val androidManifestText = androidManifestFile!!.readText(Charsets.UTF_8)
        assertTrue(androidManifestText.contains("android:resizeableActivity=\"true\""))
        assertTrue(androidManifestText.contains("android:configChanges=\"orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden\""))
    }

    @Test
    fun `home shows single-line description without slogan search on top map and featured products below map`() {
        val html = loadIndexHtml()
        // Single-line app description at top of Home, NO slogan
        assertTrue(html.contains("id=\"home-portal-intro\""))
        assertTrue(html.contains("id=\"home-portal-description\""))
        assertFalse("Home slogan must be removed for later customization", html.contains("id=\"home-portal-slogan\""))

        // Principali Prodotti in Evidenza section
        assertTrue(html.contains("id=\"home-featured-products-section\""))
        assertTrue(html.contains("Principali Prodotti in Evidenza"))

        // Unified search box & matching shops strip
        assertTrue(html.contains("id=\"pacoo-unified-search-box\""))
        assertTrue(html.contains("Cerca prodotti, negozi, marche o #tag..."))
        assertTrue(html.contains("id=\"unified-matching-shops-strip\""))
        assertTrue(html.contains("id=\"pacoo-neighborhood-map-section\""))

        // Verify Home layout order: intro -> unified search -> post-search results -> map -> featured products -> footer
        val homeViewIdx = html.indexOf("<div id=\"client-home-view\"")
        assertTrue("client-home-view must exist", homeViewIdx > 0)
        val homeEndIdx = html.indexOf("// 2. VISTA PRODOTTI", homeViewIdx)
        val homeReturnBlock = html.substring(homeViewIdx, homeEndIdx)
        val introPos = homeReturnBlock.indexOf("\${homePortalIntroHtml}")
        val searchBoxPos = homeReturnBlock.indexOf("\${unifiedSearchBarHtml}")
        val resultsPos = homeReturnBlock.indexOf("id=\"client-results-container\"")
        val mapSectionPos = homeReturnBlock.indexOf("\${mapPreviewHtml}")
        val featuredPos = homeReturnBlock.indexOf("\${spotlightHtml}")
        val footerPos = homeReturnBlock.indexOf("\${compactHomeFooter}")
        assertTrue("Single-line app description must be at top of Home", introPos > 0)
        assertTrue("Unified search bar must appear after app description", searchBoxPos > introPos)
        assertTrue("Results container must appear after unified search bar", resultsPos > searchBoxPos)
        assertTrue("Interactive map section must appear after results container", mapSectionPos > resultsPos)
        assertTrue("Principali Prodotti in Evidenza must appear right below the map", featuredPos > mapSectionPos)
        assertTrue("Footer must appear after Principali Prodotti in Evidenza", footerPos > featuredPos)

        // Verify Home hides search results grid until a search or filter is active
        assertTrue(
            "renderClientResultsInner must return empty on Home before search",
            html.contains("if (isHomeCompact && !hasActiveClientSearch()) {\n      return '';")
        )

        // Regression guards for all bugs fixed during full debug audit
        assertFalse("Dangling renderMerchantRoiCalculator call must not exist", html.contains("renderMerchantRoiCalculator("))
        assertFalse("Undefined openGoogleMaps call must not exist", html.contains("openGoogleMaps("))
        assertTrue("Reservation modal must use openShopDirections", html.contains("openShopDirections('\${esc(res.shopId)}')"))
        assertTrue("Clodio Sport seed items must be preserved available in createSeedProducts", html.contains("p.shopId === 'shop-real-clodiosport'"))
    }

    @Test
    fun `superadmin can edit all fields of merchants and published products including stockQty`() {
        val html = loadIndexHtml()
        assertTrue(html.contains("superadmin_edit_merchant"))
        assertTrue(html.contains("id=\"sa-edit-merchant-modal\""))
        assertTrue(html.contains("id=\"sa-m-name\""))
        assertTrue(html.contains("id=\"sa-m-plan\""))
        assertTrue(html.contains("window.superAdminSaveMerchantEdit"))
        assertTrue(html.contains("window.superAdminDeleteMerchant"))
        assertTrue(html.contains("id=\"sa-edit-product-modal\""))
        assertTrue(html.contains("id=\"sa-edit-stock-qty\""))
        assertTrue(html.contains("window.superAdminSaveProductEdit"))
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
