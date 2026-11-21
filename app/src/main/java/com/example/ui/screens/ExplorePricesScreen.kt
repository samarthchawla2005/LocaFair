package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.intelligence.PriceIntelligenceEngine
import com.example.data.model.CatalogReferenceItem
import com.example.data.model.ConfidenceLevel
import com.example.data.model.ContributionType
import com.example.data.model.LocaFairLocation
import com.example.data.model.PriceContribution
import com.example.data.model.VerificationStatus
import com.example.data.seed.CatalogSeedData
import com.example.ui.components.ConfidenceChip
import com.example.ui.components.PriceHistoryChart
import com.example.ui.components.VerificationBadge
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExplorePricesScreen(
    selectedLocation: LocaFairLocation,
    searchQuery: String,
    initialType: ContributionType,
    publicContributionsState: UiState<List<PriceContribution>>,
    onSearchQueryChange: (String) -> Unit,
    onOpenContribute: (String) -> Unit,
    onSaveToWatchlist: (itemName: String, category: String, city: String, country: String, minPrice: Double, maxPrice: Double, currency: String) -> Unit,
    onAskBeforeYouPay: (itemName: String) -> Unit
) {
    var selectedTab by remember(initialType) {
        mutableIntStateOf(
            when (initialType) {
                ContributionType.PRODUCT -> 0
                ContributionType.SERVICE -> 1
                ContributionType.TRANSPORTATION -> 2
            }
        )
    }
    var selectedCategory by remember { mutableStateOf("All") }
    var detailItem by remember { mutableStateOf<CatalogReferenceItem?>(null) }

    val liveContributions = (publicContributionsState as? UiState.Success)?.data ?: emptyList()

    // Detail dialog for any selected product or service
    if (detailItem != null) {
        val ref = detailItem!!
        val sym = CatalogSeedData.symbolFor(ref.currency)
        var areaVsShopTab by remember { mutableIntStateOf(0) }
        val areaSummaries = remember(ref, liveContributions) {
            PriceIntelligenceEngine.buildAreaSummaries(ref.name, ref.city, liveContributions, ref)
        }
        val shopSummaries = remember(ref, liveContributions) {
            PriceIntelligenceEngine.buildShopSummaries(ref.name, ref.city, liveContributions, ref)
        }
        val combinedReports = liveContributions.filter {
            it.itemName.contains(ref.name, ignoreCase = true) && it.city.equals(ref.city, ignoreCase = true)
        } + ref.sampleDemoReports
        val (confidence, reasons) = PriceIntelligenceEngine.calculateConfidence(
            matchingReports = combinedReports,
            hasOfficialRef = ref.officialOrMrpPrice != null,
            exactNeighbourhoodMatch = true
        )

        AlertDialog(
            onDismissRequest = { detailItem = null },
            title = { Text(ref.name) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${ref.category} • Brand: ${ref.brand} • ${ref.quantity} ${ref.unit} • ${ref.city}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (ref.officialOrMrpPrice != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Official / MRP Reference: $sym${"%.0f".format(ref.officialOrMrpPrice)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = ref.officialSourceLabel.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    if (!ref.scopeNote.isNullOrBlank()) {
                        Text(
                            text = "Scope & Quality Note: ${ref.scopeNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ConfidenceChip(confidence = confidence)
                        Text(
                            text = reasons.firstOrNull().orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Area-wise vs Shop-wise toggle
                    TabRow(selectedTabIndex = areaVsShopTab) {
                        Tab(
                            selected = areaVsShopTab == 0,
                            onClick = { areaVsShopTab = 0 },
                            text = { Text("Area-wise (${areaSummaries.size})") }
                        )
                        Tab(
                            selected = areaVsShopTab == 1,
                            onClick = { areaVsShopTab = 1 },
                            text = { Text("Shop-wise (${shopSummaries.size})") }
                        )
                    }

                    if (areaVsShopTab == 0) {
                        if (areaSummaries.isEmpty()) {
                            Text("No area-wise reports yet.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            areaSummaries.forEach { area ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${area.neighbourhood}, ${area.city}", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "$sym${"%.0f".format(area.minPrice)}–$sym${"%.0f".format(area.maxPrice)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        Text(
                                            "Median: $sym${"%.0f".format(area.medianPrice)} • Live: ${area.liveReportCount}, Sample Demo: ${area.sampleReportCount} • Latest: ${area.latestDate}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        if (shopSummaries.isEmpty()) {
                            Text("No shop-specific reports yet.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            shopSummaries.forEach { shop ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(shop.shopName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "$sym${"%.0f".format(shop.latestPrice)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        Text(
                                            "${shop.neighbourhood} • ${shop.reportCount} report(s) • ${shop.latestDate}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        VerificationBadge(status = shop.verificationStatus, sampleDemo = shop.sampleDemo)
                                    }
                                }
                            }
                        }
                    }

                    if (ref.historicalTrend.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Recent Price Trend", style = MaterialTheme.typography.titleSmall)
                        PriceHistoryChart(points = ref.historicalTrend, currencySymbol = sym)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val prices = combinedReports.map { it.price }
                                onSaveToWatchlist(
                                    ref.name,
                                    ref.category,
                                    ref.city,
                                    ref.country,
                                    prices.minOrNull() ?: ref.officialOrMrpPrice ?: 0.0,
                                    prices.maxOrNull() ?: ref.officialOrMrpPrice ?: 0.0,
                                    ref.currency
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Watch")
                        }
                        Button(
                            onClick = {
                                val name = ref.name
                                detailItem = null
                                onAskBeforeYouPay(name)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Balance, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Fair Check")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detailItem = null }) { Text("Close") }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0; selectedCategory = "All" },
                    text = { Text("Products") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1; selectedCategory = "All" },
                    text = { Text("Services") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Compare") }
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Filter products, brands, or services…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("explore_search_field")
                    )
                }

                if (selectedTab == 2) {
                    // Location & Shop Comparison View
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                Column {
                                    Text(
                                        "Cross-Location & Shop Comparison",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        "Always check brand, unit size, and scope before comparing prices across neighbourhoods or cities.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }

                    val allComparisonGroups = (liveContributions + CatalogSeedData.catalogItems.flatMap { it.sampleDemoReports })
                        .filter { searchQuery.isBlank() || it.itemName.contains(searchQuery, true) || it.city.contains(searchQuery, true) }
                        .groupBy { it.itemName }

                    items(allComparisonGroups.entries.toList(), key = { it.key }) { (name, reports) ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(name, style = MaterialTheme.typography.titleMedium)
                                reports.groupBy { "${it.neighbourhood}, ${it.city}" }.forEach { (locLabel, locReports) ->
                                    val prices = locReports.map { it.price }
                                    val sym = CatalogSeedData.symbolFor(locReports.first().currency)
                                    val minP = prices.minOrNull() ?: 0.0
                                    val maxP = prices.maxOrNull() ?: 0.0
                                    val hasSample = locReports.any { it.sampleDemo }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(locLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text(
                                                "${locReports.first().quantity} ${locReports.first().unit} • ${locReports.size} report(s) • ${if (hasSample) "Includes Demo" else "Live"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = if (minP == maxP) "$sym${"%.0f".format(minP)}" else "$sym${"%.0f".format(minP)}–$sym${"%.0f".format(maxP)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                } else {
                    val activeType = if (selectedTab == 0) ContributionType.PRODUCT else ContributionType.SERVICE
                    val filteredCatalog = CatalogSeedData.catalogItems.filter { item ->
                        item.type == activeType &&
                            (selectedCategory == "All" || item.category.equals(selectedCategory, true)) &&
                            (searchQuery.isBlank() || item.name.contains(searchQuery, true) || item.category.contains(searchQuery, true) || item.city.contains(searchQuery, true))
                    }
                    val filteredLive = liveContributions.filter { item ->
                        item.typeEnum() == activeType &&
                            (selectedCategory == "All" || item.category.equals(selectedCategory, true)) &&
                            (searchQuery.isBlank() || item.itemName.contains(searchQuery, true) || item.category.contains(searchQuery, true) || item.city.contains(searchQuery, true))
                    }

                    val categories = listOf("All") + (CatalogSeedData.catalogItems.filter { it.type == activeType }.map { it.category } +
                        filteredLive.map { it.category }).distinct()

                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }

                    if (filteredLive.isNotEmpty()) {
                        item {
                            Text(
                                "Live Community Reports (${filteredLive.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        items(filteredLive, key = { "live_ex_${it.id}" }) { report ->
                            val sym = CatalogSeedData.symbolFor(report.currency)
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(report.itemName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        Text(
                                            "$sym${"%.0f".format(report.price)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        "${report.category} • ${report.quantity} ${report.unit} • ${report.neighbourhood}, ${report.city}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!report.shopName.isNullOrBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(report.shopName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        VerificationBadge(status = report.statusEnum(), sampleDemo = false)
                                        TextButton(onClick = { onAskBeforeYouPay(report.itemName) }) {
                                            Text("Fair Check")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "Reference Catalog (${filteredCatalog.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    items(filteredCatalog, key = { it.id }) { ref ->
                        val matchingLiveCount = liveContributions.count {
                            it.itemName.contains(ref.name, true) && it.city.equals(ref.city, true)
                        }
                        val prices = ref.sampleDemoReports.map { it.price }
                        val sym = CatalogSeedData.symbolFor(ref.currency)
                        val minP = prices.minOrNull() ?: ref.officialOrMrpPrice ?: 0.0
                        val maxP = prices.maxOrNull() ?: ref.officialOrMrpPrice ?: 0.0

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { detailItem = ref }
                                .testTag("catalog_card_${ref.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(ref.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    Text(
                                        text = if (minP == maxP) "$sym${"%.0f".format(minP)}" else "$sym${"%.0f".format(minP)}–$sym${"%.0f".format(maxP)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    "${ref.brand} • ${ref.quantity} ${ref.unit} • ${ref.neighbourhood}, ${ref.city}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VerificationBadge(
                                        status = if (ref.officialOrMrpPrice != null) VerificationStatus.OFFICIAL_PRICE else VerificationStatus.COMMUNITY_CONFIRMED,
                                        sampleDemo = ref.officialOrMrpPrice == null || matchingLiveCount == 0
                                    )
                                    Text(
                                        text = "Live: $matchingLiveCount • Demo: ${ref.sampleDemoReports.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = { onOpenContribute(searchQuery) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Contribute a Price for ${selectedLocation.city}")
                        }
                    }
                }
            }
        }
    }
}
