package com.example.data

object SeedData {
    private const val DAY_MS = 24L * 3600L * 1000L
    private const val HOUR_MS = 3600L * 1000L

    fun createInitialShops(): List<ShopEntity> = listOf(
        // 3 ACCOUNT RIVENDITORI PLATINUM REALI (nanetti, nanettigold, nanettiplatinum — pass: nanetti)
        ShopEntity(
            id = "shop-real-nanetti",
            ownerUsername = "nanetti",
            name = "Nanetti Store Roma",
            planId = SubscriptionPlan.PLATINUM.id,
            billingCycle = BillingCycle.MONTHLY.id,
            category = "Abbigliamento",
            city = "Roma",
            zone = "Navona",
            address = "Via dei Coronari 45, Roma (Navona)",
            lat = 41.9006,
            lng = 12.4702,
            phone = "06 6864 2190",
            hours = "Lun–Sab 10:00 – 19:30",
            distanceKm = 0.4,
            rating = 4.9,
            reviewsCount = 54,
            description = "Account rivenditore reale Platinum (@nanetti): pubblica prodotti disponibili e offerte lampo per apparire #1 su PACOO.",
            isBait = false
        ),
        ShopEntity(
            id = "shop-real-nanettigold",
            ownerUsername = "nanettigold",
            name = "Nanetti Gold Boutique",
            planId = SubscriptionPlan.PLATINUM.id,
            billingCycle = BillingCycle.ANNUAL.id,
            category = "Accessori",
            city = "Roma",
            zone = "Centro Storico",
            address = "Via Frattina 82, Roma (Piazza di Spagna)",
            lat = 41.9044,
            lng = 12.4809,
            phone = "06 6791 3340",
            hours = "Lun–Dom 10:00 – 20:00",
            distanceKm = 0.6,
            rating = 5.0,
            reviewsCount = 87,
            description = "Account rivenditore reale Platinum (@nanettigold): moda, pelletteria e accessori in pronta consegna nel cuore di Roma.",
            isBait = false
        ),
        ShopEntity(
            id = "shop-real-nanettiplatinum",
            ownerUsername = "nanettiplatinum",
            name = "Nanetti Platinum Tech & Sport",
            planId = SubscriptionPlan.PLATINUM.id,
            billingCycle = BillingCycle.ANNUAL.id,
            category = "Elettronica",
            city = "Roma",
            zone = "Prati",
            address = "Via Cola di Rienzo 210, Roma (Prati)",
            lat = 41.9094,
            lng = 12.4628,
            phone = "06 3241 9088",
            hours = "Lun–Sab 09:30 – 20:00",
            distanceKm = 0.9,
            rating = 4.9,
            reviewsCount = 112,
            description = "Account rivenditore reale Platinum (@nanettiplatinum): tecnologia, wearable e articoli sportivi con ritiro immediato.",
            isBait = false
        ),

        // 5 RIVENDITORI CIVETTA PLAUSIBILI (PRODOTTI ESAURITI / NON DISPONIBILI)
        ShopEntity(
            id = "bait-techpoint-roma",
            ownerUsername = null,
            name = "TechPoint Roma",
            planId = SubscriptionPlan.PLATINUM.id,
            billingCycle = BillingCycle.MONTHLY.id,
            category = "Elettronica",
            city = "Roma",
            zone = "Prati",
            address = "Via Cola di Rienzo 148, Roma (Prati)",
            lat = 41.9089,
            lng = 12.4664,
            phone = "06 3214 8920",
            hours = "Lun–Sab 09:30 – 20:00",
            distanceKm = 0.9,
            rating = 4.9,
            reviewsCount = 214,
            description = "Store specializzato in audio Hi-Fi, smartphone e wearable a Prati. Scorte promozionali attualmente esaurite.",
            isBait = true
        ),
        ShopEntity(
            id = "bait-bellini-sport",
            ownerUsername = null,
            name = "Bellini Sport & Running Roma",
            planId = SubscriptionPlan.GOLD.id,
            billingCycle = BillingCycle.ANNUAL.id,
            category = "Sport",
            city = "Roma",
            zone = "Centro Storico",
            address = "Via del Corso 284, Roma (Centro Storico)",
            lat = 41.9012,
            lng = 12.4806,
            phone = "06 6789 4412",
            hours = "Lun–Dom 10:00 – 20:30",
            distanceKm = 0.6,
            rating = 4.8,
            reviewsCount = 162,
            description = "Scarpe tecniche running e abbigliamento tecnico nel centro di Roma. Lotto offerte stagionali momentaneamente terminato.",
            isBait = true
        ),
        ShopEntity(
            id = "bait-atelier-monti",
            ownerUsername = null,
            name = "Atelier Monti Moda",
            planId = SubscriptionPlan.GOLD.id,
            billingCycle = BillingCycle.MONTHLY.id,
            category = "Abbigliamento",
            city = "Roma",
            zone = "Rione Monti",
            address = "Via del Boschetto 72, Roma (Rione Monti)",
            lat = 41.8959,
            lng = 12.4912,
            phone = "06 4821 3309",
            hours = "Mar–Dom 10:30 – 19:30",
            distanceKm = 1.1,
            rating = 4.9,
            reviewsCount = 98,
            description = "Boutique indipendente di pelletteria toscana e maglieria Made in Italy nel Rione Monti. Collezione capsula esaurita.",
            isBait = true
        ),
        ShopEntity(
            id = "bait-sapori-trastevere",
            ownerUsername = null,
            name = "Sapori di Trastevere",
            planId = SubscriptionPlan.FREE.id,
            billingCycle = BillingCycle.MONTHLY.id,
            category = "Alimentari",
            city = "Roma",
            zone = "Trastevere",
            address = "Via della Lungaretta 98, Roma (Trastevere)",
            lat = 41.8895,
            lng = 12.4728,
            phone = "06 5812 7731",
            hours = "Lun–Dom 08:30 – 20:00",
            distanceKm = 1.4,
            rating = 4.8,
            reviewsCount = 131,
            description = "Bottega gastronomica con olio EVO Sabina DOP e specialità laziali. Selezione online momentaneamente non disponibile.",
            isBait = true
        ),
        ShopEntity(
            id = "bait-casa-aroma",
            ownerUsername = null,
            name = "Casa & Aroma Campo de' Fiori",
            planId = SubscriptionPlan.FREE.id,
            billingCycle = BillingCycle.MONTHLY.id,
            category = "Casa",
            city = "Roma",
            zone = "Campo de' Fiori",
            address = "Via dei Baullari 31, Roma (Campo de' Fiori)",
            lat = 41.8956,
            lng = 12.4722,
            phone = "06 6880 1129",
            hours = "Lun–Sab 10:00 – 19:30",
            distanceKm = 0.7,
            rating = 4.7,
            reviewsCount = 64,
            description = "Oggettistica contemporanea, illuminazione di design e profumatori naturali per la casa. Ultimi pezzi esauriti.",
            isBait = true
        )
    )

    fun createInitialBaitProducts(now: Long = System.currentTimeMillis()): List<ProductEntity> = listOf(
        ProductEntity(
            id = "bait-p1", shopId = "bait-techpoint-roma",
            name = "Cuffie Noise Cancelling WH-1000XM5", model = "SNY-XM5-BLK", ean = "4548736132610",
            category = "Elettronica",
            description = "Cancellazione attiva del rumore di ultima generazione, 30 ore di autonomia e custodia rigida.",
            imageRef = "preset:headphones", initialPrice = 399.00, offerPrice = 299.00,
            isOfferActive = true, offerExpiresAt = now + 5 * DAY_MS, offerStatus = "active",
            isBait = true, isAvailable = false, soldOutLabel = "Esaurito in negozio",
            hasVariants = true, colorsSerialized = "Nero:#0F172A|Sabbia:#D6B88D", sizesSerialized = "",
            createdAt = now - 10 * DAY_MS
        ),
        ProductEntity(
            id = "bait-p2", shopId = "bait-techpoint-roma",
            name = "Smartwatch Titanio GPS Pro 44mm", model = "TP-W10-44MM", ean = "8051234987652",
            category = "Elettronica",
            description = "Cassa in titanio, sensore battito avanzato e GPS doppia frequenza per allenamenti outdoor.",
            imageRef = "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=640&q=80",
            initialPrice = 449.00, offerPrice = null, isOfferActive = false, offerExpiresAt = null, offerStatus = "none",
            isBait = true, isAvailable = false, soldOutLabel = "Non disponibile",
            hasVariants = true, colorsSerialized = "Grigio Titanio:#64748B|Nero:#0F172A", sizesSerialized = "S|M|L",
            createdAt = now - 11 * DAY_MS
        ),
        ProductEntity(
            id = "bait-p3", shopId = "bait-techpoint-roma",
            name = "Speaker Bluetooth Portable Studio III", model = "MRSH-EMB-III", ean = "7340055391207",
            category = "Elettronica",
            description = "Audio 360° resistente a polvere e schizzi IP67, fino a 32 ore di riproduzione continua.",
            imageRef = "https://images.unsplash.com/photo-1608043152269-423dbba4e7e1?auto=format&fit=crop&w=640&q=80",
            initialPrice = 179.00, offerPrice = null, isOfferActive = false, offerExpiresAt = null, offerStatus = "none",
            isBait = true, isAvailable = false, soldOutLabel = "Esaurito",
            hasVariants = true, colorsSerialized = "Nero:#0F172A", sizesSerialized = "",
            createdAt = now - 12 * DAY_MS
        ),
        ProductEntity(
            id = "bait-p4", shopId = "bait-bellini-sport",
            name = "Sneakers Running Air Velocity 41", model = "RUN-VEL41-COR", ean = "8032948102934",
            category = "Calzature",
            description = "Ammortizzazione reattiva a doppia densità per lunghe distanze su asfalto. Ultimi numeri terminati.",
            imageRef = "preset:sneakers", initialPrice = 155.00, offerPrice = 109.00,
            isOfferActive = true, offerExpiresAt = now + 4 * DAY_MS, offerStatus = "active",
            isBait = true, isAvailable = false, soldOutLabel = "Esaurito – Tutte le taglie",
            hasVariants = true, colorsSerialized = "Corallo:#FF5A1F|Nero:#0F172A", sizesSerialized = "40|41|42|43|44",
            createdAt = now - 9 * DAY_MS
        ),
        ProductEntity(
            id = "bait-p5", shopId = "bait-bellini-sport",
            name = "Giacca Antivento Running Ultralight", model = "BS-WIND-2026", ean = "8032948108844",
            category = "Sport",
            description = "Tessuto idrorepellente ultraleggero con inserti riflettenti ad alta visibilità notturna.",
            imageRef = "preset:jacket", initialPrice = 98.00, offerPrice = 69.00,
            isOfferActive = true, offerExpiresAt = now + 3 * DAY_MS, offerStatus = "active",
            isBait = true, isAvailable = false, soldOutLabel = "Non disponibile",
            hasVariants = true, colorsSerialized = "Indigo:#4F46E5|Verde Bosco:#059669", sizesSerialized = "S|M|L|XL",
            createdAt = now - 10 * DAY_MS
        ),
        ProductEntity(
            id = "bait-p6", shopId = "bait-bellini-sport",
            name = "Sneakers Minimal Pelle Bianca \"Corso\"", model = "BS-SNK-WHT", ean = "8032948109124",
            category = "Calzature",
            description = "Pelle pieno fiore con suola cucita e plantare ergonomico traspirante.",
            imageRef = "preset:sneakers", initialPrice = 139.00, offerPrice = null,
            isOfferActive = false, offerExpiresAt = null, offerStatus = "none",
            isBait = true, isAvailable = false, soldOutLabel = "Esaurito",
            hasVariants = true, colorsSerialized = "Bianco:#F8FAFC", sizesSerialized = "39|40|41|42|43",
            createdAt = now - 13 * DAY_MS
        ),
        ProductEntity(
            id = "bait-p7", shopId = "bait-atelier-monti",
            name = "Borsa a Spalla Pelle Toscana \"Firenze\"", model = "AM-PEL-042", ean = "8056712340019",
            category = "Accessori",
            description = "Conciata al vegetale in Toscana, finiture in ottone spazzolato e tracolla removibile.",
            imageRef = "preset:bag", initialPrice = 220.00, offerPrice = 149.00,
            isOfferActive = true, offerExpiresAt = now + 6 * DAY_MS, offerStatus = "active",
            isBait = true, isAvailable = false, soldOutLabel = "Esaurito in boutique",
            hasVariants = true, colorsSerialized = "Nero:#0F172A|Sabbia:#D6B88D", sizesSerialized = "",
            createdAt = now - 8 * DAY_MS
        ),
        ProductEntity(
            id = "bait-p8", shopId = "bait-atelier-monti",
            name = "Maglione Cashmere Rigenerato Girocollo", model = "AM-CSH-109", ean = "8056712340095",
            category = "Abbigliamento",
            description = "Filato italiano 100% cashmere rigenerato a lavorazione rasata fine.",
            imageRef = "https://images.unsplash.com/photo-1576566588028-4147f3842f27?auto=format&fit=crop&w=640&q=80",
            initialPrice = 185.00, offerPrice = null, isOfferActive = false, offerExpiresAt = null, offerStatus = "none",
            isBait = true, isAvailable = false, soldOutLabel = "Non disponibile",
            hasVariants = true, colorsSerialized = "Blu Navy:#1E3A8A|Sabbia:#D6B88D", sizesSerialized = "XS|S|M|L",
            createdAt = now - 12 * DAY_MS
        ),
        ProductEntity(
            id = "bait-p9", shopId = "bait-atelier-monti",
            name = "Occhiali da Sole Acetato Tartaruga", model = "AM-SUN-088", ean = "8056712340187",
            category = "Accessori",
            description = "Montatura artigianale in acetato italiano con lenti polarizzate UV400.",
            imageRef = "https://images.unsplash.com/photo-1511499767150-a48a237f0083?auto=format&fit=crop&w=640&q=80",
            initialPrice = 125.00, offerPrice = null, isOfferActive = false, offerExpiresAt = null, offerStatus = "none",
            isBait = true, isAvailable = false, soldOutLabel = "Esaurito",
            hasVariants = true, colorsSerialized = "Sabbia:#D6B88D|Nero:#0F172A", sizesSerialized = "",
            createdAt = now - 14 * DAY_MS
        ),
        ProductEntity(
            id = "bait-p10", shopId = "bait-sapori-trastevere",
            name = "Olio EVO Sabina DOP Spremitura a Freddo 750ml", model = "ST-EVO-750", ean = "8019827364512",
            category = "Alimentari",
            description = "Raccolto selezionato da uliveti collinari della Sabina. Lotto numerato esaurito.",
            imageRef = "preset:gourmet", initialPrice = 24.50, offerPrice = null,
            isOfferActive = false, offerExpiresAt = null, offerStatus = "none",
            isBait = true, isAvailable = false, soldOutLabel = "Lotto esaurito",
            hasVariants = false, colorsSerialized = "", sizesSerialized = "",
            createdAt = now - 11 * DAY_MS
        ),
        ProductEntity(
            id = "bait-p11", shopId = "bait-sapori-trastevere",
            name = "Cofanetto Degustazione Tartufo & Pasta", model = "ST-COF-TAR", ean = "8019827364598",
            category = "Alimentari",
            description = "Tonnarelli trafilati al bronzo e crema al tartufo nero estivo in scatola regalo.",
            imageRef = "https://images.unsplash.com/photo-1551183053-bf91a1d81141?auto=format&fit=crop&w=640&q=80",
            initialPrice = 36.00, offerPrice = null, isOfferActive = false, offerExpiresAt = null, offerStatus = "none",
            isBait = true, isAvailable = false, soldOutLabel = "Non disponibile",
            hasVariants = false, colorsSerialized = "", sizesSerialized = "",
            createdAt = now - 15 * DAY_MS
        ),
        ProductEntity(
            id = "bait-p12", shopId = "bait-casa-aroma",
            name = "Lampada da Tavolo LED Ricaricabile \"Lumen\"", model = "CA-CAS-LUM", ean = "8090011223396",
            category = "Casa",
            description = "Alluminio anodizzato, dimmer touch 3 livelli e autonomia fino a 18 ore senza fili.",
            imageRef = "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=640&q=80",
            initialPrice = 68.00, offerPrice = null, isOfferActive = false, offerExpiresAt = null, offerStatus = "none",
            isBait = true, isAvailable = false, soldOutLabel = "Esaurito",
            hasVariants = false, colorsSerialized = "", sizesSerialized = "",
            createdAt = now - 10 * DAY_MS
        ),
        ProductEntity(
            id = "bait-p13", shopId = "bait-casa-aroma",
            name = "Candela Vegetale Fico & Cedro 280g", model = "CA-BEL-FIC", ean = "8090011223402",
            category = "Bellezza",
            description = "Cera di soia 100% naturale colata a mano con oli essenziali botanici.",
            imageRef = "https://images.unsplash.com/photo-1602874801007-bd458bb1b8b6?auto=format&fit=crop&w=640&q=80",
            initialPrice = 32.00, offerPrice = null, isOfferActive = false, offerExpiresAt = null, offerStatus = "none",
            isBait = true, isAvailable = false, soldOutLabel = "Non disponibile",
            hasVariants = false, colorsSerialized = "", sizesSerialized = "",
            createdAt = now - 13 * DAY_MS
        ),
        ProductEntity(
            id = "bait-p14", shopId = "bait-atelier-monti",
            name = "Giacca Overshirt Cotone Canvas Bio", model = "AM-OVS-261", ean = "8056712340255",
            category = "Abbigliamento",
            description = "Taglio contemporaneo in canvas di cotone biologico tinto in capo.",
            imageRef = "preset:jacket", initialPrice = 135.00, offerPrice = null,
            isOfferActive = false, offerExpiresAt = null, offerStatus = "none",
            isBait = true, isAvailable = false, soldOutLabel = "Esaurito",
            hasVariants = true, colorsSerialized = "Verde Bosco:#059669|Blu Navy:#1E3A8A", sizesSerialized = "S|M|L|XL",
            createdAt = now - 16 * DAY_MS
        )
    )

    fun createSampleRealProducts(shop: ShopEntity, neededCount: Int): List<ProductEntity> {
        val now = System.currentTimeMillis()
        data class Template(
            val name: String, val model: String, val cat: String,
            val price: Double, val offer: Double?, val img: String, val sizes: String
        )
        val templates = listOf(
            Template("Giacca Overshirt Cotone Canvas", "NN-OVS-261", "Abbigliamento", 129.0, 89.0, "preset:jacket", "S|M|L|XL"),
            Template("Sneakers Running Velocity Pro", "NN-SNK-402", "Calzature", 159.0, 114.0, "preset:sneakers", "40|41|42|43"),
            Template("Cuffie Wireless Studio ANC", "NN-AUD-09", "Elettronica", 199.0, 149.0, "preset:headphones", ""),
            Template("Borsa Tracolla Pelle Artigianale", "NN-BAG-22", "Accessori", 145.0, 109.0, "preset:bag", ""),
            Template("Olio EVO Biologico Selezione 750ml", "NN-EVO-75", "Alimentari", 24.0, null, "preset:gourmet", ""),
            Template("Felpa Heavyweight Bio 420g", "NN-HDY-42", "Abbigliamento", 79.0, 55.0, "preset:jacket", "S|M|L"),
            Template("Zaino Urban Rolltop 22L", "NN-ZAI-22", "Accessori", 89.0, 64.9, "preset:bag", ""),
            Template("Lampada LED Touch Ricaricabile", "NN-LUM-01", "Casa", 68.0, 49.0, "preset:gourmet", ""),
            Template("T-Shirt Cotone Organico \"Roma\"", "NN-TSH-RM", "Abbigliamento", 39.0, null, "preset:jacket", "XS|S|M|L|XL")
        )

        return (0 until neededCount).map { idx ->
            val t = templates[idx % templates.size]
            val hasVar = t.cat in PacooCatalogConstants.categoriesWithVariants
            ProductEntity(
                id = "real-sim-$now-$idx",
                shopId = shop.id,
                name = t.name,
                model = t.model,
                ean = generateItalianEan13(),
                category = t.cat,
                description = "Prodotto reale disponibile subito presso ${shop.name} su PACOO.",
                imageRef = t.img,
                initialPrice = t.price,
                offerPrice = t.offer,
                isOfferActive = t.offer != null,
                offerExpiresAt = if (t.offer != null) now + (12 + idx * 5) * HOUR_MS else null,
                offerStatus = if (t.offer != null) "active" else "none",
                isBait = false,
                isAvailable = true,
                soldOutLabel = null,
                hasVariants = hasVar,
                colorsSerialized = if (hasVar) "Nero:#0F172A|Indigo:#4F46E5" else "",
                sizesSerialized = if (hasVar) t.sizes else "",
                createdAt = now - idx * 60_000L
            )
        }
    }
}
