package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class ContributionType(val label: String) {
    PRODUCT("Product"),
    SERVICE("Service"),
    TRANSPORTATION("Transportation");

    companion object {
        fun fromRaw(raw: String?): ContributionType =
            entries.firstOrNull { it.name == raw } ?: PRODUCT
    }
}

enum class VerificationStatus(val displayLabel: String) {
    UNVERIFIED_COMMUNITY_REPORT("Unverified Community Report"),
    COMMUNITY_CONFIRMED("Community Confirmed"),
    RECEIPT_VERIFIED("Receipt Verified"),
    OFFICIAL_PRICE("Official Price / MRP"),
    BUSINESS_SUBMITTED("Business Submitted");

    companion object {
        fun fromRaw(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: UNVERIFIED_COMMUNITY_REPORT
    }
}

enum class ConfidenceLevel(val label: String) {
    HIGH("High Confidence"),
    MODERATE("Moderate Confidence"),
    LIMITED("Limited Information")
}

enum class ReportReason(val label: String) {
    DUPLICATE("Duplicate submission"),
    OUTLIER_OR_INCORRECT("Extreme outlier or incorrect value"),
    SPAM("Spam or misleading entry"),
    BUSINESS_CORRECTION("Business price correction request")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val username: String = "",
    val photoUrl: String? = null,
    val country: String = "India",
    val state: String = "Delhi",
    val city: String = "New Delhi",
    val preferredLanguage: String = "English",
    val preferredCurrency: String = "INR",
    val homeCity: String? = null,
    val travelInterests: List<String> = emptyList(),
    val showPublicUsername: Boolean = true,
    val showProfilePhoto: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "fullName" to fullName.take(80),
            "email" to email.take(160),
            "username" to username.take(40),
            "photoUrl" to photoUrl?.take(500),
            "country" to country.take(80),
            "state" to state.take(80),
            "city" to city.take(80),
            "preferredLanguage" to preferredLanguage.take(40),
            "preferredCurrency" to preferredCurrency.take(3),
            "homeCity" to homeCity?.take(80),
            "travelInterests" to travelInterests.take(10).map { it.take(40) },
            "showPublicUsername" to showPublicUsername,
            "showProfilePhoto" to showProfilePhoto,
            "notificationsEnabled" to notificationsEnabled,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toUpdateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "fullName" to fullName.take(80),
            "email" to email.take(160),
            "username" to username.take(40),
            "photoUrl" to photoUrl?.take(500),
            "country" to country.take(80),
            "state" to state.take(80),
            "city" to city.take(80),
            "preferredLanguage" to preferredLanguage.take(40),
            "preferredCurrency" to preferredCurrency.take(3),
            "homeCity" to homeCity?.take(80),
            "travelInterests" to travelInterests.take(10).map { it.take(40) },
            "showPublicUsername" to showPublicUsername,
            "showProfilePhoto" to showProfilePhoto,
            "notificationsEnabled" to notificationsEnabled,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class SavedProduct(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemName: String = "",
    val category: String = "",
    val targetCity: String = "",
    val targetCountry: String = "",
    val referenceMinPrice: Double = 0.0,
    val referenceMaxPrice: Double = 0.0,
    val currency: String = "INR",
    val watchEnabled: Boolean = true,
    val alertThresholdPercent: Int = 20,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "itemName" to itemName.take(120),
        "category" to category.take(60),
        "targetCity" to targetCity.take(80),
        "targetCountry" to targetCountry.take(80),
        "referenceMinPrice" to referenceMinPrice,
        "referenceMaxPrice" to referenceMaxPrice.coerceAtLeast(referenceMinPrice),
        "currency" to currency.take(3),
        "watchEnabled" to watchEnabled,
        "alertThresholdPercent" to alertThresholdPercent.coerceIn(5, 100),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SavedLocation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val country: String = "",
    val state: String = "",
    val city: String = "",
    val neighbourhood: String = "",
    val currency: String = "INR",
    val offlineSaved: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "country" to country.take(80),
        "state" to state.take(80),
        "city" to city.take(80),
        "neighbourhood" to neighbourhood.take(80),
        "currency" to currency.take(3),
        "offlineSaved" to offlineSaved,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PriceContribution(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contributorLabel: String = "Traveller",
    val visibility: String = "public",
    val contributionType: String = ContributionType.PRODUCT.name,
    val itemName: String = "",
    val category: String = "",
    val brand: String? = null,
    val quantity: Double = 1.0,
    val unit: String = "item",
    val price: Double = 0.0,
    val currency: String = "INR",
    val shopName: String? = null,
    val country: String = "India",
    val state: String = "",
    val city: String = "",
    val neighbourhood: String = "",
    val shopLocationNote: String? = null,
    val observedDate: String = "",
    val notes: String? = null,
    val verificationStatus: String = VerificationStatus.UNVERIFIED_COMMUNITY_REPORT.name,
    val confirmationsCount: Int = 0,
    val disputesCount: Int = 0,
    val startPoint: String? = null,
    val destination: String? = null,
    val vehicleType: String? = null,
    val distanceKm: Double? = null,
    val baseFare: Double? = null,
    val additionalCharges: Double? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    @get:Exclude val sampleDemo: Boolean = false
) {
    fun typeEnum(): ContributionType = ContributionType.fromRaw(contributionType)
    fun statusEnum(): VerificationStatus = VerificationStatus.fromRaw(verificationStatus)

    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "contributorLabel" to contributorLabel.ifBlank { "Traveller" }.take(50),
            "visibility" to "public",
            "contributionType" to contributionType,
            "itemName" to itemName.take(120),
            "category" to category.take(60),
            "brand" to brand?.takeIf { it.isNotBlank() }?.take(60),
            "quantity" to quantity,
            "unit" to unit.take(30),
            "price" to price,
            "currency" to currency.take(3),
            "shopName" to shopName?.takeIf { it.isNotBlank() }?.take(100),
            "country" to country.take(80),
            "state" to state.take(80),
            "city" to city.take(80),
            "neighbourhood" to neighbourhood.ifBlank { city }.take(80),
            "shopLocationNote" to shopLocationNote?.takeIf { it.isNotBlank() }?.take(150),
            "observedDate" to observedDate.take(20),
            "notes" to notes?.takeIf { it.isNotBlank() }?.take(400),
            "verificationStatus" to VerificationStatus.UNVERIFIED_COMMUNITY_REPORT.name,
            "confirmationsCount" to 0,
            "disputesCount" to 0,
            "startPoint" to startPoint?.takeIf { it.isNotBlank() }?.take(100),
            "destination" to destination?.takeIf { it.isNotBlank() }?.take(100),
            "vehicleType" to vehicleType?.takeIf { it.isNotBlank() }?.take(60),
            "distanceKm" to distanceKm,
            "baseFare" to baseFare,
            "additionalCharges" to additionalCharges,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toOwnerUpdateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "contributorLabel" to contributorLabel.ifBlank { "Traveller" }.take(50),
            "contributionType" to contributionType,
            "itemName" to itemName.take(120),
            "category" to category.take(60),
            "brand" to brand?.takeIf { it.isNotBlank() }?.take(60),
            "quantity" to quantity,
            "unit" to unit.take(30),
            "price" to price,
            "currency" to currency.take(3),
            "shopName" to shopName?.takeIf { it.isNotBlank() }?.take(100),
            "country" to country.take(80),
            "state" to state.take(80),
            "city" to city.take(80),
            "neighbourhood" to neighbourhood.ifBlank { city }.take(80),
            "shopLocationNote" to shopLocationNote?.takeIf { it.isNotBlank() }?.take(150),
            "observedDate" to observedDate.take(20),
            "notes" to notes?.takeIf { it.isNotBlank() }?.take(400),
            "startPoint" to startPoint?.takeIf { it.isNotBlank() }?.take(100),
            "destination" to destination?.takeIf { it.isNotBlank() }?.take(100),
            "vehicleType" to vehicleType?.takeIf { it.isNotBlank() }?.take(60),
            "distanceKm" to distanceKm,
            "baseFare" to baseFare,
            "additionalCharges" to additionalCharges,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class CommunityReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetContributionId: String = "",
    val reason: String = ReportReason.OUTLIER_OR_INCORRECT.name,
    val details: String = "",
    val suggestedPrice: Double? = null,
    val status: String = "PENDING",
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "targetContributionId" to targetContributionId,
            "reason" to reason,
            "details" to details.take(500),
            "suggestedPrice" to suggestedPrice,
            "status" to "PENDING",
            "createdAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

data class LocaFairLocation(
    val country: String = "India",
    val state: String = "Delhi",
    val city: String = "New Delhi",
    val neighbourhood: String = "Connaught Place",
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val detectedViaGps: Boolean = false
) {
    fun displayLabel(): String =
        if (neighbourhood.isNotBlank() && neighbourhood != city) "$neighbourhood, $city"
        else "$city, $country"
}

data class PricePoint(
    val dateLabel: String,
    val price: Double,
    val sourceLabel: String
)

data class CatalogReferenceItem(
    val id: String,
    val name: String,
    val type: ContributionType,
    val category: String,
    val brand: String,
    val quantity: Double,
    val unit: String,
    val city: String,
    val neighbourhood: String,
    val country: String,
    val currency: String,
    val officialOrMrpPrice: Double? = null,
    val officialSourceLabel: String? = null,
    val scopeNote: String? = null,
    val sampleDemoReports: List<PriceContribution> = emptyList(),
    val historicalTrend: List<PricePoint> = emptyList()
)

data class AreaPriceSummary(
    val neighbourhood: String,
    val city: String,
    val minPrice: Double,
    val medianPrice: Double,
    val maxPrice: Double,
    val currency: String,
    val liveReportCount: Int,
    val sampleReportCount: Int,
    val latestDate: String,
    val confidence: ConfidenceLevel,
    val confidenceReason: String
)

data class ShopPriceSummary(
    val shopName: String,
    val neighbourhood: String,
    val latestPrice: Double,
    val currency: String,
    val reportCount: Int,
    val latestDate: String,
    val verificationStatus: VerificationStatus,
    val sampleDemo: Boolean
)

enum class PriceVerdict {
    CONSISTENT,
    HIGHER_THAN_REFERENCE,
    LOWER_THAN_REFERENCE,
    INSUFFICIENT_DATA
}

data class PriceEvaluationResult(
    val verdict: PriceVerdict,
    val headline: String,
    val explanation: String,
    val quotedPrice: Double,
    val currency: String,
    val typicalMin: Double?,
    val typicalMax: Double?,
    val officialMrp: Double?,
    val officialSourceNote: String?,
    val differencePercent: Double?,
    val liveReportsCount: Int,
    val sampleReportsCount: Int,
    val latestReportDate: String?,
    val confidence: ConfidenceLevel,
    val confidenceReasons: List<String>,
    val politeCounteroffers: Map<String, CounterofferPhrase>
)

data class CounterofferPhrase(
    val language: String,
    val nativeScript: String,
    val pronunciation: String,
    val englishMeaning: String
)

data class TransportFareRule(
    val id: String,
    val city: String,
    val country: String,
    val vehicleType: String,
    val currency: String,
    val baseFare: Double,
    val baseDistanceKm: Double,
    val perKmRate: Double,
    val nightSurchargePercent: Int,
    val waitingNote: String,
    val officialSourceNote: String,
    val officialFormulaAvailable: Boolean,
    val alternatives: List<String>
)

data class FareEstimateResult(
    val estimatedMin: Double?,
    val estimatedMax: Double?,
    val quotedFare: Double?,
    val currency: String,
    val differencePercent: Double?,
    val verdictLabel: String,
    val explanation: String,
    val breakdownLines: List<String>,
    val sourceNote: String,
    val communityReportCount: Int,
    val alternatives: List<String>
)

data class CurrencyRateSnapshot(
    val baseCode: String,
    val rates: Map<String, Double>,
    val lastUpdatedLabel: String,
    val dataSource: String,
    val cachedFallback: Boolean
)

data class TravelPhrase(
    val category: String,
    val language: String,
    val english: String,
    val localText: String,
    val pronunciation: String
)

data class ScamAdvisory(
    val city: String,
    val title: String,
    val description: String,
    val safetyTip: String,
    val category: String
)

data class EmergencyContact(
    val country: String,
    val police: String,
    val ambulance: String,
    val touristHelpline: String,
    val note: String
)

data class ExtractedBillLineItem(
    val name: String,
    val quantity: Double,
    val unitPrice: Double,
    val lineTotal: Double,
    val referenceNote: String = ""
)

data class AnalyzedBillResult(
    val merchantName: String,
    val currency: String,
    val items: List<ExtractedBillLineItem>,
    val taxes: Double,
    val additionalCharges: Double,
    val statedTotal: Double,
    val computedTotal: Double,
    val observations: List<String>
)

data class IdentifiedPhotoItem(
    val itemName: String,
    val brand: String,
    val quantity: Double,
    val unit: String,
    val visiblePrice: Double?,
    val currency: String?,
    val confidenceNote: String
)
