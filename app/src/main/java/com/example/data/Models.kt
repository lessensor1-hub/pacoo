package com.example.data

import androidx.annotation.DrawableRes
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.R
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

enum class SubscriptionPlan(
    val id: String,
    val displayName: String,
    val tagline: String,
    val monthlyPriceEur: Int,
    val maxProducts: Int,
    val priorityRank: Int,
    val badgeLabel: String,
    val features: List<String>
) {
    FREE(
        id = "free",
        displayName = "Piano FREE",
        tagline = "Per iniziare",
        monthlyPriceEur = 0,
        maxProducts = 10,
        priorityRank = 1,
        badgeLabel = "Piano Free",
        features = listOf(
            "Fino a 10 prodotti attivi contemporaneamente",
            "Presenza standard sulla mappa e nei risultati di ricerca",
            "Offerte a tempo con ripristino automatico prezzo"
        )
    ),
    GOLD(
        id = "gold",
        displayName = "Pack GOLD",
        tagline = "Più scelto dai negozi di quartiere",
        monthlyPriceEur = 29,
        maxProducts = 35,
        priorityRank = 2,
        badgeLabel = "Negozio Consigliato Gold",
        features = listOf(
            "Fino a 35 prodotti attivi (+25 slot extra)",
            "Posizionamento prioritario sopra tutti i negozi Free",
            "Badge \"Negozio Consigliato Gold\" e pin evidenziato sulla mappa"
        )
    ),
    PLATINUM(
        id = "platinum",
        displayName = "Pack PLATINUM",
        tagline = "Massima visibilità di zona",
        monthlyPriceEur = 69,
        maxProducts = 120,
        priorityRank = 3,
        badgeLabel = "Top Partner Platinum",
        features = listOf(
            "Fino a 120 prodotti attivi",
            "Posizionamento #1 assoluto in cima a categoria e zona",
            "Badge \"Top Partner Platinum\", pin luminoso prioritario e segnalazione nelle \"Offerte in Evidenza\" Home"
        )
    );

    companion object {
        fun fromId(id: String): SubscriptionPlan =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FREE
    }
}

enum class BillingCycle(val id: String, val label: String) {
    MONTHLY("monthly", "Mensile"),
    ANNUAL("annual", "Annuale -20%")
}

data class ColorOption(
    val name: String,
    val hex: Long
)

data class PresetPhoto(
    val key: String,
    val label: String,
    @DrawableRes val drawableRes: Int? = null,
    val remoteUrl: String? = null
)

data class MerchantAccount(
    val username: String,
    val password: String,
    val shopId: String
)

data class ItalianReview(
    val name: String,
    val shop: String,
    val city: String,
    val category: String,
    val plan: SubscriptionPlan,
    val initials: String,
    val quote: String
)

@Entity(tableName = "shops")
data class ShopEntity(
    @PrimaryKey val id: String,
    val ownerUsername: String?,
    val name: String,
    val planId: String,
    val billingCycle: String,
    val category: String,
    val city: String,
    val zone: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val phone: String,
    val hours: String,
    val distanceKm: Double,
    val rating: Double,
    val reviewsCount: Int,
    val description: String,
    val isBait: Boolean
) {
    val plan: SubscriptionPlan get() = SubscriptionPlan.fromId(planId)
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val shopId: String,
    val name: String,
    val model: String,
    val ean: String,
    val category: String,
    val description: String,
    val imageRef: String,
    val initialPrice: Double,
    val offerPrice: Double?,
    val isOfferActive: Boolean,
    val offerExpiresAt: Long?,
    val offerStatus: String, // "none" | "active" | "expired"
    val isBait: Boolean,
    val isAvailable: Boolean,
    val soldOutLabel: String?,
    val hasVariants: Boolean,
    val colorsSerialized: String, // "Nero:#0F172A|Indigo:#4F46E5"
    val sizesSerialized: String,  // "S|M|L"
    val createdAt: Long
) {
    val isSoldOut: Boolean get() = isBait || !isAvailable

    val effectivePrice: Double
        get() = if (isOfferActive && offerPrice != null && offerPrice > 0.0) offerPrice else initialPrice

    val effectiveDiscountPct: Int
        get() = if (isOfferActive) calcDiscountPct(initialPrice, offerPrice) else 0

    val colors: List<ColorOption>
        get() = decodeColors(colorsSerialized)

    val sizes: List<String>
        get() = if (sizesSerialized.isBlank()) emptyList() else sizesSerialized.split("|").filter { it.isNotBlank() }
}

data class CategoryMeta(
    val id: String,
    val subtitle: String,
    val isMostSearched: Boolean
)

@Entity(tableName = "session_state")
data class SessionEntity(
    @PrimaryKey val key: String = "active_merchant",
    val loggedShopId: String? = null
)

object PacooCatalogConstants {
    val categoriesWithVariants = setOf(
        "Abbigliamento", "Calzature", "Sport", "Accessori", "Elettronica"
    )

    val popularCategories = listOf(
        CategoryMeta("Elettronica", "Smartphone, Audio & Tech", isMostSearched = true),
        CategoryMeta("Calzature", "Sneakers, Running & Pelle", isMostSearched = true),
        CategoryMeta("Abbigliamento", "Moda, Giacche & Urban", isMostSearched = true),
        CategoryMeta("Sport", "Fitness, Outdoor & Gear", isMostSearched = true),
        CategoryMeta("Casa", "Design, Caffè & Cucina", isMostSearched = false),
        CategoryMeta("Bellezza", "Profumi & Skincare", isMostSearched = false),
        CategoryMeta("Accessori", "Borse, Pelletteria & Stile", isMostSearched = false),
        CategoryMeta("Alimentari", "Gourmet & Prodotti Tipici", isMostSearched = false)
    )

    val allCategories = popularCategories.map { it.id }

    val presetColors = listOf(
        ColorOption("Nero", 0xFF0F172A),
        ColorOption("Bianco", 0xFFF8FAFC),
        ColorOption("Blu Navy", 0xFF1E3A8A),
        ColorOption("Indigo", 0xFF4F46E5),
        ColorOption("Corallo", 0xFFFF5A1F),
        ColorOption("Verde Bosco", 0xFF059669),
        ColorOption("Sabbia", 0xFFD6B88D),
        ColorOption("Grigio Titanio", 0xFF64748B)
    )

    val apparelSizes = listOf("XS", "S", "M", "L", "XL")
    val shoeSizes = listOf("38", "39", "40", "41", "42", "43", "44", "45")

    val presetPhotos = listOf(
        PresetPhoto(
            key = "preset:sneakers",
            label = "Sneakers",
            drawableRes = R.drawable.img_prod_sneakers_1796834417291
        ),
        PresetPhoto(
            key = "preset:headphones",
            label = "Audio Tech",
            drawableRes = R.drawable.img_prod_headphones_1796834418343
        ),
        PresetPhoto(
            key = "preset:jacket",
            label = "Giacca",
            drawableRes = R.drawable.img_prod_jacket_1796834421136
        ),
        PresetPhoto(
            key = "preset:bag",
            label = "Borsa Pelle",
            drawableRes = R.drawable.img_prod_leather_bag_1796834418924
        ),
        PresetPhoto(
            key = "preset:gourmet",
            label = "Gourmet",
            drawableRes = null,
            remoteUrl = "https://images.unsplash.com/photo-1474979266404-7eaacbcd87c5?auto=format&fit=crop&w=640&q=80"
        )
    )

    fun resolvePresetDrawable(imageRef: String): Int? =
        presetPhotos.firstOrNull { it.key == imageRef }?.drawableRes

    fun resolvePresetUrl(imageRef: String): String? =
        presetPhotos.firstOrNull { it.key == imageRef }?.remoteUrl

    val merchantAccounts = listOf(
        MerchantAccount("nanetti", "nanetti", "shop-real-nanetti"),
        MerchantAccount("nanettigold", "nanetti", "shop-real-nanettigold"),
        MerchantAccount("nanettiplatinum", "nanetti", "shop-real-nanettiplatinum")
    )

    val italianReviews = listOf(
        ItalianReview(
            name = "Marco Bellini",
            shop = "Titolare \"Bellini Sport & Running\"",
            city = "Bologna",
            category = "Sport & Calzature",
            plan = SubscriptionPlan.GOLD,
            initials = "MB",
            quote = "Con 30 prodotti in vetrina riesco a spingere il fine serie senza svendere online. Ogni settimana entrano clienti che hanno visto le scarpe sulla mappa."
        ),
        ItalianReview(
            name = "Elena Ferretti",
            shop = "\"TechPoint Roma\"",
            city = "Roma, Prati",
            category = "Elettronica",
            plan = SubscriptionPlan.PLATINUM,
            initials = "EF",
            quote = "Essere sempre in cima ai risultati di zona ci ha ripagato l'abbonamento in tre giorni. L'inserimento con codice EAN e timer offerta è immediato."
        ),
        ItalianReview(
            name = "Davide Conti",
            shop = "\"Bottega del Gusto\"",
            city = "Milano",
            category = "Alimentari",
            plan = SubscriptionPlan.FREE,
            initials = "DC",
            quote = "Ho iniziato gratis con 10 prodotti per testare il servizio nel mio quartiere: semplicissimo da usare anche dal telefono."
        )
    )
}

fun encodeColors(colors: List<ColorOption>): String =
    colors.joinToString("|") { "${it.name}:${String.format("#%06X", (0xFFFFFF and it.hex.toInt()))}" }

fun decodeColors(serialized: String): List<ColorOption> {
    if (serialized.isBlank()) return emptyList()
    return serialized.split("|").mapNotNull { entry ->
        val parts = entry.split(":")
        if (parts.size != 2) return@mapNotNull null
        val hexStr = parts[1].removePrefix("#")
        val parsed = hexStr.toLongOrNull(16) ?: 0x4F46E5L
        ColorOption(parts[0], 0xFF000000L or parsed)
    }
}

fun formatPriceIt(value: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.ITALY).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "${nf.format(value)} €"
}

fun calcDiscountPct(initial: Double, offer: Double?): Int {
    if (offer == null || initial <= 0.0 || offer <= 0.0 || offer >= initial) return 0
    return (((initial - offer) / initial) * 100.0).roundToInt()
}

fun formatCountdown(expiresAt: Long, nowMs: Long): String {
    val diff = expiresAt - nowMs
    if (diff <= 0L) return "Scaduta"
    val totalSec = diff / 1000L
    val days = totalSec / 86400L
    val hours = (totalSec % 86400L) / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return when {
        days > 0L -> "${days}g %02dh %02dm".format(hours, mins)
        hours > 0L -> "%02dh %02dm %02ds".format(hours, mins, secs)
        else -> "%02dm %02ds".format(mins, secs)
    }
}

fun generateItalianEan13(): String {
    val sb = StringBuilder("80")
    repeat(10) { sb.append(Random.nextInt(0, 10)) }
    val base = sb.toString()
    var sum = 0
    for (i in 0 until 12) {
        val digit = base[i] - '0'
        sum += digit * if (i % 2 == 0) 1 else 3
    }
    val check = (10 - (sum % 10)) % 10
    return base + check
}
