package com.example.data.seed

import com.example.data.model.CatalogReferenceItem
import com.example.data.model.ContributionType
import com.example.data.model.EmergencyContact
import com.example.data.model.LocaFairLocation
import com.example.data.model.PriceContribution
import com.example.data.model.PricePoint
import com.example.data.model.ScamAdvisory
import com.example.data.model.TransportFareRule
import com.example.data.model.TravelPhrase
import com.example.data.model.VerificationStatus

/**
 * Transparent Reference & Demonstration Seed Data.
 * All sample entries carry `sampleDemo = true` and are clearly badged in the UI
 * as "Sample Demo Data" — never disguised as live community contributions.
 * Official rates cite their public regulatory framework explicitly.
 */
object CatalogSeedData {

    val supportedLocations = listOf(
        LocaFairLocation("India", "Delhi", "New Delhi", "Connaught Place", "INR", "₹"),
        LocaFairLocation("India", "Delhi", "New Delhi", "Paharganj", "INR", "₹"),
        LocaFairLocation("India", "Maharashtra", "Mumbai", "Colaba", "INR", "₹"),
        LocaFairLocation("India", "Maharashtra", "Mumbai", "Bandra", "INR", "₹"),
        LocaFairLocation("India", "Rajasthan", "Jaipur", "Pink City", "INR", "₹"),
        LocaFairLocation("India", "Karnataka", "Bengaluru", "Indiranagar", "INR", "₹"),
        LocaFairLocation("India", "Goa", "Goa", "Calangute", "INR", "₹"),
        LocaFairLocation("Japan", "Tokyo", "Tokyo", "Shinjuku", "JPY", "¥"),
        LocaFairLocation("Thailand", "Bangkok", "Bangkok", "Sukhumvit", "THB", "฿"),
        LocaFairLocation("United Kingdom", "England", "London", "Westminster", "GBP", "£"),
        LocaFairLocation("United States", "New York", "New York", "Manhattan", "USD", "$")
    )

    val currencySymbols = mapOf(
        "INR" to "₹",
        "USD" to "$",
        "EUR" to "€",
        "GBP" to "£",
        "JPY" to "¥",
        "THB" to "฿",
        "AED" to "د.إ",
        "SGD" to "S$"
    )

    fun symbolFor(currency: String): String = currencySymbols[currency.uppercase()] ?: "$currency "

    private fun sampleReport(
        id: String,
        type: ContributionType,
        itemName: String,
        category: String,
        brand: String?,
        qty: Double,
        unit: String,
        price: Double,
        currency: String,
        shopName: String?,
        country: String,
        state: String,
        city: String,
        neighbourhood: String,
        date: String,
        notes: String,
        status: VerificationStatus = VerificationStatus.OFFICIAL_PRICE,
        confirmations: Int = 4
    ) = PriceContribution(
        id = id,
        userId = "demo_seed",
        contributorLabel = "Sample Reference",
        visibility = "public",
        contributionType = type.name,
        itemName = itemName,
        category = category,
        brand = brand,
        quantity = qty,
        unit = unit,
        price = price,
        currency = currency,
        shopName = shopName,
        country = country,
        state = state,
        city = city,
        neighbourhood = neighbourhood,
        observedDate = date,
        notes = notes,
        verificationStatus = status.name,
        confirmationsCount = confirmations,
        disputesCount = 0,
        sampleDemo = true
    )

    val catalogItems = listOf(
        CatalogReferenceItem(
            id = "ref_water_delhi",
            name = "Packaged Drinking Water",
            type = ContributionType.PRODUCT,
            category = "Water & Beverages",
            brand = "Bisleri / Aquafina / Kinley",
            quantity = 1.0,
            unit = "litre",
            city = "New Delhi",
            neighbourhood = "Connaught Place",
            country = "India",
            currency = "INR",
            officialOrMrpPrice = 20.0,
            officialSourceLabel = "Standard printed MRP on 1L retail bottles in India (Legal Metrology Packaged Commodities Rules). Note: Licensed restaurants/airports may have distinct hospitality/premium SKUs.",
            scopeNote = "Applies to sealed 1L standard PET retail bottles; chilled kiosk markup sometimes adds ₹2–₹5 informally.",
            sampleDemoReports = listOf(
                sampleReport("s_w1", ContributionType.PRODUCT, "Packaged Drinking Water", "Water & Beverages", "Bisleri", 1.0, "litre", 20.0, "INR", "Janpath Provision Store", "India", "Delhi", "New Delhi", "Connaught Place", "2026-11-12", "Demo sample: Sealed 1L bottle sold at printed MRP.", VerificationStatus.OFFICIAL_PRICE, 12),
                sampleReport("s_w2", ContributionType.PRODUCT, "Packaged Drinking Water", "Water & Beverages", "Kinley", 1.0, "litre", 20.0, "INR", "Rajiv Chowk Metro Kiosk", "India", "Delhi", "New Delhi", "Connaught Place", "2026-11-14", "Demo sample: Standard metro station kiosk rate.", VerificationStatus.COMMUNITY_CONFIRMED, 8),
                sampleReport("s_w3", ContributionType.PRODUCT, "Packaged Drinking Water", "Water & Beverages", "Aquafina", 1.0, "litre", 25.0, "INR", "Main Bazaar Corner Stall", "India", "Delhi", "New Delhi", "Paharganj", "2026-11-10", "Demo sample: Tourist lane stall asked ₹25 chilled.", VerificationStatus.UNVERIFIED_COMMUNITY_REPORT, 3)
            ),
            historicalTrend = listOf(
                PricePoint("Aug", 20.0, "MRP"),
                PricePoint("Sep", 20.0, "Sample"),
                PricePoint("Oct", 22.0, "Sample"),
                PricePoint("Nov", 20.0, "Sample")
            )
        ),
        CatalogReferenceItem(
            id = "ref_chai_delhi",
            name = "Masala Chai (Street Cup)",
            type = ContributionType.PRODUCT,
            category = "Food & Street Snacks",
            brand = "Local Tea Stall",
            quantity = 150.0,
            unit = "ml cup",
            city = "New Delhi",
            neighbourhood = "Connaught Place",
            country = "India",
            currency = "INR",
            officialOrMrpPrice = null,
            officialSourceLabel = null,
            scopeNote = "Street kulhad/paper cup vs sit-down cafe tea differ greatly in ambience and hygiene.",
            sampleDemoReports = listOf(
                sampleReport("s_c1", ContributionType.PRODUCT, "Masala Chai (Street Cup)", "Food & Street Snacks", "Local Stall", 150.0, "ml cup", 15.0, "INR", "Outer Circle Tea Cart", "India", "Delhi", "New Delhi", "Connaught Place", "2026-11-11", "Demo sample: Fresh ginger masala chai.", VerificationStatus.COMMUNITY_CONFIRMED, 6),
                sampleReport("s_c2", ContributionType.PRODUCT, "Masala Chai (Street Cup)", "Food & Street Snacks", "Local Stall", 150.0, "ml cup", 20.0, "INR", "Janpath Kulhad Stand", "India", "Delhi", "New Delhi", "Connaught Place", "2026-11-15", "Demo sample: Clay cup serving.", VerificationStatus.UNVERIFIED_COMMUNITY_REPORT, 4)
            ),
            historicalTrend = listOf(
                PricePoint("Aug", 15.0, "Sample"),
                PricePoint("Sep", 15.0, "Sample"),
                PricePoint("Oct", 20.0, "Sample"),
                PricePoint("Nov", 18.0, "Sample")
            )
        ),
        CatalogReferenceItem(
            id = "ref_sim_india",
            name = "Prepaid Tourist SIM (28 Days, 1.5GB/day)",
            type = ContributionType.PRODUCT,
            category = "Electronics & SIM",
            brand = "Airtel / Jio",
            quantity = 1.0,
            unit = "pack",
            city = "New Delhi",
            neighbourhood = "Connaught Place",
            country = "India",
            currency = "INR",
            officialOrMrpPrice = 349.0,
            officialSourceLabel = "Typical carrier recharge tariff (~₹299–₹349) plus optional ₹50–₹100 SIM activation fee at official carrier stores; airport counters charge higher convenience fees.",
            scopeNote = "Official carrier stores require passport/eKYC; unofficial resellers may bundle tourist markups.",
            sampleDemoReports = listOf(
                sampleReport("s_sim1", ContributionType.PRODUCT, "Prepaid Tourist SIM (28 Days, 1.5GB/day)", "Electronics & SIM", "Airtel", 1.0, "pack", 399.0, "INR", "Airtel Express Store CP", "India", "Delhi", "New Delhi", "Connaught Place", "2026-11-08", "Demo sample: Official store tariff + SIM fee.", VerificationStatus.OFFICIAL_PRICE, 9),
                sampleReport("s_sim2", ContributionType.PRODUCT, "Prepaid Tourist SIM (28 Days, 1.5GB/day)", "Electronics & SIM", "Jio", 1.0, "pack", 349.0, "INR", "Jio Digital Point", "India", "Delhi", "New Delhi", "Paharganj", "2026-11-13", "Demo sample: Standard 28-day plan.", VerificationStatus.COMMUNITY_CONFIRMED, 5)
            ),
            historicalTrend = listOf(
                PricePoint("Aug", 299.0, "Sample"),
                PricePoint("Sep", 349.0, "Sample"),
                PricePoint("Oct", 349.0, "Sample"),
                PricePoint("Nov", 375.0, "Sample")
            )
        ),
        CatalogReferenceItem(
            id = "ref_sunscreen_goa",
            name = "Sunscreen Lotion SPF 50",
            type = ContributionType.PRODUCT,
            category = "Toiletries & Medicines",
            brand = "Minimalist / Neutrogena / Lotus",
            quantity = 50.0,
            unit = "ml",
            city = "Goa",
            neighbourhood = "Calangute",
            country = "India",
            currency = "INR",
            officialOrMrpPrice = 399.0,
            officialSourceLabel = "Printed MRP varies by brand (typically ₹295–₹450 for 50ml). Always inspect the printed MRP box.",
            scopeNote = "Beach shacks sometimes resell above printed MRP without a bill; pharmacies sell at MRP.",
            sampleDemoReports = listOf(
                sampleReport("s_sun1", ContributionType.PRODUCT, "Sunscreen Lotion SPF 50", "Toiletries & Medicines", "Lotus Herbals", 50.0, "ml", 345.0, "INR", "Calangute Pharmacy", "India", "Goa", "Goa", "Calangute", "2026-11-05", "Demo sample: Sold at printed MRP.", VerificationStatus.COMMUNITY_CONFIRMED, 5)
            ),
            historicalTrend = listOf(
                PricePoint("Aug", 345.0, "Sample"),
                PricePoint("Sep", 345.0, "Sample"),
                PricePoint("Oct", 360.0, "Sample"),
                PricePoint("Nov", 345.0, "Sample")
            )
        ),
        CatalogReferenceItem(
            id = "ref_laundry_jaipur",
            name = "Wash & Fold Laundry",
            type = ContributionType.SERVICE,
            category = "Laundry",
            brand = "Local Laundromat",
            quantity = 1.0,
            unit = "kg",
            city = "Jaipur",
            neighbourhood = "Pink City",
            country = "India",
            currency = "INR",
            officialOrMrpPrice = null,
            officialSourceLabel = null,
            scopeNote = "Per-kg wash & fold is cheaper than per-piece hotel laundry or express steam ironing.",
            sampleDemoReports = listOf(
                sampleReport("s_l1", ContributionType.SERVICE, "Wash & Fold Laundry", "Laundry", null, 1.0, "kg", 70.0, "INR", "Bapu Bazaar Wash Point", "India", "Rajasthan", "Jaipur", "Pink City", "2026-11-10", "Demo sample: 24-hour wash & fold.", VerificationStatus.COMMUNITY_CONFIRMED, 7),
                sampleReport("s_l2", ContributionType.SERVICE, "Wash & Fold Laundry", "Laundry", null, 1.0, "kg", 90.0, "INR", "MI Road Steam Clean", "India", "Rajasthan", "Jaipur", "Pink City", "2026-11-12", "Demo sample: Includes steam press.", VerificationStatus.UNVERIFIED_COMMUNITY_REPORT, 3)
            ),
            historicalTrend = listOf(
                PricePoint("Aug", 65.0, "Sample"),
                PricePoint("Sep", 70.0, "Sample"),
                PricePoint("Oct", 75.0, "Sample"),
                PricePoint("Nov", 80.0, "Sample")
            )
        ),
        CatalogReferenceItem(
            id = "ref_luggage_mumbai",
            name = "Cloakroom / Luggage Storage",
            type = ContributionType.SERVICE,
            category = "Luggage Storage",
            brand = "Station / Verified Locker",
            quantity = 1.0,
            unit = "bag / day",
            city = "Mumbai",
            neighbourhood = "Colaba",
            country = "India",
            currency = "INR",
            officialOrMrpPrice = null,
            officialSourceLabel = "Indian Railways station cloakrooms typically charge ₹15–₹30 per bag/24h for ticketed passengers; private travel lockers in Colaba range ₹150–₹250.",
            scopeNote = "Railway cloakrooms require valid train ticket; private lockers include insured storage & flexible hours.",
            sampleDemoReports = listOf(
                sampleReport("s_lug1", ContributionType.SERVICE, "Cloakroom / Luggage Storage", "Luggage Storage", null, 1.0, "bag / day", 180.0, "INR", "Colaba Bag Drop", "India", "Maharashtra", "Mumbai", "Colaba", "2026-11-09", "Demo sample: Private AC locker near Gateway.", VerificationStatus.COMMUNITY_CONFIRMED, 4)
            ),
            historicalTrend = listOf(
                PricePoint("Aug", 150.0, "Sample"),
                PricePoint("Sep", 160.0, "Sample"),
                PricePoint("Oct", 180.0, "Sample"),
                PricePoint("Nov", 180.0, "Sample")
            )
        ),
        CatalogReferenceItem(
            id = "ref_printing_blr",
            name = "Black & White Document Printing",
            type = ContributionType.SERVICE,
            category = "Printing & Photocopying",
            brand = "Local Print Shop",
            quantity = 1.0,
            unit = "page",
            city = "Bengaluru",
            neighbourhood = "Indiranagar",
            country = "India",
            currency = "INR",
            officialOrMrpPrice = null,
            officialSourceLabel = null,
            scopeNote = "Single-sided A4 B&W laser print; colour prints typically cost ₹10–₹20 per page.",
            sampleDemoReports = listOf(
                sampleReport("s_pr1", ContributionType.SERVICE, "Black & White Document Printing", "Printing & Photocopying", null, 1.0, "page", 3.0, "INR", "100ft Rd Copy Hub", "India", "Karnataka", "Bengaluru", "Indiranagar", "2026-11-14", "Demo sample: Standard A4 page.", VerificationStatus.COMMUNITY_CONFIRMED, 6)
            ),
            historicalTrend = listOf(
                PricePoint("Aug", 2.5, "Sample"),
                PricePoint("Sep", 3.0, "Sample"),
                PricePoint("Oct", 3.0, "Sample"),
                PricePoint("Nov", 3.0, "Sample")
            )
        ),
        CatalogReferenceItem(
            id = "ref_water_tokyo",
            name = "Bottled Mineral Water (500ml)",
            type = ContributionType.PRODUCT,
            category = "Water & Beverages",
            brand = "I Lohas / Suntory",
            quantity = 500.0,
            unit = "ml",
            city = "Tokyo",
            neighbourhood = "Shinjuku",
            country = "Japan",
            currency = "JPY",
            officialOrMrpPrice = null,
            officialSourceLabel = "Standard convenience store (konbini) & vending machine price in Tokyo.",
            scopeNote = "Supermarkets often sell 500ml bottles for ¥80–¥100; vending machines/stations charge ¥120–¥150.",
            sampleDemoReports = listOf(
                sampleReport("s_tyo1", ContributionType.PRODUCT, "Bottled Mineral Water (500ml)", "Water & Beverages", "I Lohas", 500.0, "ml", 118.0, "JPY", "7-Eleven Shinjuku", "Japan", "Tokyo", "Tokyo", "Shinjuku", "2026-11-11", "Demo sample: Konbini chilled shelf price.", VerificationStatus.COMMUNITY_CONFIRMED, 5)
            ),
            historicalTrend = listOf(
                PricePoint("Aug", 110.0, "Sample"),
                PricePoint("Sep", 115.0, "Sample"),
                PricePoint("Oct", 118.0, "Sample"),
                PricePoint("Nov", 118.0, "Sample")
            )
        ),
        CatalogReferenceItem(
            id = "ref_padthai_bkk",
            name = "Street Pad Thai",
            type = ContributionType.PRODUCT,
            category = "Food & Street Snacks",
            brand = "Street Cart",
            quantity = 1.0,
            unit = "plate",
            city = "Bangkok",
            neighbourhood = "Sukhumvit",
            country = "Thailand",
            currency = "THB",
            officialOrMrpPrice = null,
            officialSourceLabel = null,
            scopeNote = "Street stall prices range ฿50–฿80; mall food courts ฿80–฿120; tourist restaurants ฿180+.",
            sampleDemoReports = listOf(
                sampleReport("s_bkk1", ContributionType.PRODUCT, "Street Pad Thai", "Food & Street Snacks", null, 1.0, "plate", 65.0, "THB", "Soi 38 Street Cart", "Thailand", "Bangkok", "Bangkok", "Sukhumvit", "2026-11-10", "Demo sample: Chicken/shrimp street plate.", VerificationStatus.COMMUNITY_CONFIRMED, 7)
            ),
            historicalTrend = listOf(
                PricePoint("Aug", 60.0, "Sample"),
                PricePoint("Sep", 65.0, "Sample"),
                PricePoint("Oct", 65.0, "Sample"),
                PricePoint("Nov", 65.0, "Sample")
            )
        )
    )

    val transportFareRules = listOf(
        TransportFareRule(
            id = "tr_delhi_auto",
            city = "New Delhi",
            country = "India",
            vehicleType = "Auto-Rickshaw",
            currency = "INR",
            baseFare = 30.0,
            baseDistanceKm = 1.5,
            perKmRate = 11.0,
            nightSurchargePercent = 25,
            waitingNote = "Waiting charges ~₹0.75/min after initial grace period; luggage fee ~₹10 for large suitcases.",
            officialSourceNote = "Delhi Transport Dept. official revised auto-rickshaw meter tariff (₹30 first 1.5 km, ₹11/km thereafter; +25% night charge 11 PM–5 AM).",
            officialFormulaAvailable = true,
            alternatives = listOf("Delhi Metro (₹10–₹60)", "App Cab / Auto (Uber/Ola)", "DTC Bus (₹10–₹25)")
        ),
        TransportFareRule(
            id = "tr_mumbai_taxi",
            city = "Mumbai",
            country = "India",
            vehicleType = "Metered Taxi (Kaali-Peeli)",
            currency = "INR",
            baseFare = 28.0,
            baseDistanceKm = 1.5,
            perKmRate = 18.66,
            nightSurchargePercent = 25,
            waitingNote = "Midnight to 5 AM night surcharge +25%; Bandra-Worli Sea Link tolls paid separately if used.",
            officialSourceNote = "MMRTA Mumbai non-AC Kaali-Peeli metered taxi tariff reference (₹28 base 1.5 km, ~₹18.66/km thereafter).",
            officialFormulaAvailable = true,
            alternatives = listOf("Mumbai Suburban Train", "Mumbai Metro", "Auto-Rickshaw (Suburbs only)")
        ),
        TransportFareRule(
            id = "tr_blr_auto",
            city = "Bengaluru",
            country = "India",
            vehicleType = "Auto-Rickshaw",
            currency = "INR",
            baseFare = 30.0,
            baseDistanceKm = 2.0,
            perKmRate = 15.0,
            nightSurchargePercent = 50,
            waitingNote = "10 PM – 5 AM night surcharge is 50% over meter fare in Bengaluru.",
            officialSourceNote = "Karnataka Transport Dept. Bengaluru auto meter reference (₹30 first 2 km, ₹15/km thereafter).",
            officialFormulaAvailable = true,
            alternatives = listOf("Namma Metro", "BMTC Bus", "App Cab / Bike Taxi")
        ),
        TransportFareRule(
            id = "tr_jaipur_auto",
            city = "Jaipur",
            country = "India",
            vehicleType = "Auto-Rickshaw",
            currency = "INR",
            baseFare = 0.0,
            baseDistanceKm = 0.0,
            perKmRate = 0.0,
            nightSurchargePercent = 0,
            waitingNote = "Many autos in Jaipur operate on negotiated point-to-point fares rather than active meters.",
            officialSourceNote = "No standardized live digital meter tariff configured for Jaipur in LocaFair yet; compare with community-reported fares or app cab estimates.",
            officialFormulaAvailable = false,
            alternatives = listOf("Jaipur Metro", "Uber / Ola Auto", "E-Rickshaw (short old-city hops ₹20–₹50)")
        )
    )

    val phrasebook = listOf(
        TravelPhrase("Bargaining", "Hindi", "How much does this cost?", "Iska daam kya hai?", "Iss-kaa daam kya hai?"),
        TravelPhrase("Bargaining", "Hindi", "Could you offer a fair local price?", "Kya aap sahi daam laga sakte hain?", "Kyaa aap sa-hee daam la-gaa sak-te hain?"),
        TravelPhrase("Bargaining", "Hindi", "Please turn on the meter.", "Kripya meter chalu kijiye.", "Krip-yaa mee-tar chaa-loo kee-ji-ye."),
        TravelPhrase("Shopping", "Hindi", "Is this the printed MRP?", "Kya yeh MRP par hai?", "Kyaa yeh M-R-P par hai?"),
        TravelPhrase("Shopping", "Hindi", "Thank you, I am just looking.", "Dhanyavaad, main bas dekh raha hoon.", "Dhan-ya-vaad, main bas dekh ra-haa hoon."),
        TravelPhrase("Shopping", "Japanese", "How much is this?", "これはいくらですか？", "Ko-re wa i-ku-ra de-su ka?"),
        TravelPhrase("Shopping", "Japanese", "Receipt, please.", "レシートをお願いします。", "Re-shii-to o o-ne-gai shi-ma-su."),
        TravelPhrase("Bargaining", "Thai", "Can you lower the price a little?", "ลดราคาหน่อยได้ไหมครับ/คะ", "Lot raa-khaa noi dai mai khrap/kha?"),
        TravelPhrase("Transit", "Thai", "Please use the meter.", "ช่วยเปิดมิเตอร์ด้วยครับ/คะ", "Chuay pert mee-ter duay khrap/kha?"),
        TravelPhrase("Bargaining", "Spanish", "¿Cuánto cuesta esto?", "¿Cuánto cuesta esto?", "Kwan-to kwes-ta es-to?"),
        TravelPhrase("Shopping", "French", "Combien coûte ceci, s'il vous plaît ?", "Combien coûte ceci, s'il vous plaît ?", "Kom-byen koot suh-see, seel voo pleh?")
    )

    val scamAdvisories = listOf(
        ScamAdvisory(
            city = "New Delhi",
            category = "Transport",
            title = "Refusal to use meter near railway stations",
            description = "Around New Delhi Railway Station and Paharganj, some drivers quote flat tourist rates 3–5x above official meter tariffs or claim a street/hotel is 'closed'.",
            safetyTip = "Walk 50 metres outside station gates, insist on the meter, or check an app cab baseline before agreeing to a fixed fare."
        ),
        ScamAdvisory(
            city = "Jaipur",
            category = "Tour Guides",
            title = "Unsolicited 'official' guides & commission shops",
            description = "Friendly strangers near monuments may offer free tours that end at high-commission gem or textile showrooms.",
            safetyTip = "Hire licensed guides displaying official Department of Tourism ID badges and compare retail prices independently."
        ),
        ScamAdvisory(
            city = "Mumbai",
            category = "Retail & Bills",
            title = "Unexplained service charges & double taxes",
            description = "Some cafes add an optional 'service charge' alongside GST without clear menu notice.",
            safetyTip = "Inspect your bill line-by-line or scan it with LocaFair's Bill Analyser; service charges in India are voluntary if not agreed."
        ),
        ScamAdvisory(
            city = "Bangkok",
            category = "Transport",
            title = "Fixed-price tuk-tuk 'temple closed' detour",
            description = "Drivers offering unusually cheap tuk-tuk rides (e.g., ฿20) often claim landmarks are closed for a holiday and take passengers to commission tailors.",
            safetyTip = "Verify attraction hours yourself and use metered taxis or official BTS/MRT transit."
        )
    )

    val emergencyContacts = listOf(
        EmergencyContact("India", "112 (All-in-One) / 100", "108 / 102", "1363 (24x7 Ministry of Tourism)", "Official Government of India emergency & multilingual tourist helpline."),
        EmergencyContact("Japan", "110", "119", "050-3816-2787 (JNTO Visitor Hotline)", "24-hour multilingual tourist support."),
        EmergencyContact("Thailand", "191", "1669", "1155 (Tourist Police)", "24-hour English-speaking Tourist Police."),
        EmergencyContact("United Kingdom", "999 / 112", "999 / 111 (Non-emergency)", "101 (Non-emergency police)", "Official UK emergency numbers."),
        EmergencyContact("United States", "911", "911", "311 (City non-emergency in major hubs)", "Official US emergency services.")
    )
}
