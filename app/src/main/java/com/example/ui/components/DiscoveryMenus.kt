package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Euro
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PacooCatalogConstants
import com.example.ui.theme.PacooTokens
import com.example.viewmodel.PacooUiState
import com.example.viewmodel.PriceBand
import com.example.viewmodel.ProductSortOption

fun categoryIconFor(category: String): ImageVector = when (category) {
    "Elettronica" -> Icons.Filled.Devices
    "Calzature" -> Icons.Filled.DirectionsRun
    "Abbigliamento" -> Icons.Filled.Checkroom
    "Sport" -> Icons.Filled.FitnessCenter
    "Casa" -> Icons.Filled.Home
    "Bellezza" -> Icons.Filled.FaceRetouchingNatural
    "Accessori" -> Icons.Filled.ShoppingBag
    "Alimentari" -> Icons.Filled.Restaurant
    else -> Icons.Filled.Category
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesMenuBottomSheet(
    selectedCategory: String,
    productCountForCategory: (String) -> Int,
    totalProductsCount: Int,
    onSelectCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PacooTokens.colors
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(colors.primaryGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Category, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(
                        text = "Menù Categorie",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.slateInk
                    )
                    Text(
                        text = "Ordinate in base alle ricerche più popolari in Italia",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.slateMuted
                    )
                }
            }

            // "All categories" option
            val isAllSelected = selectedCategory == "all"
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isAllSelected) colors.indigoSoft else colors.slateSurfaceAlt,
                border = BorderStroke(if (isAllSelected) 1.5.dp else 1.dp, if (isAllSelected) colors.electricIndigo else colors.slateBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        onSelectCategory("all")
                        onDismiss()
                    }
                    .testTag("category_menu_all")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            Icons.Filled.Category,
                            contentDescription = null,
                            tint = if (isAllSelected) colors.electricIndigo else colors.slateBody,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Tutte le categorie",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isAllSelected) colors.electricIndigo else colors.slateInk
                            )
                            Text(
                                text = "$totalProductsCount annunci totali",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.slateMuted
                            )
                        }
                    }
                    if (isAllSelected) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.electricIndigo)
                    }
                }
            }

            HorizontalDivider(color = colors.slateSurfaceAlt)

            PacooCatalogConstants.popularCategories.forEach { meta ->
                val selected = selectedCategory == meta.id
                val count = productCountForCategory(meta.id)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) colors.indigoSoft else Color.White,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) colors.electricIndigo else colors.slateBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            onSelectCategory(meta.id)
                            onDismiss()
                        }
                        .testTag("category_menu_${meta.id.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) colors.electricIndigo else colors.indigoSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIconFor(meta.id),
                                    contentDescription = null,
                                    tint = if (selected) Color.White else colors.electricIndigo,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = meta.id,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.slateInk
                                    )
                                    if (meta.isMostSearched) {
                                        Surface(shape = CircleShape, color = colors.coralSoft) {
                                            Text(
                                                text = "PIÙ CERCATA",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.flashCoral,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = meta.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.slateMuted
                                )
                            }
                        }

                        Surface(shape = CircleShape, color = colors.slateSurfaceAlt) {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.slateBody,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdvancedFiltersBottomSheet(
    state: PacooUiState,
    resultsCount: Int,
    onSelectSort: (ProductSortOption) -> Unit,
    onSelectPriceBand: (PriceBand) -> Unit,
    onSelectMinDiscount: (Int) -> Unit,
    onSelectMaxDistance: (Double?) -> Unit,
    onResetAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PacooTokens.colors
    val discountOptions = listOf(
        0 to "Qualsiasi",
        1 to "Solo in offerta",
        20 to "Almeno -20%",
        30 to "Almeno -30%",
        40 to "Almeno -40%"
    )
    val distanceOptions = listOf(
        null to "Ovunque",
        1.0 to "Entro 1 km",
        2.0 to "Entro 2 km",
        5.0 to "Entro 5 km"
    )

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(colors.primaryGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text("Filtri & Ordinamento", style = MaterialTheme.typography.headlineSmall, color = colors.slateInk)
                    Text("Filtra per prezzo, scontistica o vicinanza", style = MaterialTheme.typography.bodySmall, color = colors.slateMuted)
                }
            }

            // 1. Ordinamento
            FilterGroupHeader(icon = Icons.Filled.SwapVert, title = "Ordina per")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProductSortOption.entries.forEach { opt ->
                    val selected = state.sortOption == opt
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSort(opt) },
                        label = { Text(opt.label, style = MaterialTheme.typography.labelMedium) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.electricIndigo,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("filter_sort_${opt.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(color = colors.slateSurfaceAlt)

            // 2. Fascia di Prezzo
            FilterGroupHeader(icon = Icons.Filled.Euro, title = "Fascia di Prezzo")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PriceBand.entries.forEach { band ->
                    val selected = state.priceBand == band
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPriceBand(band) },
                        label = { Text(band.label, style = MaterialTheme.typography.labelMedium) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.indigoSoft,
                            selectedLabelColor = colors.electricIndigo
                        ),
                        modifier = Modifier.testTag("filter_price_${band.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(color = colors.slateSurfaceAlt)

            // 3. Scontistica
            FilterGroupHeader(icon = Icons.Filled.LocalOffer, title = "Scontistica")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                discountOptions.forEach { (pct, label) ->
                    val selected = state.minDiscountPct == pct
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMinDiscount(pct) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = if (pct > 0) {
                            { Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.coralSoft,
                            selectedLabelColor = colors.flashCoral,
                            selectedLeadingIconColor = colors.flashCoral
                        ),
                        modifier = Modifier.testTag("filter_discount_$pct")
                    )
                }
            }

            HorizontalDivider(color = colors.slateSurfaceAlt)

            // 4. Vicinanza (basata su GPS o centro città)
            FilterGroupHeader(
                icon = Icons.Filled.NearMe,
                title = if (state.userLocation != null) "Vicinanza (dal tuo GPS)" else "Vicinanza"
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                distanceOptions.forEach { (km, label) ->
                    val selected = state.maxDistanceKm == km
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMaxDistance(km) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.emeraldSoft,
                            selectedLabelColor = colors.emeraldDark
                        ),
                        modifier = Modifier.testTag("filter_distance_${km?.toInt() ?: "all"}")
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Footer actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onResetAll,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .weight(0.4f)
                        .testTag("filters_reset_button")
                ) {
                    Text("Azzera", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.electricIndigo),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .weight(0.6f)
                        .testTag("filters_apply_button")
                ) {
                    Text("Mostra $resultsCount risultati", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun FilterGroupHeader(icon: ImageVector, title: String) {
    val colors = PacooTokens.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = colors.electricIndigo, modifier = Modifier.size(18.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = colors.slateInk)
    }
}
