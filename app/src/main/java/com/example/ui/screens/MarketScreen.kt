package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BulkDemand
import com.example.data.DemandStatus
import com.example.data.ProduceCategory
import com.example.data.ProduceGrade
import com.example.data.ProduceListing
import com.example.data.SupplyOffer
import com.example.data.SupplyOfferStatus
import com.example.ui.UiState
import com.example.ui.components.EditorialHeroBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProducePhotoImage
import com.example.ui.components.StatusPill
import com.example.ui.components.formatKes
import com.example.ui.components.formatNumber

private enum class MarketBoard(val label: String) {
    PRODUCE_LOTS("Produce Lots"),
    BUYER_DEMAND("Buyer Demand")
}

private enum class MarketFilter(val label: String) {
    ALL("All"),
    EXPORT_READY("Export Ready"),
    FRUITS("Fruits"),
    VEGETABLES("Vegetables"),
    COFFEE_TEA("Coffee & Tea"),
    GRAINS("Grains"),
    LEGUMES("Legumes")
}

private enum class DemandFilter(val label: String) {
    ALL("All"),
    MY_POSTS("My Posts"),
    GRAINS("Grains"),
    FRUITS("Fruits"),
    VEGETABLES("Vegetables"),
    COFFEE_TEA("Coffee & Tea"),
    LEGUMES("Legumes")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketScreen(
    listingsState: UiState<List<ProduceListing>>,
    openDemandsState: UiState<List<BulkDemand>>,
    myDemandsState: UiState<List<BulkDemand>>,
    mySupplyOffersState: UiState<List<SupplyOffer>>,
    currentUserId: String,
    defaultRegion: String,
    isBusy: Boolean,
    onOpenCreateListing: () -> Unit,
    onOpenEditListing: (ProduceListing) -> Unit,
    onPlaceOrder: (
        listing: ProduceListing,
        quantity: Double,
        destination: String,
        notes: String,
        onDone: () -> Unit
    ) -> Unit,
    onToggleExportReady: (ProduceListing) -> Unit,
    onDeleteListing: (String) -> Unit,
    onCreateBulkDemand: (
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
    ) -> Unit,
    onUpdateDemandStatus: (String, DemandStatus) -> Unit,
    onDeleteDemand: (String) -> Unit,
    onSubmitSupplyOffer: (
        demand: BulkDemand,
        offeredQuantity: Double,
        offeredPricePerUnitKes: Double,
        county: String,
        notes: String,
        onDone: () -> Unit
    ) -> Unit,
    onUpdateSupplyOfferStatus: (String, SupplyOfferStatus) -> Unit
) {
    var activeBoard by remember { mutableStateOf(MarketBoard.PRODUCE_LOTS) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(MarketFilter.ALL) }
    var activeDemandFilter by remember { mutableStateOf(DemandFilter.ALL) }
    var selectedListing by remember { mutableStateOf<ProduceListing?>(null) }
    var selectedDemandId by remember { mutableStateOf<String?>(null) }
    var showPublishDemandSheet by remember { mutableStateOf(false) }
    var offeringDemand by remember { mutableStateOf<BulkDemand?>(null) }

    val allDemandsMerged = remember(openDemandsState, myDemandsState) {
        val openList = (openDemandsState as? UiState.Success)?.data.orEmpty()
        val myList = (myDemandsState as? UiState.Success)?.data.orEmpty()
        (myList + openList).distinctBy { it.id }
    }
    val allOffers = (mySupplyOffersState as? UiState.Success)?.data.orEmpty()
    val selectedDemand = remember(selectedDemandId, allDemandsMerged) {
        selectedDemandId?.let { id -> allDemandsMerged.firstOrNull { it.id == id } }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (activeBoard == MarketBoard.PRODUCE_LOTS) {
                ExtendedFloatingActionButton(
                    onClick = onOpenCreateListing,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("List Produce") },
                    modifier = Modifier.testTag("list_produce_fab")
                )
            } else {
                ExtendedFloatingActionButton(
                    onClick = { showPublishDemandSheet = true },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    icon = { Icon(Icons.Filled.BusinessCenter, contentDescription = null) },
                    text = { Text("Post Demand") },
                    modifier = Modifier.testTag("post_bulk_demand_fab")
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                if (activeBoard == MarketBoard.PRODUCE_LOTS) {
                    EditorialHeroBanner(
                        imageRes = R.drawable.img_hero_harvest,
                        eyebrow = "Kenya Direct Shamba Trade",
                        title = "Fresh From Kenyan Farms",
                        subtitle = "Buy straight from wakulima across Kiambu, Murang'a, Nakuru, Meru & beyond—zero brokers.",
                        badgeText = "LIVE • KSh"
                    )
                } else {
                    EditorialHeroBanner(
                        imageRes = R.drawable.img_produce_market,
                        eyebrow = "Bulk Offtake & Sourcing",
                        title = "Investor Demand Board",
                        subtitle = "Post bulk crop orders in KSh or browse open demand from Kenyan processors, exporters & buyers.",
                        badgeText = "BULK • KSh"
                    )
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MarketBoard.entries.forEachIndexed { index, board ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = MarketBoard.entries.size
                            ),
                            onClick = { activeBoard = board },
                            selected = activeBoard == board,
                            icon = {
                                Icon(
                                    imageVector = if (board == MarketBoard.PRODUCE_LOTS) {
                                        Icons.Filled.Storefront
                                    } else {
                                        Icons.Filled.Inventory2
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("market_board_${board.name.lowercase()}")
                        ) {
                            Text(board.label)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (activeBoard == MarketBoard.PRODUCE_LOTS) {
                                "Search avocados, maize, tea, or county"
                            } else {
                                "Search buyer demand, crop, or county"
                            }
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("market_search_input")
                )
            }

            if (activeBoard == MarketBoard.PRODUCE_LOTS) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MarketFilter.entries) { filter ->
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = { Text(filter.label) },
                                leadingIcon = if (filter == MarketFilter.EXPORT_READY) {
                                    {
                                        Icon(
                                            Icons.Filled.Public,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier.testTag("market_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                when (listingsState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Storefront,
                                title = "Marketplace unavailable",
                                message = listingsState.message
                            )
                        }
                    }

                    is UiState.Success -> {
                        val q = searchQuery.trim().lowercase()
                        val filtered = listingsState.data.filter { item ->
                            val matchesFilter = when (activeFilter) {
                                MarketFilter.ALL -> true
                                MarketFilter.EXPORT_READY -> item.exportReady
                                MarketFilter.FRUITS -> item.category == ProduceCategory.FRUITS.name
                                MarketFilter.VEGETABLES -> item.category == ProduceCategory.VEGETABLES.name
                                MarketFilter.COFFEE_TEA -> item.category == ProduceCategory.COFFEE_TEA.name
                                MarketFilter.GRAINS -> item.category == ProduceCategory.GRAINS.name
                                MarketFilter.LEGUMES -> item.category == ProduceCategory.LEGUMES.name
                            }
                            val matchesSearch = q.isEmpty() ||
                                item.title.lowercase().contains(q) ||
                                item.region.lowercase().contains(q) ||
                                item.farmerName.lowercase().contains(q)
                            matchesFilter && matchesSearch
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Available Harvest Lots",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${filtered.size} lots",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Storefront,
                                    title = if (listingsState.data.isEmpty()) {
                                        "No harvests listed yet"
                                    } else {
                                        "No matching produce found"
                                    },
                                    message = if (listingsState.data.isEmpty()) {
                                        "Be the first mkulima to snap bulk photos and connect directly with Kenyan buyers."
                                    } else {
                                        "Try clearing your search or choosing another crop category."
                                    },
                                    actionLabel = "List Your Harvest",
                                    onAction = onOpenCreateListing
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { listing ->
                                ProduceListingCard(
                                    listing = listing,
                                    isOwner = listing.ownerId == currentUserId,
                                    onClick = { selectedListing = listing }
                                )
                            }
                        }
                    }
                }
            } else {
                // --- BUYER / INVESTOR BULK DEMAND BOARD ---
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DemandFilter.entries) { filter ->
                            FilterChip(
                                selected = activeDemandFilter == filter,
                                onClick = { activeDemandFilter = filter },
                                label = { Text(filter.label) },
                                modifier = Modifier.testTag("demand_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                when (openDemandsState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Inventory2,
                                title = "Demand board unavailable",
                                message = openDemandsState.message
                            )
                        }
                    }

                    is UiState.Success -> {
                        val q = searchQuery.trim().lowercase()
                        val filteredDemands = allDemandsMerged.filter { demand ->
                            val matchesFilter = when (activeDemandFilter) {
                                DemandFilter.ALL -> demand.status == DemandStatus.OPEN.name || demand.ownerId == currentUserId
                                DemandFilter.MY_POSTS -> demand.ownerId == currentUserId
                                DemandFilter.GRAINS -> demand.category == ProduceCategory.GRAINS.name && demand.status == DemandStatus.OPEN.name
                                DemandFilter.FRUITS -> demand.category == ProduceCategory.FRUITS.name && demand.status == DemandStatus.OPEN.name
                                DemandFilter.VEGETABLES -> demand.category == ProduceCategory.VEGETABLES.name && demand.status == DemandStatus.OPEN.name
                                DemandFilter.COFFEE_TEA -> demand.category == ProduceCategory.COFFEE_TEA.name && demand.status == DemandStatus.OPEN.name
                                DemandFilter.LEGUMES -> demand.category == ProduceCategory.LEGUMES.name && demand.status == DemandStatus.OPEN.name
                            }
                            val matchesSearch = q.isEmpty() ||
                                demand.title.lowercase().contains(q) ||
                                demand.cropName.lowercase().contains(q) ||
                                demand.targetCounty.lowercase().contains(q) ||
                                demand.investorName.lowercase().contains(q)
                            matchesFilter && matchesSearch
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (activeDemandFilter == DemandFilter.MY_POSTS) "My Bulk Demands" else "Open Bulk Demand",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${filteredDemands.size} posts",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (filteredDemands.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Inventory2,
                                    title = if (activeDemandFilter == DemandFilter.MY_POSTS) {
                                        "No demand posts yet"
                                    } else {
                                        "No open bulk demands"
                                    },
                                    message = "Investors, processors, and wholesale buyers can publish what crops they want in bulk so Kenyan farmers can respond.",
                                    actionLabel = "Post Bulk Demand",
                                    onAction = { showPublishDemandSheet = true }
                                )
                            }
                        } else {
                            items(filteredDemands, key = { it.id }) { demand ->
                                val incomingCount = allOffers.count {
                                    it.demandId == demand.id && it.investorId == currentUserId
                                }
                                BulkDemandCard(
                                    demand = demand,
                                    isOwner = demand.ownerId == currentUserId,
                                    incomingOfferCount = incomingCount,
                                    onClick = { selectedDemandId = demand.id }
                                )
                            }
                        }

                        if (allOffers.isNotEmpty()) {
                            item {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "My Supply Offers (${allOffers.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            items(allOffers, key = { "offer_${it.id}" }) { offer ->
                                SupplyOfferCard(
                                    offer = offer,
                                    isInvestor = offer.investorId == currentUserId,
                                    isBusy = isBusy,
                                    onAccept = { onUpdateSupplyOfferStatus(offer.id, SupplyOfferStatus.ACCEPTED) },
                                    onDecline = { onUpdateSupplyOfferStatus(offer.id, SupplyOfferStatus.DECLINED) },
                                    onWithdraw = { onUpdateSupplyOfferStatus(offer.id, SupplyOfferStatus.WITHDRAWN) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedListing?.let { listing ->
        ProduceDetailSheet(
            listing = listing,
            isOwner = listing.ownerId == currentUserId,
            defaultDestination = defaultRegion,
            isBusy = isBusy,
            onDismiss = { selectedListing = null },
            onPlaceOrder = { qty, dest, notes ->
                onPlaceOrder(listing, qty, dest, notes) {
                    selectedListing = null
                }
            },
            onEdit = {
                selectedListing = null
                onOpenEditListing(listing)
            },
            onToggleExportReady = {
                onToggleExportReady(listing)
                selectedListing = listing.copy(exportReady = !listing.exportReady)
            },
            onDelete = {
                onDeleteListing(listing.id)
                selectedListing = null
            }
        )
    }

    selectedDemand?.let { demand ->
        val relatedOffers = allOffers.filter { it.demandId == demand.id }
        DemandDetailSheet(
            demand = demand,
            isOwner = demand.ownerId == currentUserId,
            relatedOffers = relatedOffers,
            isBusy = isBusy,
            onDismiss = { selectedDemandId = null },
            onOpenOfferSupply = {
                selectedDemandId = null
                offeringDemand = demand
            },
            onAcceptOffer = { offerId -> onUpdateSupplyOfferStatus(offerId, SupplyOfferStatus.ACCEPTED) },
            onDeclineOffer = { offerId -> onUpdateSupplyOfferStatus(offerId, SupplyOfferStatus.DECLINED) },
            onWithdrawOffer = { offerId -> onUpdateSupplyOfferStatus(offerId, SupplyOfferStatus.WITHDRAWN) },
            onMarkFulfilled = { onUpdateDemandStatus(demand.id, DemandStatus.FULFILLED) },
            onReopenDemand = { onUpdateDemandStatus(demand.id, DemandStatus.OPEN) },
            onDeleteDemand = {
                onDeleteDemand(demand.id)
                selectedDemandId = null
            }
        )
    }

    if (showPublishDemandSheet) {
        PublishBulkDemandSheet(
            defaultCounty = defaultRegion,
            isBusy = isBusy,
            onDismiss = { showPublishDemandSheet = false },
            onPublish = { title, crop, category, county, qty, unit, price, minLot, deadline, notes ->
                onCreateBulkDemand(title, crop, category, county, qty, unit, price, minLot, deadline, notes) {
                    showPublishDemandSheet = false
                }
            }
        )
    }

    offeringDemand?.let { demand ->
        OfferSupplySheet(
            demand = demand,
            defaultCounty = defaultRegion,
            isBusy = isBusy,
            onDismiss = { offeringDemand = null },
            onSubmit = { qty, price, county, notes ->
                onSubmitSupplyOffer(demand, qty, price, county, notes) {
                    offeringDemand = null
                }
            }
        )
    }
}

@Composable
private fun ProduceListingCard(
    listing: ProduceListing,
    isOwner: Boolean,
    onClick: () -> Unit
) {
    val grade = ProduceGrade.fromRaw(listing.grade)
    val category = ProduceCategory.fromRaw(listing.category)
    val photos = remember(listing.id, listing.photoBase64, listing.photoBase64List) { listing.allPhotos() }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("produce_card_${listing.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                ProducePhotoImage(
                    photoBase64 = photos.firstOrNull(),
                    category = category,
                    contentDescription = listing.title,
                    modifier = Modifier.fillMaxSize()
                )
                if (photos.size > 1) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                Icons.Filled.PhotoLibrary,
                                contentDescription = "${photos.size} photos",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${photos.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = grade.label,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (listing.exportReady) {
                        StatusPill(
                            text = "Export Ready",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            icon = Icons.Filled.Public
                        )
                    }
                    if (isOwner) {
                        StatusPill(
                            text = "Yours",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "${listing.farmerName} • ${listing.region}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatKes(listing.pricePerUnit)} / ${listing.unit}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${formatNumber(listing.availableQuantity)} ${listing.unit} avail.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProduceDetailSheet(
    listing: ProduceListing,
    isOwner: Boolean,
    defaultDestination: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPlaceOrder: (quantity: Double, destination: String, notes: String) -> Unit,
    onEdit: () -> Unit,
    onToggleExportReady: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var qtyText by remember { mutableStateOf("50") }
    var destination by remember { mutableStateOf(defaultDestination) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedQty = qtyText.toDoubleOrNull() ?: 0.0
    val estimatedTotal = parsedQty * listing.pricePerUnit
    val photos = remember(listing.id, listing.photoBase64, listing.photoBase64List) { listing.allPhotos() }
    val category = ProduceCategory.fromRaw(listing.category)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (photos.size > 1) {
                val pagerState = rememberPagerState(pageCount = { photos.size })
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        ProducePhotoImage(
                            photoBase64 = photos[page],
                            category = category,
                            contentDescription = "${listing.title} photo ${page + 1}",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${photos.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    ) {
                        repeat(photos.size) { dotIndex ->
                            val isSelected = pagerState.currentPage == dotIndex
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 9.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) Color.White else Color.White.copy(alpha = 0.5f))
                            )
                        }
                    }
                }
            } else {
                ProducePhotoImage(
                    photoBase64 = photos.firstOrNull(),
                    category = category,
                    contentDescription = listing.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(
                    text = category.label,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusPill(
                    text = ProduceGrade.fromRaw(listing.grade).label,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    icon = Icons.Filled.Verified
                )
                if (listing.exportReady) {
                    StatusPill(
                        text = "Export Ready",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        icon = Icons.Filled.Public
                    )
                }
            }

            Text(text = listing.title, style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Grown by ${listing.farmerName} in ${listing.region}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!listing.description.isNullOrBlank()) {
                Text(
                    text = listing.description,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Unit Price", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${formatKes(listing.pricePerUnit)} / ${listing.unit}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Available", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${formatNumber(listing.availableQuantity)} ${listing.unit}", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            if (!listing.harvestWindow.isNullOrBlank()) {
                Text(
                    text = "Harvest window: ${listing.harvestWindow}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            if (isOwner) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mark as Export Ready", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Signals international buyers this lot meets export grading.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = listing.exportReady,
                        onCheckedChange = { onToggleExportReady() },
                        enabled = !isBusy
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onEdit,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_listing_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Listing")
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("delete_listing_button")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Remove")
                    }
                }
            } else {
                Text("Place Direct Order", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it; validationError = null },
                    label = { Text("Quantity (${listing.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_quantity_input")
                )
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it; validationError = null },
                    label = { Text("Delivery town or market (e.g., Wakulima, Nairobi)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_destination_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Pickup / M-Pesa / grading notes (optional)") },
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

                Button(
                    onClick = {
                        when {
                            parsedQty <= 0.0 -> validationError = "Enter a valid quantity above 0."
                            destination.trim().length < 2 -> validationError = "Enter your delivery location."
                            else -> onPlaceOrder(parsedQty, destination, notes)
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_direct_order_button")
                ) {
                    Icon(Icons.Filled.ShoppingBag, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (estimatedTotal > 0) "Order Now • ${formatKes(estimatedTotal)}"
                        else "Send Direct Order"
                    )
                }
            }
        }
    }
}

