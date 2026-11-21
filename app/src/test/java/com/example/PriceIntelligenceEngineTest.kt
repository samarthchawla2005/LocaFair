package com.example

import com.example.data.intelligence.PriceIntelligenceEngine
import com.example.data.model.ConfidenceLevel
import com.example.data.model.PriceContribution
import com.example.data.model.PriceVerdict
import com.example.data.seed.CatalogSeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceIntelligenceEngineTest {

    @Test
    fun evaluateQuotedPrice_returnsHigherWithCounteroffers_whenAboveWaterMrp() {
        val result = PriceIntelligenceEngine.evaluateQuotedPrice(
            queryItem = "Packaged Drinking Water",
            quotedPrice = 60.0,
            currency = "INR",
            city = "New Delhi",
            neighbourhood = "Connaught Place",
            liveContributions = emptyList(),
            catalog = CatalogSeedData.catalogItems
        )

        assertEquals(PriceVerdict.HIGHER_THAN_REFERENCE, result.verdict)
        assertEquals(20.0, result.officialMrp ?: 0.0, 0.01)
        assertTrue(result.politeCounteroffers.containsKey("Hindi"))
        assertEquals(ConfidenceLevel.HIGH, result.confidence)
    }

    @Test
    fun evaluateQuotedPrice_returnsInsufficientData_forUnknownItem() {
        val result = PriceIntelligenceEngine.evaluateQuotedPrice(
            queryItem = "Rare Handcrafted Telescope",
            quotedPrice = 5000.0,
            currency = "INR",
            city = "New Delhi",
            neighbourhood = "Connaught Place",
            liveContributions = emptyList(),
            catalog = CatalogSeedData.catalogItems
        )

        assertEquals(PriceVerdict.INSUFFICIENT_DATA, result.verdict)
        assertEquals(ConfidenceLevel.LIMITED, result.confidence)
    }

    @Test
    fun estimateTransportFare_appliesOfficialDelhiAutoMeter_withNightSurcharge() {
        val dayEstimate = PriceIntelligenceEngine.estimateTransportFare(
            city = "New Delhi",
            vehicleType = "Auto-Rickshaw",
            distanceKm = 5.5,
            quotedFare = 120.0,
            nightTime = false,
            liveContributions = emptyList()
        )
        val nightEstimate = PriceIntelligenceEngine.estimateTransportFare(
            city = "New Delhi",
            vehicleType = "Auto-Rickshaw",
            distanceKm = 5.5,
            quotedFare = 120.0,
            nightTime = true,
            liveContributions = emptyList()
        )

        assertNotNull(dayEstimate.estimatedMin)
        assertNotNull(nightEstimate.estimatedMin)
        assertTrue(nightEstimate.estimatedMin!! > dayEstimate.estimatedMin!!)
    }

    @Test
    fun checkSubmissionWarning_flagsExtremeOutlierAndDuplicate() {
        val existing = listOf(
            PriceContribution(
                id = "c1",
                itemName = "Masala Chai",
                city = "New Delhi",
                price = 20.0,
                currency = "INR"
            )
        )

        val outlierMsg = PriceIntelligenceEngine.checkSubmissionSafeguard(
            itemName = "Masala Chai",
            city = "New Delhi",
            price = 200.0,
            existingLive = existing,
            catalog = emptyList()
        )
        val dupMsg = PriceIntelligenceEngine.checkSubmissionSafeguard(
            itemName = "Masala Chai",
            city = "New Delhi",
            price = 20.0,
            existingLive = existing,
            catalog = emptyList()
        )
        val normalMsg = PriceIntelligenceEngine.checkSubmissionSafeguard(
            itemName = "Masala Chai",
            city = "New Delhi",
            price = 25.0,
            existingLive = existing,
            catalog = emptyList()
        )

        assertNotNull(outlierMsg)
        assertNotNull(dupMsg)
        assertNull(normalMsg)
    }
}
