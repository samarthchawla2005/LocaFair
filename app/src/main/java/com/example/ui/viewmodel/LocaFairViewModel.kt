package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.intelligence.PriceIntelligenceEngine
import com.example.data.model.AnalyzedBillResult
import com.example.data.model.ContributionType
import com.example.data.model.CurrencyRateSnapshot
import com.example.data.model.IdentifiedPhotoItem
import com.example.data.model.LocaFairLocation
import com.example.data.model.PriceContribution
import com.example.data.model.ReportReason
import com.example.data.model.SavedLocation
import com.example.data.model.SavedProduct
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.AiAssistanceRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.CurrencyRepository
import com.example.data.repository.FirestoreRepository
import com.example.data.repository.TranslationResult
import com.example.data.seed.CatalogSeedData
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "LocaFairVM"
private const val STOP_TIMEOUT_MILLIS = 5000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AsyncActionState<out T> {
    data object Idle : AsyncActionState<Nothing>
    data object Loading : AsyncActionState<Nothing>
    data class Success<T>(val data: T) : AsyncActionState<T>
    data class Error(val message: String) : AsyncActionState<Nothing>
}

class LocaFairViewModel(
    private val currentUserId: String,
    private val firestoreRepo: FirestoreRepository,
    private val authRepo: AuthRepository,
    private val prefsStore: UserPreferencesStore,
    private val currencyRepo: CurrencyRepository,
    private val aiRepo: AiAssistanceRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val themeMode: StateFlow<ThemeMode> = prefsStore.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ThemeMode.SYSTEM)

    val selectedLocation: StateFlow<LocaFairLocation> = prefsStore.selectedLocationFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            CatalogSeedData.supportedLocations.first()
        )

    val searchHistory: StateFlow<List<String>> = prefsStore.searchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val offlineCities: StateFlow<Map<String, String>> = prefsStore.offlineCitiesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currencyState = MutableStateFlow<AsyncActionState<CurrencyRateSnapshot>>(AsyncActionState.Idle)
    val currencyState: StateFlow<AsyncActionState<CurrencyRateSnapshot>> = _currencyState.asStateFlow()

    private val _photoIdentifyState = MutableStateFlow<AsyncActionState<IdentifiedPhotoItem>>(AsyncActionState.Idle)
    val photoIdentifyState: StateFlow<AsyncActionState<IdentifiedPhotoItem>> = _photoIdentifyState.asStateFlow()

    private val _billAnalysisState = MutableStateFlow<AsyncActionState<AnalyzedBillResult>>(AsyncActionState.Idle)
    val billAnalysisState: StateFlow<AsyncActionState<AnalyzedBillResult>> = _billAnalysisState.asStateFlow()

    private val _translationState = MutableStateFlow<AsyncActionState<TranslationResult>>(AsyncActionState.Idle)
    val translationState: StateFlow<AsyncActionState<TranslationResult>> = _translationState.asStateFlow()

    private fun <T> Flow<T>.toSafeUiState(errorLabel: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, errorLabel, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: errorLabel))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        firestoreRepo.observeUserProfile(currentUserId).toSafeUiState("Failed to load profile")

    val publicContributionsState: StateFlow<UiState<List<PriceContribution>>> =
        firestoreRepo.observePublicContributions().toSafeUiState("Failed to load community prices")

    val myContributionsState: StateFlow<UiState<List<PriceContribution>>> =
        firestoreRepo.observeMyContributions(currentUserId).toSafeUiState("Failed to load your contributions")

    val savedProductsState: StateFlow<UiState<List<SavedProduct>>> =
        firestoreRepo.observeSavedProducts(currentUserId).toSafeUiState("Failed to load saved products")

    val savedLocationsState: StateFlow<UiState<List<SavedLocation>>> =
        firestoreRepo.observeSavedLocations(currentUserId).toSafeUiState("Failed to load saved locations")

    init {
        viewModelScope.launch {
            authRepo.currentUser()?.let { user ->
                firestoreRepo.ensureUserProfile(user).onFailure { err ->
                    Log.w(TAG, "Profile bootstrap failed: ${err.message}")
                }
            }
        }
        refreshCurrencyRates()
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsStore.setThemeMode(mode) }
    }

    fun selectLocation(location: LocaFairLocation) {
        viewModelScope.launch {
            prefsStore.setSelectedLocation(location)
            _events.tryEmit("Location set to ${location.displayLabel()}")
        }
    }

    fun emitMessage(message: String) {
        _events.tryEmit(message)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun commitSearchQuery(query: String) {
        _searchQuery.value = query
        viewModelScope.launch { prefsStore.addSearchQuery(query) }
    }

    fun refreshCurrencyRates(baseCode: String = "USD") {
        viewModelScope.launch {
            _currencyState.value = AsyncActionState.Loading
            currencyRepo.fetchLiveRates(baseCode)
                .onSuccess { _currencyState.value = AsyncActionState.Success(it) }
                .onFailure {
                    _currencyState.value = AsyncActionState.Error(
                        "Live exchange rates are unavailable offline and no cached snapshot exists yet."
                    )
                }
        }
    }

    fun submitPriceContribution(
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
        startPoint: String? = null,
        destination: String? = null,
        vehicleType: String? = null,
        distanceKm: Double? = null,
        baseFare: Double? = null,
        additionalCharges: Double? = null,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val profile = (userProfileState.value as? UiState.Success)?.data
            val label = if (profile != null && profile.showPublicUsername && profile.username.isNotBlank()) {
                profile.username
            } else {
                "Traveller"
            }
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val contribution = PriceContribution(
                userId = currentUserId,
                contributorLabel = label,
                visibility = "public",
                contributionType = type.name,
                itemName = itemName.trim(),
                category = category.trim(),
                brand = brand?.trim()?.takeIf { it.isNotEmpty() },
                quantity = quantity,
                unit = unit.trim(),
                price = price,
                currency = currency.trim().uppercase(),
                shopName = shopName?.trim()?.takeIf { it.isNotEmpty() },
                country = location.country,
                state = location.state,
                city = location.city,
                neighbourhood = location.neighbourhood.ifBlank { location.city },
                observedDate = today,
                notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                startPoint = startPoint?.trim()?.takeIf { it.isNotEmpty() },
                destination = destination?.trim()?.takeIf { it.isNotEmpty() },
                vehicleType = vehicleType?.trim()?.takeIf { it.isNotEmpty() },
                distanceKm = distanceKm,
                baseFare = baseFare,
                additionalCharges = additionalCharges
            )

            firestoreRepo.submitContribution(contribution)
                .onSuccess {
                    _events.tryEmit("Price report submitted as Unverified Community Report.")
                    onSuccess()
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to submit report.")
                }
        }
    }

    fun updateMyContribution(updated: PriceContribution, onDone: () -> Unit) {
        viewModelScope.launch {
            firestoreRepo.updateMyContribution(updated)
                .onSuccess {
                    _events.tryEmit("Contribution updated.")
                    onDone()
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Update failed.")
                }
        }
    }

    fun deleteMyContribution(contributionId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteMyContribution(contributionId)
                .onSuccess { _events.tryEmit("Contribution deleted.") }
                .onFailure { err -> _events.tryEmit(err.localizedMessage ?: "Delete failed.") }
        }
    }

    fun voteOnContribution(contribution: PriceContribution, confirm: Boolean) {
        viewModelScope.launch {
            firestoreRepo.voteOnContribution(contribution, confirm)
                .onSuccess {
                    _events.tryEmit(if (confirm) "Confirmed price report." else "Dispute recorded.")
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not record feedback.")
                }
        }
    }

    fun reportContribution(
        contributionId: String,
        reason: ReportReason,
        details: String,
        suggestedPrice: Double?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            firestoreRepo.submitCommunityReport(contributionId, reason, details, suggestedPrice)
                .onSuccess {
                    _events.tryEmit("Report submitted for moderation review.")
                    onDone()
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to submit report.")
                }
        }
    }

    fun saveProductToWatchlist(
        itemName: String,
        category: String,
        city: String,
        country: String,
        minPrice: Double,
        maxPrice: Double,
        currency: String
    ) {
        viewModelScope.launch {
            val saved = SavedProduct(
                userId = currentUserId,
                itemName = itemName,
                category = category,
                targetCity = city,
                targetCountry = country,
                referenceMinPrice = minPrice,
                referenceMaxPrice = maxPrice.coerceAtLeast(minPrice),
                currency = currency,
                watchEnabled = true,
                alertThresholdPercent = 20
            )
            firestoreRepo.saveProductToWatchlist(saved)
                .onSuccess { _events.tryEmit("Added \"$itemName\" to your Price Watchlist.") }
                .onFailure { err -> _events.tryEmit(err.localizedMessage ?: "Could not save item.") }
        }
    }

    fun toggleWatchProduct(savedId: String, enabled: Boolean) {
        viewModelScope.launch {
            firestoreRepo.toggleWatchProduct(savedId, enabled)
                .onFailure { err -> _events.tryEmit(err.localizedMessage ?: "Update failed.") }
        }
    }

    fun deleteSavedProduct(savedId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteSavedProduct(savedId)
                .onSuccess { _events.tryEmit("Removed from watchlist.") }
                .onFailure { err -> _events.tryEmit(err.localizedMessage ?: "Delete failed.") }
        }
    }

    fun saveCurrentLocation(location: LocaFairLocation, markOffline: Boolean) {
        viewModelScope.launch {
            val saved = SavedLocation(
                userId = currentUserId,
                country = location.country,
                state = location.state,
                city = location.city,
                neighbourhood = location.neighbourhood,
                currency = location.currencyCode,
                offlineSaved = markOffline
            )
            firestoreRepo.saveLocation(saved)
                .onSuccess {
                    if (markOffline) {
                        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
                        prefsStore.saveOfflineCityPack(location.city, stamp)
                    }
                    _events.tryEmit("Saved ${location.city} to your locations.")
                }
                .onFailure { err -> _events.tryEmit(err.localizedMessage ?: "Failed to save location.") }
        }
    }

    fun toggleOfflineCityPack(city: String) {
        viewModelScope.launch {
            val current = offlineCities.value
            if (current.containsKey(city)) {
                prefsStore.removeOfflineCityPack(city)
                _events.tryEmit("Removed offline travel pack for $city.")
            } else {
                val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
                prefsStore.saveOfflineCityPack(city, stamp)
                _events.tryEmit("Saved offline travel essentials for $city.")
            }
        }
    }

    fun deleteSavedLocation(locationId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteSavedLocation(locationId)
                .onSuccess { _events.tryEmit("Location removed.") }
                .onFailure { err -> _events.tryEmit(err.localizedMessage ?: "Delete failed.") }
        }
    }

    fun updateProfile(profile: UserProfile, onDone: () -> Unit) {
        viewModelScope.launch {
            firestoreRepo.updateUserProfile(profile)
                .onSuccess {
                    _events.tryEmit("Profile saved.")
                    onDone()
                }
                .onFailure { err -> _events.tryEmit(err.localizedMessage ?: "Profile update failed.") }
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            authRepo.signOut(context)
        }
    }

    fun deleteAccount(context: Context) {
        viewModelScope.launch {
            firestoreRepo.deleteUserAccountData(currentUserId)
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not erase cloud profile data.")
                    return@launch
                }
            authRepo.deleteAuthAccount()
                .onSuccess {
                    authRepo.signOut(context)
                }
                .onFailure { err ->
                    _events.tryEmit(
                        err.localizedMessage ?: "Recent sign-in required before deleting account. Please sign out and sign back in."
                    )
                }
        }
    }

    // --- AI ASSISTANCE ACTIONS ---

    fun identifyPhotoItem(bitmap: Bitmap) {
        viewModelScope.launch {
            _photoIdentifyState.value = AsyncActionState.Loading
            aiRepo.identifyProductFromImage(bitmap)
                .onSuccess { _photoIdentifyState.value = AsyncActionState.Success(it) }
                .onFailure { err ->
                    _photoIdentifyState.value = AsyncActionState.Error(
                        err.localizedMessage ?: "Photo identification failed."
                    )
                }
        }
    }

    fun clearPhotoIdentifyState() {
        _photoIdentifyState.value = AsyncActionState.Idle
    }

    fun analyzeBillImage(bitmap: Bitmap) {
        viewModelScope.launch {
            _billAnalysisState.value = AsyncActionState.Loading
            aiRepo.analyzeBillFromImage(bitmap)
                .onSuccess { _billAnalysisState.value = AsyncActionState.Success(it) }
                .onFailure { err ->
                    _billAnalysisState.value = AsyncActionState.Error(
                        err.localizedMessage ?: "Bill analysis failed."
                    )
                }
        }
    }

    fun updateAnalyzedBill(updated: AnalyzedBillResult) {
        _billAnalysisState.value = AsyncActionState.Success(updated)
    }

    fun clearBillAnalysis() {
        _billAnalysisState.value = AsyncActionState.Idle
    }

    fun translateWithAi(textInput: String?, bitmap: Bitmap?, targetLanguage: String) {
        viewModelScope.launch {
            _translationState.value = AsyncActionState.Loading
            aiRepo.translateTextOrImage(textInput, bitmap, targetLanguage)
                .onSuccess { _translationState.value = AsyncActionState.Success(it) }
                .onFailure { err ->
                    _translationState.value = AsyncActionState.Error(
                        err.localizedMessage ?: "Translation unavailable right now."
                    )
                }
        }
    }

    fun clearTranslation() {
        _translationState.value = AsyncActionState.Idle
    }

    fun checkSubmissionWarning(itemName: String, city: String, price: Double): String? {
        val live = (publicContributionsState.value as? UiState.Success)?.data ?: emptyList()
        return PriceIntelligenceEngine.checkSubmissionSafeguard(
            itemName = itemName,
            city = city,
            price = price,
            existingLive = live,
            catalog = CatalogSeedData.catalogItems
        )
    }
}
