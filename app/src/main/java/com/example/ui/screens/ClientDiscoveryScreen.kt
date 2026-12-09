package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Euro
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PacooCatalogConstants
import com.example.data.ProductEntity
import com.example.data.ShopEntity
import com.example.data.SubscriptionPlan
import com.example.data.calcDiscountPct
import com.example.data.formatCountdown
import com.example.data.formatPriceIt
import com.example.ui.components.AdvancedFiltersBottomSheet
import com.example.ui.components.CategoriesMenuBottomSheet
import com.example.ui.components.MapPreviewCard
import com.example.ui.components.PlanBadgePill
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductPhoto
import com.example.ui.components.RomeInteractiveMap
import com.example.ui.components.ShopCard
import com.example.ui.components.SocialProofSection
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.PacooTokens
import com.example.viewmodel.AppMode
import com.example.viewmodel.ClientSearchTab
import com.example.viewmodel.PacooUiState
import com.example.viewmodel.PacooViewModel
import com.example.viewmodel.ProductSortOption

@Composable
fun ClientDiscoveryScreen(
    state: PacooUiState,
    nowMillis: Long,
    viewModel: PacooViewModel,
    onRequestLocation: () -> Unit
) {
    // Single Shop Storefront sub-screen
    val activeStorefront = state.selectedShop
    if (activeStorefront != null) {
        BackHandler { viewModel.closeShopStorefront() }
        ShopStorefrontScreen(
            shop = activeStorefront,
            state = state,
            nowMillis = nowMillis,
            viewModel = viewModel
        )
        return
    }

    // Product detail modal sheet
    state.selectedProductForDetail?.let { product ->
        ProductDetailBottomSheet(
            product = product,
            shop = state.shopById(product.shopId),
            nowMillis = nowMillis,
            onDismiss = { viewModel.closeProductDetail() },
            onVisitShop = { shopId -> viewModel.openShopStorefront(shopId) },
            onNotifyBackInStock = { viewModel.notifyBackInStock(product.name) }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        if (isExpanded) {
            // Adaptive Tablet / Expanded Split-Screen (Results Left + Sticky GPS Map Right with Expand CTA)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ClientResultsColumn(
                    state = state,
                    nowMillis = nowMillis,
                    viewModel = viewModel,
                    showMapPreviewCard = false,
                    showMobileMapToggle = false,
                    onRequestLocation = onRequestLocation,
                    modifier = Modifier.weight(0.56f).fillMaxHeight()
                )
                RomeInteractiveMap(
                    shops = state.mapVisibleShops,
                    productsForShop = { state.productsForShop(it) },
                    userLocation = state.userLocation,
                    isLocating = state.isLocating,
                    onRequestLocation = onRequestLocation,
                    onOpenFullScreen = { viewModel.toggleMobileMap(true) },
                    onOpenStorefront = { viewModel.openShopStorefront(it) },
                    modifier = Modifier.weight(0.44f).fillMaxHeight()
                )
            }
        } else {
            ClientResultsColumn(
                state = state,
                nowMillis = nowMillis,
                viewModel = viewModel,
                showMapPreviewCard = true,
                showMobileMapToggle = false,
                onRequestLocation = onRequestLocation,
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)
            )
        }
    }
}

@Composable
private fun ClientResultsColumn(
    state: PacooUiState,
    nowMillis: Long,
    viewModel: PacooViewModel,
    showMapPreviewCard: Boolean,
    showMobileMapToggle: Boolean,
    onRequestLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PacooTokens.colors
    val filteredProducts = state.filteredClientProducts
    val filteredShops = state.filteredClientShops
    val isProductsTab = state.clientSearchTab == ClientSearchTab.PRODUCTS

    var showCategoriesMenu by remember { mutableStateOf(false) }
    var showFiltersSheet by remember { mutableStateOf(false) }

    if (showCategoriesMenu) {
        CategoriesMenuBottomSheet(
            selectedCategory = state.selectedCategory,
            productCountForCategory = { state.productCountForCategory(it) },
            totalProductsCount = state.products.size,
            onSelectCategory = { viewModel.updateCategory(it) },
            onDismiss = { showCategoriesMenu = false }
        )
    }

    if (showFiltersSheet) {
        AdvancedFiltersBottomSheet(
            state = state,
            resultsCount = if (isProductsTab) filteredProducts.size else filteredShops.size,
            onSelectSort = { viewModel.updateSortOption(it) },
            onSelectPriceBand = { viewModel.updatePriceBand(it) },
            onSelectMinDiscount = { viewModel.updateMinDiscountPct(it) },
            onSelectMaxDistance = { viewModel.updateMaxDistanceKm(it) },
            onResetAll = { viewModel.clearClientFilters() },
            onDismiss = { showFiltersSheet = false }
        )
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Prominent Geolocation Map Preview Card (tappable to open full-screen map page)
        if (showMapPreviewCard) {
            item(key = "hero_map_preview") {
                MapPreviewCard(
                    shops = state.mapVisibleShops,
                    productsForShop = { state.productsForShop(it) },
                    userLocation = state.userLocation,
                    hasLocationPermission = state.hasLocationPermission,
                    isLocating = state.isLocating,
                    onRequestLocation = onRequestLocation,
                    onOpenFullScreen = { viewModel.toggleMobileMap(true) }
                )
            }
        }

        // 2. Annunci in Evidenza (always visible, clean without sold-out labels on cards)
        if (state.featuredSpotlightProducts.isNotEmpty()) {
            item(key = "spotlight") {
                PlatinumSpotlightSection(
                    offers = state.featuredSpotlightProducts,
                    shopById = { state.shopById(it) },
                    nowMillis = nowMillis,
                    onProductClick = { viewModel.openProductDetail(it) }
                )
            }
        }

        // 3. Dual Search + Most-Searched Categories Menu + Price/Discount/Proximity Filters
        item(key = "dual_search") {
            DualSearchPanel(
                state = state,
                showMobileMapToggle = showMobileMapToggle,
                onOpenCategoriesMenu = { showCategoriesMenu = true },
                onOpenFiltersSheet = { showFiltersSheet = true },
                viewModel = viewModel
            )
        }

        // 4. Unified Results Section (without exposing sold-out status outside the detail sheet)
        if (isProductsTab) {
            if (filteredProducts.isEmpty()) {
                item(key = "empty_products") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, colors.slateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = colors.slateMuted, modifier = Modifier.size(36.dp))
                            Text("Nessun prodotto trovato", style = MaterialTheme.typography.titleMedium, color = colors.slateInk)
                            Text("Prova a modificare fascia di prezzo, sconto, distanza o categoria.", style = MaterialTheme.typography.bodySmall, color = colors.slateBody)
                            TextButton(onClick = { viewModel.clearClientFilters() }) {
                                Text("Azzera Filtri", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                item(key = "products_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.selectedCategory != "all") {
                                "${state.selectedCategory} • ${filteredProducts.size} annunci"
                            } else {
                                "Annunci locali • ${filteredProducts.size} risultati"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.slateInk
                        )
                        Text(
                            text = state.sortOption.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.electricIndigo
                        )
                    }
                }
                items(items = filteredProducts, key = { it.id }) { prod ->
                    val shop = state.shopById(prod.shopId)
                    ProductCard(
                        product = prod,
                        shop = shop,
                        nowMillis = nowMillis,
                        distanceKmOverride = shop?.let { state.effectiveDistanceKm(it) },
                        onClick = { viewModel.openProductDetail(prod.id) },
                        onShopClick = { viewModel.openShopStorefront(prod.shopId) }
                    )
                }
            }
        } else {
            item(key = "shops_header") {
                Text(
                    text = "${filteredShops.size} negozi locali su PACOO",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.slateBody
                )
            }
            items(items = filteredShops, key = { it.id }) { shop ->
                val prods = state.productsForShop(shop.id)
                val avail = prods.count { !it.isSoldOut }
                val offers = prods.count { it.isOfferActive }
                ShopCard(
                    shop = shop,
                    totalProducts = prods.size,
                    availableProducts = avail,
                    activeOffersCount = offers,
                    distanceKmOverride = state.effectiveDistanceKm(shop),
                    onClick = { viewModel.openShopStorefront(shop.id) }
                )
            }
        }

        // 4. Social Proof & Italian Reviews in Home
        item(key = "home_social_proof") {
            Spacer(Modifier.height(6.dp))
            SocialProofSection(merchantContext = false)
        }

        // 5. Area Rivenditori (Dedicated bottom section)
        item(key = "bottom_merchant_area") {
            AreaRivenditoriBottomCard(
                realAvailableCount = state.realAvailableProductsCount,
                onOpenMerchantArea = { viewModel.switchMode(AppMode.MERCHANT) }
            )
        }
    }
}

@Composable
private fun AreaRivenditoriBottomCard(
    realAvailableCount: Int,
    onOpenMerchantArea: () -> Unit
) {
    val colors = PacooTokens.colors
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = colors.slateInk,
        border = BorderStroke(1.dp, colors.indigoBorder.copy(alpha = 0.35f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bottom_merchant_area_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "AREA RIVENDITORI & PARTNER",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFC7D2FE),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Text(
                text = "Hai un negozio locale? Entra nel Backoffice PACOO",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )

            Text(
                text = if (realAvailableCount > 0) {
                    "Gestisci il tuo catalogo reale, le offerte lampo automatiche e i piani Free, Gold o Platinum."
                } else {
                    "Accedi con i 3 account Platinum di test (nanetti, nanettigold, nanettiplatinum • pass: nanetti) per pubblicare i primi prodotti reali #1 sopra le vetrine civetta."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.84f)
            )

            Button(
                onClick = onOpenMerchantArea,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = colors.electricIndigo
                ),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bottom_open_merchant_area_button")
            ) {
                Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Accedi all'Area Rivenditori", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PlatinumSpotlightSection(
    offers: List<ProductEntity>,
    shopById: (String) -> ShopEntity?,
    nowMillis: Long,
    onProductClick: (String) -> Unit
) {
    val colors = PacooTokens.colors
    if (offers.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.platinumGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Column {
                Text("Annunci in Evidenza", style = MaterialTheme.typography.titleMedium, color = colors.slateInk)
                Text("Le migliori selezioni e offerte dei negozi partner", style = MaterialTheme.typography.bodySmall, color = colors.slateMuted)
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items = offers, key = { "spot_${it.id}" }) { prod ->
                val shop = shopById(prod.shopId)
                val pct = if (prod.isOfferActive) calcDiscountPct(prod.initialPrice, prod.offerPrice) else 0
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, colors.platinumBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .width(275.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onProductClick(prod.id) }
                        .testTag("spotlight_card_${prod.id}")
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.size(76.dp).clip(RoundedCornerShape(16.dp))) {
                            ProductPhoto(imageRef = prod.imageRef, contentDescription = prod.name, modifier = Modifier.fillMaxSize())
                            if (pct > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .background(colors.coralGradient)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("-$pct%", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Surface(shape = CircleShape, color = colors.platinumSoft) {
                                Text(
                                    text = shop?.name ?: "Partner PACOO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.platinumBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Text(prod.name, style = MaterialTheme.typography.titleSmall, color = colors.slateInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (prod.isOfferActive && prod.offerPrice != null) {
                                    Text(formatPriceIt(prod.offerPrice), style = MaterialTheme.typography.titleMedium, color = colors.flashCoral)
                                    Text(formatPriceIt(prod.initialPrice), style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough), color = colors.slateMuted)
                                } else {
                                    Text(formatPriceIt(prod.initialPrice), style = MaterialTheme.typography.titleMedium, color = colors.slateInk)
                                }
                            }
                            if (prod.isOfferActive && prod.offerExpiresAt != null) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.Timer, contentDescription = null, tint = colors.flashOrange, modifier = Modifier.size(12.dp))
                                    Text(formatCountdown(prod.offerExpiresAt, nowMillis), style = MaterialTheme.typography.labelSmall, color = colors.slateBody)
                                }
                            } else {
                                Text(prod.category, style = MaterialTheme.typography.labelSmall, color = colors.slateMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DualSearchPanel(
    state: PacooUiState,
    showMobileMapToggle: Boolean,
    onOpenCategoriesMenu: () -> Unit,
    onOpenFiltersSheet: () -> Unit,
    viewModel: PacooViewModel
) {
    val colors = PacooTokens.colors
    val isProductsTab = state.clientSearchTab == ClientSearchTab.PRODUCTS

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.dp, colors.slateBorder),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            // Dual Search Segmented Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.slateSurfaceAlt)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SearchTabPill(
                    title = "Cerca Prodotti",
                    icon = Icons.Filled.Search,
                    selected = isProductsTab,
                    tag = "tab_search_products",
                    onClick = { viewModel.selectClientSearchTab(ClientSearchTab.PRODUCTS) },
                    modifier = Modifier.weight(1f)
                )
                SearchTabPill(
                    title = "Cerca Negozi",
                    icon = Icons.Filled.Store,
                    selected = !isProductsTab,
                    tag = "tab_search_shops",
                    onClick = { viewModel.selectClientSearchTab(ClientSearchTab.SHOPS) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Search Input
            OutlinedTextField(
                value = if (isProductsTab) state.productQuery else state.shopQuery,
                onValueChange = {
                    if (isProductsTab) viewModel.updateProductQuery(it) else viewModel.updateShopQuery(it)
                },
                placeholder = {
                    Text(
                        text = if (isProductsTab) "Nome prodotto, modello o codice EAN..." else "Nome negozio, indirizzo o categoria...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.slateMuted
                    )
                },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.electricIndigo) },
                trailingIcon = {
                    val hasText = (if (isProductsTab) state.productQuery else state.shopQuery).isNotEmpty()
                    if (hasText) {
                        IconButton(onClick = {
                            if (isProductsTab) viewModel.updateProductQuery("") else viewModel.updateShopQuery("")
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Pulisci ricerca", tint = colors.slateMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = colors.slateSurfaceAlt.copy(alpha = 0.6f),
                    focusedBorderColor = colors.electricIndigo,
                    unfocusedBorderColor = colors.slateBorder
                ),
                modifier = Modifier.fillMaxWidth().testTag("client_search_input")
            )

            // Dedicated Categories Menu Button + Most-Searched Category Chips (no neighborhood subdivision)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (state.selectedCategory != "all") colors.electricIndigo else colors.indigoSoft,
                    border = BorderStroke(1.dp, if (state.selectedCategory != "all") colors.electricIndigo else colors.indigoBorder),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenCategoriesMenu)
                        .testTag("open_categories_menu_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Category,
                            contentDescription = "Apri menù categorie",
                            tint = if (state.selectedCategory != "all") Color.White else colors.electricIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (state.selectedCategory != "all") state.selectedCategory else "Menù Categorie",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.selectedCategory != "all") Color.White else colors.electricIndigo
                        )
                    }
                }

                // Filters Sheet Button (Prezzo, Sconto, Vicinanza)
                val filterBadge = state.activeFiltersCount
                Surface(
                    shape = CircleShape,
                    color = if (filterBadge > 0) colors.coralSoft else colors.slateSurfaceAlt,
                    border = BorderStroke(1.dp, if (filterBadge > 0) colors.coralBorder else colors.slateBorder),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenFiltersSheet)
                        .testTag("open_filters_sheet_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Filtri prezzo, sconto e vicinanza",
                            tint = if (filterBadge > 0) colors.flashCoral else colors.slateInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (filterBadge > 0) "Filtri ($filterBadge)" else "Prezzo & Filtri",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (filterBadge > 0) colors.flashCoral else colors.slateInk
                        )
                    }
                }
            }

            // Most-Searched Quick Categories Row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = state.selectedCategory == "all",
                        onClick = { viewModel.updateCategory("all") },
                        label = { Text("Tutte", style = MaterialTheme.typography.labelMedium) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.electricIndigo,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(PacooCatalogConstants.popularCategories, key = { it.id }) { cat ->
                    val selected = state.selectedCategory == cat.id
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.updateCategory(if (selected) "all" else cat.id) },
                        label = { Text(cat.id, style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Icon(
                                imageVector = categoryIconFor(cat.id),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.electricIndigo,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("quick_cat_${cat.id.lowercase()}")
                    )
                }
            }

            // Quick 1-Tap Sort & Filter Chips: Vicinanza, Prezzo, Scontistica
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    val active = state.sortOption == ProductSortOption.NEAREST || state.maxDistanceKm != null
                    FilterChip(
                        selected = active,
                        onClick = {
                            viewModel.updateSortOption(
                                if (state.sortOption == ProductSortOption.NEAREST) ProductSortOption.FEATURED
                                else ProductSortOption.NEAREST
                            )
                        },
                        label = {
                            Text(
                                text = state.maxDistanceKm?.let { "Entro ${it.toInt()} km" } ?: "Più vicini",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = { Icon(Icons.Filled.NearMe, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.emeraldSoft,
                            selectedLabelColor = colors.emeraldDark,
                            selectedLeadingIconColor = colors.emeraldDark
                        ),
                        modifier = Modifier.testTag("quick_filter_nearest")
                    )
                }
                item {
                    val active = state.sortOption == ProductSortOption.PRICE_ASC || state.sortOption == ProductSortOption.PRICE_DESC
                    FilterChip(
                        selected = active,
                        onClick = {
                            val next = when (state.sortOption) {
                                ProductSortOption.PRICE_ASC -> ProductSortOption.PRICE_DESC
                                ProductSortOption.PRICE_DESC -> ProductSortOption.FEATURED
                                else -> ProductSortOption.PRICE_ASC
                            }
                            viewModel.updateSortOption(next)
                        },
                        label = {
                            Text(
                                text = when (state.sortOption) {
                                    ProductSortOption.PRICE_ASC -> "Prezzo ↑"
                                    ProductSortOption.PRICE_DESC -> "Prezzo ↓"
                                    else -> "Prezzo"
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = { Icon(Icons.Filled.Euro, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.indigoSoft,
                            selectedLabelColor = colors.electricIndigo,
                            selectedLeadingIconColor = colors.electricIndigo
                        ),
                        modifier = Modifier.testTag("quick_filter_price")
                    )
                }
                item {
                    val active = state.minDiscountPct > 0 || state.sortOption == ProductSortOption.DISCOUNT_DESC
                    FilterChip(
                        selected = active,
                        onClick = {
                            if (active) {
                                viewModel.updateMinDiscountPct(0)
                                if (state.sortOption == ProductSortOption.DISCOUNT_DESC) {
                                    viewModel.updateSortOption(ProductSortOption.FEATURED)
                                }
                            } else {
                                viewModel.updateMinDiscountPct(1)
                                viewModel.updateSortOption(ProductSortOption.DISCOUNT_DESC)
                            }
                        },
                        label = {
                            Text(
                                text = if (state.minDiscountPct >= 20) "Sconto -${state.minDiscountPct}%+" else "Scontistica %",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = { Icon(Icons.Filled.LocalOffer, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.coralSoft,
                            selectedLabelColor = colors.flashCoral,
                            selectedLeadingIconColor = colors.flashCoral
                        ),
                        modifier = Modifier.testTag("quick_filter_discount")
                    )
                }
            }

            if (showMobileMapToggle) {
                Button(
                    onClick = { viewModel.toggleMobileMap(true) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.indigoSoft,
                        contentColor = colors.electricIndigo
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("open_mobile_map_button")
                ) {
                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Apri Mappa Interattiva", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SearchTabPill(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PacooTokens.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .then(if (selected) Modifier.background(colors.primaryGradient) else Modifier.background(Color.Transparent))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = if (selected) Color.White else colors.slateBody, modifier = Modifier.size(16.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else colors.slateBody)
        }
    }
}

@Composable
fun ShopStorefrontScreen(
    shop: ShopEntity,
    state: PacooUiState,
    nowMillis: Long,
    viewModel: PacooViewModel
) {
    val colors = PacooTokens.colors
    val context = LocalContext.current
    val allShopProds = state.productsForShop(shop.id)
    val categories = allShopProds.map { it.category }.distinct()
    val filtered = allShopProds.filter { p ->
        if (state.storefrontCategory != "all" && p.category != state.storefrontCategory) return@filter false
        if (state.storefrontOnlyOffers && !p.isOfferActive) return@filter false
        val q = state.storefrontQuery.trim().lowercase()
        if (q.isNotEmpty()) {
            val hay = "${p.name} ${p.model} ${p.ean} ${p.description}".lowercase()
            if (!hay.contains(q)) return@filter false
        }
        true
    }

    val heroBrush = when (shop.plan) {
        SubscriptionPlan.PLATINUM -> colors.platinumGradient
        SubscriptionPlan.GOLD -> colors.goldGradient
        SubscriptionPlan.FREE -> colors.primaryGradient
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.dp, colors.slateBorder),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { viewModel.closeShopStorefront() }
                    .testTag("storefront_back_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro", tint = colors.slateInk, modifier = Modifier.size(18.dp))
                    Text("Torna a ricerca e mappa", style = MaterialTheme.typography.labelLarge, color = colors.slateInk)
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.White,
                border = BorderStroke(1.dp, colors.slateBorder),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(heroBrush)
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                PlanBadgePill(plan = shop.plan)
                                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.22f)) {
                                    Text(shop.category, style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                            Text(shop.name, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text(shop.description, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.92f))

                            Row(
                                modifier = Modifier.padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFDE047), modifier = Modifier.size(16.dp))
                                    Text("%.1f (${shop.reviewsCount})".format(shop.rating), style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Text(shop.hours, style = MaterialTheme.typography.bodySmall, color = Color.White)
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = colors.electricIndigo, modifier = Modifier.size(18.dp))
                            Text(shop.address, style = MaterialTheme.typography.titleSmall, color = colors.slateInk, modifier = Modifier.weight(1f))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Phone, contentDescription = null, tint = colors.slateBody, modifier = Modifier.size(16.dp))
                            Text(shop.phone, style = MaterialTheme.typography.bodySmall, color = colors.slateBody)
                        }
                        Button(
                            onClick = {
                                val uri = Uri.parse("geo:${shop.lat},${shop.lng}?q=${shop.lat},${shop.lng}(${Uri.encode(shop.name)})")
                                val intent = Intent(Intent.ACTION_VIEW, uri)
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.electricIndigo),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Indicazioni Stradali", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Storefront Catalog Filter Bar
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                border = BorderStroke(1.dp, colors.slateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.storefrontQuery,
                        onValueChange = { viewModel.updateStorefrontQuery(it) },
                        placeholder = { Text("Cerca nel catalogo di ${shop.name}...", style = MaterialTheme.typography.bodySmall) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.electricIndigo) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = state.storefrontCategory == "all",
                                onClick = { viewModel.updateStorefrontCategory("all") },
                                label = { Text("Tutti (${allShopProds.size})") },
                                shape = CircleShape
                            )
                        }
                        items(categories) { cat ->
                            FilterChip(
                                selected = state.storefrontCategory == cat,
                                onClick = { viewModel.updateStorefrontCategory(cat) },
                                label = { Text(cat) },
                                shape = CircleShape
                            )
                        }
                        item {
                            FilterChip(
                                selected = state.storefrontOnlyOffers,
                                onClick = { viewModel.toggleStorefrontOnlyOffers(!state.storefrontOnlyOffers) },
                                label = { Text("Solo Offerte") },
                                leadingIcon = { Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, colors.slateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nessun prodotto nel catalogo con questi filtri.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.slateBody,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            items(items = filtered, key = { "sf_${it.id}" }) { prod ->
                ProductCard(
                    product = prod,
                    shop = shop,
                    nowMillis = nowMillis,
                    distanceKmOverride = state.effectiveDistanceKm(shop),
                    onClick = { viewModel.openProductDetail(prod.id) },
                    onShopClick = null
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductDetailBottomSheet(
    product: ProductEntity,
    shop: ShopEntity?,
    nowMillis: Long,
    onDismiss: () -> Unit,
    onVisitShop: (String) -> Unit,
    onNotifyBackInStock: () -> Unit
) {
    val colors = PacooTokens.colors
    val soldOut = product.isSoldOut
    val pct = if (!soldOut && product.isOfferActive) calcDiscountPct(product.initialPrice, product.offerPrice) else 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                ProductPhoto(
                    imageRef = product.imageRef,
                    contentDescription = product.name,
                    desaturated = soldOut,
                    modifier = Modifier.fillMaxSize()
                )
                if (soldOut) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color(0x550F172A)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(shape = CircleShape, color = colors.slateInk.copy(alpha = 0.92f)) {
                            Text(
                                text = (product.soldOutLabel ?: "ARTICOLO ESAURITO").uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                } else if (product.isOfferActive && pct > 0) {
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.coralGradient)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("RISPARMI -$pct%", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                        product.offerExpiresAt?.let { exp ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.slateInk.copy(alpha = 0.88f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text("Scade tra ${formatCountdown(exp, nowMillis)}", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                }
            }

            // Identifiers
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = CircleShape, color = colors.indigoSoft) {
                    Text(product.category, style = MaterialTheme.typography.labelSmall, color = colors.electricIndigo, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                }
                Surface(shape = RoundedCornerShape(8.dp), color = colors.slateSurfaceAlt) {
                    Text("Mod: ${product.model}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colors.slateBody, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Surface(shape = RoundedCornerShape(8.dp), color = colors.slateSurfaceAlt) {
                    Text("EAN: ${product.ean}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colors.slateBody, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            Text(product.name, style = MaterialTheme.typography.headlineSmall, color = colors.slateInk)

            // Price Box or Sold-out Alert Box
            if (soldOut) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.roseSoft,
                    border = BorderStroke(1.dp, colors.roseBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("MOMENTANEAMENTE ESAURITO", style = MaterialTheme.typography.labelSmall, color = colors.roseError)
                                Text(
                                    formatPriceIt(product.initialPrice),
                                    style = MaterialTheme.typography.headlineSmall.copy(textDecoration = TextDecoration.LineThrough),
                                    color = colors.slateMuted
                                )
                            }
                            Button(
                                onClick = onNotifyBackInStock,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.slateInk)
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Avvisami", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Text(
                            "Articolo terminato in punto vendita. Esplora i prodotti reali disponibili in cima alla Home di PACOO.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.slateBody
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.slateSurfaceAlt,
                    border = BorderStroke(1.dp, colors.slateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            if (product.isOfferActive && product.offerPrice != null) {
                                Text(
                                    formatPriceIt(product.initialPrice),
                                    style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                                    color = colors.slateMuted
                                )
                                Text(formatPriceIt(product.offerPrice), style = MaterialTheme.typography.displayLarge, color = colors.flashCoral)
                            } else {
                                Text("Disponibile subito in negozio", style = MaterialTheme.typography.labelMedium, color = colors.emeraldDark)
                                Text(formatPriceIt(product.initialPrice), style = MaterialTheme.typography.displayLarge, color = colors.slateInk)
                            }
                        }
                        if (product.isOfferActive) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.emeraldSoft,
                                border = BorderStroke(1.dp, colors.emeraldBorder)
                            ) {
                                Text("Offerta Lampo Attiva", style = MaterialTheme.typography.labelSmall, color = colors.emeraldDark, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
            }

            // Variants
            if (product.hasVariants && (product.colors.isNotEmpty() || product.sizes.isNotEmpty())) {
                if (product.colors.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("COLORI", style = MaterialTheme.typography.labelSmall, color = colors.slateMuted)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            product.colors.forEach { col ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, colors.slateBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(Modifier.size(14.dp).clip(CircleShape).background(Color(col.hex)).border(1.dp, colors.slateBorder, CircleShape))
                                        Text(col.name, style = MaterialTheme.typography.labelMedium, color = colors.slateInk)
                                    }
                                }
                            }
                        }
                    }
                }
                if (product.sizes.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("TAGLIE / MISURE", style = MaterialTheme.typography.labelSmall, color = colors.slateMuted)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            product.sizes.forEach { sz ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.slateSurfaceAlt,
                                    border = BorderStroke(1.dp, colors.slateBorder)
                                ) {
                                    Text(
                                        text = sz,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            textDecoration = if (soldOut) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = colors.slateInk,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(product.description, style = MaterialTheme.typography.bodyMedium, color = colors.slateBody)

            if (shop != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.indigoSoft.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, colors.indigoBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            PlanBadgePill(plan = shop.plan, compact = true)
                            Text(shop.name, style = MaterialTheme.typography.titleMedium, color = colors.slateInk)
                            Text("${shop.address} • %.1f km".format(shop.distanceKm), style = MaterialTheme.typography.bodySmall, color = colors.slateBody)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onVisitShop(shop.id) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.electricIndigo)
                        ) {
                            Text("Vetrina", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
