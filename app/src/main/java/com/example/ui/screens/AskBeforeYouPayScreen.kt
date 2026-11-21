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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import com.example.data.intelligence.PriceIntelligenceEngine
import com.example.data.model.AnalyzedBillResult
import com.example.data.model.CurrencyRateSnapshot
import com.example.data.model.ExtractedBillLineItem
import com.example.data.model.LocaFairLocation
import com.example.data.model.PriceContribution
import com.example.data.model.PriceEvaluationResult
import com.example.data.model.PriceVerdict
import com.example.data.seed.CatalogSeedData
import com.example.ui.components.ConfidenceChip
import com.example.ui.viewmodel.AsyncActionState
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AskBeforeYouPayScreen(
    selectedLocation: LocaFairLocation,
    prefillItem: String,
    publicContributionsState: UiState<List<PriceContribution>>,
    billAnalysisState: AsyncActionState<AnalyzedBillResult>,
    currencyState: AsyncActionState<CurrencyRateSnapshot>,
    onAnalyzeBillImage: (Bitmap) -> Unit,
    onUpdateAnalyzedBill: (AnalyzedBillResult) -> Unit,
    onOpenCurrencyDialog: () -> Unit,
    onOpenContribute: (String) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val liveContributions = (publicContributionsState as? UiState.Success)?.data ?: emptyList()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
        ) {
            TabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Fair Price Check") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Bill Analyser") })
            }

            if (activeTab == 0) {
                FairPriceCheckTab(
                    selectedLocation = selectedLocation,
                    prefillItem = prefillItem,
                    liveContributions = liveContributions,
                    currencyState = currencyState,
                    onOpenCurrencyDialog = onOpenCurrencyDialog,
                    onOpenContribute = onOpenContribute
                )
            } else {
                BillAnalyserTab(
                    billAnalysisState = billAnalysisState,
                    onAnalyzeBillImage = onAnalyzeBillImage,
                    onUpdateAnalyzedBill = onUpdateAnalyzedBill
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FairPriceCheckTab(
    selectedLocation: LocaFairLocation,
    prefillItem: String,
    liveContributions: List<PriceContribution>,
    currencyState: AsyncActionState<CurrencyRateSnapshot>,
    onOpenCurrencyDialog: () -> Unit,
    onOpenContribute: (String) -> Unit
) {
    var itemQuery by remember(prefillItem) { mutableStateOf(prefillItem.ifBlank { "Packaged Drinking Water" }) }
    var quantityText by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("litre") }
    var quotedPriceText by remember { mutableStateOf("") }
    var currency by remember(selectedLocation) { mutableStateOf(selectedLocation.currencyCode) }
    var evaluation by remember { mutableStateOf<PriceEvaluationResult?>(null) }
    var selectedBargainLanguage by remember { mutableStateOf("English") }

    val quickItems = listOf(
        "Packaged Drinking Water",
        "Masala Chai (Street Cup)",
        "Wash & Fold Laundry",
        "Prepaid Tourist SIM",
        "Cloakroom / Luggage Storage"
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Balance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Ask Before You Pay", style = MaterialTheme.typography.titleLarge)
                        }
                        OutlinedButton(onClick = onOpenCurrencyDialog) {
                            Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Convert")
                        }
                    }

                    Text(
                        text = "Checking in ${selectedLocation.displayLabel()} (${selectedLocation.currencyCode})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickItems.forEach { preset ->
                            AssistChip(
                                onClick = { itemQuery = preset },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = itemQuery,
                        onValueChange = { itemQuery = it },
                        label = { Text("Product or Service Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("ask_item_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { quantityText = it },
                            label = { Text("Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Unit") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = quotedPriceText,
                            onValueChange = { quotedPriceText = it },
                            label = { Text("Quoted Price") },
                            placeholder = { Text("e.g. 150") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1.5f).testTag("ask_quoted_price_input")
                        )
                        OutlinedTextField(
                            value = currency,
                            onValueChange = { currency = it.uppercase().take(3) },
                            label = { Text("Currency") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            val quoted = quotedPriceText.toDoubleOrNull() ?: return@Button
                            evaluation = PriceIntelligenceEngine.evaluateQuotedPrice(
                                queryItem = itemQuery.trim(),
                                quotedPrice = quoted,
                                currency = currency.trim().uppercase(),
                                city = selectedLocation.city,
                                neighbourhood = selectedLocation.neighbourhood,
                                liveContributions = liveContributions,
                                catalog = CatalogSeedData.catalogItems
                            )
                        },
                        enabled = itemQuery.isNotBlank() && (quotedPriceText.toDoubleOrNull() ?: 0.0) > 0.0,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("check_fairness_button")
                    ) {
                        Text("Evaluate Quoted Price")
                    }
                }
            }
        }

        if (evaluation != null) {
            val res = evaluation!!
            val sym = CatalogSeedData.symbolFor(res.currency)

            item {
                val (cardBg, cardFg, icon) = when (res.verdict) {
                    PriceVerdict.CONSISTENT -> Triple(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Icons.Rounded.CheckCircle)
                    PriceVerdict.HIGHER_THAN_REFERENCE -> Triple(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Icons.Rounded.Warning)
                    PriceVerdict.LOWER_THAN_REFERENCE -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Icons.Rounded.Info)
                    PriceVerdict.INSUFFICIENT_DATA -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Rounded.Info)
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("ask_verdict_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(icon, contentDescription = null, tint = cardFg)
                            Text(res.headline, style = MaterialTheme.typography.titleLarge, color = cardFg)
                        }
                        Text(res.explanation, style = MaterialTheme.typography.bodyMedium, color = cardFg)

                        HorizontalDivider(color = cardFg.copy(alpha = 0.2f))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Quoted", style = MaterialTheme.typography.labelSmall, color = cardFg.copy(alpha = 0.8f))
                                Text("$sym${"%.0f".format(res.quotedPrice)}", style = MaterialTheme.typography.titleMedium, color = cardFg, fontWeight = FontWeight.Bold)
                            }
                            if (res.typicalMin != null && res.typicalMax != null) {
                                Column {
                                    Text("Reference Range", style = MaterialTheme.typography.labelSmall, color = cardFg.copy(alpha = 0.8f))
                                    Text("$sym${"%.0f".format(res.typicalMin)}–$sym${"%.0f".format(res.typicalMax)}", style = MaterialTheme.typography.titleMedium, color = cardFg, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (res.officialMrp != null) {
                                Column {
                                    Text("Official / MRP", style = MaterialTheme.typography.labelSmall, color = cardFg.copy(alpha = 0.8f))
                                    Text("$sym${"%.0f".format(res.officialMrp)}", style = MaterialTheme.typography.titleMedium, color = cardFg, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (!res.officialSourceNote.isNullOrBlank()) {
                            Text(
                                text = "MRP / Regulatory Note: ${res.officialSourceNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cardFg
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ConfidenceChip(confidence = res.confidence)
                            Text(
                                text = "Live reports: ${res.liveReportsCount} • Sample demo: ${res.sampleReportsCount}" +
                                    (res.latestReportDate?.let { " • Latest: $it" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = cardFg
                            )
                        }

                        res.confidenceReasons.forEach { reason ->
                            Text("• $reason", style = MaterialTheme.typography.bodySmall, color = cardFg.copy(alpha = 0.9f))
                        }

                        // Quick currency conversion preview if live rates exist
                        if (currencyState is AsyncActionState.Success && res.currency != "USD") {
                            val snap = currencyState.data
                            val rateFrom = snap.rates[res.currency]
                            val rateUsd = snap.rates["USD"]
                            if (rateFrom != null && rateUsd != null && rateFrom > 0) {
                                val usdVal = res.quotedPrice * (rateUsd / rateFrom)
                                Text(
                                    text = "Approx. USD equivalent: $${"%.2f".format(usdVal)} (${if (snap.cachedFallback) "cached" else "live"} rate)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cardFg
                                )
                            }
                        }
                    }
                }
            }

            if (res.politeCounteroffers.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("Polite Bargaining Assistant", style = MaterialTheme.typography.titleMedium)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                res.politeCounteroffers.keys.forEach { lang ->
                                    FilterChip(
                                        selected = selectedBargainLanguage == lang,
                                        onClick = { selectedBargainLanguage = lang },
                                        label = { Text(lang) }
                                    )
                                }
                            }
                            val phrase = res.politeCounteroffers[selectedBargainLanguage] ?: res.politeCounteroffers.values.first()
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(phrase.nativeScript, style = MaterialTheme.typography.titleSmall)
                                    Text("Pronunciation: ${phrase.pronunciation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    Text("Meaning: ${phrase.englishMeaning}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { onOpenContribute(itemQuery) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Submit the price you actually paid to help others")
                }
            }
        }
    }
}

@Composable
private fun BillAnalyserTab(
    billAnalysisState: AsyncActionState<AnalyzedBillResult>,
    onAnalyzeBillImage: (Bitmap) -> Unit,
    onUpdateAnalyzedBill: (AnalyzedBillResult) -> Unit
) {
    val context = LocalContext.current
    var editingIndex by remember { mutableIntStateOf(-1) }

    val billPickerLauncher = rememberLauncherForActivityResult(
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
                onAnalyzeBillImage(bitmap)
            } catch (_: Exception) { }
        }
    }

    if (editingIndex >= 0 && billAnalysisState is AsyncActionState.Success) {
        val currentBill = billAnalysisState.data
        val targetItem = currentBill.items.getOrNull(editingIndex)
        if (targetItem != null) {
            var editName by remember(targetItem) { mutableStateOf(targetItem.name) }
            var editQty by remember(targetItem) { mutableStateOf(targetItem.quantity.toString()) }
            var editTotal by remember(targetItem) { mutableStateOf(targetItem.lineTotal.toString()) }
            AlertDialog(
                onDismissRequest = { editingIndex = -1 },
                title = { Text("Correct Extracted Line Item") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Item Name") }, singleLine = true)
                        OutlinedTextField(value = editQty, onValueChange = { editQty = it }, label = { Text("Quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                        OutlinedTextField(value = editTotal, onValueChange = { editTotal = it }, label = { Text("Line Total") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val qty = editQty.toDoubleOrNull() ?: targetItem.quantity
                            val tot = editTotal.toDoubleOrNull() ?: targetItem.lineTotal
                            val updatedItems = currentBill.items.toMutableList()
                            updatedItems[editingIndex] = ExtractedBillLineItem(
                                name = editName.trim().ifBlank { targetItem.name },
                                quantity = qty,
                                unitPrice = if (qty > 0) tot / qty else tot,
                                lineTotal = tot
                            )
                            val newComputed = updatedItems.sumOf { it.lineTotal } + currentBill.taxes + currentBill.additionalCharges
                            onUpdateAnalyzedBill(currentBill.copy(items = updatedItems, computedTotal = newComputed))
                            editingIndex = -1
                        }
                    ) { Text("Update") }
                },
                dismissButton = {
                    TextButton(onClick = { editingIndex = -1 }) { Text("Cancel") }
                }
            )
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Bill & Invoice Analyser", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Upload a photo of a shop bill or restaurant receipt. LocaFair extracts items, taxes, and service charges, checks the math, and highlights observations you can edit and verify.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            billPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = billAnalysisState !is AsyncActionState.Loading,
                        modifier = Modifier.fillMaxWidth().testTag("upload_bill_button")
                    ) {
                        if (billAnalysisState is AsyncActionState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Analysing Bill…")
                        } else {
                            Text("Select Bill Photo")
                        }
                    }
                }
            }
        }

        when (billAnalysisState) {
            is AsyncActionState.Error -> {
                item {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(billAnalysisState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp))
                    }
                }
            }
            is AsyncActionState.Success -> {
                val bill = billAnalysisState.data
                val sym = CatalogSeedData.symbolFor(bill.currency)
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(bill.merchantName, style = MaterialTheme.typography.titleLarge)
                            Text("Extracted Line Items (tap edit to correct OCR values)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            bill.items.forEachIndexed { idx, line ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(line.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text("${line.quantity} × $sym${"%.2f".format(line.unitPrice)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("$sym${"%.2f".format(line.lineTotal)}", style = MaterialTheme.typography.titleSmall)
                                    IconButton(onClick = { editingIndex = idx }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit extracted item", modifier = Modifier.size(18.dp))
                                    }
                                }
                                HorizontalDivider()
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Taxes", style = MaterialTheme.typography.bodySmall)
                                Text("$sym${"%.2f".format(bill.taxes)}", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Additional / Service Charges", style = MaterialTheme.typography.bodySmall)
                                Text("$sym${"%.2f".format(bill.additionalCharges)}", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Computed Total vs Stated Total", style = MaterialTheme.typography.titleSmall)
                                Text("$sym${"%.2f".format(bill.computedTotal)} vs $sym${"%.2f".format(bill.statedTotal)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                            }

                            if (bill.observations.isNotEmpty()) {
                                Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Neutral Observations", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                        bill.observations.forEach { obs ->
                                            Text("• $obs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {}
        }
    }
}
