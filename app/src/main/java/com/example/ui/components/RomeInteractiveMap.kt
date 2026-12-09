package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.DeviceGeoPoint
import com.example.data.DeviceLocationHelper
import com.example.data.ProductEntity
import com.example.data.ShopEntity
import com.example.data.SubscriptionPlan
import com.example.data.calcDiscountPct
import com.example.data.formatPriceIt
import com.example.ui.theme.PacooTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

private const val ROME_CENTER_LAT = 41.9005
private const val ROME_CENTER_LNG = 12.4765
private const val BASE_ZOOM = 14

private fun latLngToWorldTile(lat: Double, lng: Double, zoom: Int): Pair<Double, Double> {
    val n = 2.0.pow(zoom.toDouble())
    val x = (lng + 180.0) / 360.0 * n
    val latRad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
    val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n
    return x to y
}

/**
 * Prominent compact live Map Preview card shown at the top of Client Home.
 * Centers dynamically on the device's geolocation (when available) or Roma Centro,
 * and opens the dedicated FullScreenMapScreen on tap.
 */
@Composable
fun MapPreviewCard(
    shops: List<ShopEntity>,
    productsForShop: (String) -> List<ProductEntity>,
    userLocation: DeviceGeoPoint?,
    hasLocationPermission: Boolean,
    isLocating: Boolean,
    onRequestLocation: () -> Unit,
    onOpenFullScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PacooTokens.colors
    val activeShopsCount = remember(shops) {
        shops.count { s -> productsForShop(s.id).any { !it.isSoldOut } }
    }
    val distanceToRomeKm = remember(userLocation) {
        userLocation?.let { DeviceLocationHelper.distanceKm(it.lat, it.lng, ROME_CENTER_LAT, ROME_CENTER_LNG) }
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, colors.indigoBorder),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("map_preview_card")
    ) {
        Column {
            // Top bar of Preview Card: GPS status + Locate action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (userLocation != null) colors.platinumGradient else colors.primaryGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (userLocation != null) Icons.Filled.GpsFixed else Icons.Filled.Explore,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (userLocation != null) "Mappa intorno a te" else "Mappa Negozi & Offerte",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.slateInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                isLocating -> "Rilevamento posizione GPS..."
                                userLocation != null -> {
                                    val coordLabel = "%.3f, %.3f".format(userLocation.lat, userLocation.lng)
                                    if (distanceToRomeKm != null && distanceToRomeKm < 25.0) {
                                        "GPS attivo • ${shops.size} negozi in zona"
                                    } else {
                                        "GPS attivo ($coordLabel) • ${shops.size} negozi"
                                    }
                                }
                                else -> "Roma Centro • ${shops.size} negozi (${activeShopsCount} attivi)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (userLocation != null) colors.emeraldDark else colors.slateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // GPS Permission / Refresh Pill
                Surface(
                    shape = CircleShape,
                    color = if (userLocation != null) colors.emeraldSoft else colors.indigoSoft,
                    border = BorderStroke(
                        1.dp,
                        if (userLocation != null) colors.emeraldBorder else colors.indigoBorder
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onRequestLocation)
                        .testTag("map_preview_gps_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = colors.electricIndigo,
                                modifier = Modifier.size(13.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = "Usa posizione GPS",
                                tint = if (userLocation != null) colors.emeraldDark else colors.electricIndigo,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = when {
                                isLocating -> "GPS..."
                                userLocation != null -> "Aggiorna"
                                hasLocationPermission -> "Localizza"
                                else -> "Attiva GPS"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (userLocation != null) colors.emeraldDark else colors.electricIndigo
                        )
                    }
                }
            }

            // Live Interactive Map Viewport Preview (tappable to open full screen!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(212.dp)
                    .clickable(onClick = onOpenFullScreen)
                    .testTag("map_preview_open_fullscreen_area")
            ) {
                MapViewportCanvas(
                    shops = shops,
                    productsForShop = productsForShop,
                    centerLat = userLocation?.lat ?: ROME_CENTER_LAT,
                    centerLng = userLocation?.lng ?: ROME_CENTER_LNG,
                    userLocation = userLocation,
                    scale = 0.96f,
                    panOffset = Offset.Zero,
                    selectedShopId = null,
                    interactive = false,
                    onTransform = { _, _ -> },
                    onPinClick = { onOpenFullScreen() },
                    modifier = Modifier.fillMaxSize()
                )

                // Subtle bottom scrim for button readability
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(74.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0x880F172A))
                            )
                        )
                )

                // Bottom Overlay: Plan legend + "Apri a schermo intero" pill CTA
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.93f),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LegendDot(colors.platinumCyan, "Platinum")
                            LegendDot(colors.gold, "Gold")
                            LegendDot(colors.electricIndigo, "Free")
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.electricIndigo,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenFullScreen)
                            .testTag("map_preview_fullscreen_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInFull,
                                contentDescription = "Apri mappa a schermo intero",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Schermo intero",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dedicated Full-Screen Interactive Map Page opened from the Map Preview or Bottom Nav.
 * Supports real device geolocation centering, pinch-zoom, pan, Roma shops quick jump,
 * and floating shop preview cards.
 */
@Composable
fun FullScreenMapScreen(
    shops: List<ShopEntity>,
    productsForShop: (String) -> List<ProductEntity>,
    userLocation: DeviceGeoPoint?,
    hasLocationPermission: Boolean,
    isLocating: Boolean,
    onRequestLocation: () -> Unit,
    onOpenStorefront: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PacooTokens.colors
    var focusOnUser by remember(userLocation != null) { mutableStateOf(userLocation != null) }
    var scale by remember { mutableFloatStateOf(1.08f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var selectedShopId by remember { mutableStateOf<String?>(null) }

    // Automatically re-center when a new GPS fix arrives if user requested it
    LaunchedEffect(userLocation) {
        if (userLocation != null && focusOnUser) {
            panOffset = Offset.Zero
        }
    }

    val activeCenterLat = if (focusOnUser && userLocation != null) userLocation.lat else ROME_CENTER_LAT
    val activeCenterLng = if (focusOnUser && userLocation != null) userLocation.lng else ROME_CENTER_LNG

    val distanceToRomeKm = remember(userLocation) {
        userLocation?.let { DeviceLocationHelper.distanceKm(it.lat, it.lng, ROME_CENTER_LAT, ROME_CENTER_LNG) }
    }
    val userFarFromRome = distanceToRomeKm != null && distanceToRomeKm > 25.0

    val selectedShop = remember(selectedShopId, shops) {
        shops.firstOrNull { it.id == selectedShopId }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFEEF3F8))
            .testTag("fullscreen_map_screen")
    ) {
        // 1. Full-Screen Live Map Canvas
        MapViewportCanvas(
            shops = shops,
            productsForShop = productsForShop,
            centerLat = activeCenterLat,
            centerLng = activeCenterLng,
            userLocation = userLocation,
            scale = scale,
            panOffset = panOffset,
            selectedShopId = selectedShopId,
            interactive = true,
            onTransform = { newScale, newPan ->
                scale = newScale
                panOffset = newPan
            },
            onPinClick = { shopId -> selectedShopId = shopId },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Floating Top Overlay Bar (Back + Title + GPS Status)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, colors.slateBorder),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("fullscreen_map_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Torna indietro",
                                tint = colors.slateInk
                            )
                        }
                        Column {
                            Text(
                                text = if (focusOnUser && userLocation != null) "Mappa • La tua posizione" else "Mappa PACOO • Roma",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.slateInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    isLocating -> "Ricerca segnale GPS..."
                                    userLocation != null -> "GPS attivo (${"%.4f".format(userLocation.lat)}, ${"%.4f".format(userLocation.lng)})"
                                    else -> "Geolocalizzazione disattivata • Vista Roma"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (userLocation != null) colors.emeraldDark else colors.slateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (userLocation != null) colors.emeraldSoft else colors.indigoSoft,
                        border = BorderStroke(
                            1.dp,
                            if (userLocation != null) colors.emeraldBorder else colors.indigoBorder
                        ),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                focusOnUser = true
                                panOffset = Offset.Zero
                                onRequestLocation()
                            }
                            .testTag("fullscreen_map_gps_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isLocating) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = colors.electricIndigo,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = "Posizione GPS",
                                    tint = if (userLocation != null) colors.emeraldDark else colors.electricIndigo,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = if (hasLocationPermission) "GPS" else "Attiva GPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (userLocation != null) colors.emeraldDark else colors.electricIndigo
                            )
                        }
                    }
                }
            }

            // Quick Legend + Smart Jump Chip (if device GPS is far from Rome)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, colors.slateBorder),
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDot(colors.platinumCyan, "Platinum")
                        LegendDot(colors.gold, "Gold")
                        LegendDot(colors.electricIndigo, "Free")
                    }
                }

                if (userLocation != null) {
                    Surface(
                        shape = CircleShape,
                        color = if (focusOnUser && userFarFromRome) colors.electricIndigo else Color.White.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, if (focusOnUser && userFarFromRome) colors.electricIndigo else colors.indigoBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                focusOnUser = !focusOnUser
                                panOffset = Offset.Zero
                                scale = 1.08f
                            }
                            .testTag("fullscreen_map_toggle_focus_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (focusOnUser) Icons.Filled.Store else Icons.Filled.MyLocation,
                                contentDescription = null,
                                tint = if (focusOnUser && userFarFromRome) Color.White else colors.electricIndigo,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (focusOnUser) "Vedi negozi Roma" else "Torna su di me",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (focusOnUser && userFarFromRome) Color.White else colors.electricIndigo
                            )
                        }
                    }
                }
            }
        }

        // 3. Floating Right-Side Zoom & Recenter Controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MapControlButton(icon = Icons.Filled.Add, desc = "Zoom avanti") {
                scale = (scale * 1.22f).coerceAtMost(2.5f)
            }
            MapControlButton(icon = Icons.Filled.Remove, desc = "Zoom indietro") {
                scale = (scale / 1.22f).coerceAtLeast(0.75f)
            }
            MapControlButton(icon = Icons.Filled.MyLocation, desc = "Centra sulla mia posizione") {
                if (userLocation != null) {
                    focusOnUser = true
                    scale = 1.1f
                    panOffset = Offset.Zero
                } else {
                    onRequestLocation()
                }
            }
        }

        // 4. Floating Bottom Shop Preview Card when a Pin is Tapped
        androidx.compose.animation.AnimatedVisibility(
            visible = selectedShop != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(14.dp)
        ) {
            selectedShop?.let { shop ->
                MapShopPopupCard(
                    shop = shop,
                    shopProds = productsForShop(shop.id),
                    userLocation = userLocation,
                    onClose = { selectedShopId = null },
                    onOpenStorefront = { onOpenStorefront(shop.id) }
                )
            }
        }
    }
}

/**
 * Embedded Split-Screen Interactive Map (used on Tablet/Expanded screens alongside results)
 * with full GPS support and an "Espandi" full-screen button.
 */
@Composable
fun RomeInteractiveMap(
    shops: List<ShopEntity>,
    productsForShop: (String) -> List<ProductEntity>,
    userLocation: DeviceGeoPoint? = null,
    isLocating: Boolean = false,
    onRequestLocation: () -> Unit = {},
    onOpenFullScreen: (() -> Unit)? = null,
    onOpenStorefront: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PacooTokens.colors
    var focusOnUser by remember(userLocation != null) { mutableStateOf(userLocation != null) }
    var scale by remember { mutableFloatStateOf(1.05f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var selectedShopId by remember { mutableStateOf<String?>(null) }

    val activeCenterLat = if (focusOnUser && userLocation != null) userLocation.lat else ROME_CENTER_LAT
    val activeCenterLng = if (focusOnUser && userLocation != null) userLocation.lng else ROME_CENTER_LNG

    val selectedShop = remember(selectedShopId, shops) {
        shops.firstOrNull { it.id == selectedShopId }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .testTag("rome_interactive_map"),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFFEAF0F6),
        border = BorderStroke(1.dp, colors.slateBorder),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(colors.emerald))
                    Text(
                        text = if (focusOnUser && userLocation != null) "Mappa • Intorno a te" else "Mappa PACOO • Roma",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.slateInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenFullScreen != null) {
                        Surface(
                            shape = CircleShape,
                            color = colors.indigoSoft,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onOpenFullScreen)
                                .testTag("split_map_expand_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.OpenInFull, contentDescription = "Schermo intero", tint = colors.electricIndigo, modifier = Modifier.size(13.dp))
                                Text("Espandi", style = MaterialTheme.typography.labelSmall, color = colors.electricIndigo)
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            ) {
                MapViewportCanvas(
                    shops = shops,
                    productsForShop = productsForShop,
                    centerLat = activeCenterLat,
                    centerLng = activeCenterLng,
                    userLocation = userLocation,
                    scale = scale,
                    panOffset = panOffset,
                    selectedShopId = selectedShopId,
                    interactive = true,
                    onTransform = { newScale, newPan ->
                        scale = newScale
                        panOffset = newPan
                    },
                    onPinClick = { selectedShopId = it },
                    modifier = Modifier.fillMaxSize()
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MapControlButton(icon = Icons.Filled.Add, desc = "Zoom avanti") {
                        scale = (scale * 1.2f).coerceAtMost(2.3f)
                    }
                    MapControlButton(icon = Icons.Filled.Remove, desc = "Zoom indietro") {
                        scale = (scale / 1.2f).coerceAtLeast(0.75f)
                    }
                    MapControlButton(
                        icon = if (isLocating) Icons.Filled.GpsFixed else Icons.Filled.MyLocation,
                        desc = "Posizione dispositivo"
                    ) {
                        if (userLocation != null) {
                            focusOnUser = !focusOnUser
                            panOffset = Offset.Zero
                            scale = 1.05f
                        } else {
                            onRequestLocation()
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = selectedShop != null,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                ) {
                    selectedShop?.let { shop ->
                        MapShopPopupCard(
                            shop = shop,
                            shopProds = productsForShop(shop.id),
                            userLocation = userLocation,
                            onClose = { selectedShopId = null },
                            onOpenStorefront = { onOpenStorefront(shop.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapViewportCanvas(
    shops: List<ShopEntity>,
    productsForShop: (String) -> List<ProductEntity>,
    centerLat: Double,
    centerLng: Double,
    userLocation: DeviceGeoPoint?,
    scale: Float,
    panOffset: Offset,
    selectedShopId: String?,
    interactive: Boolean,
    onTransform: (Float, Offset) -> Unit,
    onPinClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PacooTokens.colors
    val pulseTransition = rememberInfiniteTransition(label = "map_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.85f,
        animationSpec = infiniteRepeatable(animation = tween(1600), repeatMode = RepeatMode.Restart),
        label = "pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(animation = tween(1600), repeatMode = RepeatMode.Restart),
        label = "pulse_alpha"
    )

    val isNearRome = remember(centerLat, centerLng) {
        DeviceLocationHelper.distanceKm(centerLat, centerLng, ROME_CENTER_LAT, ROME_CENTER_LNG) < 20.0
    }

    BoxWithConstraints(
        modifier = modifier
            .then(
                if (interactive) {
                    Modifier.pointerInput(scale, panOffset) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(0.75f, 2.5f)
                            val newPan = Offset(
                                x = (panOffset.x + pan.x).coerceIn(-460f * newScale, 460f * newScale),
                                y = (panOffset.y + pan.y).coerceIn(-460f * newScale, 460f * newScale)
                            )
                            onTransform(newScale, newPan)
                        }
                    }
                } else Modifier
            )
    ) {
        val density = LocalDensity.current
        val viewWidthPx = with(density) { maxWidth.toPx() }
        val viewHeightPx = with(density) { maxHeight.toPx() }
        val tileSizePx = 256f * scale
        val (centerTileX, centerTileY) = remember(centerLat, centerLng) {
            latLngToWorldTile(centerLat, centerLng, BASE_ZOOM)
        }
        val centerTileIntX = centerTileX.toInt()
        val centerTileIntY = centerTileY.toInt()

        fun project(lat: Double, lng: Double): Offset {
            val (tx, ty) = latLngToWorldTile(lat, lng, BASE_ZOOM)
            val dx = (tx - centerTileX).toFloat() * tileSizePx
            val dy = (ty - centerTileY).toFloat() * tileSizePx
            return Offset(
                x = viewWidthPx / 2f + dx + panOffset.x,
                y = viewHeightPx / 2f + dy + panOffset.y
            )
        }

        // 1. Crisp Architectural Vector Fallback Basemap
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Color(0xFFEEF3F8))

            val gridStep = 48f * scale
            val startX = ((panOffset.x % gridStep) + gridStep) % gridStep
            val startY = ((panOffset.y % gridStep) + gridStep) % gridStep
            var gx = startX - gridStep
            while (gx < size.width + gridStep) {
                drawLine(Color(0xFFE2E8F0), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1.5f)
                gx += gridStep
            }
            var gy = startY - gridStep
            while (gy < size.height + gridStep) {
                drawLine(Color(0xFFE2E8F0), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.5f)
                gy += gridStep
            }

            if (isNearRome) {
                val tiberPoints = listOf(
                    41.9160 to 12.4730,
                    41.9095 to 12.4738,
                    41.9040 to 12.4712,
                    41.9016 to 12.4660,
                    41.8980 to 12.4648,
                    41.8935 to 12.4695,
                    41.8902 to 12.4765,
                    41.8860 to 12.4780
                ).map { (la, ln) -> project(la, ln) }

                val tiberPath = Path().apply {
                    tiberPoints.forEachIndexed { idx, pt ->
                        if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                }
                drawPath(
                    path = tiberPath,
                    color = Color(0xFFBAE6FD),
                    style = Stroke(width = 22f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val avenues = listOf(
                    listOf(41.9106 to 12.4764, 41.8958 to 12.4823),
                    listOf(41.9098 to 12.4580, 41.9082 to 12.4730),
                    listOf(41.9012 to 12.4660, 41.8956 to 12.4810)
                )
                avenues.forEach { pts ->
                    val p0 = project(pts[0].first, pts[0].second)
                    val p1 = project(pts[1].first, pts[1].second)
                    drawLine(Color.White, p0, p1, strokeWidth = 7f * scale, cap = StrokeCap.Round)
                }
            }
        }

        // 2. Live OpenStreetMap Tiles centered dynamically on active coordinates (GPS or Roma)
        val context = LocalContext.current
        val tileDp = with(density) { tileSizePx.toDp() }
        val maxTileIndex = (1 shl BASE_ZOOM) - 1
        for (dx in -2..2) {
            for (dy in -2..2) {
                val tx = (centerTileIntX + dx).coerceIn(0, maxTileIndex)
                val ty = (centerTileIntY + dy).coerceIn(0, maxTileIndex)
                val tileLeftPx = viewWidthPx / 2f + (centerTileIntX + dx - centerTileX).toFloat() * tileSizePx + panOffset.x
                val tileTopPx = viewHeightPx / 2f + (centerTileIntY + dy - centerTileY).toFloat() * tileSizePx + panOffset.y

                if (tileLeftPx + tileSizePx >= -24f && tileLeftPx <= viewWidthPx + 24f &&
                    tileTopPx + tileSizePx >= -24f && tileTopPx <= viewHeightPx + 24f
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data("https://tile.openstreetmap.org/$BASE_ZOOM/$tx/$ty.png")
                            .addHeader("User-Agent", "PacooAndroidApp/1.0 (local-shopping-italia)")
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .offset { IntOffset(tileLeftPx.roundToInt(), tileTopPx.roundToInt()) }
                            .size(tileDp)
                    )
                }
            }
        }

        // 3. Shop Pins
        val orderedShops = remember(shops) {
            shops.sortedWith(
                compareBy<ShopEntity> { s -> if (productsForShop(s.id).any { !it.isSoldOut }) 1 else 0 }
                    .thenBy { it.plan.priorityRank }
            )
        }

        orderedShops.forEach { shop ->
            val pos = project(shop.lat, shop.lng)
            if (pos.x < -80f || pos.x > viewWidthPx + 80f || pos.y < -80f || pos.y > viewHeightPx + 80f) {
                return@forEach
            }
            val shopProducts = productsForShop(shop.id)
            val isMuted = shopProducts.none { !it.isSoldOut }
            val pinSizeDp = when (shop.plan) {
                SubscriptionPlan.PLATINUM -> if (interactive) 46.dp else 36.dp
                SubscriptionPlan.GOLD -> if (interactive) 38.dp else 30.dp
                SubscriptionPlan.FREE -> if (interactive) 32.dp else 26.dp
            }
            val pinHalfPx = with(density) { (pinSizeDp / 2).toPx() }
            val isSelected = selectedShopId == shop.id

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (pos.x - pinHalfPx).roundToInt(),
                            (pos.y - pinHalfPx).roundToInt()
                        )
                    }
                    .size(pinSizeDp)
                    .clickable { onPinClick(shop.id) }
                    .testTag("map_pin_${shop.id}"),
                contentAlignment = Alignment.Center
            ) {
                if (shop.plan == SubscriptionPlan.PLATINUM && !isMuted) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(pulseScale)
                            .alpha(pulseAlpha)
                            .clip(CircleShape)
                            .background(colors.platinumCyan)
                    )
                }

                val pinBrush = when (shop.plan) {
                    SubscriptionPlan.PLATINUM -> colors.platinumGradient
                    SubscriptionPlan.GOLD -> colors.goldGradient
                    SubscriptionPlan.FREE -> colors.primaryGradient
                }
                val symbol = when (shop.plan) {
                    SubscriptionPlan.PLATINUM -> "★"
                    SubscriptionPlan.GOLD -> "◆"
                    SubscriptionPlan.FREE -> "●"
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(if (isSelected) 1.16f else 1f)
                        .alpha(if (isMuted) 0.74f else 1f)
                        .clip(CircleShape)
                        .background(pinBrush)
                        .border(
                            width = if (isSelected) 3.5.dp else 2.5.dp,
                            color = Color.White,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = symbol,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // 4. Pulsing Blue GPS Marker for the User's Real Device Location
        if (userLocation != null) {
            val uPos = project(userLocation.lat, userLocation.lng)
            if (uPos.x >= -60f && uPos.x <= viewWidthPx + 60f && uPos.y >= -60f && uPos.y <= viewHeightPx + 60f) {
                val dotContainerDp = 42.dp
                val halfPx = with(density) { (dotContainerDp / 2).toPx() }
                Box(
                    modifier = Modifier
                        .offset { IntOffset((uPos.x - halfPx).roundToInt(), (uPos.y - halfPx).roundToInt()) }
                        .size(dotContainerDp)
                        .testTag("user_gps_dot"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .scale(pulseScale)
                            .alpha(pulseAlpha)
                            .clip(CircleShape)
                            .background(Color(0xFF2563EB))
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2563EB))
                            .border(3.dp, Color.White, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun MapShopPopupCard(
    shop: ShopEntity,
    shopProds: List<ProductEntity>,
    userLocation: DeviceGeoPoint?,
    onClose: () -> Unit,
    onOpenStorefront: () -> Unit
) {
    val colors = PacooTokens.colors
    val activeOffers = shopProds.filter { it.isOfferActive }
    val distKm = userLocation?.let { DeviceLocationHelper.distanceKm(it.lat, it.lng, shop.lat, shop.lng) }
        ?: shop.distanceKm

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        border = BorderStroke(1.dp, colors.slateBorder),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlanBadgePill(plan = shop.plan, compact = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = colors.electricIndigo, modifier = Modifier.size(13.dp))
                        Text("%.1f km".format(distKm), style = MaterialTheme.typography.labelSmall, color = colors.electricIndigo)
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Chiudi anteprima", tint = colors.slateBody, modifier = Modifier.size(18.dp))
                }
            }
            Text(shop.name, style = MaterialTheme.typography.titleMedium, color = colors.slateInk)
            Text(shop.address, style = MaterialTheme.typography.bodySmall, color = colors.slateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))

            if (activeOffers.isNotEmpty()) {
                Text(
                    text = "● ${shopProds.size} articoli in vetrina • ${activeOffers.size} in offerta",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.emeraldDark
                )
                activeOffers.take(2).forEach { op ->
                    val pct = calcDiscountPct(op.initialPrice, op.offerPrice)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(op.name, style = MaterialTheme.typography.bodySmall, color = colors.slateBody, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${formatPriceIt(op.offerPrice ?: op.initialPrice)} (-$pct%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.flashCoral
                        )
                    }
                }
            } else {
                Text(
                    text = "${shopProds.size} articoli in vetrina",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.electricIndigo
                )
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onOpenStorefront,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.electricIndigo),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("map_open_storefront_${shop.id}")
            ) {
                Text("Visita Vetrina PACOO", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = PacooTokens.colors.slateBody)
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, PacooTokens.colors.slateBorder),
        shadowElevation = 4.dp,
        modifier = Modifier
            .size(42.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = desc, tint = PacooTokens.colors.slateInk, modifier = Modifier.size(19.dp))
        }
    }
}
