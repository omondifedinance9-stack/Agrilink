package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ExportCampaign
import com.example.data.InputOrder
import com.example.data.InputOrderStatus
import com.example.data.KenyanRegions
import com.example.data.OrderStatus
import com.example.data.OrderType
import com.example.data.PartnershipAgreement
import com.example.data.PaymentPlan
import com.example.data.ProduceCategory
import com.example.data.ProduceListing
import com.example.data.TradeOrder
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProducePhotoImage
import com.example.ui.components.StatusPill
import com.example.ui.components.USD_TO_KES_INDICATIVE
import com.example.ui.components.formatKes
import com.example.ui.components.formatNumber
import com.example.ui.components.formatUsd
import com.example.ui.components.sharePartnershipAgreement
import androidx.compose.material.icons.filled.Handshake

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubScreen(
    userProfileState: UiState<UserProfile?>,
    myListingsState: UiState<List<ProduceListing>>,
    myOrdersState: UiState<List<TradeOrder>>,
    myInputOrdersState: UiState<List<InputOrder>>,
    myCampaignsState: UiState<List<ExportCampaign>>,
    myAgreementsState: UiState<List<PartnershipAgreement>>,
    currentUserId: String,
    fallbackDisplayName: String,
    fallbackEmail: String?,
    isBusy: Boolean,
    onSwitchRole: (UserRole) -> Unit,
    onUpdateProfile: (String, UserRole, String, String, String, () -> Unit) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onCancelInputOrder: (String) -> Unit,
    onRecordHarvestDelivery: (agreementId: String, deliveredQty: Double, onDone: () -> Unit) -> Unit,
    onSettleAgreement: (agreement: PartnershipAgreement, grossSaleKes: Double, onDone: () -> Unit) -> Unit,
    onCancelAgreement: (String) -> Unit,
    onToggleExportReady: (ProduceListing) -> Unit,
    onEditListing: (ProduceListing) -> Unit,
    onOpenCreateListing: () -> Unit,
    onDeleteListing: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val profile = (userProfileState as? UiState.Success)?.data
    val displayName = profile?.displayName?.ifBlank { fallbackDisplayName } ?: fallbackDisplayName
    val role = UserRole.fromRaw(profile?.role)
    val myListings = (myListingsState as? UiState.Success)?.data.orEmpty()
    val myOrders = (myOrdersState as? UiState.Success)?.data.orEmpty()
    val myInputs = (myInputOrdersState as? UiState.Success)?.data.orEmpty()
    val myCampaigns = (myCampaignsState as? UiState.Success)?.data.orEmpty()
    val myAgreements = (myAgreementsState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditProfile by remember { mutableStateOf(false) }
    var deliveryTarget by remember { mutableStateOf<PartnershipAgreement?>(null) }
    var settleTarget by remember { mutableStateOf<PartnershipAgreement?>(null) }

    val tabLabels = listOf("Orders", "Inputs", "Harvests", "Deals")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profile card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondary,
                                shape = CircleShape,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = profile?.farmOrCompany?.takeIf { it.isNotBlank() }
                                        ?: fallbackEmail.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                                )
                                if (!profile?.region.isNullOrBlank()) {
                                    Text(
                                        text = profile?.region.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showEditProfile = true },
                                modifier = Modifier.testTag("edit_profile_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit profile",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Workspace Mode",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UserRole.entries.forEach { r ->
                                FilterChip(
                                    selected = role == r,
                                    onClick = { onSwitchRole(r) },
                                    label = { Text(r.label) },
                                    modifier = Modifier.testTag("role_chip_${r.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // KPI strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMiniCard("Orders", "${myOrders.size}", Modifier.weight(1f))
                    KpiMiniCard("Inputs", "${myInputs.size}", Modifier.weight(1f))
                    KpiMiniCard("Harvests", "${myListings.size}", Modifier.weight(1f))
                    KpiMiniCard("Deals", "${myAgreements.size}", Modifier.weight(1f))
                }
            }

            // Segmented section switcher
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabLabels.forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            shape = SegmentedButtonDefaults.itemShape(index, tabLabels.size),
                            modifier = Modifier.testTag("hub_tab_${label.lowercase()}")
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    if (myOrders.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.ReceiptLong,
                                title = "No trade orders yet",
                                message = "Orders you place on the Market or inquiries on Export campaigns appear here in real time."
                            )
                        }
                    } else {
                        items(myOrders, key = { it.id }) { order ->
                            TradeOrderCard(
                                order = order,
                                isSeller = order.sellerId == currentUserId,
                                onUpdateStatus = { newStatus -> onUpdateOrderStatus(order.id, newStatus) }
                            )
                        }
                    }
                }

                1 -> {
                    if (myInputs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Agriculture,
                                title = "No farm input orders yet",
                                message = "Visit the Inputs tab to order KEPHIS-certified seeds, fertilizers, or agrochemicals via M-Pesa or Harvest Profit-Share."
                            )
                        }
                    } else {
                        items(myInputs, key = { it.id }) { inputOrder ->
                            InputOrderCard(
                                order = inputOrder,
                                onCancel = { onCancelInputOrder(inputOrder.id) }
                            )
                        }
                    }
                }

                2 -> {
                    if (myListings.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Storefront,
                                title = "No harvest listings yet",
                                message = "List your crops with photos, pricing, and quantities for local and export buyers.",
                                actionLabel = "List Produce",
                                onAction = onOpenCreateListing
                            )
                        }
                    } else {
                        items(myListings, key = { it.id }) { listing ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProducePhotoImage(
                                        photoBase64 = listing.photoBase64,
                                        category = ProduceCategory.fromRaw(listing.category),
                                        contentDescription = listing.title,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(listing.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { onEditListing(listing) }) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit listing")
                                            }
                                            IconButton(onClick = { onDeleteListing(listing.id) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove listing")
                                            }
                                        }
                                        Text(
                                            text = "${formatKes(listing.pricePerUnit)} / ${listing.unit} • ${formatNumber(listing.availableQuantity)} ${listing.unit} • ${listing.region}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill(
                                                text = if (listing.exportReady) "Export Ready" else "Local Only",
                                                containerColor = if (listing.exportReady) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = if (listing.exportReady) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                icon = Icons.Filled.Public
                                            )
                                            TextButton(onClick = { onToggleExportReady(listing) }) {
                                                Text(if (listing.exportReady) "Local Only" else "Mark Export")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    if (myAgreements.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Handshake,
                                title = "No profit-share agreements yet",
                                message = "Choose Harvest Profit-Share in the Inputs marketplace to review terms, choose your split, and sign an input-for-harvest agreement."
                            )
                        }
                    } else {
                        items(myAgreements, key = { it.id }) { agreement ->
                            PartnershipAgreementCard(
                                agreement = agreement,
                                onShare = { sharePartnershipAgreement(context, agreement) },
                                onRecordDelivery = { deliveryTarget = agreement },
                                onSettle = { settleTarget = agreement },
                                onCancel = { onCancelAgreement(agreement.id) }
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }

    if (showEditProfile) {
        EditProfileSheet(
            initialName = displayName,
            initialRole = role,
            initialFarm = profile?.farmOrCompany.orEmpty(),
            initialRegion = profile?.region.orEmpty(),
            initialPhone = profile?.phone.orEmpty(),
            isBusy = isBusy,
            onDismiss = { showEditProfile = false },
            onSave = { name, r, farm, region, phone ->
                onUpdateProfile(name, r, farm, region, phone) {
                    showEditProfile = false
                }
            }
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
}

@Composable
private fun KpiMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TradeOrderCard(
    order: TradeOrder,
    isSeller: Boolean,
    onUpdateStatus: (OrderStatus) -> Unit
) {
    val status = OrderStatus.fromRaw(order.status)
    val orderType = OrderType.fromRaw(order.orderType)
    val isTerminal = status == OrderStatus.DELIVERED || status == OrderStatus.CANCELLED

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = if (isSeller) "Incoming" else "Outgoing",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    StatusPill(
                        text = orderType.label,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = status.label,
                    containerColor = when (status) {
                        OrderStatus.DELIVERED -> MaterialTheme.colorScheme.primaryContainer
                        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.secondaryContainer
                    },
                    contentColor = when (status) {
                        OrderStatus.DELIVERED -> MaterialTheme.colorScheme.onPrimaryContainer
                        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                    }
                )
            }

            Text(order.listingTitle, style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (isSeller) "Buyer: ${order.buyerName} • Dest: ${order.destination}"
                else "Seller: ${order.sellerName} • Dest: ${order.destination}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val priceText = if (orderType == OrderType.EXPORT) {
                "${formatNumber(order.quantity)} ${order.unit} × ${formatUsd(order.unitPrice)} = ${formatUsd(order.totalPrice)} (≈ ${formatKes(order.totalPrice * USD_TO_KES_INDICATIVE)})"
            } else {
                "${formatNumber(order.quantity)} ${order.unit} × ${formatKes(order.unitPrice)} = ${formatKes(order.totalPrice)}"
            }
            Text(
                text = priceText,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (!order.notes.isNullOrBlank()) {
                Text(order.notes, style = MaterialTheme.typography.bodySmall)
            }

            if (!isTerminal) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isSeller) {
                        when (status) {
                            OrderStatus.PENDING -> {
                                Button(onClick = { onUpdateStatus(OrderStatus.CONFIRMED) }, modifier = Modifier.weight(1f)) {
                                    Text("Confirm Order")
                                }
                            }
                            OrderStatus.CONFIRMED -> {
                                Button(onClick = { onUpdateStatus(OrderStatus.DISPATCHED) }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Dispatch")
                                }
                            }
                            OrderStatus.DISPATCHED -> {
                                Button(onClick = { onUpdateStatus(OrderStatus.DELIVERED) }, modifier = Modifier.weight(1f)) {
                                    Text("Mark Delivered")
                                }
                            }
                            else -> Unit
                        }
                    }
                    OutlinedButton(
                        onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                        modifier = Modifier.weight(if (isSeller) 0.7f else 1f)
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
private fun InputOrderCard(
    order: InputOrder,
    onCancel: () -> Unit
) {
    val status = InputOrderStatus.fromRaw(order.status)
    val plan = PaymentPlan.fromRaw(order.paymentPlan)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = plan.label,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                StatusPill(
                    text = status.label,
                    containerColor = if (status == InputOrderStatus.CANCELLED) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (status == InputOrderStatus.CANCELLED) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }
            Text(order.inputName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${order.quantity} × ${order.unit} • Deliver to ${order.deliveryRegion}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (order.totalPrice > 0) "Est. ${formatKes(order.totalPrice)}" else "Custom quote pending",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (status == InputOrderStatus.REQUESTED) {
                TextButton(onClick = onCancel) {
                    Text("Cancel Request", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    initialName: String,
    initialRole: UserRole,
    initialFarm: String,
    initialRegion: String,
    initialPhone: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, UserRole, String, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initialName) }
    var role by remember { mutableStateOf(initialRole) }
    var farm by remember { mutableStateOf(initialFarm) }
    var region by remember { mutableStateOf(initialRegion) }
    var phone by remember { mutableStateOf(initialPhone) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Edit Mkulima / Buyer Profile", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Display name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = farm,
                onValueChange = { farm = it },
                label = { Text("Shamba, cooperative, or company") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = region,
                onValueChange = { region = it },
                label = { Text("County (e.g., Kiambu, Nakuru)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(KenyanRegions.counties) { county ->
                    FilterChip(
                        selected = region.equals(county, ignoreCase = true),
                        onClick = { region = county },
                        label = { Text(county) }
                    )
                }
            }
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("M-Pesa / phone (+254..., private)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UserRole.entries.forEach { r ->
                    FilterChip(
                        selected = role == r,
                        onClick = { role = r },
                        label = { Text(r.label) }
                    )
                }
            }
            Button(
                onClick = { onSave(name, role, farm, region, phone) },
                enabled = !isBusy && name.trim().isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Save Profile")
            }
        }
    }
}
