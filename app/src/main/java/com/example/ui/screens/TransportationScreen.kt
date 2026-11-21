package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsTransit
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.intelligence.PriceIntelligenceEngine
import com.example.data.model.ContributionType
import com.example.data.model.FareEstimateResult
import com.example.data.model.LocaFairLocation
import com.example.data.model.PriceContribution
import com.example.data.seed.CatalogSeedData
import com.example.ui.components.VerificationBadge
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransportationScreen(
    selectedLocation: LocaFairLocation,
    publicContributionsState: UiState<List<PriceContribution>>,
    onOpenContributeTransit: () -> Unit
) {
    val liveContributions = (publicContributionsState as? UiState.Success)?.data ?: emptyList()
    val cityTransitReports = liveContributions.filter {
        it.typeEnum() == ContributionType.TRANSPORTATION && it.city.equals(selectedLocation.city, true)
    }

    val vehicleTypes = listOf("Auto-Rickshaw", "Metered Taxi", "App Cab", "Airport Transfer", "Motorcycle Taxi")
    var selectedVehicle by remember { mutableStateOf("Auto-Rickshaw") }
    var startPoint by remember { mutableStateOf(selectedLocation.neighbourhood) }
    var destination by remember { mutableStateOf("Railway Station") }
    var distanceText by remember { mutableStateOf("5.0") }
    var quotedFareText by remember { mutableStateOf("") }
    var nightTime by remember { mutableStateOf(false) }
    var estimateResult by remember { mutableStateOf<FareEstimateResult?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_travel_guide),
                            contentDescription = "Transportation fare guide illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.DirectionsTransit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Is This Fare Fair? • ${selectedLocation.city}", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = "Estimate local meter tariffs and compare quoted auto-rickshaw, taxi, or airport transfer fares without guesswork.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            vehicleTypes.forEach { v ->
                                FilterChip(
                                    selected = selectedVehicle == v,
                                    onClick = { selectedVehicle = v },
                                    label = { Text(v) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = startPoint,
                                onValueChange = { startPoint = it },
                                label = { Text("Starting Point") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = destination,
                                onValueChange = { destination = it },
                                label = { Text("Destination") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = distanceText,
                                onValueChange = { distanceText = it },
                                label = { Text("Distance (km)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("transit_distance_input")
                            )
                            OutlinedTextField(
                                value = quotedFareText,
                                onValueChange = { quotedFareText = it },
                                label = { Text("Quoted Fare (${selectedLocation.currencyCode})") },
                                placeholder = { Text("Optional") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1.3f).testTag("transit_quoted_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Night travel hours (surcharge applies)", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(checked = nightTime, onCheckedChange = { nightTime = it })
                        }

                        Button(
                            onClick = {
                                val dist = distanceText.toDoubleOrNull() ?: 3.0
                                val quoted = quotedFareText.toDoubleOrNull()
                                estimateResult = PriceIntelligenceEngine.estimateTransportFare(
                                    city = selectedLocation.city,
                                    vehicleType = selectedVehicle,
                                    distanceKm = dist,
                                    quotedFare = quoted,
                                    nightTime = nightTime,
                                    liveContributions = liveContributions
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("estimate_fare_button")
                        ) {
                            Text("Calculate Fare Estimate")
                        }
                    }
                }
            }

            if (estimateResult != null) {
                val res = estimateResult!!
                val sym = CatalogSeedData.symbolFor(res.currency)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().testTag("transit_result_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(res.verdictLabel, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            if (res.estimatedMin != null && res.estimatedMax != null) {
                                Text(
                                    text = "Estimated Range: $sym${"%.0f".format(res.estimatedMin)} – $sym${"%.0f".format(res.estimatedMax)}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(res.explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)

                            HorizontalDivider(color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.2f))
                            res.breakdownLines.forEach { line ->
                                Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                            Text(
                                text = "Source: ${res.sourceNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )

                            if (res.alternatives.isNotEmpty()) {
                                Text("Alternative Transport Options", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    res.alternatives.forEach { alt ->
                                        AssistChip(onClick = { }, label = { Text(alt, style = MaterialTheme.typography.labelSmall) })
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Community Fare Reports • ${selectedLocation.city}", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = onOpenContributeTransit) {
                        Text("Add Fare")
                    }
                }
            }

            if (cityTransitReports.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No live community transportation reports for ${selectedLocation.city} yet. Share a metered ride or airport transfer fare to help fellow travellers!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(cityTransitReports, key = { it.id }) { report ->
                    val sym = CatalogSeedData.symbolFor(report.currency)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(report.itemName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text("$sym${"%.0f".format(report.price)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                            }
                            if (!report.startPoint.isNullOrBlank() || !report.destination.isNullOrBlank()) {
                                Text("${report.startPoint.orEmpty()} → ${report.destination.orEmpty()} (${report.distanceKm ?: "?"} km)", style = MaterialTheme.typography.bodySmall)
                            }
                            VerificationBadge(status = report.statusEnum(), sampleDemo = false)
                        }
                    }
                }
            }
        }
    }
}
