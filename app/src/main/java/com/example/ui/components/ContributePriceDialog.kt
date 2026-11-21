package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ContributionType
import com.example.data.model.LocaFairLocation
import com.example.data.model.PriceContribution
import com.example.data.seed.CatalogSeedData

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContributePriceDialog(
    initialLocation: LocaFairLocation,
    existingToEdit: PriceContribution? = null,
    prefillName: String = "",
    onCheckWarning: (itemName: String, city: String, price: Double) -> String?,
    onSubmitNew: (
        type: ContributionType,
        itemName: String,
        category: String,
        brand: String?,
        quantity: Double,
        unit: String,
        price: Double,
        currency: String,
        shopName: String?,
        location: LocaFairLocation,
        notes: String?,
        startPoint: String?,
        destination: String?,
        vehicleType: String?,
        distanceKm: Double?,
        baseFare: Double?,
        additionalCharges: Double?
    ) -> Unit,
    onSubmitEdit: (PriceContribution) -> Unit,
    onDismiss: () -> Unit
) {
    val isEditing = existingToEdit != null
    var selectedType by remember {
        mutableStateOf(existingToEdit?.typeEnum() ?: ContributionType.PRODUCT)
    }
    var itemName by remember { mutableStateOf(existingToEdit?.itemName ?: prefillName) }
    var category by remember {
        mutableStateOf(
            existingToEdit?.category ?: when (selectedType) {
                ContributionType.PRODUCT -> "Water & Beverages"
                ContributionType.SERVICE -> "Laundry"
                ContributionType.TRANSPORTATION -> "Auto-Rickshaw"
            }
        )
    }
    var brand by remember { mutableStateOf(existingToEdit?.brand.orEmpty()) }
    var quantityText by remember { mutableStateOf(existingToEdit?.quantity?.toString() ?: "1") }
    var unit by remember { mutableStateOf(existingToEdit?.unit ?: "item") }
    var priceText by remember { mutableStateOf(existingToEdit?.price?.toString() ?: "") }
    var currency by remember { mutableStateOf(existingToEdit?.currency ?: initialLocation.currencyCode) }
    var shopName by remember { mutableStateOf(existingToEdit?.shopName.orEmpty()) }
    var country by remember { mutableStateOf(existingToEdit?.country ?: initialLocation.country) }
    var state by remember { mutableStateOf(existingToEdit?.state ?: initialLocation.state) }
    var city by remember { mutableStateOf(existingToEdit?.city ?: initialLocation.city) }
    var neighbourhood by remember { mutableStateOf(existingToEdit?.neighbourhood ?: initialLocation.neighbourhood) }
    var notes by remember { mutableStateOf(existingToEdit?.notes.orEmpty()) }

    // Transportation-specific fields
    var startPoint by remember { mutableStateOf(existingToEdit?.startPoint.orEmpty()) }
    var destination by remember { mutableStateOf(existingToEdit?.destination.orEmpty()) }
    var vehicleType by remember { mutableStateOf(existingToEdit?.vehicleType ?: "Auto-Rickshaw") }
    var distanceKmText by remember { mutableStateOf(existingToEdit?.distanceKm?.toString().orEmpty()) }
    var baseFareText by remember { mutableStateOf(existingToEdit?.baseFare?.toString().orEmpty()) }
    var extraChargesText by remember { mutableStateOf(existingToEdit?.additionalCharges?.toString().orEmpty()) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var safeguardWarning by remember { mutableStateOf<String?>(null) }

    val categoriesForType = when (selectedType) {
        ContributionType.PRODUCT -> listOf("Water & Beverages", "Food & Street Snacks", "Groceries", "Medicines", "Toiletries", "Clothing", "Electronics & SIM", "Retail")
        ContributionType.SERVICE -> listOf("Laundry", "Vehicle Repair", "Luggage Storage", "Local Guides", "Salon Services", "Printing & Photocopying", "Plumbing", "Cleaning")
        ContributionType.TRANSPORTATION -> listOf("Auto-Rickshaw", "Metered Taxi", "App Cab", "Airport Transfer", "Motorcycle Taxi", "Local Bus / Rail")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Edit Price Report" else "Contribute a Price") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isEditing) "Editing your report keeps verification as Unverified Community Report."
                        else "All manual submissions start as \"Unverified Community Report\" until confirmed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Text("Contribution Type", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ContributionType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                category = when (type) {
                                    ContributionType.PRODUCT -> "Water & Beverages"
                                    ContributionType.SERVICE -> "Laundry"
                                    ContributionType.TRANSPORTATION -> "Auto-Rickshaw"
                                }
                                unit = when (type) {
                                    ContributionType.PRODUCT -> "item"
                                    ContributionType.SERVICE -> "service"
                                    ContributionType.TRANSPORTATION -> "trip"
                                }
                            },
                            label = { Text(type.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = { Text(if (selectedType == ContributionType.TRANSPORTATION) "Route / Fare Name*" else "Product or Service Name*") },
                    placeholder = { Text(if (selectedType == ContributionType.TRANSPORTATION) "e.g. Station to Connaught Place" else "e.g. Bottled Water 1L") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contrib_item_name")
                )

                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categoriesForType.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (selectedType == ContributionType.TRANSPORTATION) vehicleType = cat
                            },
                            label = { Text(cat) }
                        )
                    }
                }

                if (selectedType == ContributionType.PRODUCT) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Brand (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (selectedType == ContributionType.TRANSPORTATION) {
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
                            value = distanceKmText,
                            onValueChange = { distanceKmText = it },
                            label = { Text("Distance (km)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = baseFareText,
                            onValueChange = { baseFareText = it },
                            label = { Text("Base Fare") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = extraChargesText,
                        onValueChange = { extraChargesText = it },
                        label = { Text("Additional Charges (Tolls/Night/Luggage)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { quantityText = it },
                            label = { Text("Quantity / Size*") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Unit (litre, kg, hr)*") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text(if (selectedType == ContributionType.TRANSPORTATION) "Total Fare Paid*" else "Price Paid*") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.4f).testTag("contrib_price_input")
                    )
                    OutlinedTextField(
                        value = currency,
                        onValueChange = { currency = it.uppercase().take(3) },
                        label = { Text("Currency*") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text(if (selectedType == ContributionType.TRANSPORTATION) "Operator / Stand (Optional)" else "Shop or Provider Name (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City*") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = neighbourhood,
                        onValueChange = { neighbourhood = it },
                        label = { Text("Neighbourhood*") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = state,
                        onValueChange = { state = it },
                        label = { Text("State") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("Country*") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Quality, Packaging, Receipt)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (safeguardWarning != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                            Column {
                                Text(
                                    text = safeguardWarning.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Tap Submit Again if this observation is accurate.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedPrice = priceText.toDoubleOrNull()
                    val parsedQty = quantityText.toDoubleOrNull() ?: 1.0
                    if (itemName.trim().length < 2) {
                        validationError = "Please enter at least 2 characters for the item or route name."
                        return@Button
                    }
                    if (parsedPrice == null || parsedPrice <= 0.0) {
                        validationError = "Please enter a valid price greater than 0."
                        return@Button
                    }
                    if (parsedQty <= 0.0) {
                        validationError = "Quantity must be greater than 0."
                        return@Button
                    }
                    if (currency.trim().length != 3) {
                        validationError = "Currency must be a 3-letter code (e.g. INR, USD)."
                        return@Button
                    }
                    if (city.trim().isBlank() || country.trim().isBlank()) {
                        validationError = "City and country are required."
                        return@Button
                    }
                    validationError = null

                    if (!isEditing && safeguardWarning == null) {
                        val warning = onCheckWarning(itemName.trim(), city.trim(), parsedPrice)
                        if (warning != null) {
                            safeguardWarning = warning
                            return@Button
                        }
                    }

                    val targetLoc = LocaFairLocation(
                        country = country.trim(),
                        state = state.trim(),
                        city = city.trim(),
                        neighbourhood = neighbourhood.trim().ifBlank { city.trim() },
                        currencyCode = currency.trim().uppercase(),
                        currencySymbol = CatalogSeedData.symbolFor(currency.trim().uppercase())
                    )

                    if (existingToEdit != null) {
                        onSubmitEdit(
                            existingToEdit.copy(
                                contributionType = selectedType.name,
                                itemName = itemName.trim(),
                                category = category.trim(),
                                brand = brand.trim().takeIf { it.isNotEmpty() },
                                quantity = parsedQty,
                                unit = unit.trim().ifBlank { "item" },
                                price = parsedPrice,
                                currency = currency.trim().uppercase(),
                                shopName = shopName.trim().takeIf { it.isNotEmpty() },
                                country = targetLoc.country,
                                state = targetLoc.state,
                                city = targetLoc.city,
                                neighbourhood = targetLoc.neighbourhood,
                                notes = notes.trim().takeIf { it.isNotEmpty() },
                                startPoint = startPoint.trim().takeIf { it.isNotEmpty() },
                                destination = destination.trim().takeIf { it.isNotEmpty() },
                                vehicleType = vehicleType.trim().takeIf { it.isNotEmpty() },
                                distanceKm = distanceKmText.toDoubleOrNull(),
                                baseFare = baseFareText.toDoubleOrNull(),
                                additionalCharges = extraChargesText.toDoubleOrNull()
                            )
                        )
                    } else {
                        onSubmitNew(
                            selectedType,
                            itemName.trim(),
                            category.trim(),
                            brand.trim().takeIf { it.isNotEmpty() },
                            parsedQty,
                            unit.trim().ifBlank { "item" },
                            parsedPrice,
                            currency.trim().uppercase(),
                            shopName.trim().takeIf { it.isNotEmpty() },
                            targetLoc,
                            notes.trim().takeIf { it.isNotEmpty() },
                            startPoint.trim().takeIf { it.isNotEmpty() },
                            destination.trim().takeIf { it.isNotEmpty() },
                            vehicleType.trim().takeIf { it.isNotEmpty() },
                            distanceKmText.toDoubleOrNull(),
                            baseFareText.toDoubleOrNull(),
                            extraChargesText.toDoubleOrNull()
                        )
                    }
                },
                modifier = Modifier.testTag("submit_contribution_button")
            ) {
                Text(if (isEditing) "Save Changes" else "Submit Price")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
