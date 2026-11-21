package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.LocaFairLocation
import com.example.data.model.PriceContribution
import com.example.data.model.SavedLocation
import com.example.data.model.SavedProduct
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.VerificationStatus
import com.example.data.seed.CatalogSeedData
import com.example.ui.components.VerificationBadge
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    themeMode: ThemeMode,
    userProfileState: UiState<UserProfile?>,
    myContributionsState: UiState<List<PriceContribution>>,
    savedProductsState: UiState<List<SavedProduct>>,
    savedLocationsState: UiState<List<SavedLocation>>,
    onSetThemeMode: (ThemeMode) -> Unit,
    onUpdateProfile: (UserProfile, onDone: () -> Unit) -> Unit,
    onEditContribution: (PriceContribution) -> Unit,
    onDeleteContribution: (String) -> Unit,
    onToggleWatchProduct: (String, Boolean) -> Unit,
    onDeleteSavedProduct: (String) -> Unit,
    onApplySavedLocation: (LocaFairLocation) -> Unit,
    onDeleteSavedLocation: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val profile = (userProfileState as? UiState.Success)?.data
    val myContributions = (myContributionsState as? UiState.Success)?.data ?: emptyList()
    val savedProducts = (savedProductsState as? UiState.Success)?.data ?: emptyList()
    val savedLocations = (savedLocationsState as? UiState.Success)?.data ?: emptyList()

    var showEditProfile by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showEditProfile && profile != null) {
        EditProfileDialog(
            profile = profile,
            onSave = { updated -> onUpdateProfile(updated) { showEditProfile = false } },
            onDismiss = { showEditProfile = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account?") },
            text = {
                Text(
                    "This removes your personal profile, saved products, watchlist, and saved locations, and permanently deletes your Google Sign-In authentication link to LocaFair."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Account") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Personal Information & Dashboard Stats
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (profile?.photoUrl != null && profile.showProfilePhoto) {
                                AsyncImage(
                                    model = profile.photoUrl,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(58.dp).clip(CircleShape)
                                )
                            } else {
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape, modifier = Modifier.size(58.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Person, contentDescription = "Profile avatar", tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(30.dp))
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile?.fullName ?: "LocaFair Traveller", style = MaterialTheme.typography.titleLarge)
                                Text("@${profile?.username ?: "traveller"} • ${profile?.email ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${profile?.city ?: "New Delhi"}, ${profile?.country ?: "India"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            IconButton(onClick = { showEditProfile = true }, modifier = Modifier.testTag("edit_profile_button")) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit Profile")
                            }
                        }

                        val createdStr = profile?.createdAt?.toDate()?.let {
                            SimpleDateFormat("MMM yyyy", Locale.US).format(it)
                        } ?: "Active"

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatPill("Contributions", "${myContributions.size}")
                            StatPill("Verified", "${myContributions.count { it.statusEnum() != VerificationStatus.UNVERIFIED_COMMUNITY_REPORT }}")
                            StatPill("Watchlist", "${savedProducts.size}")
                            StatPill("Locations", "${savedLocations.size}")
                        }
                        Text("Member since $createdStr • Preferred: ${profile?.preferredLanguage ?: "English"} / ${profile?.preferredCurrency ?: "INR"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 2. Theme, Language, Currency, Notification & Privacy Settings
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Preferences & Privacy Controls", style = MaterialTheme.typography.titleMedium)

                        Text("Appearance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                                )
                            }
                        }

                        if (profile != null) {
                            HorizontalDivider()
                            PrivacyToggleRow(
                                title = "Display username publicly",
                                subtitle = "Hide to show as 'Traveller' on community reports",
                                checked = profile.showPublicUsername,
                                onCheckedChange = { v -> onUpdateProfile(profile.copy(showPublicUsername = v)) {} }
                            )
                            PrivacyToggleRow(
                                title = "Show profile photo",
                                subtitle = "Visible only on your personal profile card",
                                checked = profile.showProfilePhoto,
                                onCheckedChange = { v -> onUpdateProfile(profile.copy(showProfilePhoto = v)) {} }
                            )
                            PrivacyToggleRow(
                                title = "Watchlist notifications",
                                subtitle = "Receive alerts when saved prices change significantly",
                                checked = profile.notificationsEnabled,
                                onCheckedChange = { v -> onUpdateProfile(profile.copy(notificationsEnabled = v)) {} }
                            )
                        }
                    }
                }
            }

            // 3. My Contributions
            item {
                Text("My Contributions (${myContributions.size})", style = MaterialTheme.typography.titleLarge)
            }
            if (myContributions.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Text("You haven't submitted any price reports yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(14.dp))
                    }
                }
            } else {
                items(myContributions, key = { "my_${it.id}" }) { contrib ->
                    val sym = CatalogSeedData.symbolFor(contrib.currency)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(contrib.itemName, style = MaterialTheme.typography.titleSmall)
                                    Text("$sym${"%.0f".format(contrib.price)} • ${contrib.neighbourhood}, ${contrib.city} • ${contrib.observedDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row {
                                    IconButton(onClick = { onEditContribution(contrib) }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit contribution")
                                    }
                                    IconButton(onClick = { onDeleteContribution(contrib.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete contribution", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            VerificationBadge(status = contrib.statusEnum(), sampleDemo = false)
                        }
                    }
                }
            }

            // 4. My Saved Products & Price Watchlist
            item {
                Text("Saved Products & Price Watchlist (${savedProducts.size})", style = MaterialTheme.typography.titleLarge)
            }
            if (savedProducts.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Text("Save any item from Explore Prices to monitor local price changes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(14.dp))
                    }
                }
            } else {
                items(savedProducts, key = { "sp_${it.id}" }) { sp ->
                    val sym = CatalogSeedData.symbolFor(sp.currency)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sp.itemName, style = MaterialTheme.typography.titleSmall)
                                Text("${sp.targetCity}, ${sp.targetCountry} • Ref: $sym${"%.0f".format(sp.referenceMinPrice)}–$sym${"%.0f".format(sp.referenceMaxPrice)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(checked = sp.watchEnabled, onCheckedChange = { onToggleWatchProduct(sp.id, it) })
                                IconButton(onClick = { onDeleteSavedProduct(sp.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove saved product")
                                }
                            }
                        }
                    }
                }
            }

            // 5. My Saved Locations
            item {
                Text("My Saved Locations (${savedLocations.size})", style = MaterialTheme.typography.titleLarge)
            }
            items(savedLocations, key = { "loc_${it.id}" }) { loc ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${loc.neighbourhood}, ${loc.city}", style = MaterialTheme.typography.titleSmall)
                            Text("${loc.country} • ${loc.currency}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row {
                            TextButton(onClick = {
                                onApplySavedLocation(
                                    LocaFairLocation(
                                        country = loc.country,
                                        state = loc.state,
                                        city = loc.city,
                                        neighbourhood = loc.neighbourhood,
                                        currencyCode = loc.currency,
                                        currencySymbol = CatalogSeedData.symbolFor(loc.currency)
                                    )
                                )
                            }) { Text("Use") }
                            IconButton(onClick = { onDeleteSavedLocation(loc.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete saved location")
                            }
                        }
                    }
                }
            }

            // 6. Account Security, Logout & Delete Account
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Account Security", style = MaterialTheme.typography.titleMedium)
                        }
                        Text("Authenticated via Google Sign-In. Private profile data is isolated to your account.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier.weight(1f).testTag("logout_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Log Out")
                            }
                            OutlinedButton(
                                onClick = { showDeleteConfirm = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f).testTag("delete_account_button")
                            ) {
                                Text("Delete Account")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PrivacyToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    onSave: (UserProfile) -> Unit,
    onDismiss: () -> Unit
) {
    var fullName by remember { mutableStateOf(profile.fullName) }
    var username by remember { mutableStateOf(profile.username) }
    var country by remember { mutableStateOf(profile.country) }
    var state by remember { mutableStateOf(profile.state) }
    var city by remember { mutableStateOf(profile.city) }
    var homeCity by remember { mutableStateOf(profile.homeCity.orEmpty()) }
    var language by remember { mutableStateOf(profile.preferredLanguage) }
    var currency by remember { mutableStateOf(profile.preferredCurrency) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile & Travel Preferences") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = homeCity, onValueChange = { homeCity = it }, label = { Text("Home City (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Preferred Language", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("English", "Hindi", "Japanese", "Thai", "Spanish", "French").forEach { lang ->
                        FilterChip(selected = language == lang, onClick = { language = lang }, label = { Text(lang) })
                    }
                }
                Text("Preferred Currency", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("INR", "USD", "EUR", "GBP", "JPY", "THB").forEach { cur ->
                        FilterChip(selected = currency == cur, onClick = { currency = cur }, label = { Text(cur) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        profile.copy(
                            fullName = fullName.trim().ifBlank { profile.fullName },
                            username = username.trim().ifBlank { profile.username },
                            country = country.trim().ifBlank { profile.country },
                            state = state.trim(),
                            city = city.trim().ifBlank { profile.city },
                            homeCity = homeCity.trim().takeIf { it.isNotEmpty() },
                            preferredLanguage = language,
                            preferredCurrency = currency
                        )
                    )
                }
            ) { Text("Save Profile") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
