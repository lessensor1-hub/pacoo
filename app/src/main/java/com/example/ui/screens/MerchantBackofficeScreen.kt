package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Euro
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProductEntity
import com.example.data.ShopEntity
import com.example.data.SubscriptionPlan
import com.example.data.calcDiscountPct
import com.example.data.formatCountdown
import com.example.data.formatPriceIt
import com.example.ui.components.PlanBadgePill
import com.example.ui.components.ProductPhoto
import com.example.ui.theme.PacooTokens
import com.example.viewmodel.MerchantTab
import com.example.viewmodel.PacooUiState
import com.example.viewmodel.PacooViewModel

@Composable
fun MerchantBackofficeScreen(
    state: PacooUiState,
    nowMillis: Long,
    viewModel: PacooViewModel
) {
    val merchant = state.loggedMerchant
    if (merchant == null) {
        MerchantLoginScreen(
            state = state,
            onLogin = { u, p -> viewModel.loginMerchant(u, p) },
            onQuickLogin = { u -> viewModel.quickLoginAs(u) }
        )
        return
    }

    if (state.merchantTab != MerchantTab.CATALOG) {
        BackHandler { viewModel.selectMerchantTab(MerchantTab.CATALOG) }
    }

    val colors = PacooTokens.colors
    var showRenameDialog by remember { mutableStateOf(false) }

    val merchantProducts = state.productsForShop(merchant.id)
    val usedSlots = merchantProducts.size
    val maxSlots = merchant.plan.maxProducts
    val isAtLimit = usedSlots >= maxSlots

    val filteredCatalog = remember(merchantProducts, state.merchantCatalogQuery) {
        val q = state.merchantCatalogQuery.trim().lowercase()
        if (q.isEmpty()) merchantProducts
        else merchantProducts.filter {
            "${it.name} ${it.model} ${it.ean} ${it.category}".lowercase().contains(q)
        }
    }

    // Dialog: Slot Limit Blocked (Regola di Blocco)
    state.limitBlockedShop?.let { blockedShop ->
        LimitBlockedDialog(
            shop = blockedShop,
            usedSlots = state.productsForShop(blockedShop.id).size,
            onDismiss = { viewModel.dismissLimitBlockedDialog() },
            onUpgradePlan = { plan -> viewModel.activatePlan(plan) },
            onOpenPlansTab = {
                viewModel.dismissLimitBlockedDialog()
                viewModel.selectMerchantTab(MerchantTab.PLANS)
            }
        )
    }

    // Dialog: Quick Renew Offer
    state.renewOfferProduct?.let { prod ->
        RenewOfferDialog(
            product = prod,
            onDismiss = { viewModel.dismissRenewOfferModal() },
            onApply = { priceText, durationMs ->
                viewModel.applyQuickRenewOffer(prod, priceText, durationMs)
            }
        )
    }

    // Dialog: Rename Shop
    if (showRenameDialog) {
        RenameShopDialog(
            currentName = merchant.name,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                viewModel.renameMerchantShop(newName)
                showRenameDialog = false
            }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Merchant Status Dashboard Header
            item(key = "merchant_header") {
                MerchantHeaderCard(
                    merchant = merchant,
                    usedSlots = usedSlots,
                    maxSlots = maxSlots,
                    isAtLimit = isAtLimit,
                    onRenameClick = { showRenameDialog = true },
                    onLogoutClick = { viewModel.logoutMerchant() },
                    onSimulateNineClick = { viewModel.simulateNineRealProducts() },
                    onOpenPlansClick = { viewModel.selectMerchantTab(MerchantTab.PLANS) }
                )
            }

            // Merchant Sub-Tabs Pill Bar
            item(key = "merchant_subtabs") {
                MerchantSubTabBar(
                    selectedTab = state.merchantTab,
                    catalogCount = usedSlots,
                    onSelectTab = { viewModel.selectMerchantTab(it) }
                )
            }

            when (state.merchantTab) {
                MerchantTab.CATALOG -> {
                    // Search + Quick Add bar
                    item(key = "catalog_controls") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.merchantCatalogQuery,
                                onValueChange = { viewModel.updateMerchantCatalogQuery(it) },
                                placeholder = { Text("Filtra nel tuo catalogo (nome, modello, EAN)...") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.electricIndigo) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedBorderColor = colors.electricIndigo,
                                    unfocusedBorderColor = colors.slateBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("merchant_catalog_search")
                            )

                            Button(
                                onClick = { viewModel.tryOpenAddProduct() },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isAtLimit) colors.roseError else colors.electricIndigo
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("merchant_add_product_cta")
                            ) {
                                Icon(
                                    imageVector = if (isAtLimit) Icons.Filled.Lock else Icons.Filled.AddCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(if (isAtLimit) "Limite" else "Nuovo", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    if (merchantProducts.isEmpty()) {
                        item(key = "catalog_empty") {
                            EmptyMerchantCatalogCard(
                                merchantName = merchant.name,
                                onAddFirst = { viewModel.tryOpenAddProduct() },
                                onSimulateNine = { viewModel.simulateNineRealProducts() }
                            )
                        }
                    } else if (filteredCatalog.isEmpty()) {
                        item(key = "catalog_no_match") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, colors.slateBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Nessun prodotto corrisponde alla ricerca", style = MaterialTheme.typography.titleMedium, color = colors.slateInk)
                                    TextButton(onClick = { viewModel.updateMerchantCatalogQuery("") }) {
                                        Text("Mostra tutto il catalogo")
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredCatalog, key = { it.id }) { prod ->
                            MerchantProductRowCard(
                                product = prod,
                                nowMillis = nowMillis,
                                onToggleAvailability = { viewModel.toggleProductAvailability(prod) },
                                onRenewOffer = { viewModel.openRenewOfferModal(prod) },
                                onEdit = { viewModel.startEditProduct(prod) },
                                onDelete = { viewModel.deleteProduct(prod) }
                            )
                        }
                    }
                }

                MerchantTab.ADD_PRODUCT -> {
                    item(key = "product_editor") {
                        ProductEditorScreen(
                            merchant = merchant,
                            form = state.form,
                            nowMillis = nowMillis,
                            viewModel = viewModel,
                            onCancelEdit = { viewModel.selectMerchantTab(MerchantTab.CATALOG) }
                        )
                    }
                }

                MerchantTab.PLANS -> {
                    item(key = "merchant_plans") {
                        MerchantPlansScreen(
                            merchant = merchant,
                            billingCycle = state.billingCycle,
                            onSelectBillingCycle = { viewModel.setBillingCycle(it) },
                            onActivatePlan = { viewModel.activatePlan(it) }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun MerchantHeaderCard(
    merchant: ShopEntity,
    usedSlots: Int,
    maxSlots: Int,
    isAtLimit: Boolean,
    onRenameClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onSimulateNineClick: () -> Unit,
    onOpenPlansClick: () -> Unit
) {
    val colors = PacooTokens.colors
    val progress = (usedSlots.toFloat() / maxSlots.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.5.dp,
            color = when {
                isAtLimit -> colors.roseBorder
                merchant.plan == SubscriptionPlan.PLATINUM -> colors.platinumBorder
                merchant.plan == SubscriptionPlan.GOLD -> colors.goldBorder
                else -> colors.slateBorder
            }
        ),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(shape = CircleShape, color = colors.indigoSoft) {
                            Text(
                                text = "@${merchant.ownerUsername ?: "partner"}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.electricIndigo,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        PlanBadgePill(plan = merchant.plan, compact = true)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = merchant.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.slateInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        IconButton(
                            onClick = onRenameClick,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("rename_shop_button")
                        ) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Rinomina negozio",
                                tint = colors.electricIndigo,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = "${merchant.address} • ${merchant.zone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.slateMuted
                    )
                }

                OutlinedButton(
                    onClick = onLogoutClick,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("merchant_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Cambia", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Slot Usage Progress Bar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isAtLimit) colors.roseSoft else colors.slateSurfaceAlt,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Slot Prodotti Attivi (${merchant.plan.displayName})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isAtLimit) colors.roseError else colors.slateBody
                        )
                        Text(
                            text = "$usedSlots / $maxSlots",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isAtLimit) colors.roseError else colors.electricIndigo
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (isAtLimit) colors.roseError else colors.electricIndigo,
                        trackColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                    )
                }
            }

            // Quick Utility Row: Simula 9 Prodotti Reali + Gestisci Piano
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (usedSlots < 9) {
                    OutlinedButton(
                        onClick = onSimulateNineClick,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.indigoBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("simulate_nine_products_button")
                    ) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = colors.electricIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Simula 9 Prodotti",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.electricIndigo,
                            maxLines = 1
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenPlansClick,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.platinumBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("header_open_plans_button")
                ) {
                    Icon(
                        Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = colors.platinumBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Cambia Piano",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.platinumBlue,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MerchantSubTabBar(
    selectedTab: MerchantTab,
    catalogCount: Int,
    onSelectTab: (MerchantTab) -> Unit
) {
    val colors = PacooTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.slateSurfaceAlt)
            .border(1.dp, colors.slateBorder, RoundedCornerShape(20.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SubTabPill(
            label = "Catalogo ($catalogCount)",
            selected = selectedTab == MerchantTab.CATALOG,
            tag = "merchant_tab_catalog",
            modifier = Modifier.weight(1f),
            onClick = { onSelectTab(MerchantTab.CATALOG) }
        )
        SubTabPill(
            label = "+ Inserisci",
            selected = selectedTab == MerchantTab.ADD_PRODUCT,
            tag = "merchant_tab_add",
            modifier = Modifier.weight(1f),
            onClick = { onSelectTab(MerchantTab.ADD_PRODUCT) }
        )
        SubTabPill(
            label = "Piani",
            selected = selectedTab == MerchantTab.PLANS,
            tag = "merchant_tab_plans",
            modifier = Modifier.weight(0.9f),
            onClick = { onSelectTab(MerchantTab.PLANS) }
        )
    }
}

@Composable
private fun SubTabPill(
    label: String,
    selected: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = PacooTokens.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (selected) Modifier.background(colors.primaryGradient)
                else Modifier.background(Color.Transparent)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 6.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else colors.slateBody,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyMerchantCatalogCard(
    merchantName: String,
    onAddFirst: () -> Unit,
    onSimulateNine: () -> Unit
) {
    val colors = PacooTokens.colors
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, colors.indigoBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.indigoSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Inventory2, contentDescription = null, tint = colors.electricIndigo, modifier = Modifier.size(28.dp))
            }
            Text(
                text = "Nessun prodotto reale ancora in \"$merchantName\"",
                style = MaterialTheme.typography.titleMedium,
                color = colors.slateInk
            )
            Text(
                text = "Appena pubblichi il primo articolo reale, salirà automaticamente al #1 in Vista Cliente sopra tutte le vetrine civetta esaurite!",
                style = MaterialTheme.typography.bodySmall,
                color = colors.slateBody
            )
            Button(
                onClick = onAddFirst,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.electricIndigo),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("empty_add_first_product")
            ) {
                Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Inserisci il 1° Prodotto Reale")
            }
            OutlinedButton(
                onClick = onSimulateNine,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_simulate_nine_products")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Popola 9 Prodotti Test (per testare limite Free 10/10)")
            }
        }
    }
}

@Composable
private fun MerchantProductRowCard(
    product: ProductEntity,
    nowMillis: Long,
    onToggleAvailability: () -> Unit,
    onRenewOffer: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = PacooTokens.colors
    val soldOut = product.isSoldOut
    val discountPct = if (product.isOfferActive) calcDiscountPct(product.initialPrice, product.offerPrice) else 0
    val isExpiredOffer = product.offerStatus == "expired" && !product.isOfferActive

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            when {
                isExpiredOffer -> colors.goldBorder
                product.isOfferActive && !soldOut -> colors.coralBorder
                else -> colors.slateBorder
            }
        ),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("merchant_product_${product.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                ProductPhoto(
                    imageRef = product.imageRef,
                    contentDescription = product.name,
                    desaturated = soldOut,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(16.dp))
                )

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (soldOut) colors.roseSoft else colors.emeraldSoft
                        ) {
                            Text(
                                text = if (soldOut) "ESAURITO" else "DISPONIBILE",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (soldOut) colors.roseError else colors.emeraldDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = product.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.slateMuted
                        )
                    }

                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.slateInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "${product.model} • EAN ${product.ean}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = colors.slateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Price + Timer / Expired Badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (product.isOfferActive && product.offerPrice != null) {
                            Text(
                                text = formatPriceIt(product.offerPrice),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.flashCoral
                            )
                            Text(
                                text = formatPriceIt(product.initialPrice),
                                style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                                color = colors.slateMuted
                            )
                            if (discountPct > 0) {
                                Surface(shape = CircleShape, color = colors.coralSoft) {
                                    Text(
                                        text = "-$discountPct%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.flashCoral,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = formatPriceIt(product.initialPrice),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.slateInk
                            )
                        }
                    }
                }
            }

            // Live Offer Countdown OR Automatic Price Restoration Badge
            if (product.isOfferActive && product.offerExpiresAt != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.slateInk,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = colors.flashOrange, modifier = Modifier.size(15.dp))
                            Text("Offerta attiva • Ripristino automatico tra:", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                        Text(
                            text = formatCountdown(product.offerExpiresAt, nowMillis),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = colors.flashOrange
                        )
                    }
                }
            } else if (isExpiredOffer) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.goldSoft,
                    border = BorderStroke(1.dp, colors.goldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = colors.goldDeep, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Offerta scaduta – Prezzo pieno ripristinato",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.goldDeep
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.slateSurfaceAlt)

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onToggleAvailability,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("toggle_avail_${product.id}")
                ) {
                    Icon(
                        imageVector = if (soldOut) Icons.Filled.CheckCircle else Icons.Filled.Block,
                        contentDescription = null,
                        tint = if (soldOut) colors.emeraldDark else colors.slateBody,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (soldOut) "Rimetti Disp." else "Esaurito",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onRenewOffer,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.flashCoral),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("renew_offer_${product.id}")
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = if (isExpiredOffer) "Rinnova" else "Offerta",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("edit_prod_${product.id}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Modifica prodotto", tint = colors.electricIndigo)
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("delete_prod_${product.id}")
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Elimina prodotto", tint = colors.roseError)
                }
            }
        }
    }
}

@Composable
private fun LimitBlockedDialog(
    shop: ShopEntity,
    usedSlots: Int,
    onDismiss: () -> Unit,
    onUpgradePlan: (SubscriptionPlan) -> Unit,
    onOpenPlansTab: () -> Unit
) {
    val colors = PacooTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        icon = {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.roseError, modifier = Modifier.size(32.dp))
        },
        title = {
            Text(
                text = "Limite ${shop.plan.displayName} raggiunto ($usedSlots/${shop.plan.maxProducts})",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Hai esaurito gli slot disponibili del tuo piano attuale. Passa subito a un piano superiore per continuare a pubblicare prodotti e aumentare la visibilità in zona.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.slateBody
                )
                if (shop.plan == SubscriptionPlan.FREE) {
                    Button(
                        onClick = { onUpgradePlan(SubscriptionPlan.GOLD) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.goldDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("blocked_upgrade_gold")
                    ) {
                        Text("Attiva Pack GOLD (35 prodotti • 29€/mese)")
                    }
                }
                if (shop.plan != SubscriptionPlan.PLATINUM) {
                    Button(
                        onClick = { onUpgradePlan(SubscriptionPlan.PLATINUM) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.platinumBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("blocked_upgrade_platinum")
                    ) {
                        Text("Attiva Pack PLATINUM (120 prodotti • #1 Zona)")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onOpenPlansTab) {
                Text("Confronta tutti i piani")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Chiudi")
            }
        }
    )
}

@Composable
private fun RenewOfferDialog(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onApply: (String, Long) -> Unit
) {
    val colors = PacooTokens.colors
    var priceText by remember(product.id) {
        mutableStateOf("%.2f".format(product.initialPrice * 0.78).replace(",", "."))
    }
    var selectedDurationMs by remember(product.id) { mutableStateOf(60_000L) }

    val durations = listOf(
        60_000L to "1 Minuto (Test)",
        24L * 3600_000L to "24 Ore",
        7L * 24L * 3600_000L to "7 Giorni"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        icon = {
            Icon(Icons.Filled.Bolt, contentDescription = null, tint = colors.flashCoral, modifier = Modifier.size(30.dp))
        },
        title = {
            Text("Imposta / Rinnova Offerta Lampo", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${product.name} • Prezzo pieno: ${formatPriceIt(product.initialPrice)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.slateBody
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Nuovo Prezzo Offerta (€)") },
                    leadingIcon = { Icon(Icons.Filled.Euro, contentDescription = null, tint = colors.flashCoral) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("renew_offer_price_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    durations.forEach { (ms, label) ->
                        val selected = selectedDurationMs == ms
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colors.coralSoft else colors.slateSurfaceAlt,
                            border = BorderStroke(1.dp, if (selected) colors.flashCoral else colors.slateBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedDurationMs = ms }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.labelLarge, color = colors.slateInk)
                                if (selected) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.flashCoral, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(priceText, selectedDurationMs) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.flashCoral),
                modifier = Modifier.testTag("confirm_renew_offer_button")
            ) {
                Text("Attiva Offerta")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annulla")
            }
        }
    )
}

@Composable
private fun RenameShopDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(currentName) { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Rinomina Negozio", style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Nuovo nome della vetrina") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_shop_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                modifier = Modifier.testTag("confirm_rename_shop_button")
            ) {
                Text("Salva")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annulla")
            }
        }
    )
}
