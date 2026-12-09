package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BillingCycle
import com.example.data.ColorOption
import com.example.data.DeviceGeoPoint
import com.example.data.DeviceLocationHelper
import com.example.data.PacooCatalogConstants
import com.example.data.PacooDatabase
import com.example.data.PacooRepository
import com.example.data.ProductEntity
import com.example.data.SeedData
import com.example.data.ShopEntity
import com.example.data.SubscriptionPlan
import com.example.data.encodeColors
import com.example.data.generateItalianEan13
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppMode { CLIENT, MERCHANT }
enum class ClientSearchTab { PRODUCTS, SHOPS }
enum class MerchantTab { CATALOG, ADD_PRODUCT, PLANS }
enum class SizePresetType { APPAREL, SHOES }

enum class ProductSortOption(val label: String) {
    FEATURED("In evidenza"),
    NEAREST("Più vicini"),
    PRICE_ASC("Prezzo: basso"),
    PRICE_DESC("Prezzo: alto"),
    DISCOUNT_DESC("Sconto maggiore")
}

enum class PriceBand(val label: String, val minPrice: Double?, val maxPrice: Double?) {
    ALL("Tutti", null, null),
    UNDER_50("Fino a 50 €", null, 50.0),
    RANGE_50_150("50 – 150 €", 50.0, 150.0),
    OVER_150("Oltre 150 €", 150.0, null)
}

data class ProductFormState(
    val editingProductId: String? = null,
    val name: String = "",
    val model: String = "",
    val ean: String = "",
    val category: String = "Abbigliamento",
    val description: String = "",
    val imageRef: String = PacooCatalogConstants.presetPhotos.first().key,
    val initialPriceText: String = "89.00",
    val enableOffer: Boolean = true,
    val offerPriceText: String = "64.90",
    val offerDurationLabel: String = "24 ore",
    val offerExpiresAtMs: Long = System.currentTimeMillis() + 24L * 3600L * 1000L,
    val hasVariants: Boolean = true,
    val selectedColors: List<ColorOption> = listOf(
        ColorOption("Indigo", 0xFF4F46E5),
        ColorOption("Nero", 0xFF0F172A)
    ),
    val sizePresetType: SizePresetType = SizePresetType.APPAREL,
    val selectedSizes: List<String> = listOf("S", "M", "L"),
    val customColorName: String = "",
    val customColorHex: Long = 0xFF7C3AED
)

data class PacooUiState(
    val mode: AppMode = AppMode.CLIENT,
    val clientSearchTab: ClientSearchTab = ClientSearchTab.PRODUCTS,
    val selectedShopId: String? = null,
    val selectedProductIdForDetail: String? = null,
    val showMobileMap: Boolean = false,
    val userLocation: DeviceGeoPoint? = null,
    val hasLocationPermission: Boolean = false,
    val isLocating: Boolean = false,
    val productQuery: String = "",
    val shopQuery: String = "",
    val selectedCategory: String = "all",
    val sortOption: ProductSortOption = ProductSortOption.FEATURED,
    val priceBand: PriceBand = PriceBand.ALL,
    val minDiscountPct: Int = 0, // 0 = any, 1 = any offer, 20/30/40 = minimum %
    val maxDistanceKm: Double? = null,
    val onlyActiveOffers: Boolean = false,
    val storefrontQuery: String = "",
    val storefrontCategory: String = "all",
    val storefrontOnlyOffers: Boolean = false,
    val merchantTab: MerchantTab = MerchantTab.CATALOG,
    val merchantCatalogQuery: String = "",
    val billingCycle: BillingCycle = BillingCycle.MONTHLY,
    val form: ProductFormState = ProductFormState(),
    val limitBlockedShop: ShopEntity? = null,
    val renewOfferProduct: ProductEntity? = null,
    val shops: List<ShopEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val loggedShopId: String? = null
) {
    fun effectiveDistanceKm(shop: ShopEntity): Double {
        val loc = userLocation ?: return shop.distanceKm
        return DeviceLocationHelper.distanceKm(loc.lat, loc.lng, shop.lat, shop.lng)
    }

    val activeFiltersCount: Int
        get() {
            var count = 0
            if (selectedCategory != "all") count++
            if (priceBand != PriceBand.ALL) count++
            if (minDiscountPct > 0 || onlyActiveOffers) count++
            if (maxDistanceKm != null) count++
            if (sortOption != ProductSortOption.FEATURED) count++
            return count
        }

    val loggedMerchant: ShopEntity?
        get() = loggedShopId?.let { id -> shops.firstOrNull { it.id == id } }

    val selectedShop: ShopEntity?
        get() = selectedShopId?.let { id -> shops.firstOrNull { it.id == id } }

    val selectedProductForDetail: ProductEntity?
        get() = selectedProductIdForDetail?.let { id -> products.firstOrNull { it.id == id } }

    fun shopById(id: String): ShopEntity? = shops.firstOrNull { it.id == id }

    fun productsForShop(shopId: String): List<ProductEntity> =
        products.filter { it.shopId == shopId }

    fun productCountForCategory(category: String): Int =
        products.count { it.category == category }

    val realPlatinumActiveOffers: List<ProductEntity>
        get() = products.filter { p ->
            val s = shopById(p.shopId)
            s != null && s.plan == SubscriptionPlan.PLATINUM && !p.isSoldOut && p.isOfferActive
        }

    /**
     * Featured spotlight items always visible on Home:
     * real Platinum active offers first; falls back to top Platinum/Gold featured listings
     * without revealing sold-out status on the card.
     */
    val featuredSpotlightProducts: List<ProductEntity>
        get() {
            val realActive = realPlatinumActiveOffers
            if (realActive.isNotEmpty()) return realActive
            return products
                .sortedWith(
                    compareBy<ProductEntity> { if (it.isSoldOut) 1 else 0 }
                        .thenByDescending { shopById(it.shopId)?.plan?.priorityRank ?: 0 }
                        .thenByDescending { it.effectiveDiscountPct }
                        .thenByDescending { it.createdAt }
                )
                .take(6)
        }

    val realAvailableProductsCount: Int
        get() = products.count { !it.isSoldOut }

    val filteredClientProducts: List<ProductEntity>
        get() {
            val q = productQuery.trim().lowercase()
            val effectiveMinDiscount = if (onlyActiveOffers && minDiscountPct == 0) 1 else minDiscountPct
            val filtered = products.filter { p ->
                val s = shopById(p.shopId) ?: return@filter false
                if (selectedCategory != "all" && p.category != selectedCategory) return@filter false

                // Price band filter
                val price = p.effectivePrice
                priceBand.minPrice?.let { min -> if (price < min) return@filter false }
                priceBand.maxPrice?.let { max -> if (price > max) return@filter false }

                // Discount filter
                if (effectiveMinDiscount > 0) {
                    val disc = p.effectiveDiscountPct
                    if (effectiveMinDiscount == 1) {
                        if (!p.isOfferActive && disc <= 0) return@filter false
                    } else if (disc < effectiveMinDiscount) {
                        return@filter false
                    }
                }

                // Proximity filter
                maxDistanceKm?.let { maxKm ->
                    if (effectiveDistanceKm(s) > maxKm) return@filter false
                }

                // Text search
                if (q.isNotEmpty()) {
                    val hay = "${p.name} ${p.model} ${p.ean} ${p.category} ${s.name}".lowercase()
                    if (!hay.contains(q)) return@filter false
                }
                true
            }

            return when (sortOption) {
                ProductSortOption.FEATURED -> filtered.sortedWith(
                    compareBy<ProductEntity> { if (it.isSoldOut) 1 else 0 }
                        .thenByDescending { shopById(it.shopId)?.plan?.priorityRank ?: 0 }
                        .thenByDescending { if (it.isOfferActive) 1 else 0 }
                        .thenByDescending { it.createdAt }
                )
                ProductSortOption.NEAREST -> filtered.sortedWith(
                    compareBy<ProductEntity> { shopById(it.shopId)?.let { s -> effectiveDistanceKm(s) } ?: 9999.0 }
                        .thenBy { if (it.isSoldOut) 1 else 0 }
                        .thenByDescending { shopById(it.shopId)?.plan?.priorityRank ?: 0 }
                )
                ProductSortOption.PRICE_ASC -> filtered.sortedWith(
                    compareBy<ProductEntity> { it.effectivePrice }
                        .thenBy { if (it.isSoldOut) 1 else 0 }
                )
                ProductSortOption.PRICE_DESC -> filtered.sortedWith(
                    compareByDescending<ProductEntity> { it.effectivePrice }
                        .thenBy { if (it.isSoldOut) 1 else 0 }
                )
                ProductSortOption.DISCOUNT_DESC -> filtered.sortedWith(
                    compareByDescending<ProductEntity> { it.effectiveDiscountPct }
                        .thenByDescending { if (it.isOfferActive) 1 else 0 }
                        .thenBy { if (it.isSoldOut) 1 else 0 }
                        .thenBy { it.effectivePrice }
                )
            }
        }

    val filteredClientShops: List<ShopEntity>
        get() {
            val q = shopQuery.trim().lowercase()
            val filtered = shops.filter { s ->
                val prods = productsForShop(s.id)
                if (!s.isBait && prods.isEmpty() && q.isEmpty()) return@filter false
                if (selectedCategory != "all" && s.category != selectedCategory && prods.none { it.category == selectedCategory }) {
                    return@filter false
                }
                maxDistanceKm?.let { maxKm ->
                    if (effectiveDistanceKm(s) > maxKm) return@filter false
                }
                if (q.isNotEmpty()) {
                    val hay = "${s.name} ${s.address} ${s.category} ${s.city} ${s.ownerUsername.orEmpty()}".lowercase()
                    if (!hay.contains(q)) return@filter false
                }
                true
            }
            return if (sortOption == ProductSortOption.NEAREST) {
                filtered.sortedWith(
                    compareBy<ShopEntity> { effectiveDistanceKm(it) }
                        .thenByDescending { it.plan.priorityRank }
                )
            } else {
                filtered.sortedWith(
                    compareByDescending<ShopEntity> { s ->
                        if (productsForShop(s.id).any { !it.isSoldOut }) 1 else 0
                    }.thenByDescending { it.plan.priorityRank }
                        .thenBy { effectiveDistanceKm(it) }
                )
            }
        }

    val mapVisibleShops: List<ShopEntity>
        get() = shops.filter { s ->
            s.isBait || productsForShop(s.id).isNotEmpty()
        }
}

class PacooViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PacooRepository(PacooDatabase.getInstance(application).dao())

    private val localState = MutableStateFlow(PacooUiState())
    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val uiState: StateFlow<PacooUiState> = combine(
        localState,
        repository.shopsFlow,
        repository.productsFlow,
        repository.loggedShopIdFlow
    ) { local, shops, products, loggedShopId ->
        local.copy(
            shops = shops,
            products = products,
            loggedShopId = loggedShopId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PacooUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.expireElapsedOffers()
        }

        // Check if device location permission is already granted at startup
        val alreadyGranted = DeviceLocationHelper.hasLocationPermission(getApplication())
        localState.update { it.copy(hasLocationPermission = alreadyGranted) }
        if (alreadyGranted) {
            refreshDeviceLocation(showFeedback = false)
        }

        // 1-second live countdown ticker
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _nowMillis.value = System.currentTimeMillis()
            }
        }

        // Real-time 5-second automatic offer expiration engine
        viewModelScope.launch {
            while (isActive) {
                delay(5000L)
                val expiredNames = repository.expireElapsedOffers(System.currentTimeMillis())
                expiredNames.forEach { name ->
                    emitToast("Offerta scaduta per \"$name\": prezzo pieno ripristinato automaticamente!")
                }
            }
        }
    }

    private fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    // --- Navigation & Mode Switching ---
    fun goHome() {
        localState.update {
            it.copy(
                mode = AppMode.CLIENT,
                selectedShopId = null,
                selectedProductIdForDetail = null,
                showMobileMap = false
            )
        }
    }

    fun switchMode(mode: AppMode) {
        localState.update {
            it.copy(
                mode = mode,
                showMobileMap = if (mode == AppMode.CLIENT) false else it.showMobileMap
            )
        }
    }

    fun selectClientSearchTab(tab: ClientSearchTab) {
        localState.update {
            it.copy(
                clientSearchTab = tab,
                selectedShopId = null,
                showMobileMap = false
            )
        }
    }

    fun toggleMobileMap(force: Boolean? = null) {
        localState.update {
            it.copy(
                mode = AppMode.CLIENT,
                selectedShopId = null,
                showMobileMap = force ?: !it.showMobileMap
            )
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        localState.update { it.copy(hasLocationPermission = granted) }
        if (granted) {
            refreshDeviceLocation(showFeedback = true)
        } else {
            emitToast("Geolocalizzazione disattivata: mappa centrata su Roma Centro.")
        }
    }

    fun refreshDeviceLocation(showFeedback: Boolean = false) {
        val ctx = getApplication<Application>()
        if (!DeviceLocationHelper.hasLocationPermission(ctx)) {
            localState.update { it.copy(hasLocationPermission = false, isLocating = false) }
            return
        }
        viewModelScope.launch {
            localState.update { it.copy(hasLocationPermission = true, isLocating = true) }
            val point = withTimeoutOrNull(8000L) {
                DeviceLocationHelper.fetchCurrentLocation(ctx)
            }
            localState.update {
                it.copy(
                    userLocation = point ?: it.userLocation,
                    isLocating = false
                )
            }
            if (showFeedback) {
                if (point != null) {
                    emitToast("Posizione rilevata (${point.providerLabel}): mappa aggiornata intorno a te!")
                } else {
                    emitToast("Segnale GPS non ancora pronto: mappa centrata su Roma Centro.")
                }
            }
        }
    }

    fun openShopStorefront(shopId: String) {
        localState.update {
            it.copy(
                mode = AppMode.CLIENT,
                selectedShopId = shopId,
                selectedProductIdForDetail = null,
                showMobileMap = false,
                storefrontQuery = "",
                storefrontCategory = "all",
                storefrontOnlyOffers = false
            )
        }
    }

    fun closeShopStorefront() {
        localState.update { it.copy(selectedShopId = null) }
    }

    fun openProductDetail(productId: String) {
        localState.update { it.copy(selectedProductIdForDetail = productId) }
    }

    fun closeProductDetail() {
        localState.update { it.copy(selectedProductIdForDetail = null) }
    }

    fun notifyBackInStock(productName: String) {
        closeProductDetail()
        emitToast("Ti avviseremo su PACOO appena \"$productName\" torna disponibile in zona!")
    }

    fun goToPublishRealProduct() {
        val current = uiState.value
        if (current.loggedMerchant != null) {
            localState.update { it.copy(mode = AppMode.MERCHANT) }
            tryOpenAddProduct()
        } else {
            localState.update { it.copy(mode = AppMode.MERCHANT) }
            emitToast("Accedi con nanetti, nanettigold o nanettiplatinum (pass: nanetti) per pubblicare!")
        }
    }

    // --- Client Filters ---
    fun updateProductQuery(q: String) = localState.update { it.copy(productQuery = q) }
    fun updateShopQuery(q: String) = localState.update { it.copy(shopQuery = q) }
    fun updateCategory(c: String) = localState.update { it.copy(selectedCategory = c) }
    fun updateSortOption(option: ProductSortOption) = localState.update { it.copy(sortOption = option) }
    fun updatePriceBand(band: PriceBand) = localState.update { it.copy(priceBand = band) }
    fun updateMinDiscountPct(minPct: Int) = localState.update {
        it.copy(
            minDiscountPct = minPct,
            onlyActiveOffers = minPct > 0
        )
    }
    fun updateMaxDistanceKm(maxKm: Double?) = localState.update { it.copy(maxDistanceKm = maxKm) }
    fun toggleOnlyOffers(enabled: Boolean) = localState.update {
        it.copy(
            onlyActiveOffers = enabled,
            minDiscountPct = if (enabled && it.minDiscountPct == 0) 1 else if (!enabled) 0 else it.minDiscountPct
        )
    }

    fun clearClientFilters() {
        localState.update {
            it.copy(
                productQuery = "",
                shopQuery = "",
                selectedCategory = "all",
                sortOption = ProductSortOption.FEATURED,
                priceBand = PriceBand.ALL,
                minDiscountPct = 0,
                maxDistanceKm = null,
                onlyActiveOffers = false
            )
        }
    }

    fun updateStorefrontQuery(q: String) = localState.update { it.copy(storefrontQuery = q) }
    fun updateStorefrontCategory(c: String) = localState.update { it.copy(storefrontCategory = c) }
    fun toggleStorefrontOnlyOffers(v: Boolean) = localState.update { it.copy(storefrontOnlyOffers = v) }

    // --- Merchant Authentication (nanetti / nanettigold / nanettiplatinum, pass: nanetti) ---
    fun loginMerchant(username: String, password: String): Boolean {
        val cleanUser = username.trim().lowercase()
        val cleanPass = password.trim()
        val account = PacooCatalogConstants.merchantAccounts.firstOrNull {
            it.username.equals(cleanUser, ignoreCase = true) && it.password == cleanPass
        }
        if (account == null) {
            emitToast("Credenziali non valide. Usa nanetti, nanettigold o nanettiplatinum con pass: nanetti")
            return false
        }
        viewModelScope.launch {
            repository.setLoggedShopId(account.shopId)
            val shop = uiState.value.shopById(account.shopId)
            localState.update {
                it.copy(
                    merchantTab = MerchantTab.CATALOG,
                    form = ProductFormState()
                )
            }
            emitToast("Benvenuto @${account.username}! Accesso effettuato a \"${shop?.name ?: "Negozio"}\" (${shop?.plan?.displayName ?: "Platinum"}).")
        }
        return true
    }

    fun quickLoginAs(username: String) {
        loginMerchant(username, "nanetti")
    }

    fun logoutMerchant() {
        viewModelScope.launch {
            repository.setLoggedShopId(null)
            localState.update { it.copy(merchantTab = MerchantTab.CATALOG, form = ProductFormState()) }
            emitToast("Disconnesso dall'Area Rivenditori. Puoi cambiare account.")
        }
    }

    // --- Merchant Backoffice Management ---
    fun selectMerchantTab(tab: MerchantTab) {
        if (tab == MerchantTab.ADD_PRODUCT) {
            tryOpenAddProduct()
        } else {
            localState.update {
                it.copy(
                    merchantTab = tab,
                    form = if (tab != MerchantTab.ADD_PRODUCT) ProductFormState() else it.form
                )
            }
        }
    }

    fun tryOpenAddProduct() {
        val state = uiState.value
        val merchant = state.loggedMerchant ?: return
        val used = state.productsForShop(merchant.id).size
        val limit = merchant.plan.maxProducts
        if (used >= limit && state.form.editingProductId == null) {
            localState.update { it.copy(limitBlockedShop = merchant) }
            return
        }
        localState.update {
            it.copy(
                merchantTab = MerchantTab.ADD_PRODUCT,
                form = ProductFormState(
                    offerExpiresAtMs = System.currentTimeMillis() + 24L * 3600L * 1000L
                )
            )
        }
    }

    fun dismissLimitBlockedDialog() {
        localState.update { it.copy(limitBlockedShop = null) }
    }

    fun updateMerchantCatalogQuery(q: String) {
        localState.update { it.copy(merchantCatalogQuery = q) }
    }

    fun renameMerchantShop(newName: String) {
        val merchant = uiState.value.loggedMerchant ?: return
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateShop(merchant.copy(name = trimmed))
            emitToast("Nome negozio aggiornato in \"$trimmed\"!")
        }
    }

    fun setBillingCycle(cycle: BillingCycle) {
        localState.update { it.copy(billingCycle = cycle) }
    }

    fun activatePlan(plan: SubscriptionPlan) {
        val state = uiState.value
        val merchant = state.loggedMerchant ?: return
        if (merchant.plan == plan) {
            emitToast("Hai già attivo il ${plan.displayName}!")
            return
        }
        viewModelScope.launch {
            repository.updateShop(
                merchant.copy(
                    planId = plan.id,
                    billingCycle = state.billingCycle.id
                )
            )
            localState.update { it.copy(limitBlockedShop = null) }
            val extra = when (plan) {
                SubscriptionPlan.PLATINUM -> "Posizione #1 in zona, pin luminoso su mappa e Offerte in Evidenza!"
                SubscriptionPlan.GOLD -> "Fino a 35 prodotti attivi, badge Gold e pin ambra!"
                SubscriptionPlan.FREE -> "Piano Free attivo (fino a 10 prodotti)."
            }
            emitToast("${plan.displayName} attivato per @${merchant.ownerUsername}! $extra")
        }
    }

    fun simulateNineRealProducts() {
        val state = uiState.value
        val merchant = state.loggedMerchant ?: return
        val existingCount = state.productsForShop(merchant.id).size
        if (existingCount >= 9) {
            emitToast("Hai già $existingCount prodotti reali in questo account!")
            return
        }
        val needed = (9 - existingCount).coerceAtLeast(1)
        val generated = SeedData.createSampleRealProducts(merchant, needed)
        viewModelScope.launch {
            repository.insertProducts(generated)
            emitToast("Popolati ${existingCount + needed} prodotti reali in \"${merchant.name}\"!")
        }
    }

    fun toggleProductAvailability(product: ProductEntity) {
        viewModelScope.launch {
            val nextAvail = !product.isAvailable
            repository.upsertProduct(
                product.copy(
                    isAvailable = nextAvail,
                    soldOutLabel = if (nextAvail) null else "Esaurito in negozio"
                )
            )
            emitToast(
                if (nextAvail) "\"${product.name}\" rimesso DISPONIBILE in vetrina!"
                else "\"${product.name}\" segnato come ESAURITO."
            )
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(product.id)
            emitToast("\"${product.name}\" rimosso dal catalogo.")
        }
    }

    fun openRenewOfferModal(product: ProductEntity) {
        localState.update { it.copy(renewOfferProduct = product) }
    }

    fun dismissRenewOfferModal() {
        localState.update { it.copy(renewOfferProduct = null) }
    }

    fun applyQuickRenewOffer(product: ProductEntity, newOfferPriceText: String, durationMs: Long) {
        val parsed = newOfferPriceText.replace(",", ".").toDoubleOrNull()
        if (parsed == null || parsed <= 0.0 || parsed >= product.initialPrice) {
            emitToast("Inserisci un prezzo offerta valido inferiore al prezzo iniziale.")
            return
        }
        viewModelScope.launch {
            repository.upsertProduct(
                product.copy(
                    isAvailable = true,
                    soldOutLabel = null,
                    offerPrice = parsed,
                    isOfferActive = true,
                    offerExpiresAt = System.currentTimeMillis() + durationMs,
                    offerStatus = "active"
                )
            )
            localState.update { it.copy(renewOfferProduct = null) }
            emitToast("Offerta lampo rinnovata per \"${product.name}\"! Si ripristinerà automaticamente alla scadenza.")
        }
    }

    fun startEditProduct(product: ProductEntity) {
        val isShoeSizes = product.sizes.any { it.all(Char::isDigit) } || product.category == "Calzature"
        localState.update {
            it.copy(
                merchantTab = MerchantTab.ADD_PRODUCT,
                form = ProductFormState(
                    editingProductId = product.id,
                    name = product.name,
                    model = product.model,
                    ean = product.ean,
                    category = product.category,
                    description = product.description,
                    imageRef = product.imageRef,
                    initialPriceText = "%.2f".format(product.initialPrice).replace(",", "."),
                    enableOffer = product.isOfferActive,
                    offerPriceText = "%.2f".format(product.offerPrice ?: (product.initialPrice * 0.8)).replace(",", "."),
                    offerDurationLabel = "Personalizzata",
                    offerExpiresAtMs = product.offerExpiresAt ?: (System.currentTimeMillis() + 24L * 3600L * 1000L),
                    hasVariants = product.hasVariants,
                    selectedColors = product.colors,
                    sizePresetType = if (isShoeSizes) SizePresetType.SHOES else SizePresetType.APPAREL,
                    selectedSizes = product.sizes
                )
            )
        }
    }

    // --- Product Editor Form Updates ---
    fun updateForm(transform: (ProductFormState) -> ProductFormState) {
        localState.update { it.copy(form = transform(it.form)) }
    }

    fun updateFormCategory(category: String) {
        val autoVariants = category in PacooCatalogConstants.categoriesWithVariants
        localState.update { state ->
            val f = state.form
            val nextSizeType = when {
                category == "Calzature" -> SizePresetType.SHOES
                autoVariants && f.sizePresetType == SizePresetType.SHOES -> SizePresetType.APPAREL
                else -> f.sizePresetType
            }
            val nextSizes = when {
                category == "Calzature" -> listOf("40", "41", "42", "43")
                autoVariants && f.sizePresetType == SizePresetType.SHOES -> listOf("S", "M", "L")
                else -> f.selectedSizes
            }
            state.copy(
                form = f.copy(
                    category = category,
                    hasVariants = autoVariants,
                    sizePresetType = nextSizeType,
                    selectedSizes = nextSizes
                )
            )
        }
    }

    fun generateFormEan() {
        val ean = generateItalianEan13()
        updateForm { it.copy(ean = ean) }
        emitToast("Codice EAN-13 italiano generato: $ean")
    }

    fun toggleFormColor(option: ColorOption) {
        updateForm { f ->
            val exists = f.selectedColors.any { it.name == option.name }
            val updated = if (exists) f.selectedColors.filterNot { it.name == option.name }
            else f.selectedColors + option
            f.copy(selectedColors = updated)
        }
    }

    fun addCustomFormColor() {
        val f = uiState.value.form
        val name = f.customColorName.trim().ifEmpty { "Personalizzato" }
        if (f.selectedColors.none { it.name.equals(name, ignoreCase = true) }) {
            updateForm {
                it.copy(
                    selectedColors = it.selectedColors + ColorOption(name, it.customColorHex),
                    customColorName = ""
                )
            }
        }
    }

    fun setFormSizePreset(type: SizePresetType) {
        updateForm {
            it.copy(
                sizePresetType = type,
                selectedSizes = if (type == SizePresetType.SHOES) listOf("40", "41", "42", "43") else listOf("S", "M", "L")
            )
        }
    }

    fun toggleFormSize(size: String) {
        updateForm { f ->
            val updated = if (size in f.selectedSizes) f.selectedSizes - size else f.selectedSizes + size
            f.copy(selectedSizes = updated)
        }
    }

    fun setQuickOfferDuration(durationMs: Long, label: String) {
        val target = System.currentTimeMillis() + durationMs
        updateForm {
            it.copy(
                enableOffer = true,
                offerDurationLabel = label,
                offerExpiresAtMs = target
            )
        }
        emitToast("Timer impostato: $label. Pubblica per avviare il conto alla rovescia!")
    }

    fun submitProductForm() {
        val state = uiState.value
        val merchant = state.loggedMerchant ?: return
        val f = state.form

        val used = state.productsForShop(merchant.id).size
        val limit = merchant.plan.maxProducts
        if (f.editingProductId == null && used >= limit) {
            localState.update { it.copy(limitBlockedShop = merchant) }
            return
        }

        val name = f.name.trim()
        if (name.isEmpty()) {
            emitToast("Inserisci il Nome del prodotto.")
            return
        }
        val initialPrice = f.initialPriceText.replace(",", ".").toDoubleOrNull()
        if (initialPrice == null || initialPrice <= 0.0) {
            emitToast("Inserisci un Prezzo Iniziale valido.")
            return
        }

        var isOfferActive = false
        var offerPrice: Double? = null
        var offerExpiresAt: Long? = null
        var offerStatus = "none"

        if (f.enableOffer) {
            val parsedOffer = f.offerPriceText.replace(",", ".").toDoubleOrNull()
            if (parsedOffer == null || parsedOffer <= 0.0 || parsedOffer >= initialPrice) {
                emitToast("Il Prezzo Offerta deve essere inferiore al Prezzo Iniziale.")
                return
            }
            if (f.offerExpiresAtMs <= System.currentTimeMillis()) {
                emitToast("La scadenza dell'offerta deve essere nel futuro.")
                return
            }
            isOfferActive = true
            offerPrice = parsedOffer
            offerExpiresAt = f.offerExpiresAtMs
            offerStatus = "active"
        }

        val now = System.currentTimeMillis()
        val product = ProductEntity(
            id = f.editingProductId ?: "real-$now",
            shopId = merchant.id,
            name = name,
            model = f.model.trim().ifEmpty { "MOD-${(100..999).random()}" },
            ean = f.ean.trim().ifEmpty { generateItalianEan13() },
            category = f.category,
            description = f.description.trim().ifEmpty { "Disponibile subito presso ${merchant.name}." },
            imageRef = f.imageRef.trim().ifEmpty { PacooCatalogConstants.presetPhotos.first().key },
            initialPrice = initialPrice,
            offerPrice = offerPrice,
            isOfferActive = isOfferActive,
            offerExpiresAt = offerExpiresAt,
            offerStatus = offerStatus,
            isBait = false,
            isAvailable = true,
            soldOutLabel = null,
            hasVariants = f.hasVariants,
            colorsSerialized = if (f.hasVariants) encodeColors(f.selectedColors) else "",
            sizesSerialized = if (f.hasVariants) f.selectedSizes.joinToString("|") else "",
            createdAt = now
        )

        viewModelScope.launch {
            repository.upsertProduct(product)
            localState.update {
                it.copy(
                    merchantTab = MerchantTab.CATALOG,
                    form = ProductFormState()
                )
            }
            if (f.editingProductId != null) {
                emitToast("Prodotto \"${product.name}\" aggiornato!")
            } else {
                emitToast("\"${product.name}\" pubblicato da @${merchant.ownerUsername}! Ora è #1 su PACOO.")
            }
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repository.resetDemoData()
            localState.update {
                PacooUiState(
                    mode = it.mode
                )
            }
            emitToast("PACOO ripristinata: 3 account Platinum (nanetti / nanettigold / nanettiplatinum) e vetrine civetta esaurite!")
        }
    }
}
