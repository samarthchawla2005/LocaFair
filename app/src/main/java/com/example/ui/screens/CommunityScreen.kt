package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.LocaFairLocation
import com.example.data.model.PriceContribution
import com.example.data.model.ReportReason
import com.example.data.repository.TranslationResult
import com.example.data.seed.CatalogSeedData
import com.example.ui.components.VerificationBadge
import com.example.ui.viewmodel.AsyncActionState
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunityScreen(
    selectedLocation: LocaFairLocation,
    initialTab: Int = 0,
    publicContributionsState: UiState<List<PriceContribution>>,
    translationState: AsyncActionState<TranslationResult>,
    offlineCities: Map<String, String>,
    onOpenContribute: () -> Unit,
    onVoteContribution: (PriceContribution, Boolean) -> Unit,
    onReportContribution: (id: String, reason: ReportReason, details: String, suggestedPrice: Double?, onDone: () -> Unit) -> Unit,
    onTranslateWithAi: (text: String?, bitmap: Bitmap?, targetLang: String) -> Unit,
    onToggleOfflineCity: (String) -> Unit
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val liveContributions = (publicContributionsState as? UiState.Success)?.data ?: emptyList()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
        ) {
            TabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Reports") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Language") })
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Travel Mode") })
            }

            when (activeTab) {
                0 -> CommunityReportsTab(
                    selectedLocation = selectedLocation,
                    liveContributions = liveContributions,
                    isLoading = publicContributionsState is UiState.Loading,
                    errorMsg = (publicContributionsState as? UiState.Error)?.message,
                    onOpenContribute = onOpenContribute,
                    onVoteContribution = onVoteContribution,
                    onReportContribution = onReportContribution
                )
                1 -> LanguageAssistanceTab(
                    translationState = translationState,
                    onTranslateWithAi = onTranslateWithAi
                )
                else -> TravelModeTab(
                    selectedLocation = selectedLocation,
                    offlineCities = offlineCities,
                    onToggleOfflineCity = onToggleOfflineCity
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommunityReportsTab(
    selectedLocation: LocaFairLocation,
    liveContributions: List<PriceContribution>,
    isLoading: Boolean,
    errorMsg: String?,
    onOpenContribute: () -> Unit,
    onVoteContribution: (PriceContribution, Boolean) -> Unit,
    onReportContribution: (id: String, reason: ReportReason, details: String, suggestedPrice: Double?, onDone: () -> Unit) -> Unit
) {
    var viewMode by remember { mutableIntStateOf(0) } // 0 = All Recent, 1 = Area-wise, 2 = Shop-wise
    var onlyCurrentCity by remember { mutableStateOf(false) }
    var flaggingTarget by remember { mutableStateOf<PriceContribution?>(null) }

    if (flaggingTarget != null) {
        val target = flaggingTarget!!
        var reason by remember { mutableStateOf(ReportReason.OUTLIER_OR_INCORRECT) }
        var details by remember { mutableStateOf("") }
        var suggestedPriceText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { flaggingTarget = null },
            title = { Text("Flag or Suggest Correction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reporting: ${target.itemName} (${target.currency} ${"%.0f".format(target.price)})", style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReportReason.entries.forEach { r ->
                            FilterChip(
                                selected = reason == r,
                                onClick = { reason = r },
                                label = { Text(r.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text("Explanation (min 3 chars)*") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = suggestedPriceText,
                        onValueChange = { suggestedPriceText = it },
                        label = { Text("Observed / Correct Price (Optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReportContribution(
                            target.id,
                            reason,
                            details.trim(),
                            suggestedPriceText.toDoubleOrNull()
                        ) { flaggingTarget = null }
                    },
                    enabled = details.trim().length >= 3
                ) { Text("Submit Report") }
            },
            dismissButton = {
                TextButton(onClick = { flaggingTarget = null }) { Text("Cancel") }
            }
        )
    }

    val filteredLive = liveContributions.filter {
        !onlyCurrentCity || it.city.equals(selectedLocation.city, true)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Community Activity", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            text = "${liveContributions.size} live report(s) • ${liveContributions.sumOf { it.confirmationsCount }} confirmation(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Button(onClick = onOpenContribute, modifier = Modifier.testTag("community_add_btn")) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Contribute")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = viewMode == 0, onClick = { viewMode = 0 }, label = { Text("Recent") })
                FilterChip(selected = viewMode == 1, onClick = { viewMode = 1 }, label = { Text("Area-wise") })
                FilterChip(selected = viewMode == 2, onClick = { viewMode = 2 }, label = { Text("Shop-wise") })
                FilterChip(selected = onlyCurrentCity, onClick = { onlyCurrentCity = !onlyCurrentCity }, label = { Text(selectedLocation.city) })
            }
        }

        if (isLoading) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Loading community reports…", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (errorMsg != null) {
            item {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(errorMsg, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                }
            }
        }

        if (filteredLive.isEmpty() && !isLoading) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No live community reports yet for this filter.", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Help fellow travellers by sharing a product, service, or taxi fare you observed today.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (viewMode == 1) {
            // Area-wise summary view
            val areaGroups = filteredLive.groupBy { "${it.neighbourhood}, ${it.city}" }
            items(areaGroups.entries.toList(), key = { "area_${it.key}" }) { (areaName, reports) ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(areaName, style = MaterialTheme.typography.titleMedium)
                        Text("${reports.size} live contribution(s) • Latest: ${reports.maxOfOrNull { it.observedDate } ?: ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                        reports.take(4).forEach { r ->
                            val sym = CatalogSeedData.symbolFor(r.currency)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${r.itemName} (${r.quantity} ${r.unit})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Text("$sym${"%.0f".format(r.price)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }
        } else if (viewMode == 2) {
            // Shop-wise view
            val shopReports = filteredLive.filter { !it.shopName.isNullOrBlank() }
            val shopGroups = shopReports.groupBy { "${it.shopName} • ${it.neighbourhood}" }
            if (shopGroups.isEmpty()) {
                item {
                    Text("No shop-named live reports yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(shopGroups.entries.toList(), key = { "shop_${it.key}" }) { (shopLabel, reports) ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(shopLabel, style = MaterialTheme.typography.titleMedium)
                            reports.forEach { r ->
                                val sym = CatalogSeedData.symbolFor(r.currency)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${r.itemName} (${r.observedDate})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Text("$sym${"%.0f".format(r.price)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredLive, key = { it.id }) { report ->
                val sym = CatalogSeedData.symbolFor(report.currency)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(report.itemName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${report.typeEnum().label} • ${report.quantity} ${report.unit} • ${report.neighbourhood}, ${report.city}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "$sym${"%.0f".format(report.price)}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (!report.shopName.isNullOrBlank()) {
                            Text("Provider: ${report.shopName}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (!report.notes.isNullOrBlank()) {
                            Text(report.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerificationBadge(status = report.statusEnum(), sampleDemo = false)
                            Text("By ${report.contributorLabel} • ${report.observedDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { onVoteContribution(report, true) }) {
                                    Icon(Icons.Rounded.ThumbUp, contentDescription = "Confirm price", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Confirm (${report.confirmationsCount})")
                                }
                                TextButton(onClick = { onVoteContribution(report, false) }) {
                                    Icon(Icons.Rounded.ThumbDown, contentDescription = "Dispute price", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Dispute (${report.disputesCount})")
                                }
                            }
                            IconButton(onClick = { flaggingTarget = report }) {
                                Icon(Icons.Rounded.Flag, contentDescription = "Report spam or correction", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanguageAssistanceTab(
    translationState: AsyncActionState<TranslationResult>,
    onTranslateWithAi: (text: String?, bitmap: Bitmap?, targetLang: String) -> Unit
) {
    val context = LocalContext.current
    var phraseInput by remember { mutableStateOf("") }
    var targetLanguage by remember { mutableStateOf("Hindi") }
    var phrasebookFilter by remember { mutableStateOf("Hindi") }

    val menuPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                @Suppress("DEPRECATION")
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, _, _ -> d.isMutableRequired = true }
                } else {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                onTranslateWithAi(null, bmp, targetLanguage)
            } catch (_: Exception) { }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Live AI Translator (Online)", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Translate phrases, menus, or price signs with phonetic pronunciation. Requires an internet connection; offline phrasebook is below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Hindi", "English", "Japanese", "Thai", "Spanish", "French").forEach { lang ->
                            FilterChip(selected = targetLanguage == lang, onClick = { targetLanguage = lang }, label = { Text(lang) })
                        }
                    }
                    OutlinedTextField(
                        value = phraseInput,
                        onValueChange = { phraseInput = it },
                        label = { Text("Enter phrase or menu text to translate") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onTranslateWithAi(phraseInput.trim(), null, targetLanguage) },
                            enabled = phraseInput.isNotBlank() && translationState !is AsyncActionState.Loading,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (translationState is AsyncActionState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Text("Translate Text")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                menuPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = translationState !is AsyncActionState.Loading,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Menu / Sign")
                        }
                    }

                    when (translationState) {
                        is AsyncActionState.Success -> {
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(translationState.data.translatedText, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                    Text("Pronunciation: ${translationState.data.pronunciation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                    Text(translationState.data.culturalNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                            }
                        }
                        is AsyncActionState.Error -> {
                            Text(translationState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        else -> {}
                    }
                }
            }
        }

        item {
            Text("Verified Offline Phrasebook", style = MaterialTheme.typography.titleLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Hindi", "Japanese", "Thai", "Spanish", "French").forEach { lang ->
                    FilterChip(selected = phrasebookFilter == lang, onClick = { phrasebookFilter = lang }, label = { Text(lang) })
                }
            }
        }

        val phrases = CatalogSeedData.phrasebook.filter { it.language == phrasebookFilter }
        items(phrases) { p ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${p.category} • ${p.english}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    Text(p.localText, style = MaterialTheme.typography.titleMedium)
                    Text("Say: ${p.pronunciation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun TravelModeTab(
    selectedLocation: LocaFairLocation,
    offlineCities: Map<String, String>,
    onToggleOfflineCity: (String) -> Unit
) {
    val savedStamp = offlineCities[selectedLocation.city]
    val advisories = CatalogSeedData.scamAdvisories.filter {
        it.city.equals(selectedLocation.city, true)
    }.ifEmpty { CatalogSeedData.scamAdvisories }
    val contacts = CatalogSeedData.emergencyContacts.filter {
        it.country.equals(selectedLocation.country, true)
    }.ifEmpty { CatalogSeedData.emergencyContacts }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Travel Mode • ${selectedLocation.displayLabel()}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = if (savedStamp != null) "Offline Travel Essentials saved on device (Last updated: $savedStamp)."
                        else "Save local price benchmarks, offline phrasebook, and emergency numbers for offline access.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Button(
                        onClick = { onToggleOfflineCity(selectedLocation.city) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DownloadForOffline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (savedStamp != null) "Remove Offline Pack" else "Save Offline Travel Pack")
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Text("Scam Awareness & Educational Tips", style = MaterialTheme.typography.titleLarge)
            }
        }

        items(advisories) { adv ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${adv.city} • ${adv.category}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                    Text(adv.title, style = MaterialTheme.typography.titleMedium)
                    Text(adv.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("Tip: ${adv.safetyTip}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(10.dp))
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Emergency, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text("Official Emergency Contacts", style = MaterialTheme.typography.titleLarge)
            }
        }

        items(contacts) { c ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(c.country, style = MaterialTheme.typography.titleMedium)
                    Text("Police: ${c.police}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("Ambulance: ${c.ambulance}", style = MaterialTheme.typography.bodySmall)
                    Text("Tourist Helpline: ${c.touristHelpline}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                    Text(c.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
