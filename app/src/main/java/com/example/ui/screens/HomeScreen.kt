package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsTransit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContributionType
import com.example.data.model.IdentifiedPhotoItem
import com.example.data.model.LocaFairLocation
import com.example.data.model.PriceContribution
import com.example.data.model.ThemeMode
import com.example.data.model.VerificationStatus
import com.example.data.seed.CatalogSeedData
import com.example.ui.components.VerificationBadge
import com.example.ui.viewmodel.AsyncActionState
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    selectedLocation: LocaFairLocation,
    searchQuery: String,
    searchHistory: List<String>,
    themeMode: ThemeMode,
    publicContributionsState: UiState<List<PriceContribution>>,
    photoIdentifyState: AsyncActionState<IdentifiedPhotoItem>,
    onSearchQueryChange: (String) -> Unit,
    onExecuteSearch: (String) -> Unit,
    onOpenLocationPicker: () -> Unit,
    onOpenCurrencyConverter: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenContribute: () -> Unit,
    onNavigateExplore: (ContributionType) -> Unit,
    onNavigateAskFair: () -> Unit,
    onNavigateTransit: () -> Unit,
    onNavigateTravelTools: () -> Unit,
    onIdentifyPhoto: (Bitmap) -> Unit,
    onClearPhotoIdentify: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current

    // Zero-permission Photo Picker for Image Search
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                @Suppress("DEPRECATION")
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                onIdentifyPhoto(bitmap)
            } catch (e: Exception) {
                onShowMessage("Could not read selected image: ${e.localizedMessage}")
            }
        }
    }

    // Speech-to-text intent launcher for Voice Search
    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onExecuteSearch(spoken)
            }
        }
    }

    val liveContributions = (publicContributionsState as? UiState.Success)?.data ?: emptyList()
    val localLive = liveContributions.filter { it.city.equals(selectedLocation.city, ignoreCase = true) }
    val localSampleRefs = CatalogSeedData.catalogItems.filter {
        it.city.equals(selectedLocation.city, ignoreCase = true)
    }

    // Photo confirmation dialog (never assume image recognition is always right!)
    if (photoIdentifyState is AsyncActionState.Success) {
        val item = photoIdentifyState.data
        var confirmedName by remember(item) { mutableStateOf(item.itemName) }
        AlertDialog(
            onDismissRequest = onClearPhotoIdentify,
            title = { Text("Confirm Detected Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Image recognition is an estimate. Confirm or edit the item name before searching.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = confirmedName,
                        onValueChange = { confirmedName = it },
                        label = { Text("Product / Item Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (item.brand.isNotBlank()) {
                        Text("Detected Brand: ${item.brand}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Quantity: ${item.quantity} ${item.unit}", style = MaterialTheme.typography.bodySmall)
                    if (item.visiblePrice != null) {
                        Text(
                            "Visible Tag/MRP: ${item.currency.orEmpty()} ${item.visiblePrice}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = item.confidenceNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearPhotoIdentify()
                        onExecuteSearch(confirmedName)
                    }
                ) { Text("Search Local Prices") }
            },
            dismissButton = {
                TextButton(onClick = onClearPhotoIdentify) { Text("Cancel") }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar: Location selector + Currency & Theme actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenLocationPicker)
                            .testTag("home_location_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "Selected Location",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedLocation.displayLabel(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${selectedLocation.country} • ${selectedLocation.currencyCode} (${selectedLocation.currencySymbol}) • Tap to change",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    IconButton(
                        onClick = onOpenCurrencyConverter,
                        modifier = Modifier.testTag("home_currency_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyExchange,
                            contentDescription = "Currency Converter",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = onCycleTheme,
                        modifier = Modifier.testTag("home_theme_button")
                    ) {
                        Icon(
                            imageVector = if (themeMode == ThemeMode.DARK) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle Light or Dark Theme",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Hero Banner
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_banner),
                            contentDescription = "LocaFair local price transparency hero banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xE60A192F),
                                            Color(0x990F2744),
                                            Color(0x330F2744)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondary,
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(
                                    text = "100% Free • Price Transparency",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = stringResource(R.string.app_tagline),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }
                }
            }

            // Main Search Bar with Voice & Photo Search
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = "Search")
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask e.g. Price of 1L bottled water")
                                        }
                                        try {
                                            voiceSearchLauncher.launch(intent)
                                        } catch (_: Exception) {
                                            onShowMessage("Voice search is unavailable on this device; please type or use photo search.")
                                        }
                                    },
                                    modifier = Modifier.testTag("voice_search_button")
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = "Voice Search")
                                }
                                IconButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("photo_search_button")
                                ) {
                                    if (photoIdentifyState is AsyncActionState.Loading) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.CameraAlt, contentDescription = "Photo Search")
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            if (searchQuery.isNotBlank()) onExecuteSearch(searchQuery)
                        }),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_search_bar")
                    )

                    if (photoIdentifyState is AsyncActionState.Error) {
                        Text(
                            text = photoIdentifyState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    // Smart suggestions & recent searches
                    val suggestions = if (searchHistory.isNotEmpty()) searchHistory.take(4)
                    else listOf("Bottled Water", "Masala Chai", "Laundry", "Auto-Rickshaw", "SIM Card")

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        suggestions.forEach { term ->
                            AssistChip(
                                onClick = { onExecuteSearch(term) },
                                label = { Text(term, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            // Quick Actions Grid
            item {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickActionTile(
                            title = "Check Product Price",
                            subtitle = "Water, groceries, SIMs",
                            icon = Icons.Rounded.ShoppingBag,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = { onNavigateExplore(ContributionType.PRODUCT) },
                            modifier = Modifier.weight(1f).testTag("qa_product")
                        )
                        QuickActionTile(
                            title = "Check Service Price",
                            subtitle = "Laundry, printing, storage",
                            icon = Icons.Rounded.Build,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = { onNavigateExplore(ContributionType.SERVICE) },
                            modifier = Modifier.weight(1f).testTag("qa_service")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickActionTile(
                            title = "Check Transit Fare",
                            subtitle = "Autos, taxis, airport",
                            icon = Icons.Rounded.DirectionsTransit,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = onNavigateTransit,
                            modifier = Modifier.weight(1f).testTag("qa_transit")
                        )
                        QuickActionTile(
                            title = "Ask Before You Pay",
                            subtitle = "Evaluate quoted price",
                            icon = Icons.Rounded.Balance,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = onNavigateAskFair,
                            modifier = Modifier.weight(1f).testTag("qa_ask_fair")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickActionTile(
                            title = "Submit a Price",
                            subtitle = "Help fellow travellers",
                            icon = Icons.Rounded.AddCircle,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onOpenContribute,
                            modifier = Modifier.weight(1f).testTag("qa_contribute")
                        )
                        QuickActionTile(
                            title = "Travel & Language",
                            subtitle = "Phrases, scams, offline",
                            icon = Icons.Rounded.Translate,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onNavigateTravelTools,
                            modifier = Modifier.weight(1f).testTag("qa_travel_tools")
                        )
                    }
                }
            }

            // Local Price Highlights
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Local Highlights • ${selectedLocation.city}",
                        style = MaterialTheme.typography.titleLarge
                    )
                    TextButton(onClick = { onNavigateExplore(ContributionType.PRODUCT) }) {
                        Text("Explore All")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (localLive.isEmpty() && localSampleRefs.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "No community price highlights recorded for ${selectedLocation.city} yet.",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "LocaFair never invents market data. Be the first to contribute a real local price for ${selectedLocation.city}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = onOpenContribute) {
                                Text("Contribute First Price")
                            }
                        }
                    }
                }
            } else {
                // Show live community reports first if present
                items(localLive.take(3), key = { "live_${it.id}" }) { report ->
                    HighlightContributionCard(report = report, onClick = { onExecuteSearch(report.itemName) })
                }
                // Then show clearly badged Sample Demo Reference items for the city
                items(localSampleRefs.take(3), key = { it.id }) { refItem ->
                    val samplePrices = refItem.sampleDemoReports.map { it.price }
                    val minP = samplePrices.minOrNull() ?: refItem.officialOrMrpPrice ?: 0.0
                    val maxP = samplePrices.maxOrNull() ?: refItem.officialOrMrpPrice ?: 0.0
                    val sym = CatalogSeedData.symbolFor(refItem.currency)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onExecuteSearch(refItem.name) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = refItem.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (minP == maxP) "$sym${"%.0f".format(minP)}" else "$sym${"%.0f".format(minP)}–$sym${"%.0f".format(maxP)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${refItem.quantity} ${refItem.unit} • ${refItem.neighbourhood}, ${refItem.city}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VerificationBadge(
                                    status = if (refItem.officialOrMrpPrice != null) VerificationStatus.OFFICIAL_PRICE else VerificationStatus.COMMUNITY_CONFIRMED,
                                    sampleDemo = true
                                )
                                Text(
                                    text = "${refItem.sampleDemoReports.size} demo reports • ${refItem.sampleDemoReports.maxOfOrNull { it.observedDate } ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // How LocaFair Works (3 Steps)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("How LocaFair Works", style = MaterialTheme.typography.titleLarge)
                        StepLine("1", "Search or select what you want", "Browse products, local services, or transport routes by neighbourhood.")
                        StepLine("2", "Check local prices & sources", "Compare community reports, official MRP/meter rules, and confidence levels.")
                        StepLine("3", "Pay fairly with confidence", "Use Ask Before You Pay, polite local phrases, and share prices back.")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = title, tint = contentColor, modifier = Modifier.size(24.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = contentColor.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HighlightContributionCard(report: PriceContribution, onClick: () -> Unit) {
    val sym = CatalogSeedData.symbolFor(report.currency)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(report.itemName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    text = "$sym${"%.0f".format(report.price)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "${report.quantity} ${report.unit} • ${report.neighbourhood}, ${report.city}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                VerificationBadge(status = report.statusEnum(), sampleDemo = report.sampleDemo)
                Text(
                    text = "${report.confirmationsCount} confirmations • ${report.observedDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StepLine(num: String, title: String, desc: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Surface(color = MaterialTheme.colorScheme.primary, shape = CircleShape, modifier = Modifier.size(26.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Text(num, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
