package com.example.data.intelligence

import com.example.data.model.AreaPriceSummary
import com.example.data.model.CatalogReferenceItem
import com.example.data.model.ConfidenceLevel
import com.example.data.model.ContributionType
import com.example.data.model.CounterofferPhrase
import com.example.data.model.FareEstimateResult
import com.example.data.model.PriceContribution
import com.example.data.model.PriceEvaluationResult
import com.example.data.model.PriceVerdict
import com.example.data.model.ShopPriceSummary
import com.example.data.model.TransportFareRule
import com.example.data.model.VerificationStatus
import com.example.data.seed.CatalogSeedData
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Transparent, explainable price intelligence calculations.
 * Distinguishes live community reports, sample demo reference entries, and official MRP/regulated rules.
 */
object PriceIntelligenceEngine {

    fun calculateMedian(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) (sorted[mid - 1] + sorted[mid]) / 2.0 else sorted[mid]
    }

    fun calculateConfidence(
        matchingReports: List<PriceContribution>,
        hasOfficialRef: Boolean,
        exactNeighbourhoodMatch: Boolean
    ): Pair<ConfidenceLevel, List<String>> {
        val reasons = mutableListOf<String>()
        val liveCount = matchingReports.count { !it.sampleDemo }
        val sampleCount = matchingReports.count { it.sampleDemo }
        val confirmedCount = matchingReports.sumOf { it.confirmationsCount }
        val disputedCount = matchingReports.sumOf { it.disputesCount }

        var score = 0
        if (liveCount >= 3) {
            score += 40
            reasons += "$liveCount live community reports match this item and location"
        } else if (liveCount >= 1) {
            score += 20
            reasons += "$liveCount live community report(s) available"
        } else if (sampleCount > 0) {
            score += 15
            reasons += "$sampleCount sample demonstration reference record(s) used (awaiting more live reports)"
        } else {
            reasons += "No community reports found for this exact item and location"
        }

        if (hasOfficialRef) {
            score += 30
            reasons += "Backed by official MRP or regulatory tariff reference"
        }

        if (exactNeighbourhoodMatch && matchingReports.isNotEmpty()) {
            score += 15
            reasons += "Reports match the selected neighbourhood directly"
        } else if (matchingReports.isNotEmpty()) {
            score += 5
            reasons += "City-level reference used (neighbourhood-specific data is limited)"
        }

        val prices = matchingReports.map { it.price }.filter { it > 0.0 }
        if (prices.size >= 2) {
            val median = calculateMedian(prices)
            val maxSpread = if (median > 0) (prices.max() - prices.min()) / median else 1.0
            if (maxSpread <= 0.35) {
                score += 15
                reasons += "Reported prices are closely clustered"
            } else {
                reasons += "Wide spread across reports; check brand, size, or shop type"
            }
        }

        if (confirmedCount > disputedCount && confirmedCount > 0) {
            score += 10
            reasons += "$confirmedCount community confirmations vs $disputedCount dispute(s)"
        } else if (disputedCount > confirmedCount) {
            score -= 15
            reasons += "Some reports have active community disputes"
        }

        val level = when {
            score >= 65 && (liveCount >= 2 || hasOfficialRef) -> ConfidenceLevel.HIGH
            score >= 30 && matchingReports.isNotEmpty() -> ConfidenceLevel.MODERATE
            else -> ConfidenceLevel.LIMITED
        }
        return level to reasons
    }

    fun buildAreaSummaries(
        itemName: String,
        city: String,
        liveContributions: List<PriceContribution>,
        catalogItem: CatalogReferenceItem?
    ): List<AreaPriceSummary> {
        val matchingLive = liveContributions.filter {
            it.itemName.contains(itemName, ignoreCase = true) &&
                it.city.equals(city, ignoreCase = true)
        }
        val combined = matchingLive + (catalogItem?.sampleDemoReports?.filter {
            it.city.equals(city, ignoreCase = true)
        } ?: emptyList())

        return combined.groupBy { it.neighbourhood.ifBlank { it.city } }
            .map { (neighbourhood, reports) ->
                val prices = reports.map { it.price }.sorted()
                val liveCnt = reports.count { !it.sampleDemo }
                val sampleCnt = reports.count { it.sampleDemo }
                val latest = reports.maxOfOrNull { it.observedDate } ?: "Recent"
                val (confidence, reasons) = calculateConfidence(
                    reports,
                    hasOfficialRef = catalogItem?.officialOrMrpPrice != null,
                    exactNeighbourhoodMatch = true
                )
                AreaPriceSummary(
                    neighbourhood = neighbourhood,
                    city = city,
                    minPrice = prices.firstOrNull() ?: 0.0,
                    medianPrice = calculateMedian(prices),
                    maxPrice = prices.lastOrNull() ?: 0.0,
                    currency = reports.firstOrNull()?.currency ?: catalogItem?.currency ?: "INR",
                    liveReportCount = liveCnt,
                    sampleReportCount = sampleCnt,
                    latestDate = latest,
                    confidence = confidence,
                    confidenceReason = reasons.firstOrNull() ?: "Limited sample"
                )
            }
            .sortedByDescending { it.liveReportCount + it.sampleReportCount }
    }

    fun buildShopSummaries(
        itemName: String,
        city: String,
        liveContributions: List<PriceContribution>,
        catalogItem: CatalogReferenceItem?
    ): List<ShopPriceSummary> {
        val matchingLive = liveContributions.filter {
            it.itemName.contains(itemName, ignoreCase = true) &&
                it.city.equals(city, ignoreCase = true) &&
                !it.shopName.isNullOrBlank()
        }
        val combined = matchingLive + (catalogItem?.sampleDemoReports?.filter {
            it.city.equals(city, ignoreCase = true) && !it.shopName.isNullOrBlank()
        } ?: emptyList())

        return combined.groupBy { (it.shopName ?: "Local Shop") to it.neighbourhood }
            .map { (key, reports) ->
                val latestReport = reports.maxByOrNull { it.observedDate } ?: reports.first()
                ShopPriceSummary(
                    shopName = key.first,
                    neighbourhood = key.second,
                    latestPrice = latestReport.price,
                    currency = latestReport.currency,
                    reportCount = reports.size,
                    latestDate = latestReport.observedDate.ifBlank { "Recent" },
                    verificationStatus = latestReport.statusEnum(),
                    sampleDemo = latestReport.sampleDemo
                )
            }
    }

    /**
     * Safeguard before submitting a new contribution: checks extreme outliers & near-duplicates.
     */
    fun checkSubmissionSafeguard(
        itemName: String,
        city: String,
        price: Double,
        existingLive: List<PriceContribution>,
        catalog: List<CatalogReferenceItem>
    ): String? {
        if (price <= 0.0) return "Price must be greater than zero."
        val refCatalog = catalog.firstOrNull {
            it.name.equals(itemName, ignoreCase = true) && it.city.equals(city, ignoreCase = true)
        }
        val refPrices = existingLive
            .filter { it.itemName.equals(itemName, ignoreCase = true) && it.city.equals(city, ignoreCase = true) }
            .map { it.price } + (refCatalog?.sampleDemoReports?.map { it.price } ?: emptyList())

        if (refPrices.isNotEmpty()) {
            val median = calculateMedian(refPrices)
            if (median > 0 && price > median * 4.0) {
                return "This price is more than 4x the local reference median (${"%.0f".format(median)}). Please double-check currency and quantity before submitting."
            }
            if (median > 0 && price < median * 0.2) {
                return "This price is less than 20% of the local reference median (${"%.0f".format(median)}). Please verify the unit/size."
            }
        }
        val duplicate = existingLive.firstOrNull {
            it.itemName.equals(itemName, ignoreCase = true) &&
                it.city.equals(city, ignoreCase = true) &&
                abs(it.price - price) < 0.01
        }
        if (duplicate != null) {
            return "A similar report (${duplicate.currency} ${"%.0f".format(duplicate.price)}) already exists for $itemName in $city. Consider confirming the existing report instead of duplicating."
        }
        return null
    }

    fun evaluateQuotedPrice(
        queryItem: String,
        quotedPrice: Double,
        currency: String,
        city: String,
        neighbourhood: String,
        liveContributions: List<PriceContribution>,
        catalog: List<CatalogReferenceItem>
    ): PriceEvaluationResult {
        val matchingCatalog = catalog.firstOrNull {
            (it.name.contains(queryItem, ignoreCase = true) || queryItem.contains(it.name, ignoreCase = true)) &&
                it.city.equals(city, ignoreCase = true)
        } ?: catalog.firstOrNull {
            it.name.contains(queryItem, ignoreCase = true) || queryItem.contains(it.name, ignoreCase = true)
        }

        val liveMatches = liveContributions.filter {
            (it.itemName.contains(queryItem, ignoreCase = true) || queryItem.contains(it.itemName, ignoreCase = true)) &&
                it.city.equals(city, ignoreCase = true) &&
                it.currency.equals(currency, ignoreCase = true)
        }

        val sampleMatches = matchingCatalog?.sampleDemoReports?.filter {
            it.currency.equals(currency, ignoreCase = true) && it.city.equals(city, ignoreCase = true)
        } ?: emptyList()

        val allReports = liveMatches + sampleMatches
        val exactNeighbourhood = allReports.any { it.neighbourhood.equals(neighbourhood, ignoreCase = true) }
        val hasOfficial = matchingCatalog?.officialOrMrpPrice != null &&
            matchingCatalog.currency.equals(currency, ignoreCase = true)

        val (confidence, confidenceReasons) = calculateConfidence(
            matchingReports = allReports,
            hasOfficialRef = hasOfficial,
            exactNeighbourhoodMatch = exactNeighbourhood
        )

        val allPrices = buildList {
            addAll(allReports.map { it.price })
            if (hasOfficial) add(matchingCatalog.officialOrMrpPrice)
        }.sorted()

        val liveCount = liveMatches.size
        val sampleCount = sampleMatches.size
        val latestDate = allReports.maxOfOrNull { it.observedDate }

        // Require either >= 2 reports OR an official MRP reference to make a comparison
        if (allPrices.isEmpty() || (liveCount == 0 && sampleCount < 2 && !hasOfficial)) {
            return PriceEvaluationResult(
                verdict = PriceVerdict.INSUFFICIENT_DATA,
                headline = "Insufficient Local Information",
                explanation = "LocaFair does not yet have enough verified reports for \"$queryItem\" in $city ($currency) to make a reliable comparison. Avoid assuming a single report represents the market average.",
                quotedPrice = quotedPrice,
                currency = currency,
                typicalMin = allPrices.firstOrNull(),
                typicalMax = allPrices.lastOrNull(),
                officialMrp = if (hasOfficial) matchingCatalog.officialOrMrpPrice else null,
                officialSourceNote = matchingCatalog?.officialSourceLabel,
                differencePercent = null,
                liveReportsCount = liveCount,
                sampleReportsCount = sampleCount,
                latestReportDate = latestDate,
                confidence = ConfidenceLevel.LIMITED,
                confidenceReasons = confidenceReasons,
                politeCounteroffers = emptyMap()
            )
        }

        val typicalMin = allPrices.first()
        val typicalMax = allPrices.last()
        val referenceMedian = calculateMedian(allPrices)
        val diffPercent = if (referenceMedian > 0) ((quotedPrice - referenceMedian) / referenceMedian) * 100.0 else 0.0

        val verdict = when {
            quotedPrice > typicalMax * 1.15 -> PriceVerdict.HIGHER_THAN_REFERENCE
            quotedPrice < typicalMin * 0.75 -> PriceVerdict.LOWER_THAN_REFERENCE
            else -> PriceVerdict.CONSISTENT
        }

        val sym = CatalogSeedData.symbolFor(currency)
        val headline = when (verdict) {
            PriceVerdict.CONSISTENT -> "Consistent with Local Reference"
            PriceVerdict.HIGHER_THAN_REFERENCE -> "Higher Than Available Reference Range"
            PriceVerdict.LOWER_THAN_REFERENCE -> "Below Typical Local Range"
            PriceVerdict.INSUFFICIENT_DATA -> "Insufficient Local Information"
        }

        val explanation = when (verdict) {
            PriceVerdict.CONSISTENT ->
                "Your quoted price ($sym${"%.0f".format(quotedPrice)}) falls within or near the available reference range ($sym${"%.0f".format(typicalMin)}–$sym${"%.0f".format(typicalMax)}) in $city. Check quantity, brand, and packaging before paying."
            PriceVerdict.HIGHER_THAN_REFERENCE ->
                "Your quoted price ($sym${"%.0f".format(quotedPrice)}) is ${diffPercent.roundToInt()}% above the local reference median ($sym${"%.0f".format(referenceMedian)}). Higher prices can reflect tourist-zone rent, refrigeration, or specialty packaging—not necessarily misconduct—so politely ask for printed MRP or compare nearby."
            PriceVerdict.LOWER_THAN_REFERENCE ->
                "Your quoted price ($sym${"%.0f".format(quotedPrice)}) is lower than typical reports ($sym${"%.0f".format(typicalMin)}–$sym${"%.0f".format(typicalMax)}). Confirm the unit size, expiry date, and brand authenticity."
            PriceVerdict.INSUFFICIENT_DATA -> ""
        }

        val targetOffer = if (hasOfficial) {
            matchingCatalog.officialOrMrpPrice
        } else {
            referenceMedian
        }
        val formattedTarget = "$sym${"%.0f".format(targetOffer)}"

        val counteroffers = if (verdict == PriceVerdict.HIGHER_THAN_REFERENCE) {
            mapOf(
                "English" to CounterofferPhrase(
                    language = "English",
                    nativeScript = "Could you please offer it for $formattedTarget? I have seen similar prices nearby.",
                    pronunciation = "English polite phrasing",
                    englishMeaning = "Respectful request referencing local prices"
                ),
                "Hindi" to CounterofferPhrase(
                    language = "Hindi",
                    nativeScript = "Kya aap yeh $formattedTarget mein de sakte hain? Aas-paas yahi daam dekha hai.",
                    pronunciation = "Kyaa aap yeh $formattedTarget mein de sak-te hain? Aas-paas ya-hee daam de-khaa hai.",
                    englishMeaning = "Could you please give this for $formattedTarget? I've seen this price nearby."
                ),
                "Japanese" to CounterofferPhrase(
                    language = "Japanese",
                    nativeScript = "すみません、$formattedTarget になりますか？",
                    pronunciation = "Su-mi-ma-sen, $formattedTarget ni na-ri-ma-su ka?",
                    englishMeaning = "Excuse me, could this be $formattedTarget? (Note: Fixed prices are standard in Japan.)"
                ),
                "Thai" to CounterofferPhrase(
                    language = "Thai",
                    nativeScript = "ลดให้เหลือ $formattedTarget ได้ไหมครับ/คะ?",
                    pronunciation = "Lot hai luea $formattedTarget dai mai khrap/kha?",
                    englishMeaning = "Could you reduce it to $formattedTarget, please?"
                )
            )
        } else emptyMap()

        return PriceEvaluationResult(
            verdict = verdict,
            headline = headline,
            explanation = explanation,
            quotedPrice = quotedPrice,
            currency = currency,
            typicalMin = typicalMin,
            typicalMax = typicalMax,
            officialMrp = if (hasOfficial) matchingCatalog.officialOrMrpPrice else null,
            officialSourceNote = matchingCatalog?.officialSourceLabel,
            differencePercent = diffPercent,
            liveReportsCount = liveCount,
            sampleReportsCount = sampleCount,
            latestReportDate = latestDate,
            confidence = confidence,
            confidenceReasons = confidenceReasons,
            politeCounteroffers = counteroffers
        )
    }

    fun estimateTransportFare(
        city: String,
        vehicleType: String,
        distanceKm: Double,
        quotedFare: Double?,
        nightTime: Boolean,
        liveContributions: List<PriceContribution>
    ): FareEstimateResult {
        val rule: TransportFareRule? = CatalogSeedData.transportFareRules.firstOrNull {
            it.city.equals(city, ignoreCase = true) &&
                it.vehicleType.contains(vehicleType, ignoreCase = true)
        } ?: CatalogSeedData.transportFareRules.firstOrNull {
            it.city.equals(city, ignoreCase = true)
        }

        val communityTransit = liveContributions.filter {
            it.typeEnum() == ContributionType.TRANSPORTATION &&
                it.city.equals(city, ignoreCase = true)
        }

        if (rule == null || !rule.officialFormulaAvailable) {
            val communityPrices = communityTransit.map { it.price }
            val minC = communityPrices.minOrNull()
            val maxC = communityPrices.maxOrNull()
            return FareEstimateResult(
                estimatedMin = minC,
                estimatedMax = maxC,
                quotedFare = quotedFare,
                currency = rule?.currency ?: "INR",
                differencePercent = null,
                verdictLabel = if (communityPrices.size >= 2) "Community Reference Only" else "Official Meter Rule Unavailable",
                explanation = if (communityPrices.size >= 2) {
                    "No official fixed meter formula is configured for $vehicleType in $city. Based on ${communityPrices.size} community report(s), recent fares ranged ${minC?.roundToInt()}–${maxC?.roundToInt()}."
                } else {
                    rule?.officialSourceNote ?: "Official transportation tariff rules for $vehicleType in $city are not yet available in LocaFair. Compare with a metered app cab estimate before boarding."
                },
                breakdownLines = listOfNotNull(
                    rule?.waitingNote,
                    "Community transit reports for $city: ${communityTransit.size}"
                ),
                sourceNote = rule?.officialSourceNote ?: "Unavailable — no invented rates",
                communityReportCount = communityTransit.size,
                alternatives = rule?.alternatives ?: listOf("App-based metered cab", "Local public bus/metro")
            )
        }

        val extraKm = (distanceKm - rule.baseDistanceKm).coerceAtLeast(0.0)
        val dayEstimate = rule.baseFare + (extraKm * rule.perKmRate)
        val nightMultiplier = if (nightTime) 1.0 + (rule.nightSurchargePercent / 100.0) else 1.0
        val coreFare = dayEstimate * nightMultiplier
        val minEst = (coreFare * 0.95).roundToInt().toDouble().coerceAtLeast(rule.baseFare)
        val maxEst = (coreFare * 1.15).roundToInt().toDouble()

        val sym = CatalogSeedData.symbolFor(rule.currency)
        val diffPct = if (quotedFare != null && coreFare > 0) ((quotedFare - coreFare) / coreFare) * 100.0 else null
        val verdict = when {
            quotedFare == null -> "Estimated Meter Range"
            quotedFare > maxEst * 1.15 -> "Higher Than Meter Estimate (+${diffPct?.roundToInt()}%)"
            quotedFare < minEst * 0.85 -> "Lower Than Meter Estimate"
            else -> "Consistent With Official Meter"
        }

        val breakdown = buildList {
            add("Base fare (first ${rule.baseDistanceKm} km): $sym${"%.0f".format(rule.baseFare)}")
            add("Distance charge (${"%.1f".format(extraKm)} extra km × $sym${"%.2f".format(rule.perKmRate)}): $sym${"%.0f".format(extraKm * rule.perKmRate)}")
            if (nightTime && rule.nightSurchargePercent > 0) {
                add("Night surcharge (+${rule.nightSurchargePercent}%): included")
            }
            add(rule.waitingNote)
        }

        val explanation = if (quotedFare == null) {
            "Estimated metered fare for ${"%.1f".format(distanceKm)} km by ${rule.vehicleType} in ${rule.city} is $sym${"%.0f".format(minEst)}–$sym${"%.0f".format(maxEst)}."
        } else if (quotedFare > maxEst * 1.15) {
            "Quoted fare ($sym${"%.0f".format(quotedFare)}) is noticeably above the official meter calculation ($sym${"%.0f".format(minEst)}–$sym${"%.0f".format(maxEst)}). Traffic waiting or tolls may add legitimate charges, so confirm whether the meter will be used."
        } else {
            "Quoted fare ($sym${"%.0f".format(quotedFare)}) aligns with the official meter calculation ($sym${"%.0f".format(minEst)}–$sym${"%.0f".format(maxEst)})."
        }

        return FareEstimateResult(
            estimatedMin = minEst,
            estimatedMax = maxEst,
            quotedFare = quotedFare,
            currency = rule.currency,
            differencePercent = diffPct,
            verdictLabel = verdict,
            explanation = explanation,
            breakdownLines = breakdown,
            sourceNote = rule.officialSourceNote,
            communityReportCount = communityTransit.size,
            alternatives = rule.alternatives
        )
    }
}
