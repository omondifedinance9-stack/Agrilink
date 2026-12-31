package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditScore
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Sanitizer
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AgreementStatus
import com.example.data.FarmInputCatalog
import com.example.data.FarmInputCatalogItem
import com.example.data.InputCartItem
import com.example.data.InputCategory
import com.example.data.InputOrder
import com.example.data.InputOrderStatus
import com.example.data.PartnershipAgreement
import com.example.data.PartnershipCheckoutDraft
import com.example.data.PaymentPlan
import com.example.ui.UiState
import com.example.ui.components.EditorialHeroBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatKes
import com.example.ui.components.sharePartnershipAgreement

private enum class InputSortOption(val label: String) {
    FEATURED("Featured"),
    PRICE_LOW("Lowest KSh"),
    PRICE_HIGH("Highest KSh")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputsScreen(
    myInputOrdersState: UiState<List<InputOrder>>,
    myAgreementsState: UiState<List<PartnershipAgreement>>,
    defaultFarmerName: String,
    defaultRegion: String,
    isBusy: Boolean,
    onPlaceInputOrder: (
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
    ) -> Unit,
    onPlaceInputOrdersBatch: (
        items: List<InputCartItem>,
        paymentPlan: PaymentPlan,
        deliveryRegion: String,
        notes: String,
        onComplete: (remainingFailed: List<InputCartItem>) -> Unit
    ) -> Unit,
    onSignPartnershipAndOrderInputs: (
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
    ) -> Unit,
    onRecordHarvestDelivery: (agreementId: String, deliveredQty: Double, onDone: () -> Unit) -> Unit,
    onSettleAgreement: (agreement: PartnershipAgreement, grossSaleKes: Double, onDone: () -> Unit) -> Unit,
    onCancelAgreement: (String) -> Unit,
    onCancelInputOrder: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<InputCategory?>(null) }
    var creditOnly by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf(InputSortOption.FEATURED) }

    var selectedItem by remember { mutableStateOf<FarmInputCatalogItem?>(null) }
    var showBasketSheet by remember { mutableStateOf(false) }
    var showOrdersSheet by remember { mutableStateOf(false) }
    var showAgreementsSheet by remember { mutableStateOf(false) }
    var showCustomRequestSheet by remember { mutableStateOf(false) }
    var partnershipDraft by remember { mutableStateOf<PartnershipCheckoutDraft?>(null) }
    var deliveryTarget by remember { mutableStateOf<PartnershipAgreement?>(null) }
    var settleTarget by remember { mutableStateOf<PartnershipAgreement?>(null) }

    // Basket map: SKU -> quantity
    val cartQuantities = remember { mutableStateMapOf<String, Int>() }
    val cartItems = remember(cartQuantities.toMap()) {
        FarmInputCatalog.items.mapNotNull { product ->
            val qty = cartQuantities[product.sku] ?: 0
            if (qty > 0) InputCartItem(product, qty) else null
        }
    }
    val cartCount = cartItems.sumOf { it.quantity }
    val cartTotalKes = cartItems.sumOf { it.item.unitPriceKes * it.quantity }

    val visibleItems = remember(searchQuery, selectedCategory, creditOnly, sortOption) {
        val q = searchQuery.trim().lowercase()
        val filtered = FarmInputCatalog.items.filter { item ->
            val matchesCat = selectedCategory == null || item.category == selectedCategory
            val matchesCredit = !creditOnly || item.supportsHarvestCredit
            val matchesQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.summary.lowercase().contains(q) ||
                item.certification.lowercase().contains(q) ||
                item.supplierName.lowercase().contains(q) ||
                item.suitableCrops.any { it.lowercase().contains(q) } ||
                item.countyDepots.any { it.lowercase().contains(q) }
            matchesCat && matchesCredit && matchesQuery
        }
        when (sortOption) {
            InputSortOption.FEATURED -> filtered
            InputSortOption.PRICE_LOW -> filtered.sortedBy { it.unitPriceKes }
            InputSortOption.PRICE_HIGH -> filtered.sortedByDescending { it.unitPriceKes }
        }
    }

    val ordersList = (myInputOrdersState as? UiState.Success)?.data.orEmpty()
    val activeOrdersCount = ordersList.count {
        val status = InputOrderStatus.fromRaw(it.status)
        status != InputOrderStatus.CANCELLED && status != InputOrderStatus.DELIVERED
    }

    val agreementsList = (myAgreementsState as? UiState.Success)?.data.orEmpty()
    val signedAgreementsCount = agreementsList.count {
        val st = AgreementStatus.fromRaw(it.status)
        st == AgreementStatus.SIGNED || st == AgreementStatus.HARVEST_DELIVERED
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (cartItems.isEmpty()) {
                FloatingActionButton(
                    onClick = { showCustomRequestSheet = true },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.testTag("request_custom_input_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Request custom farm input")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = if (cartItems.isNotEmpty()) 112.dp else 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    EditorialHeroBanner(
                        imageRes = R.drawable.img_farm_inputs,
                        eyebrow = "Agrilink Kenya Agro-Supply",
                        title = "Certified Farm Inputs",
                        subtitle = "Source inputs via M-Pesa or sign a Harvest Profit-Share partnership to return produce for marketing.",
                        badgeText = "PROFIT-SHARE • KSh"
                    )
                }

                // Trust + active orders strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showAgreementsSheet = true }
                                .testTag("open_agreements_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Handshake,
                                    contentDescription = "Harvest Profit-Share Agreements",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Profit-Share Deals",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (signedAgreementsCount > 0) "$signedAgreementsCount active • Tap" else "Sign at checkout",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .clickable { showOrdersSheet = true }
                                .testTag("open_my_input_orders_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ReceiptLong,
                                    contentDescription = "My input orders",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = "My Orders",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (activeOrdersCount > 0) "$activeOrdersCount active" else "${ordersList.size} total",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Search bar
                item {
                    androidx.compose.material3.OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search DAP, maize seed, fungicide, or county") },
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
                            .testTag("inputs_search_input")
                    )
                }

                // Category chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All Supplies") },
                                modifier = Modifier.testTag("input_filter_all")
                            )
                        }
                        items(InputCategory.entries.filter { it != InputCategory.CUSTOM }) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.label) },
                                modifier = Modifier.testTag("input_filter_${cat.name.lowercase()}")
                            )
                        }
                    }
                }

                // Sort & Credit toggle row
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            FilterChip(
                                selected = creditOnly,
                                onClick = { creditOnly = !creditOnly },
                                label = { Text("Profit-Share") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.CreditScore,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("input_filter_credit_only")
                            )
                        }
                        items(InputSortOption.entries) { option ->
                            FilterChip(
                                selected = sortOption == option,
                                onClick = { sortOption = option },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }

                // Section header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedCategory?.label ?: "Certified Pembejeo",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${visibleItems.size} items",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (visibleItems.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Science,
                            title = "No matching inputs found",
                            message = "Try clearing your filters or request a custom supplier quote for specialized seeds or agrochemicals.",
                            actionLabel = "Request Custom Quote",
                            onAction = { showCustomRequestSheet = true }
                        )
                    }
                } else {
                    items(visibleItems, key = { it.sku }) { item ->
                        FarmInputCard(
                            item = item,
                            qtyInBasket = cartQuantities[item.sku] ?: 0,
                            onClick = { selectedItem = item },
                            onQuickAdd = {
                                val next = ((cartQuantities[item.sku] ?: 0) + 1).coerceAtMost(500)
                                cartQuantities[item.sku] = next
                            }
                        )
                    }

                    // Bottom custom quote prompt
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCustomRequestSheet = true }
                                .testTag("custom_quote_banner_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddShoppingCart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Buying in bulk for a cooperative?",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Request custom fertilizer, seedlings, or greenhouse netting quotes in KSh.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sticky floating basket bar
            AnimatedVisibility(
                visible = cartItems.isNotEmpty(),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_basket_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingCart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "$cartCount item${if (cartCount == 1) "" else "s"} in basket",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = formatKes(cartTotalKes),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Button(
                            onClick = { showBasketSheet = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("open_basket_button")
                        ) {
                            Text("Checkout", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    selectedItem?.let { item ->
        InputDetailSheet(
            item = item,
            defaultRegion = defaultRegion,
            existingCartQty = cartQuantities[item.sku] ?: 0,
            isBusy = isBusy,
            onDismiss = { selectedItem = null },
            onAddToBasket = { addQty ->
                val updated = ((cartQuantities[item.sku] ?: 0) + addQty).coerceAtMost(500)
                cartQuantities[item.sku] = updated
                selectedItem = null
            },
            onOrderNow = { qty, plan, region, notes ->
                if (plan == PaymentPlan.HARVEST_CREDIT) {
                    selectedItem = null
                    partnershipDraft = PartnershipCheckoutDraft(
                        items = listOf(InputCartItem(item, qty)),
                        deliveryRegion = region,
                        notes = notes,
                        clearBasketOnSuccess = false
                    )
                } else {
                    onPlaceInputOrder(
                        item.sku, item.name, item.category, qty, item.unit,
                        item.unitPriceKes, plan, region, notes
                    ) {
                        selectedItem = null
                    }
                }
            }
        )
    }

    if (showBasketSheet) {
        InputBasketSheet(
            cartItems = cartItems,
            defaultRegion = defaultRegion,
            isBusy = isBusy,
            onDismiss = { showBasketSheet = false },
            onUpdateQty = { sku, newQty ->
                if (newQty <= 0) cartQuantities.remove(sku)
                else cartQuantities[sku] = newQty.coerceAtMost(500)
            },
            onRemove = { sku -> cartQuantities.remove(sku) },
            onClear = { cartQuantities.clear() },
            onCheckout = { plan, region, notes ->
                if (plan == PaymentPlan.HARVEST_CREDIT) {
                    showBasketSheet = false
                    partnershipDraft = PartnershipCheckoutDraft(
                        items = cartItems.toList(),
                        deliveryRegion = region,
                        notes = notes,
                        clearBasketOnSuccess = true
                    )
                } else {
                    onPlaceInputOrdersBatch(cartItems, plan, region, notes) { remainingFailed ->
                        cartQuantities.clear()
                        remainingFailed.forEach { cartQuantities[it.item.sku] = it.quantity }
                        if (remainingFailed.isEmpty()) {
                            showBasketSheet = false
                        }
                    }
                }
            }
        )
    }

    partnershipDraft?.let { draft ->
        PartnershipAgreementSheet(
            draft = draft,
            defaultFarmerName = defaultFarmerName,
            isBusy = isBusy,
            onDismiss = { partnershipDraft = null },
            onSignAndSubmit = { county, targetCrop, acreage, expQty, harvestUnit, window, splitPct, signer, strokes, notes ->
                onSignPartnershipAndOrderInputs(
                    draft.items, county, targetCrop, acreage, expQty, harvestUnit,
                    window, splitPct, signer, strokes, notes
                ) { success ->
                    if (success) {
                        if (draft.clearBasketOnSuccess) {
                            cartQuantities.clear()
                        }
                        partnershipDraft = null
                    }
                }
            }
        )
    }

    if (showAgreementsSheet) {
        MyAgreementsSheet(
            agreementsState = myAgreementsState,
            onDismiss = { showAgreementsSheet = false },
            onShare = { sharePartnershipAgreement(context, it) },
            onRecordDelivery = { deliveryTarget = it },
            onSettle = { settleTarget = it },
            onCancel = onCancelAgreement
        )
    }

    deliveryTarget?.let { agreement ->
        RecordHarvestDeliverySheet(
            agreement = agreement,
            isBusy = isBusy,
            onDismiss = { deliveryTarget = null },
            onSubmit = { qty ->
                onRecordHarvestDelivery(agreement.id, qty) { deliveryTarget = null }
            }
        )
    }

    settleTarget?.let { agreement ->
        SettleAgreementSheet(
            agreement = agreement,
            isBusy = isBusy,
            onDismiss = { settleTarget = null },
            onSubmit = { grossKes ->
                onSettleAgreement(agreement, grossKes) { settleTarget = null }
            }
        )
    }

    if (showOrdersSheet) {
        MyInputOrdersSheet(
            ordersState = myInputOrdersState,
            onDismiss = { showOrdersSheet = false },
            onCancelOrder = onCancelInputOrder
        )
    }

    if (showCustomRequestSheet) {
        CustomInputRequestSheet(
            defaultRegion = defaultRegion,
            isBusy = isBusy,
            onDismiss = { showCustomRequestSheet = false },
            onSubmit = { name, category, qty, unit, plan, region, notes ->
                onPlaceInputOrder(
                    "CUSTOM_REQUEST", name, category, qty, unit, 0.0, plan, region, notes
                ) {
                    showCustomRequestSheet = false
                }
            }
        )
    }
}

@Composable
private fun FarmInputCard(
    item: FarmInputCatalogItem,
    qtyInBasket: Int,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit
) {
    val visual = categoryVisualFor(item.category)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("input_card_${item.sku}")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Color-coded editorial category thumbnail with certification stamp
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(visual.bgStart, visual.bgEnd)
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = item.category.label,
                        tint = visual.tint,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = item.certShortCode,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = visual.tint,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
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
                        text = item.category.label,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (qtyInBasket > 0) {
                        StatusPill(
                            text = "×$qtyInBasket",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    } else {
                        StatusPill(
                            text = item.highlight,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${item.supplierName} • ${item.suitableCrops.take(3).joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = item.certification + if (item.supportsHarvestCredit) " • Profit-Share" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatKes(item.unitPriceKes),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "per ${item.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onQuickAdd,
                        modifier = Modifier.testTag("quick_add_${item.sku}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddShoppingCart,
                            contentDescription = "Add ${item.name} to basket",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class InputCategoryVisual(
    val icon: ImageVector,
    val bgStart: androidx.compose.ui.graphics.Color,
    val bgEnd: androidx.compose.ui.graphics.Color,
    val tint: androidx.compose.ui.graphics.Color
)

@Composable
private fun categoryVisualFor(category: InputCategory): InputCategoryVisual {
    val cs = MaterialTheme.colorScheme
    return when (category) {
        InputCategory.SEEDS -> InputCategoryVisual(
            icon = Icons.Filled.Spa,
            bgStart = cs.primaryContainer,
            bgEnd = cs.primaryContainer.copy(alpha = 0.6f),
            tint = cs.onPrimaryContainer
        )
        InputCategory.FERTILIZER -> InputCategoryVisual(
            icon = Icons.Filled.Science,
            bgStart = cs.secondaryContainer,
            bgEnd = cs.secondaryContainer.copy(alpha = 0.6f),
            tint = cs.onSecondaryContainer
        )
        InputCategory.CROP_CARE -> InputCategoryVisual(
            icon = Icons.Filled.Sanitizer,
            bgStart = cs.tertiaryContainer,
            bgEnd = cs.tertiaryContainer.copy(alpha = 0.6f),
            tint = cs.onTertiaryContainer
        )
        InputCategory.IRRIGATION -> InputCategoryVisual(
            icon = Icons.Filled.WaterDrop,
            bgStart = cs.primaryContainer.copy(alpha = 0.85f),
            bgEnd = cs.secondaryContainer.copy(alpha = 0.65f),
            tint = cs.primary
        )
        InputCategory.TOOLS -> InputCategoryVisual(
            icon = Icons.Filled.Build,
            bgStart = cs.surfaceVariant,
            bgEnd = cs.surfaceVariant.copy(alpha = 0.7f),
            tint = cs.onSurfaceVariant
        )
        InputCategory.CUSTOM -> InputCategoryVisual(
            icon = Icons.Filled.AddShoppingCart,
            bgStart = cs.surfaceVariant,
            bgEnd = cs.primaryContainer.copy(alpha = 0.4f),
            tint = cs.primary
        )
    }
}
