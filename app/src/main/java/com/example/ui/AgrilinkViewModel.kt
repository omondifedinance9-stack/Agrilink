package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgrilinkRepository
import com.example.data.AgreementStatus
import com.example.data.BulkDemand
import com.example.data.CampaignStatus
import com.example.data.DemandStatus
import com.example.data.ExportCampaign
import com.example.data.Incoterm
import com.example.data.InputCartItem
import com.example.data.InputCategory
import com.example.data.InputOrder
import com.example.data.ListingStatus
import com.example.data.OrderStatus
import com.example.data.OrderType
import com.example.data.PartnershipAgreement
import com.example.data.PaymentPlan
import com.example.data.ProduceCategory
import com.example.data.ProduceGrade
import com.example.data.ProduceListing
import com.example.data.SupplyOffer
import com.example.data.SupplyOfferStatus
import com.example.data.TargetMarket
import com.example.data.TradeOrder
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.friendlyFirestoreMessage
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

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class AgrilinkViewModel(
    private val repository: AgrilinkRepository,
    val currentUserId: String,
    private val authDisplayName: String,
    private val authEmail: String?
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError, "Could not load $label.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("profile")

    val marketListings: StateFlow<UiState<List<ProduceListing>>> =
        repository.observeActiveListings().toUiState("produce listings")

    val myListings: StateFlow<UiState<List<ProduceListing>>> =
        repository.observeMyListings(currentUserId).toUiState("your harvests")

    val myOrders: StateFlow<UiState<List<TradeOrder>>> =
        repository.observeMyOrders(currentUserId).toUiState("orders")

    val myInputOrders: StateFlow<UiState<List<InputOrder>>> =
        repository.observeMyInputOrders(currentUserId).toUiState("input orders")

    val liveExportCampaigns: StateFlow<UiState<List<ExportCampaign>>> =
        repository.observeLiveExportCampaigns().toUiState("export campaigns")

    val myExportCampaigns: StateFlow<UiState<List<ExportCampaign>>> =
        repository.observeMyExportCampaigns(currentUserId).toUiState("your export campaigns")

    val myAgreements: StateFlow<UiState<List<PartnershipAgreement>>> =
        repository.observeMyAgreements(currentUserId).toUiState("partnership agreements")

    val openBulkDemands: StateFlow<UiState<List<BulkDemand>>> =
        repository.observeOpenBulkDemands().toUiState("bulk demands")

    val myBulkDemands: StateFlow<UiState<List<BulkDemand>>> =
        repository.observeMyBulkDemands(currentUserId).toUiState("your bulk demands")

    val mySupplyOffers: StateFlow<UiState<List<SupplyOffer>>> =
        repository.observeMySupplyOffers(currentUserId).toUiState("supply offers")

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(authDisplayName, authEmail)
        }
    }

    fun resolvedUserName(): String {
        val profile = (userProfile.value as? UiState.Success)?.data
        val fromProfile = profile?.farmOrCompany?.takeIf { it.isNotBlank() }
            ?: profile?.displayName?.takeIf { it.isNotBlank() }
        return fromProfile ?: authDisplayName.ifBlank { "Agrilink Member" }
    }

    fun resolvedRegion(): String {
        val profile = (userProfile.value as? UiState.Success)?.data
        return profile?.region?.takeIf { it.isNotBlank() } ?: ""
    }

    fun resolvedRole(): UserRole {
        val profile = (userProfile.value as? UiState.Success)?.data
        return UserRole.fromRaw(profile?.role)
    }

    private fun runMutation(
        successMessage: String,
        fallbackError: String,
        block: suspend () -> Result<Unit>,
        onSuccess: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = block()
                result.onSuccess {
                    _events.tryEmit(successMessage)
                    onSuccess?.invoke()
                }.onFailure { error ->
                    _events.tryEmit(friendlyFirestoreMessage(error, fallbackError))
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateProfile(
        displayName: String,
        role: UserRole,
        farmOrCompany: String,
        region: String,
        phone: String,
        onDone: () -> Unit = {}
    ) {
        runMutation(
            successMessage = "Profile updated",
            fallbackError = "Failed to update profile",
            block = { repository.updateUserProfile(displayName, role, farmOrCompany, region, phone) },
            onSuccess = onDone
        )
    }

    fun switchRole(role: UserRole) {
        val profile = (userProfile.value as? UiState.Success)?.data
        val name = profile?.displayName?.ifBlank { authDisplayName } ?: authDisplayName
        runMutation(
            successMessage = "Switched to ${role.label} mode",
            fallbackError = "Could not switch role",
            block = {
                repository.updateUserProfile(
                    displayName = name,
                    role = role,
                    farmOrCompany = profile?.farmOrCompany,
                    region = profile?.region,
                    phone = profile?.phone
                )
            }
        )
    }

    fun createProduceListing(
        title: String,
        category: ProduceCategory,
        description: String,
        region: String,
        pricePerUnit: Double,
        unit: String,
        availableQuantity: Double,
        grade: ProduceGrade,
        exportReady: Boolean,
        harvestWindow: String,
        photoBase64List: List<String> = emptyList(),
        onDone: () -> Unit
    ) {
        runMutation(
            successMessage = "Harvest listed on marketplace",
            fallbackError = "Could not publish listing",
            block = {
                repository.createProduceListing(
                    farmerName = resolvedUserName(),
                    title = title,
                    category = category,
                    description = description,
                    region = region,
                    pricePerUnit = pricePerUnit,
                    unit = unit,
                    availableQuantity = availableQuantity,
                    grade = grade,
                    exportReady = exportReady,
                    harvestWindow = harvestWindow,
                    photoBase64List = photoBase64List
                )
            },
            onSuccess = onDone
        )
    }

    fun updateProduceListing(
        listingId: String,
        title: String,
        category: ProduceCategory,
        description: String,
        region: String,
        pricePerUnit: Double,
        unit: String,
        availableQuantity: Double,
        grade: ProduceGrade,
        exportReady: Boolean,
        harvestWindow: String,
        photoBase64List: List<String>,
        onDone: () -> Unit
    ) {
        runMutation(
            successMessage = "Harvest listing updated",
            fallbackError = "Could not update listing",
            block = {
                repository.updateProduceListing(
                    listingId = listingId,
                    farmerName = resolvedUserName(),
                    title = title,
                    category = category,
                    description = description,
                    region = region,
                    pricePerUnit = pricePerUnit,
                    unit = unit,
                    availableQuantity = availableQuantity,
                    grade = grade,
                    exportReady = exportReady,
                    harvestWindow = harvestWindow,
                    photoBase64List = photoBase64List
                )
            },
            onSuccess = onDone
        )
    }

    fun toggleExportReady(listing: ProduceListing) {
        runMutation(
            successMessage = if (!listing.exportReady) "Marked export ready" else "Set to local market only",
            fallbackError = "Could not update listing",
            block = { repository.toggleListingExportReady(listing.id, !listing.exportReady) }
        )
    }

    fun updateListingStatus(listingId: String, status: ListingStatus) {
        runMutation(
            successMessage = "Listing marked ${status.label}",
            fallbackError = "Could not update listing status",
            block = { repository.updateListingStatus(listingId, status) }
        )
    }

    fun deleteListing(listingId: String) {
        runMutation(
            successMessage = "Listing removed",
            fallbackError = "Could not delete listing",
            block = { repository.deleteProduceListing(listingId) }
        )
    }

    fun placeDirectOrder(
        listing: ProduceListing,
        quantity: Double,
        destination: String,
        notes: String,
        onDone: () -> Unit
    ) {
        runMutation(
            successMessage = "Order sent to ${listing.farmerName}",
            fallbackError = "Could not place order",
            block = {
                repository.placeTradeOrder(
                    sellerId = listing.ownerId,
                    sellerName = listing.farmerName,
                    listingId = listing.id,
                    listingTitle = listing.title,
                    orderType = OrderType.DIRECT_LOCAL,
                    buyerName = resolvedUserName(),
                    quantity = quantity,
                    unit = listing.unit,
                    unitPrice = listing.pricePerUnit,
                    destination = destination,
                    notes = notes
                )
            },
            onSuccess = onDone
        )
    }

    fun placeExportInquiry(
        campaign: ExportCampaign,
        volumeMt: Double,
        destinationPort: String,
        notes: String,
        onDone: () -> Unit
    ) {
        runMutation(
            successMessage = "Export inquiry sent to ${campaign.exporterName}",
            fallbackError = "Could not send export inquiry",
            block = {
                repository.placeTradeOrder(
                    sellerId = campaign.ownerId,
                    sellerName = campaign.exporterName,
                    listingId = campaign.id,
                    listingTitle = campaign.title,
                    orderType = OrderType.EXPORT,
                    buyerName = resolvedUserName(),
                    quantity = volumeMt,
                    unit = "MT",
                    unitPrice = campaign.fobPricePerMt,
                    destination = destinationPort,
                    notes = notes
                )
            },
            onSuccess = onDone
        )
    }

    fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
        runMutation(
            successMessage = "Order updated to ${newStatus.label}",
            fallbackError = "Could not update order",
            block = { repository.updateTradeOrderStatus(orderId, newStatus) }
        )
    }

    fun placeInputOrder(
        sku: String,
        name: String,
        category: InputCategory,
        quantity: Int,
        unit: String,
        unitPrice: Double,
        paymentPlan: PaymentPlan,
        deliveryRegion: String,
        notes: String,
        onDone: () -> Unit
    ) {
        runMutation(
            successMessage = "Farm input order submitted",
            fallbackError = "Could not submit input order",
            block = {
                repository.placeInputOrder(
                    farmerName = resolvedUserName(),
                    inputSku = sku,
                    inputName = name,
                    category = category,
                    quantity = quantity,
                    unit = unit,
                    unitPrice = unitPrice,
                    paymentPlan = paymentPlan,
                    deliveryRegion = deliveryRegion,
                    notes = notes
                )
            },
            onSuccess = onDone
        )
    }

    fun placeInputOrdersBatch(
        items: List<InputCartItem>,
        paymentPlan: PaymentPlan,
        deliveryRegion: String,
        notes: String,
        onComplete: (remainingFailed: List<InputCartItem>) -> Unit
    ) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            val failed = mutableListOf<InputCartItem>()
            var lastError: Throwable? = null
            var submittedCount = 0
            try {
                val farmerName = resolvedUserName()
                for (cartItem in items) {
                    val result = repository.placeInputOrder(
                        farmerName = farmerName,
                        inputSku = cartItem.item.sku,
                        inputName = cartItem.item.name,
                        category = cartItem.item.category,
                        quantity = cartItem.quantity,
                        unit = cartItem.item.unit,
                        unitPrice = cartItem.item.unitPriceKes,
                        paymentPlan = paymentPlan,
                        deliveryRegion = deliveryRegion,
                        notes = notes
                    )
                    result.onSuccess {
                        submittedCount++
                    }.onFailure { error ->
                        failed.add(cartItem)
                        lastError = error
                    }
                }
                when {
                    failed.isEmpty() -> {
                        val label = if (submittedCount == 1) "order" else "orders"
                        _events.tryEmit("Submitted $submittedCount input $label for $deliveryRegion")
                    }
                    submittedCount > 0 -> {
                        _events.tryEmit("Submitted $submittedCount orders; ${failed.size} could not be sent.")
                    }
                    else -> {
                        _events.tryEmit(
                            friendlyFirestoreMessage(
                                lastError ?: IllegalStateException("Unknown error"),
                                "Could not submit input basket"
                            )
                        )
                    }
                }
                onComplete(failed)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun cancelInputOrder(orderId: String) {
        runMutation(
            successMessage = "Input request cancelled",
            fallbackError = "Could not cancel input request",
            block = { repository.cancelInputOrder(orderId) }
        )
    }

    fun createExportCampaign(
        title: String,
        cropName: String,
        originRegion: String,
        targetMarket: TargetMarket,
        volumeMt: Double,
        fobPricePerMt: Double,
        incoterm: Incoterm,
        pitch: String,
        certifications: List<String>,
        publishLive: Boolean,
        onDone: () -> Unit
    ) {
        runMutation(
            successMessage = if (publishLive) "Export campaign published globally" else "Draft campaign saved",
            fallbackError = "Could not save export campaign",
            block = {
                repository.createExportCampaign(
                    exporterName = resolvedUserName(),
                    title = title,
                    cropName = cropName,
                    originRegion = originRegion,
                    targetMarket = targetMarket,
                    volumeMt = volumeMt,
                    fobPricePerMt = fobPricePerMt,
                    incoterm = incoterm,
                    pitch = pitch,
                    certifications = certifications,
                    publishLive = publishLive
                )
            },
            onSuccess = onDone
        )
    }

    fun updateExportCampaignStatus(campaignId: String, status: CampaignStatus) {
        runMutation(
            successMessage = "Campaign marked ${status.label}",
            fallbackError = "Could not update campaign",
            block = { repository.updateExportCampaignStatus(campaignId, status) }
        )
    }

    fun signPartnershipAndOrderInputs(
        items: List<InputCartItem>,
        county: String,
        targetCrop: String,
        acreage: Double,
        expectedHarvestQty: Double,
        harvestUnit: String,
        expectedHarvestWindow: String,
        farmerProfitSharePct: Int,
        signedByName: String,
        signatureStrokes: String?,
        notes: String,
        onComplete: (success: Boolean) -> Unit
    ) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val inputValueKes = items.sumOf { it.item.unitPriceKes * it.quantity }
                val inputSummary = items
                    .joinToString(", ") { "${it.quantity}× ${it.item.name}" }
                    .take(300)
                val farmerName = resolvedUserName()

                val agreementResult = repository.createPartnershipAgreement(
                    farmerName = farmerName,
                    county = county,
                    targetCrop = targetCrop,
                    acreage = acreage,
                    inputSummary = inputSummary,
                    inputValueKes = inputValueKes,
                    expectedHarvestQty = expectedHarvestQty,
                    harvestUnit = harvestUnit,
                    expectedHarvestWindow = expectedHarvestWindow,
                    farmerProfitSharePct = farmerProfitSharePct,
                    signedByName = signedByName,
                    signatureStrokes = signatureStrokes,
                    termsAccepted = true
                )

                val agreementId = agreementResult.getOrNull()
                if (agreementId == null) {
                    val err = agreementResult.exceptionOrNull() ?: IllegalStateException("Unknown error")
                    _events.tryEmit(friendlyFirestoreMessage(err, "Could not save partnership agreement"))
                    onComplete(false)
                    return@launch
                }

                val refTag = "Agreement #${agreementId.take(6).uppercase()} ($farmerProfitSharePct/${100 - farmerProfitSharePct} profit share)"
                val mergedNotes = listOf(refTag, notes.trim()).filter { it.isNotBlank() }.joinToString(" • ").take(400)
                var placedCount = 0
                for (cartItem in items) {
                    val res = repository.placeInputOrder(
                        farmerName = farmerName,
                        inputSku = cartItem.item.sku,
                        inputName = cartItem.item.name,
                        category = cartItem.item.category,
                        quantity = cartItem.quantity,
                        unit = cartItem.item.unit,
                        unitPrice = cartItem.item.unitPriceKes,
                        paymentPlan = PaymentPlan.HARVEST_CREDIT,
                        deliveryRegion = county,
                        notes = mergedNotes
                    )
                    if (res.isSuccess) placedCount++
                }
                if (placedCount == items.size) {
                    _events.tryEmit("Agreement signed & $placedCount input order${if (placedCount == 1) "" else "s"} submitted")
                } else {
                    _events.tryEmit("Agreement signed; $placedCount of ${items.size} input orders submitted.")
                }
                onComplete(true)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun recordHarvestDelivery(agreementId: String, deliveredQty: Double, onDone: () -> Unit = {}) {
        runMutation(
            successMessage = "Harvest delivery recorded",
            fallbackError = "Could not record harvest delivery",
            block = { repository.recordHarvestDelivery(agreementId, deliveredQty) },
            onSuccess = onDone
        )
    }

    fun settlePartnershipAgreement(agreement: PartnershipAgreement, grossSaleKes: Double, onDone: () -> Unit = {}) {
        runMutation(
            successMessage = "Profit-share settlement recorded",
            fallbackError = "Could not record settlement",
            block = { repository.settlePartnershipAgreement(agreement, grossSaleKes) },
            onSuccess = onDone
        )
    }

    fun cancelPartnershipAgreement(agreementId: String) {
        runMutation(
            successMessage = "Partnership agreement cancelled",
            fallbackError = "Could not cancel agreement",
            block = { repository.cancelPartnershipAgreement(agreementId) }
        )
    }

    // --- INVESTOR BULK DEMANDS & FARMER SUPPLY OFFERS ---

    fun createBulkDemand(
        title: String,
        cropName: String,
        category: ProduceCategory,
        targetCounty: String,
        requiredQuantity: Double,
        unit: String,
        offeredPricePerUnitKes: Double,
        minLotSize: Double?,
        deliveryDeadline: String,
        qualityNotes: String,
        onDone: () -> Unit
    ) {
        runMutation(
            successMessage = "Bulk demand published for farmers",
            fallbackError = "Could not publish bulk demand",
            block = {
                repository.createBulkDemand(
                    investorName = resolvedUserName(),
                    title = title,
                    cropName = cropName,
                    category = category,
                    targetCounty = targetCounty,
                    requiredQuantity = requiredQuantity,
                    unit = unit,
                    offeredPricePerUnitKes = offeredPricePerUnitKes,
                    minLotSize = minLotSize,
                    deliveryDeadline = deliveryDeadline,
                    qualityNotes = qualityNotes
                )
            },
            onSuccess = onDone
        )
    }

    fun updateBulkDemandStatus(demandId: String, status: DemandStatus) {
        runMutation(
            successMessage = "Demand marked ${status.label}",
            fallbackError = "Could not update bulk demand",
            block = { repository.updateBulkDemandStatus(demandId, status) }
        )
    }

    fun deleteBulkDemand(demandId: String) {
        runMutation(
            successMessage = "Bulk demand removed",
            fallbackError = "Could not remove bulk demand",
            block = { repository.deleteBulkDemand(demandId) }
        )
    }

    fun submitSupplyOffer(
        demand: BulkDemand,
        offeredQuantity: Double,
        offeredPricePerUnitKes: Double,
        county: String,
        notes: String,
        onDone: () -> Unit
    ) {
        runMutation(
            successMessage = "Supply offer sent to ${demand.investorName}",
            fallbackError = "Could not send supply offer",
            block = {
                repository.submitSupplyOffer(
                    demand = demand,
                    farmerName = resolvedUserName(),
                    offeredQuantity = offeredQuantity,
                    offeredPricePerUnitKes = offeredPricePerUnitKes,
                    county = county,
                    notes = notes
                )
            },
            onSuccess = onDone
        )
    }

    fun updateSupplyOfferStatus(offerId: String, newStatus: SupplyOfferStatus) {
        runMutation(
            successMessage = "Offer marked ${newStatus.label}",
            fallbackError = "Could not update supply offer",
            block = { repository.updateSupplyOfferStatus(offerId, newStatus) }
        )
    }

    private companion object {
        const val TAG = "AgrilinkVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
