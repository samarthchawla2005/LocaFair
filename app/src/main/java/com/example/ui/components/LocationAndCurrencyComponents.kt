package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.ConfidenceLevel
import com.example.data.model.CurrencyRateSnapshot
import com.example.data.model.LocaFairLocation
import com.example.data.model.PricePoint
import com.example.data.model.VerificationStatus
import com.example.data.seed.CatalogSeedData
import com.example.ui.viewmodel.AsyncActionState
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun VerificationBadge(
    status: VerificationStatus,
    sampleDemo: Boolean,
    modifier: Modifier = Modifier
) {
    val (bg, fg, label) = when {
        sampleDemo -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "Sample Demo Data"
        )
        status == VerificationStatus.OFFICIAL_PRICE -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            status.displayLabel
        )
        status == VerificationStatus.COMMUNITY_CONFIRMED || status == VerificationStatus.RECEIPT_VERIFIED -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            status.displayLabel
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            status.displayLabel
        )
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = if (sampleDemo) Icons.Rounded.Info else if (status == VerificationStatus.OFFICIAL_PRICE || status == VerificationStatus.COMMUNITY_CONFIRMED) Icons.Rounded.Verified else Icons.Rounded.CheckCircle,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun ConfidenceChip(confidence: ConfidenceLevel, modifier: Modifier = Modifier) {
    val (bg, fg) = when (confidence) {
        ConfidenceLevel.HIGH -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        ConfidenceLevel.MODERATE -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ConfidenceLevel.LIMITED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(color = bg, shape = RoundedCornerShape(8.dp), modifier = modifier) {
        Text(
            text = confidence.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PriceHistoryChart(
    points: List<PricePoint>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val primaryColor = MaterialTheme.colorScheme.secondary
    val barBgColor = MaterialTheme.colorScheme.surfaceVariant
    val maxPrice = (points.maxOfOrNull { it.price } ?: 1.0).coerceAtLeast(1.0)
    val minPrice = (points.minOfOrNull { it.price } ?: 0.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val count = points.size
            val slotWidth = size.width / count.coerceAtLeast(1)
            val barWidth = (slotWidth * 0.42f).coerceAtMost(44f)
            val linePath = Path()

            points.forEachIndexed { idx, pt ->
                val ratio = ((pt.price / maxPrice).toFloat()).coerceIn(0.12f, 1f)
                val barHeight = size.height * ratio
                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                val top = size.height - barHeight
                drawRoundRect(
                    color = barBgColor,
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = primaryColor.copy(alpha = 0.78f),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                val cx = left + barWidth / 2f
                val cy = top
                if (idx == 0) linePath.moveTo(cx, cy) else linePath.lineTo(cx, cy)
            }
            drawPath(
                path = linePath,
                color = primaryColor,
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$currencySymbol${"%.0f".format(pt.price)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = pt.dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Text(
            text = "Range observed: $currencySymbol${"%.0f".format(minPrice)} – $currencySymbol${"%.0f".format(maxPrice)} (${points.lastOrNull()?.sourceLabel ?: "Sample"})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@SuppressLint("MissingPermission")
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocationPickerDialog(
    currentLocation: LocaFairLocation,
    onSelectLocation: (LocaFairLocation) -> Unit,
    onSaveLocation: (LocaFairLocation) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var customCountry by remember { mutableStateOf(currentLocation.country) }
    var customState by remember { mutableStateOf(currentLocation.state) }
    var customCity by remember { mutableStateOf(currentLocation.city) }
    var customNeighbourhood by remember { mutableStateOf(currentLocation.neighbourhood) }
    var customCurrency by remember { mutableStateOf(currentLocation.currencyCode) }
    var detectStatus by remember { mutableStateOf<String?>(null) }
    var isDetecting by remember { mutableStateOf(false) }

    fun fetchApproximateLocation() {
        isDetecting = true
        detectStatus = null
        scope.launch {
            try {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val loc = client.lastLocation.await()
                if (loc != null) {
                    val resolved = withContext(Dispatchers.IO) {
                        @Suppress("DEPRECATION")
                        Geocoder(context, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()
                    }
                    if (resolved != null) {
                        val city = resolved.locality ?: resolved.subAdminArea ?: currentLocation.city
                        val state = resolved.adminArea ?: ""
                        val country = resolved.countryName ?: currentLocation.country
                        val area = resolved.subLocality ?: city
                        customCity = city
                        customState = state
                        customCountry = country
                        customNeighbourhood = area
                        customCurrency = if (country.equals("India", true)) "INR"
                        else if (country.contains("Japan", true)) "JPY"
                        else if (country.contains("Thailand", true)) "THB"
                        else if (country.contains("United Kingdom", true)) "GBP"
                        else "USD"
                        detectStatus = "Approximate area detected: $area, $city, $country"
                    } else {
                        detectStatus = "Coordinates found, but address lookup was unavailable. Choose manually below."
                    }
                } else {
                    detectStatus = "No recent GPS fix available on this device. Please select or type your city manually."
                }
            } catch (e: Exception) {
                detectStatus = "Approximate location unavailable: ${e.localizedMessage ?: "Select manually"}"
            } finally {
                isDetecting = false
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchApproximateLocation()
        } else {
            detectStatus = "Location permission declined. Manual selection works without sharing location."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("Select Location")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) fetchApproximateLocation()
                        else locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                    enabled = !isDetecting,
                    modifier = Modifier.fillMaxWidth().testTag("detect_location_button")
                ) {
                    if (isDetecting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("Detect Approximate Location (Optional)")
                }

                if (detectStatus != null) {
                    Text(
                        text = detectStatus.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Text("Popular Hubs", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CatalogSeedData.supportedLocations.forEach { preset ->
                        val selected = preset.city == customCity && preset.neighbourhood == customNeighbourhood
                        FilterChip(
                            selected = selected,
                            onClick = {
                                customCountry = preset.country
                                customState = preset.state
                                customCity = preset.city
                                customNeighbourhood = preset.neighbourhood
                                customCurrency = preset.currencyCode
                            },
                            label = { Text("${preset.neighbourhood}, ${preset.city}") }
                        )
                    }
                }

                HorizontalDivider()
                Text("Or Enter Custom Location", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = customCountry,
                    onValueChange = { customCountry = it },
                    label = { Text("Country") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customState,
                    onValueChange = { customState = it },
                    label = { Text("State / Region") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customCity,
                    onValueChange = { customCity = it },
                    label = { Text("City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customNeighbourhood,
                    onValueChange = { customNeighbourhood = it },
                    label = { Text("Neighbourhood / Area") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customCurrency,
                    onValueChange = { customCurrency = it.uppercase().take(3) },
                    label = { Text("Currency (INR, USD, EUR…)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = {
                        val loc = LocaFairLocation(
                            country = customCountry.trim().ifBlank { "India" },
                            state = customState.trim(),
                            city = customCity.trim().ifBlank { "New Delhi" },
                            neighbourhood = customNeighbourhood.trim().ifBlank { customCity.trim() },
                            currencyCode = customCurrency.trim().ifBlank { "INR" },
                            currencySymbol = CatalogSeedData.symbolFor(customCurrency.trim().ifBlank { "INR" })
                        )
                        onSaveLocation(loc)
                        onSelectLocation(loc)
                        onDismiss()
                    }
                ) {
                    Text("Save & Apply")
                }
                Button(
                    onClick = {
                        val loc = LocaFairLocation(
                            country = customCountry.trim().ifBlank { "India" },
                            state = customState.trim(),
                            city = customCity.trim().ifBlank { "New Delhi" },
                            neighbourhood = customNeighbourhood.trim().ifBlank { customCity.trim() },
                            currencyCode = customCurrency.trim().ifBlank { "INR" },
                            currencySymbol = CatalogSeedData.symbolFor(customCurrency.trim().ifBlank { "INR" })
                        )
                        onSelectLocation(loc)
                        onDismiss()
                    }
                ) {
                    Text("Apply")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CurrencyConverterDialog(
    currencyState: AsyncActionState<CurrencyRateSnapshot>,
    defaultCurrency: String,
    onRefreshRates: () -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember { mutableStateOf("100") }
    var fromCurrency by remember { mutableStateOf(defaultCurrency.ifBlank { "INR" }) }
    var toCurrency by remember { mutableStateOf(if (defaultCurrency == "USD") "INR" else "USD") }
    val currencies = listOf("INR", "USD", "EUR", "GBP", "JPY", "THB", "AED", "SGD")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("Currency Converter")
                }
                IconButton(onClick = onRefreshRates) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh exchange rates")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("From Currency", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    currencies.forEach { code ->
                        FilterChip(
                            selected = fromCurrency == code,
                            onClick = { fromCurrency = code },
                            label = { Text(code) }
                        )
                    }
                }
                Text("To Currency", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    currencies.forEach { code ->
                        FilterChip(
                            selected = toCurrency == code,
                            onClick = { toCurrency = code },
                            label = { Text(code) }
                        )
                    }
                }

                when (currencyState) {
                    AsyncActionState.Idle, AsyncActionState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Fetching live exchange rates…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is AsyncActionState.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                Text(
                                    text = currencyState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                    is AsyncActionState.Success -> {
                        val snap = currencyState.data
                        val amount = amountText.toDoubleOrNull() ?: 0.0
                        val fromRate = snap.rates[fromCurrency]
                        val toRate = snap.rates[toCurrency]
                        if (fromRate != null && toRate != null && fromRate > 0.0) {
                            val unitRate = toRate / fromRate
                            val converted = amount * unitRate
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${CatalogSeedData.symbolFor(toCurrency)}${"%.2f".format(converted)} $toCurrency",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "1 $fromCurrency = ${"%.4f".format(unitRate)} $toCurrency",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = if (snap.cachedFallback) {
                                            "Using cached offline rate (last updated: ${snap.lastUpdatedLabel}) • ${snap.dataSource}"
                                        } else {
                                            "Updated: ${snap.lastUpdatedLabel} • Source: ${snap.dataSource}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        } else {
                            Text("Selected currency pair unavailable in feed.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}
