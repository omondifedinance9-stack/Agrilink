package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.AgrilinkRepository
import com.example.data.ProduceListing
import com.example.ui.AgrilinkViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.InputsScreen
import com.example.ui.screens.ListProduceScreen
import com.example.ui.screens.MarketScreen
import com.example.ui.theme.AgrilinkTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AgrilinkTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    MARKET("Market", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    INPUTS("Inputs", Icons.Filled.Agriculture, Icons.Outlined.Agriculture),
    EXPORT("Export", Icons.Filled.Public, Icons.Outlined.Public),
    HUB("Hub", Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AgrilinkTheme {
                AgrilinkRoot()
            }
        }
    }
}

@Composable
private fun AgrilinkRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AgrilinkAuthenticatedApp(
                currentUserId = uid,
                displayName = user.displayName ?: "Agrilink Member",
                email = user.email
            )
        }
    }
}

@Composable
private fun AgrilinkAuthenticatedApp(
    currentUserId: String,
    displayName: String,
    email: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AgrilinkViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AgrilinkViewModel(
                    repository = AgrilinkRepository(db),
                    currentUserId = currentUserId,
                    authDisplayName = displayName,
                    authEmail = email
                )
            }
        }
    )

    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val marketState by viewModel.marketListings.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListings.collectAsStateWithLifecycle()
    val myOrdersState by viewModel.myOrders.collectAsStateWithLifecycle()
    val myInputsState by viewModel.myInputOrders.collectAsStateWithLifecycle()
    val liveCampaignsState by viewModel.liveExportCampaigns.collectAsStateWithLifecycle()
    val myCampaignsState by viewModel.myExportCampaigns.collectAsStateWithLifecycle()
    val myAgreementsState by viewModel.myAgreements.collectAsStateWithLifecycle()
    val openDemandsState by viewModel.openBulkDemands.collectAsStateWithLifecycle()
    val myDemandsState by viewModel.myBulkDemands.collectAsStateWithLifecycle()
    val mySupplyOffersState by viewModel.mySupplyOffers.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var activeTab by remember { mutableStateOf(AgrilinkTab.MARKET) }
    var showListProduceScreen by remember { mutableStateOf(false) }
    var editingListing by remember { mutableStateOf<ProduceListing?>(null) }
    val defaultRegion = viewModel.resolvedRegion()

    if (showListProduceScreen) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                ListProduceScreen(
                    existingListing = editingListing,
                    defaultRegion = defaultRegion,
                    isBusy = isBusy,
                    onBack = {
                        showListProduceScreen = false
                        editingListing = null
                    },
                    onSave = { existingId, title, category, description, region, price, unit, qty, grade, exportReady, window, photoBase64List ->
                        if (existingId == null) {
                            viewModel.createProduceListing(
                                title = title,
                                category = category,
                                description = description,
                                region = region,
                                pricePerUnit = price,
                                unit = unit,
                                availableQuantity = qty,
                                grade = grade,
                                exportReady = exportReady,
                                harvestWindow = window,
                                photoBase64List = photoBase64List,
                                onDone = {
                                    showListProduceScreen = false
                                    editingListing = null
                                }
                            )
                        } else {
                            viewModel.updateProduceListing(
                                listingId = existingId,
                                title = title,
                                category = category,
                                description = description,
                                region = region,
                                pricePerUnit = price,
                                unit = unit,
                                availableQuantity = qty,
                                grade = grade,
                                exportReady = exportReady,
                                harvestWindow = window,
                                photoBase64List = photoBase64List,
                                onDone = {
                                    showListProduceScreen = false
                                    editingListing = null
                                }
                            )
                        }
                    }
                )
            }
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        val screenContent: @Composable () -> Unit = {
            when (activeTab) {
                AgrilinkTab.MARKET -> MarketScreen(
                    listingsState = marketState,
                    openDemandsState = openDemandsState,
                    myDemandsState = myDemandsState,
                    mySupplyOffersState = mySupplyOffersState,
                    currentUserId = currentUserId,
                    defaultRegion = defaultRegion,
                    isBusy = isBusy,
                    onOpenCreateListing = {
                        editingListing = null
                        showListProduceScreen = true
                    },
                    onOpenEditListing = { listing ->
                        editingListing = listing
                        showListProduceScreen = true
                    },
                    onPlaceOrder = viewModel::placeDirectOrder,
                    onToggleExportReady = viewModel::toggleExportReady,
                    onDeleteListing = viewModel::deleteListing,
                    onCreateBulkDemand = viewModel::createBulkDemand,
                    onUpdateDemandStatus = viewModel::updateBulkDemandStatus,
                    onDeleteDemand = viewModel::deleteBulkDemand,
                    onSubmitSupplyOffer = viewModel::submitSupplyOffer,
                    onUpdateSupplyOfferStatus = viewModel::updateSupplyOfferStatus
                )
                AgrilinkTab.INPUTS -> InputsScreen(
                    myInputOrdersState = myInputsState,
                    myAgreementsState = myAgreementsState,
                    defaultFarmerName = viewModel.resolvedUserName(),
                    defaultRegion = defaultRegion,
                    isBusy = isBusy,
                    onPlaceInputOrder = viewModel::placeInputOrder,
                    onPlaceInputOrdersBatch = viewModel::placeInputOrdersBatch,
                    onSignPartnershipAndOrderInputs = viewModel::signPartnershipAndOrderInputs,
                    onRecordHarvestDelivery = viewModel::recordHarvestDelivery,
                    onSettleAgreement = viewModel::settlePartnershipAgreement,
                    onCancelAgreement = viewModel::cancelPartnershipAgreement,
                    onCancelInputOrder = viewModel::cancelInputOrder
                )
                AgrilinkTab.EXPORT -> ExportScreen(
                    liveCampaignsState = liveCampaignsState,
                    myCampaignsState = myCampaignsState,
                    currentUserId = currentUserId,
                    defaultRegion = defaultRegion,
                    isBusy = isBusy,
                    onCreateCampaign = viewModel::createExportCampaign,
                    onSendInquiry = viewModel::placeExportInquiry,
                    onUpdateCampaignStatus = viewModel::updateExportCampaignStatus
                )
                AgrilinkTab.HUB -> HubScreen(
                    userProfileState = userProfileState,
                    myListingsState = myListingsState,
                    myOrdersState = myOrdersState,
                    myInputOrdersState = myInputsState,
                    myCampaignsState = myCampaignsState,
                    myAgreementsState = myAgreementsState,
                    currentUserId = currentUserId,
                    fallbackDisplayName = displayName,
                    fallbackEmail = email,
                    isBusy = isBusy,
                    onSwitchRole = viewModel::switchRole,
                    onUpdateProfile = viewModel::updateProfile,
                    onUpdateOrderStatus = viewModel::updateOrderStatus,
                    onCancelInputOrder = viewModel::cancelInputOrder,
                    onRecordHarvestDelivery = viewModel::recordHarvestDelivery,
                    onSettleAgreement = viewModel::settlePartnershipAgreement,
                    onCancelAgreement = viewModel::cancelPartnershipAgreement,
                    onToggleExportReady = viewModel::toggleExportReady,
                    onEditListing = { listing ->
                        editingListing = listing
                        showListProduceScreen = true
                    },
                    onOpenCreateListing = {
                        editingListing = null
                        showListProduceScreen = true
                    },
                    onDeleteListing = viewModel::deleteListing,
                    onSignOut = {
                        signOut(credentialManager = credentialManager, scope = scope)
                    }
                )
            }
        }

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail {
                    AgrilinkTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { activeTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                        )
                    }
                }
                Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                    Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                        screenContent()
                    }
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar {
                        AgrilinkTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                    screenContent()
                }
            }
        }
    }
}
