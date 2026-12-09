package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Euro
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.PacooCatalogConstants
import com.example.data.ProductEntity
import com.example.data.ShopEntity
import com.example.data.calcDiscountPct
import com.example.data.encodeColors
import com.example.data.formatCountdown
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductPhoto
import com.example.ui.theme.PacooTokens
import com.example.viewmodel.PacooViewModel
import com.example.viewmodel.ProductFormState
import com.example.viewmodel.SizePresetType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductEditorScreen(
    merchant: ShopEntity,
    form: ProductFormState,
    nowMillis: Long,
    viewModel: PacooViewModel,
    onCancelEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PacooTokens.colors
    val context = LocalContext.current

    // Zero-permission Android Photo Picker (Google Play Policy Compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.updateForm { it.copy(imageRef = uri.toString()) }
        }
    }

    val parsedInitial = form.initialPriceText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val parsedOffer = form.offerPriceText.replace(",", ".").toDoubleOrNull()
    val liveDiscountPct = if (form.enableOffer) calcDiscountPct(parsedInitial, parsedOffer) else 0

    val previewEntity = ProductEntity(
        id = form.editingProductId ?: "preview",
        shopId = merchant.id,
        name = form.name.ifBlank { "Es. Giacca Tecnica Urban Impermeabile" },
        model = form.model.ifBlank { "MOD-2026" },
        ean = form.ean.ifBlank { "8001234567890" },
        category = form.category,
        description = form.description.ifBlank { "Disponibile subito in negozio." },
        imageRef = form.imageRef.ifBlank { PacooCatalogConstants.presetPhotos.first().key },
        initialPrice = parsedInitial.coerceAtLeast(1.0),
        offerPrice = if (form.enableOffer && parsedOffer != null && parsedOffer > 0.0) parsedOffer else null,
        isOfferActive = form.enableOffer && parsedOffer != null && parsedOffer > 0.0 && parsedOffer < parsedInitial,
        offerExpiresAt = if (form.enableOffer) form.offerExpiresAtMs else null,
        offerStatus = if (form.enableOffer) "active" else "none",
        isBait = false,
        isAvailable = true,
        soldOutLabel = null,
        hasVariants = form.hasVariants,
        colorsSerialized = if (form.hasVariants) encodeColors(form.selectedColors) else "",
        sizesSerialized = if (form.hasVariants) form.selectedSizes.joinToString("|") else "",
        createdAt = nowMillis
    )

    val customColorChoices = listOf(
        0xFF7C3AEDL, 0xFFEC4899L, 0xFF06B6D4L, 0xFFF59E0BL, 0xFF10B981L, 0xFFDC2626L
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editor Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (form.editingProductId != null) "Modifica Prodotto" else "Inserisci Prodotto Reale",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.slateInk
                )
                Text(
                    text = "Pubblicato subito in cima ai risultati per ${merchant.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.slateBody
                )
            }
            if (form.editingProductId != null) {
                OutlinedButton(
                    onClick = onCancelEdit,
                    shape = CircleShape,
                    modifier = Modifier.testTag("cancel_edit_product_button")
                ) {
                    Text("Annulla")
                }
            }
        }

        // SECTION 1: Identificativi (Nome, Modello, Categoria, EAN + Genera EAN di test)
        EditorSectionCard(title = "1. Identificativi & Categoria") {
            OutlinedTextField(
                value = form.name,
                onValueChange = { value -> viewModel.updateForm { it.copy(name = value) } },
                label = { Text("Nome Prodotto *") },
                placeholder = { Text("es. Sneakers Running Pro Carbon") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.electricIndigo),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input")
            )

            OutlinedTextField(
                value = form.model,
                onValueChange = { value -> viewModel.updateForm { it.copy(model = value) } },
                label = { Text("Modello / Codice Articolo") },
                placeholder = { Text("es. RUN-CARBON-26") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.electricIndigo),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_model_input")
            )

            // EAN + Genera EAN di test
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = form.ean,
                    onValueChange = { value -> viewModel.updateForm { it.copy(ean = value) } },
                    label = { Text("Codice EAN-13") },
                    placeholder = { Text("800...") },
                    leadingIcon = { Icon(Icons.Filled.QrCode2, contentDescription = null, tint = colors.electricIndigo) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.electricIndigo),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_ean_input")
                )
                Button(
                    onClick = { viewModel.generateFormEan() },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.indigoSoft, contentColor = colors.electricIndigo),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("generate_ean_button")
                ) {
                    Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Genera EAN", style = MaterialTheme.typography.labelMedium)
                }
            }

            Text(
                text = "Categoria Merceologica (attiva/nasconde le varianti automaticamente)",
                style = MaterialTheme.typography.labelMedium,
                color = colors.slateBody
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PacooCatalogConstants.allCategories.forEach { cat ->
                    val selected = form.category == cat
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.updateFormCategory(cat) },
                        label = { Text(cat, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.electricIndigo,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("editor_category_${cat.lowercase()}")
                    )
                }
            }
        }

        // SECTION 2: Varianti Condizionali Dinamiche (Colori + Taglie/Misure)
        EditorSectionCard(title = "2. Varianti Condizionali (Colore & Taglia)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Abilita varianti colore e taglia",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.slateInk
                    )
                    Text(
                        text = if (form.category in PacooCatalogConstants.categoriesWithVariants) {
                            "Attivate automaticamente per ${form.category}."
                        } else {
                            "Nascoste automaticamente per ${form.category}. Puoi attivarle manualmente."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.slateMuted
                    )
                }
                Switch(
                    checked = form.hasVariants,
                    onCheckedChange = { enabled -> viewModel.updateForm { it.copy(hasVariants = enabled) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = colors.electricIndigo),
                    modifier = Modifier.testTag("toggle_variants_switch")
                )
            }

            if (form.hasVariants) {
                HorizontalDivider(color = colors.slateSurfaceAlt)

                // Colors
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = colors.electricIndigo, modifier = Modifier.size(18.dp))
                    Text("Colori disponibili", style = MaterialTheme.typography.labelLarge, color = colors.slateInk)
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PacooCatalogConstants.presetColors.forEach { colorOpt ->
                        val isSelected = form.selectedColors.any { it.name == colorOpt.name }
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) colors.indigoSoft else colors.slateSurfaceAlt,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) colors.electricIndigo else colors.slateBorder
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { viewModel.toggleFormColor(colorOpt) }
                                .testTag("color_chip_${colorOpt.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(colorOpt.hex))
                                        .border(1.dp, colors.slateBorder, CircleShape)
                                )
                                Text(
                                    text = colorOpt.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) colors.electricIndigo else colors.slateBody
                                )
                            }
                        }
                    }
                }

                // Custom color adder
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = form.customColorName,
                        onValueChange = { v -> viewModel.updateForm { it.copy(customColorName = v) } },
                        label = { Text("Colore custom") },
                        placeholder = { Text("es. Ottanio") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_color_name_input")
                    )
                    Button(
                        onClick = { viewModel.addCustomFormColor() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.electricIndigo),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("add_custom_color_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Aggiungi colore", modifier = Modifier.size(18.dp))
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tonalità:", style = MaterialTheme.typography.labelSmall, color = colors.slateMuted)
                    customColorChoices.forEach { hex ->
                        val active = form.customColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) colors.slateInk else Color.White,
                                    shape = CircleShape
                                )
                                .clickable { viewModel.updateForm { it.copy(customColorHex = hex) } },
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.slateSurfaceAlt)

                // Sizes Preset Selector (XS-XL vs 38-45)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Straighten, contentDescription = null, tint = colors.electricIndigo, modifier = Modifier.size(18.dp))
                        Text("Taglie / Misure", style = MaterialTheme.typography.labelLarge, color = colors.slateInk)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = form.sizePresetType == SizePresetType.APPAREL,
                            onClick = { viewModel.setFormSizePreset(SizePresetType.APPAREL) },
                            label = { Text("XS–XL") },
                            modifier = Modifier.testTag("size_preset_apparel")
                        )
                        FilterChip(
                            selected = form.sizePresetType == SizePresetType.SHOES,
                            onClick = { viewModel.setFormSizePreset(SizePresetType.SHOES) },
                            label = { Text("38–45") },
                            modifier = Modifier.testTag("size_preset_shoes")
                        )
                    }
                }

                val sizePool = if (form.sizePresetType == SizePresetType.SHOES) {
                    PacooCatalogConstants.shoeSizes
                } else {
                    PacooCatalogConstants.apparelSizes
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sizePool.forEach { sz ->
                        val selected = sz in form.selectedSizes
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colors.electricIndigo else colors.slateSurfaceAlt,
                            border = BorderStroke(1.dp, if (selected) colors.electricIndigo else colors.slateBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.toggleFormSize(sz) }
                                .testTag("size_chip_$sz")
                        ) {
                            Text(
                                text = sz,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else colors.slateInk,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // SECTION 3: Media & Descrizione (Photo Picker + 5 Preset + URL)
        EditorSectionCard(title = "3. Foto Prodotto & Descrizione") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.electricIndigo),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("pick_photo_button")
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Carica da Galleria")
                }

                Text(
                    text = "oppure scegli una foto rapida qui sotto",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.slateMuted,
                    modifier = Modifier.weight(1f)
                )
            }

            // 5 Clickable Preset Product Photos
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(PacooCatalogConstants.presetPhotos, key = { it.key }) { preset ->
                    val selected = form.imageRef == preset.key
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { viewModel.updateForm { it.copy(imageRef = preset.key) } }
                            .testTag("preset_photo_${preset.key}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) colors.electricIndigo else colors.slateBorder,
                                    shape = RoundedCornerShape(16.dp)
                                )
                        ) {
                            ProductPhoto(
                                imageRef = preset.key,
                                contentDescription = preset.label,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(colors.electricIndigo),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) colors.electricIndigo else colors.slateBody
                        )
                    }
                }
            }

            OutlinedTextField(
                value = if (form.imageRef.startsWith("preset:")) "" else form.imageRef,
                onValueChange = { url ->
                    viewModel.updateForm {
                        it.copy(imageRef = url.ifBlank { PacooCatalogConstants.presetPhotos.first().key })
                    }
                },
                label = { Text("URL foto personalizzato (opzionale)") },
                placeholder = { Text("https://...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_image_url_input")
            )

            OutlinedTextField(
                value = form.description,
                onValueChange = { desc -> viewModel.updateForm { it.copy(description = desc) } },
                label = { Text("Descrizione dettagliata") },
                placeholder = { Text("Materiali, vestibilità, ritiro rapido in negozio...") },
                minLines = 3,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_description_input")
            )
        }

        // SECTION 4: Prezzo & Automatismo Offerta a Tempo
        EditorSectionCard(title = "4. Prezzi & Automatismo Offerta Lampo") {
            OutlinedTextField(
                value = form.initialPriceText,
                onValueChange = { p -> viewModel.updateForm { it.copy(initialPriceText = p) } },
                label = { Text("Prezzo Iniziale (€) *") },
                leadingIcon = { Icon(Icons.Filled.Euro, contentDescription = null, tint = colors.electricIndigo) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_initial_price_input")
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (form.enableOffer) colors.coralSoft else colors.slateSurfaceAlt,
                border = BorderStroke(1.dp, if (form.enableOffer) colors.coralBorder else colors.slateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = if (form.enableOffer) colors.flashCoral else colors.slateMuted
                        )
                        Column {
                            Text(
                                text = "Attiva Offerta a Tempo",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.slateInk
                            )
                            Text(
                                text = "Alla scadenza ripristina automaticamente il prezzo pieno",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.slateBody
                            )
                        }
                    }
                    Switch(
                        checked = form.enableOffer,
                        onCheckedChange = { en -> viewModel.updateForm { it.copy(enableOffer = en) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.flashCoral),
                        modifier = Modifier.testTag("toggle_offer_switch")
                    )
                }
            }

            if (form.enableOffer) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = form.offerPriceText,
                        onValueChange = { p -> viewModel.updateForm { it.copy(offerPriceText = p) } },
                        label = { Text("Prezzo Offerta (€)") },
                        leadingIcon = { Icon(Icons.Filled.Euro, contentDescription = null, tint = colors.flashCoral) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_offer_price_input")
                    )

                    if (liveDiscountPct > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.coralGradient)
                                .padding(horizontal = 14.dp, vertical = 15.dp)
                        ) {
                            Text(
                                text = "-$liveDiscountPct%",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                        }
                    }
                }

                Text(
                    text = "Durata rapida offerta (verifica automatica ogni 5 sec):",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.slateBody
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickTimerChip(
                        label = "Offerta Lampo 1 min (Test)",
                        highlight = true,
                        selected = form.offerDurationLabel == "1 minuto (Test)",
                        tag = "quick_timer_1min",
                        onClick = { viewModel.setQuickOfferDuration(60_000L, "1 minuto (Test)") }
                    )
                    QuickTimerChip(
                        label = "+24 ore",
                        highlight = false,
                        selected = form.offerDurationLabel == "24 ore",
                        tag = "quick_timer_24h",
                        onClick = { viewModel.setQuickOfferDuration(24L * 3600_000L, "24 ore") }
                    )
                    QuickTimerChip(
                        label = "+7 giorni",
                        highlight = false,
                        selected = form.offerDurationLabel == "7 giorni",
                        tag = "quick_timer_7d",
                        onClick = { viewModel.setQuickOfferDuration(7L * 24L * 3600_000L, "7 giorni") }
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.slateInk,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = colors.flashOrange, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Scadenza: ${form.offerDurationLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                        Text(
                            text = formatCountdown(form.offerExpiresAtMs, nowMillis),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = colors.flashOrange
                        )
                    }
                }
            }
        }

        // SECTION 5: Anteprima Live della Scheda Cliente
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.indigoSoft.copy(alpha = 0.65f),
            border = BorderStroke(1.5.dp, colors.indigoBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = colors.electricIndigo, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Anteprima Live Scheda Cliente",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.electricIndigo
                    )
                }
                ProductCard(
                    product = previewEntity,
                    shop = merchant,
                    nowMillis = nowMillis,
                    onClick = {},
                    onShopClick = null,
                    isPreview = true
                )
            }
        }

        // Submit Button
        Button(
            onClick = { viewModel.submitProductForm() },
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.electricIndigo),
            contentPadding = PaddingValues(vertical = 15.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("submit_product_button")
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (form.editingProductId != null) "Salva Modifiche Prodotto" else "Pubblica Prodotto Reale su PACOO",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White
            )
        }
    }
}

@Composable
private fun EditorSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = PacooTokens.colors
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.slateBorder),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.slateInk
            )
            content()
        }
    }
}

@Composable
private fun QuickTimerChip(
    label: String,
    highlight: Boolean,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val colors = PacooTokens.colors
    val bg = when {
        selected && highlight -> colors.flashCoral
        selected -> colors.electricIndigo
        highlight -> colors.coralSoft
        else -> colors.slateSurfaceAlt
    }
    val border = when {
        selected && highlight -> colors.flashCoral
        selected -> colors.electricIndigo
        highlight -> colors.coralBorder
        else -> colors.slateBorder
    }
    val textColor = when {
        selected -> Color.White
        highlight -> colors.flashCoral
        else -> colors.slateBody
    }

    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (highlight) Icons.Filled.Bolt else Icons.Filled.Timer,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = textColor
            )
        }
    }
}
