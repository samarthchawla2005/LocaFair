package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DirectionsTransit
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.firebase.configureAppCheck
import com.example.data.model.ContributionType
import com.example.data.model.PriceContribution
import com.example.data.model.ThemeMode
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.AiAssistanceRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.CurrencyRepository
import com.example.data.repository.FirestoreRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.components.ContributePriceDialog
import com.example.ui.components.CurrencyConverterDialog
import com.example.ui.components.LocationPickerDialog
import com.example.ui.screens.AskBeforeYouPayScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.ExplorePricesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TransportationScreen
import com.example.ui.theme.LocaFairTheme
import com.example.ui.viewmodel.LocaFairViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_EXPLORE = "explore"
const val ROUTE_ASK_FAIR = "ask_fair"
const val ROUTE_TRANSIT = "transit"
const val ROUTE_COMMUNITY = "community"
const val ROUTE_PROFILE = "profile"

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainDestinations = listOf(
    NavDestination(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavDestination(ROUTE_EXPLORE, "Explore", Icons.Filled.Explore, Icons.Outlined.Explore),
    NavDestination(ROUTE_ASK_FAIR, "Fair Check", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavDestination(ROUTE_TRANSIT, "Transit", Icons.Filled.DirectionsTransit, Icons.Outlined.DirectionsTransit),
    NavDestination(ROUTE_COMMUNITY, "Community", Icons.Filled.Groups, Icons.Outlined.Groups),
    NavDestination(ROUTE_PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            LocaFairAppRoot()
        }
    }
}

@Composable
fun LocaFairAppRoot() {
    val context = LocalContext.current
    val authRepo = remember { AuthRepository(Firebase.auth) }
    val prefsStore = remember { UserPreferencesStore(context.applicationContext) }
    val themeMode by prefsStore.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val currentUser by authRepo.authStateFlow().collectAsStateWithLifecycle(initialValue = authRepo.currentUser())

    LocaFairTheme(themeMode = themeMode) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                authRepository = authRepo,
                onSignedIn = { /* AuthStateListener updates currentUser reactively */ }
            )
        } else {
            key(user.uid) {
                LocaFairMainShell(
                    currentUserId = user.uid,
                    authRepo = authRepo,
                    prefsStore = prefsStore
                )
            }
        }
    }
}

@Composable
private fun LocaFairMainShell(
    currentUserId: String,
    authRepo: AuthRepository,
    prefsStore: UserPreferencesStore
) {
    val context = LocalContext.current
    val viewModel: LocaFairViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LocaFairViewModel(
                    currentUserId = currentUserId,
                    firestoreRepo = FirestoreRepository(db),
                    authRepo = authRepo,
                    prefsStore = prefsStore,
                    currencyRepo = CurrencyRepository(prefsStore),
                    aiRepo = AiAssistanceRepository()
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val selectedLocation by viewModel.selectedLocation.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val offlineCities by viewModel.offlineCities.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val publicContributionsState by viewModel.publicContributionsState.collectAsStateWithLifecycle()
    val myContributionsState by viewModel.myContributionsState.collectAsStateWithLifecycle()
    val savedProductsState by viewModel.savedProductsState.collectAsStateWithLifecycle()
    val savedLocationsState by viewModel.savedLocationsState.collectAsStateWithLifecycle()
    val currencyState by viewModel.currencyState.collectAsStateWithLifecycle()
    val photoIdentifyState by viewModel.photoIdentifyState.collectAsStateWithLifecycle()
    val billAnalysisState by viewModel.billAnalysisState.collectAsStateWithLifecycle()
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()

    var showLocationDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showContributeDialog by remember { mutableStateOf(false) }
    var editingContribution by remember { mutableStateOf<PriceContribution?>(null) }
    var contributePrefillName by remember { mutableStateOf("") }
    var exploreInitialType by remember { mutableStateOf(ContributionType.PRODUCT) }
    var askFairPrefillItem by remember { mutableStateOf("") }
    var communityInitialTab by remember { mutableIntStateOf(0) }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (showLocationDialog) {
        LocationPickerDialog(
            currentLocation = selectedLocation,
            onSelectLocation = { viewModel.selectLocation(it) },
            onSaveLocation = { viewModel.saveCurrentLocation(it, markOffline = false) },
            onDismiss = { showLocationDialog = false }
        )
    }

    if (showCurrencyDialog) {
        CurrencyConverterDialog(
            currencyState = currencyState,
            defaultCurrency = selectedLocation.currencyCode,
            onRefreshRates = { viewModel.refreshCurrencyRates() },
            onDismiss = { showCurrencyDialog = false }
        )
    }

    if (showContributeDialog || editingContribution != null) {
        ContributePriceDialog(
            initialLocation = selectedLocation,
            existingToEdit = editingContribution,
            prefillName = contributePrefillName,
            onCheckWarning = { name, city, price -> viewModel.checkSubmissionWarning(name, city, price) },
            onSubmitNew = { type, itemName, category, brand, qty, unit, price, curr, shop, loc, notes, start, dest, vehicle, dist, base, extra ->
                viewModel.submitPriceContribution(
                    type = type,
                    itemName = itemName,
                    category = category,
                    brand = brand,
                    quantity = qty,
                    unit = unit,
                    price = price,
                    currency = curr,
                    shopName = shop,
                    location = loc,
                    notes = notes,
                    startPoint = start,
                    destination = dest,
                    vehicleType = vehicle,
                    distanceKm = dist,
                    baseFare = base,
                    additionalCharges = extra,
                    onSuccess = {
                        showContributeDialog = false
                        contributePrefillName = ""
                    }
                )
            },
            onSubmitEdit = { updated ->
                viewModel.updateMyContribution(updated) {
                    editingContribution = null
                }
            },
            onDismiss = {
                showContributeDialog = false
                editingContribution = null
                contributePrefillName = ""
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentRoute in listOf(ROUTE_HOME, ROUTE_EXPLORE, ROUTE_COMMUNITY)) {
                    FloatingActionButton(
                        onClick = {
                            contributePrefillName = ""
                            showContributeDialog = true
                        },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.testTag("fab_contribute")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Contribute a Price")
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        mainDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        mainDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            selectedLocation = selectedLocation,
                            searchQuery = searchQuery,
                            searchHistory = searchHistory,
                            themeMode = themeMode,
                            publicContributionsState = publicContributionsState,
                            photoIdentifyState = photoIdentifyState,
                            onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                            onExecuteSearch = { query ->
                                viewModel.commitSearchQuery(query)
                                exploreInitialType = ContributionType.PRODUCT
                                navigateTop(ROUTE_EXPLORE)
                            },
                            onOpenLocationPicker = { showLocationDialog = true },
                            onOpenCurrencyConverter = { showCurrencyDialog = true },
                            onCycleTheme = {
                                val next = when (themeMode) {
                                    ThemeMode.SYSTEM -> ThemeMode.DARK
                                    ThemeMode.DARK -> ThemeMode.LIGHT
                                    ThemeMode.LIGHT -> ThemeMode.SYSTEM
                                }
                                viewModel.setThemeMode(next)
                            },
                            onOpenContribute = {
                                contributePrefillName = ""
                                showContributeDialog = true
                            },
                            onNavigateExplore = { type ->
                                exploreInitialType = type
                                navigateTop(ROUTE_EXPLORE)
                            },
                            onNavigateAskFair = { navigateTop(ROUTE_ASK_FAIR) },
                            onNavigateTransit = { navigateTop(ROUTE_TRANSIT) },
                            onNavigateTravelTools = {
                                communityInitialTab = 1
                                navigateTop(ROUTE_COMMUNITY)
                            },
                            onIdentifyPhoto = { bmp -> viewModel.identifyPhotoItem(bmp) },
                            onClearPhotoIdentify = { viewModel.clearPhotoIdentifyState() },
                            onShowMessage = { msg ->
                                viewModel.emitMessage(msg)
                            }
                        )
                    }

                    composable(ROUTE_EXPLORE) {
                        ExplorePricesScreen(
                            selectedLocation = selectedLocation,
                            searchQuery = searchQuery,
                            initialType = exploreInitialType,
                            publicContributionsState = publicContributionsState,
                            onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                            onOpenContribute = { prefill ->
                                contributePrefillName = prefill
                                showContributeDialog = true
                            },
                            onSaveToWatchlist = { name, cat, city, country, minP, maxP, curr ->
                                viewModel.saveProductToWatchlist(name, cat, city, country, minP, maxP, curr)
                            },
                            onAskBeforeYouPay = { itemName ->
                                askFairPrefillItem = itemName
                                navigateTop(ROUTE_ASK_FAIR)
                            }
                        )
                    }

                    composable(ROUTE_ASK_FAIR) {
                        AskBeforeYouPayScreen(
                            selectedLocation = selectedLocation,
                            prefillItem = askFairPrefillItem,
                            publicContributionsState = publicContributionsState,
                            billAnalysisState = billAnalysisState,
                            currencyState = currencyState,
                            onAnalyzeBillImage = { bmp -> viewModel.analyzeBillImage(bmp) },
                            onUpdateAnalyzedBill = { updated -> viewModel.updateAnalyzedBill(updated) },
                            onOpenCurrencyDialog = { showCurrencyDialog = true },
                            onOpenContribute = { prefill ->
                                contributePrefillName = prefill
                                showContributeDialog = true
                            }
                        )
                    }

                    composable(ROUTE_TRANSIT) {
                        TransportationScreen(
                            selectedLocation = selectedLocation,
                            publicContributionsState = publicContributionsState,
                            onOpenContributeTransit = {
                                contributePrefillName = ""
                                showContributeDialog = true
                            }
                        )
                    }

                    composable(ROUTE_COMMUNITY) {
                        CommunityScreen(
                            selectedLocation = selectedLocation,
                            initialTab = communityInitialTab,
                            publicContributionsState = publicContributionsState,
                            translationState = translationState,
                            offlineCities = offlineCities,
                            onOpenContribute = {
                                contributePrefillName = ""
                                showContributeDialog = true
                            },
                            onVoteContribution = { contrib, confirm ->
                                viewModel.voteOnContribution(contrib, confirm)
                            },
                            onReportContribution = { id, reason, details, suggested, onDone ->
                                viewModel.reportContribution(id, reason, details, suggested, onDone)
                            },
                            onTranslateWithAi = { text, bmp, lang ->
                                viewModel.translateWithAi(text, bmp, lang)
                            },
                            onToggleOfflineCity = { city ->
                                viewModel.toggleOfflineCityPack(city)
                            }
                        )
                    }

                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
                            themeMode = themeMode,
                            userProfileState = userProfileState,
                            myContributionsState = myContributionsState,
                            savedProductsState = savedProductsState,
                            savedLocationsState = savedLocationsState,
                            onSetThemeMode = { viewModel.setThemeMode(it) },
                            onUpdateProfile = { updated, onDone -> viewModel.updateProfile(updated, onDone) },
                            onEditContribution = { contrib -> editingContribution = contrib },
                            onDeleteContribution = { id -> viewModel.deleteMyContribution(id) },
                            onToggleWatchProduct = { id, enabled -> viewModel.toggleWatchProduct(id, enabled) },
                            onDeleteSavedProduct = { id -> viewModel.deleteSavedProduct(id) },
                            onApplySavedLocation = { loc ->
                                viewModel.selectLocation(loc)
                                navigateTop(ROUTE_HOME)
                            },
                            onDeleteSavedLocation = { id -> viewModel.deleteSavedLocation(id) },
                            onSignOut = { viewModel.signOut(context) },
                            onDeleteAccount = { viewModel.deleteAccount(context) }
                        )
                    }
                }
            }
        }
    }
}
