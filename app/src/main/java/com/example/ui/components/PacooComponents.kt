package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ItalianReview
import com.example.data.PacooCatalogConstants
import com.example.data.ProductEntity
import com.example.data.ShopEntity
import com.example.data.SubscriptionPlan
import com.example.data.calcDiscountPct
import com.example.data.formatCountdown
import com.example.data.formatPriceIt
import com.example.ui.theme.PacooTokens
import com.example.viewmodel.AppMode

@Composable
fun PacooLogoMark(modifier: Modifier = Modifier, size: Dp = 38.dp) {
    val colors = PacooTokens.colors
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            brush = Brush.linearGradient(listOf(colors.electricIndigo, colors.vividViolet)),
            cornerRadius = CornerRadius(w * 0.28f, h * 0.28f),
            size = Size(w, h)
        )
        // Subtle bag handle arc
        drawArc(
            color = Color.White.copy(alpha = 0.42f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.34f, h * 0.14f),
            size = Size(w * 0.32f, h * 0.20f),
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
        )
        // Bold geometric "P"
        val stroke = w * 0.13f
        drawLine(
            color = Color.White,
            start = Offset(w * 0.33f, h * 0.31f),
            end = Offset(w * 0.33f, h * 0.74f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawArc(
            color = Color.White,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.28f, h * 0.31f),
            size = Size(w * 0.36f, h * 0.26f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Coral live-deal dot
        drawCircle(
            color = Color.White,
            radius = w * 0.155f,
            center = Offset(w * 0.73f, h * 0.73f)
        )
        drawCircle(
            brush = colors.coralGradient,
            radius = w * 0.115f,
            center = Offset(w * 0.73f, h * 0.73f)
        )
    }
}

@Composable
fun PacooTopBar(
    currentMode: AppMode,
    hasUserLocation: Boolean = false,
    onLogoClick: () -> Unit,
    onOpenMapClick: () -> Unit,
    onBackToClient: () -> Unit,
    onResetDemo: () -> Unit
) {
    val colors = PacooTokens.colors
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Brand Logo
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onLogoClick)
                        .padding(end = 6.dp)
                        .testTag("pacoo_logo_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PacooLogoMark(size = 38.dp)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = colors.slateInk, fontWeight = FontWeight.ExtraBold)) {
                                    append("PAC")
                                }
                                withStyle(SpanStyle(color = colors.electricIndigo, fontWeight = FontWeight.ExtraBold)) {
                                    append("O")
                                }
                                withStyle(SpanStyle(color = colors.flashCoral, fontWeight = FontWeight.ExtraBold)) {
                                    append("O")
                                }
                            },
                            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = (-0.5).sp)
                        )
                        Text(
                            text = if (currentMode == AppMode.MERCHANT) "AREA RIVENDITORI" else "LOCAL SHOPPING ITALIA",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                            color = colors.slateMuted
                        )
                    }
                }

                // Right Controls: Map GPS Pill in Client Mode, or Return-to-Client Pill in Merchant Mode
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (currentMode == AppMode.CLIENT) {
                        Surface(
                            shape = CircleShape,
                            color = if (hasUserLocation) colors.emeraldSoft else colors.indigoSoft,
                            border = BorderStroke(
                                1.dp,
                                if (hasUserLocation) colors.emeraldBorder else colors.indigoBorder
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onOpenMapClick)
                                .testTag("topbar_open_map_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (hasUserLocation) Icons.Filled.MyLocation else Icons.Filled.Map,
                                    contentDescription = "Apri Mappa",
                                    tint = if (hasUserLocation) colors.emeraldDark else colors.electricIndigo,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (hasUserLocation) "Intorno a te" else "Mappa",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (hasUserLocation) colors.emeraldDark else colors.electricIndigo
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = colors.indigoSoft,
                            border = BorderStroke(1.dp, colors.indigoBorder),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onBackToClient)
                                .testTag("topbar_back_to_client_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ShoppingBag,
                                    contentDescription = "Torna a Vista Cliente",
                                    tint = colors.electricIndigo,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Vista Cliente",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.electricIndigo
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onResetDemo,
                        modifier = Modifier.size(40.dp).testTag("reset_demo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Ripristina dati demo",
                            tint = colors.slateBody,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.slateBorder.copy(alpha = 0.7f), thickness = 1.dp)
        }
    }
}

@Composable
fun PlanBadgePill(
    plan: SubscriptionPlan,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = PacooTokens.colors
    val horizontalPad = if (compact) 8.dp else 10.dp
    val verticalPad = if (compact) 3.dp else 5.dp
    val iconSize = if (compact) 12.dp else 14.dp

    when (plan) {
        SubscriptionPlan.PLATINUM -> {
            Row(
                modifier = modifier
                    .clip(CircleShape)
                    .background(colors.platinumGradient)
                    .padding(horizontal = horizontalPad, vertical = verticalPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = Color.White, modifier = Modifier.size(iconSize))
                Text(
                    text = if (compact) "PLATINUM" else plan.badgeLabel,
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }
        SubscriptionPlan.GOLD -> {
            Row(
                modifier = modifier
                    .clip(CircleShape)
                    .background(colors.goldGradient)
                    .padding(horizontal = horizontalPad, vertical = verticalPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Color.White, modifier = Modifier.size(iconSize))
                Text(
                    text = if (compact) "GOLD" else plan.badgeLabel,
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }
        SubscriptionPlan.FREE -> {
            Row(
                modifier = modifier
                    .clip(CircleShape)
                    .background(colors.slateSurfaceAlt)
                    .border(1.dp, colors.slateBorder, CircleShape)
                    .padding(horizontal = horizontalPad, vertical = verticalPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Filled.Store, contentDescription = null, tint = colors.slateBody, modifier = Modifier.size(iconSize))
                Text(
                    text = plan.badgeLabel,
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                    color = colors.slateBody
                )
            }
        }
    }
}

@Composable
fun ProductPhoto(
    imageRef: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    desaturated: Boolean = false
) {
    val colors = PacooTokens.colors
    val colorFilter = if (desaturated) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.35f) })
    } else null

    val presetRes = PacooCatalogConstants.resolvePresetDrawable(imageRef)
    val modelUrl = PacooCatalogConstants.resolvePresetUrl(imageRef) ?: imageRef

    Box(
        modifier = modifier.background(colors.indigoSoft),
        contentAlignment = Alignment.Center
    ) {
        if (presetRes != null) {
            Image(
                painter = painterResource(id = presetRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize().alpha(if (desaturated) 0.78f else 1f)
            )
        } else {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(modelUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                error = painterResource(id = com.example.R.drawable.img_prod_sneakers_1796834417291),
                placeholder = painterResource(id = com.example.R.drawable.img_prod_jacket_1796834421136),
                modifier = Modifier.fillMaxSize().alpha(if (desaturated) 0.78f else 1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductCard(
    product: ProductEntity,
    shop: ShopEntity?,
    nowMillis: Long,
    onClick: () -> Unit,
    onShopClick: (() -> Unit)? = null,
    isPreview: Boolean = false,
    distanceKmOverride: Double? = null,
    modifier: Modifier = Modifier
) {
    val colors = PacooTokens.colors
    val plan = shop?.plan ?: SubscriptionPlan.FREE
    val discountPct = if (product.isOfferActive) calcDiscountPct(product.initialPrice, product.offerPrice) else 0
    val shownDistanceKm = distanceKmOverride ?: shop?.distanceKm

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .then(if (!isPreview) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = when (plan) {
                SubscriptionPlan.PLATINUM -> colors.platinumBorder
                SubscriptionPlan.GOLD -> colors.goldBorder
                else -> colors.slateBorder
            }
        ),
        shadowElevation = 3.dp
    ) {
        Column {
            // Image + Badges Overlay (always full color; availability is revealed only inside ProductDetailBottomSheet)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            ) {
                ProductPhoto(
                    imageRef = product.imageRef,
                    contentDescription = product.name,
                    desaturated = false,
                    modifier = Modifier.fillMaxSize()
                )

                // Active Offer Badges (Top Left)
                if (product.isOfferActive && discountPct > 0) {
                    FlowRow(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.coralGradient)
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Text("-$discountPct%", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }

                        if (product.offerExpiresAt != null) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.slateInk.copy(alpha = 0.86f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Filled.Timer, contentDescription = null, tint = colors.flashOrange, modifier = Modifier.size(12.dp))
                                Text(
                                    text = formatCountdown(product.offerExpiresAt, nowMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Plan badge top right
                if (plan != SubscriptionPlan.FREE) {
                    PlanBadgePill(
                        plan = plan,
                        compact = true,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    )
                }

                // Category chip bottom left
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = product.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.slateInk,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Product Body
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.model.ifBlank { "MOD-STD" },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = colors.slateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (shownDistanceKm != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = colors.electricIndigo,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "%.1f km".format(shownDistanceKm),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.electricIndigo
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = product.name.ifBlank { "Nome prodotto in anteprima" },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.slateInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Variants preview
                if (product.hasVariants && (product.colors.isNotEmpty() || product.sizes.isNotEmpty())) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        product.colors.take(4).forEach { col ->
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(Color(col.hex))
                                    .border(1.dp, colors.slateBorder, CircleShape)
                            )
                        }
                        product.sizes.take(4).forEach { sz ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.slateSurfaceAlt,
                                border = BorderStroke(1.dp, colors.slateBorder)
                            ) {
                                Text(
                                    text = sz,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.slateBody,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = colors.slateSurfaceAlt)
                Spacer(Modifier.height(10.dp))

                // Price + Shop Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        if (product.isOfferActive && product.offerPrice != null) {
                            Text(
                                text = formatPriceIt(product.initialPrice),
                                style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                                color = colors.slateMuted
                            )
                            Text(
                                text = formatPriceIt(product.offerPrice),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.flashCoral
                            )
                        } else {
                            Text(
                                text = "Prezzo vetrina",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.slateMuted
                            )
                            Text(
                                text = formatPriceIt(product.initialPrice),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.slateInk
                            )
                        }
                    }

                    if (shop != null && onShopClick != null) {
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onShopClick)
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = shop.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.slateInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = shop.city,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.slateMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShopCard(
    shop: ShopEntity,
    totalProducts: Int,
    availableProducts: Int,
    activeOffersCount: Int,
    onClick: () -> Unit,
    distanceKmOverride: Double? = null,
    modifier: Modifier = Modifier
) {
    val colors = PacooTokens.colors
    val shownDistanceKm = distanceKmOverride ?: shop.distanceKm
    val borderColor = when (shop.plan) {
        SubscriptionPlan.PLATINUM -> colors.platinumCyan
        SubscriptionPlan.GOLD -> colors.gold
        else -> colors.slateBorder
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("shop_card_${shop.id}"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (shop.plan != SubscriptionPlan.FREE) 1.5.dp else 1.dp, borderColor),
        shadowElevation = 3.dp
    ) {
        Column {
            if (shop.plan == SubscriptionPlan.PLATINUM) {
                Box(Modifier.fillMaxWidth().height(5.dp).background(colors.platinumGradient))
            } else if (shop.plan == SubscriptionPlan.GOLD) {
                Box(Modifier.fillMaxWidth().height(5.dp).background(colors.goldGradient))
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlanBadgePill(plan = shop.plan, compact = true)
                            Surface(shape = CircleShape, color = colors.indigoSoft) {
                                Text(
                                    text = shop.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.electricIndigo,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = shop.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.slateInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = colors.electricIndigo, modifier = Modifier.size(14.dp))
                            Text(
                                text = shop.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.slateBody,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.goldSoft,
                            border = BorderStroke(1.dp, colors.goldBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = colors.gold, modifier = Modifier.size(13.dp))
                                Text("%.1f".format(shop.rating), style = MaterialTheme.typography.labelMedium, color = colors.goldDeep)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("%.1f km".format(shownDistanceKm), style = MaterialTheme.typography.labelSmall, color = colors.slateMuted)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = shop.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.slateBody,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = colors.slateSurfaceAlt)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.indigoSoft,
                            border = BorderStroke(1.dp, colors.indigoBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Inventory2, contentDescription = null, tint = colors.electricIndigo, modifier = Modifier.size(13.dp))
                                Text("$totalProducts articoli in vetrina", style = MaterialTheme.typography.labelSmall, color = colors.electricIndigo)
                            }
                        }

                        if (activeOffersCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.coralSoft,
                                border = BorderStroke(1.dp, colors.coralBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = colors.flashCoral, modifier = Modifier.size(13.dp))
                                    Text("$activeOffersCount offerte", style = MaterialTheme.typography.labelSmall, color = colors.flashCoral)
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Vetrina", style = MaterialTheme.typography.labelLarge, color = colors.electricIndigo)
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = colors.electricIndigo, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SocialProofSection(
    merchantContext: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = PacooTokens.colors
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Banner Statistiche & Soddisfazione
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.primaryGradient)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(14.dp))
                        Text("PACOO RETAIL NETWORK ITALIA 2026", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }

                Text(
                    text = if (merchantContext) "I numeri reali dei negozianti su PACOO" else "Lo shopping locale corre veloce con PACOO",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = "Trasformiamo le ricerche locali da smartphone in visite reali nel tuo punto vendita, senza commissioni sulle vendite.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatHighlightRow("1.450+", "Oltre 1.450 negozi locali attivi in tutta Italia", Color.White)
                    StatHighlightRow("94%", "94% di commercianti soddisfatti dopo i primi 60 giorni", Color(0xFF6EE7B7))
                    StatHighlightRow("+38%", "+38% di visite in negozio generate dalle offerte lampo locali", Color(0xFFFCD34D))
                }
            }
        }

        // 3 Recensioni Credibili di Rivenditori Italiani
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Cosa dicono i rivenditori italiani",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.slateInk
            )
            PacooCatalogConstants.italianReviews.forEach { review ->
                ItalianReviewCard(review)
            }
        }
    }
}

@Composable
private fun StatHighlightRow(metric: String, label: String, accentColor: Color) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = metric,
                style = MaterialTheme.typography.headlineMedium,
                color = accentColor,
                modifier = Modifier.width(82.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.94f),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ItalianReviewCard(review: ItalianReview) {
    val colors = PacooTokens.colors
    val avatarBrush = when (review.plan) {
        SubscriptionPlan.PLATINUM -> colors.platinumGradient
        SubscriptionPlan.GOLD -> colors.goldGradient
        SubscriptionPlan.FREE -> colors.primaryGradient
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.slateBorder),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(5) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = colors.gold, modifier = Modifier.size(16.dp))
                    }
                }
                PlanBadgePill(plan = review.plan, compact = true)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "\"${review.quote}\"",
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = colors.slateBody
            )
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = colors.slateSurfaceAlt)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(avatarBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Text(review.initials, style = MaterialTheme.typography.titleSmall, color = Color.White)
                }
                Column {
                    Text(review.name, style = MaterialTheme.typography.titleSmall, color = colors.slateInk)
                    Text("${review.shop} • ${review.city}", style = MaterialTheme.typography.bodySmall, color = colors.slateBody)
                    Text(review.category, style = MaterialTheme.typography.labelSmall, color = colors.electricIndigo)
                }
            }
        }
    }
}
