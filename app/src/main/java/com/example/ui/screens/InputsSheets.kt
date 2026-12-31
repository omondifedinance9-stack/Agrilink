package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FarmInputCatalogItem
import com.example.data.InputCartItem
import com.example.data.InputCategory
import com.example.data.InputOrder
import com.example.data.InputOrderStatus
import com.example.data.KenyanRegions
import com.example.data.PaymentPlan
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatKes

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun InputDetailSheet(
    item: FarmInputCatalogItem,
    defaultRegion: String,
    existingCartQty: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onAddToBasket: (qty: Int) -> Unit,
    onOrderNow: (qty: Int, plan: PaymentPlan, region: String, notes: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var qty by remember { mutableIntStateOf(1) }
    var selectedPlan by remember {
        mutableStateOf(
            if (item.supportsHarvestCredit) PaymentPlan.HARVEST_CREDIT else PaymentPlan.PAY_ON_DELIVERY
        )
    }
    var deliveryRegion by remember { mutableStateOf(defaultRegion) }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val availablePlans = if (item.supportsHarvestCredit) {
        PaymentPlan.entries
    } else {
        listOf(PaymentPlan.PAY_ON_DELIVERY, PaymentPlan.PREPAID)
    }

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
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    text = item.category.label,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                StatusPill(
                    text = item.certification,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    icon = Icons.Filled.Verified
                )
                if (existingCartQty > 0) {
                    StatusPill(
                        text = "In basket: $existingCartQty",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            Text(text = item.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "${formatKes(item.unitPriceKes)} per ${item.unit} • ${item.highlight}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(text = item.summary, style = MaterialTheme.typography.bodyMedium)

            // Specs panel
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InputSpecRow(label = "Supplier", value = item.supplierName)
                    InputSpecRow(label = "Application", value = item.applicationRate)
                    InputSpecRow(label = "Crops", value = item.suitableCrops.joinToString(", "))
                    InputSpecRow(label = "Depots", value = item.countyDepots.joinToString(", "))
                }
            }

            if (item.safetyNote != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HealthAndSafety,
                            contentDescription = "Safety advisory",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Safe Use & PHI Advisory",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = item.safetyNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Quantity", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = item.unit,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedIconButton(
                        onClick = { if (qty > 1) qty-- },
                        enabled = qty > 1,
                        modifier = Modifier.testTag("input_qty_minus")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                    }
                    Text(
                        text = "$qty",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    FilledTonalIconButton(
                        onClick = { if (qty < 500) qty++ },
                        modifier = Modifier.testTag("input_qty_plus")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                    }
                }
            }

            Text("Payment Option (Direct Order)", style = MaterialTheme.typography.titleSmall)
            PaymentPlanSelector(
                availablePlans = availablePlans,
                selectedPlan = selectedPlan,
                onSelect = { selectedPlan = it }
            )

            OutlinedTextField(
                value = deliveryRegion,
                onValueChange = { deliveryRegion = it; errorText = null },
                label = { Text("Delivery county / town (e.g., Thika, Nakuru)") },
                leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_delivery_region")
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(KenyanRegions.counties) { county ->
                    FilterChip(
                        selected = deliveryRegion.equals(county, ignoreCase = true),
                        onClick = { deliveryRegion = county; errorText = null },
                        label = { Text(county) }
                    )
                }
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Agro-dealer or drop-off note (optional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onAddToBasket(qty) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("add_to_basket_detail_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Add")
                }
                Button(
                    onClick = {
                        if (deliveryRegion.trim().length < 2) {
                            errorText = "Enter your delivery county or town."
                        } else {
                            onOrderNow(qty, selectedPlan, deliveryRegion, notes)
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.7f)
                        .height(50.dp)
                        .testTag("submit_input_order_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        val actionLabel = if (selectedPlan == PaymentPlan.HARVEST_CREDIT) "Sign Agreement" else "Order"
                        Text("$actionLabel • ${formatKes(qty * item.unitPriceKes)}")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InputBasketSheet(
    cartItems: List<InputCartItem>,
    defaultRegion: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onUpdateQty: (sku: String, newQty: Int) -> Unit,
    onRemove: (sku: String) -> Unit,
    onClear: () -> Unit,
    onCheckout: (plan: PaymentPlan, region: String, notes: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val allSupportCredit = cartItems.all { it.item.supportsHarvestCredit }
    val availablePlans = if (allSupportCredit) {
        PaymentPlan.entries
    } else {
        listOf(PaymentPlan.PAY_ON_DELIVERY, PaymentPlan.PREPAID)
    }

    var selectedPlan by remember(allSupportCredit) {
        mutableStateOf(
            if (allSupportCredit) PaymentPlan.HARVEST_CREDIT else PaymentPlan.PAY_ON_DELIVERY
        )
    }
    var deliveryRegion by remember { mutableStateOf(defaultRegion) }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val totalKes = cartItems.sumOf { it.item.unitPriceKes * it.quantity }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Farm Input Basket", style = MaterialTheme.typography.headlineSmall)
                if (cartItems.isNotEmpty()) {
                    TextButton(onClick = onClear) {
                        Text("Clear")
                    }
                }
            }

            if (cartItems.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.AddShoppingCart,
                    title = "Your basket is empty",
                    message = "Add certified seeds, fertilizers, or agrochemicals to submit a combined county agro-dealer order."
                )
            } else {
                cartItems.forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.item.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${formatKes(entry.item.unitPriceKes)} / ${entry.item.unit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Subtotal: ${formatKes(entry.item.unitPriceKes * entry.quantity)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(onClick = { onUpdateQty(entry.item.sku, entry.quantity - 1) }) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease ${entry.item.name}")
                            }
                            Text(
                                text = "${entry.quantity}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onUpdateQty(entry.item.sku, entry.quantity + 1) }) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase ${entry.item.name}")
                            }
                            IconButton(onClick = { onRemove(entry.item.sku) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Remove ${entry.item.name}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                if (!allSupportCredit) {
                    Text(
                        text = "Note: Some tools in your basket require M-Pesa / Cash on Delivery or Till payment (not eligible for Harvest Profit-Share).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider()
                Text("Payment Option", style = MaterialTheme.typography.titleSmall)
                PaymentPlanSelector(
                    availablePlans = availablePlans,
                    selectedPlan = selectedPlan,
                    onSelect = { selectedPlan = it }
                )

                OutlinedTextField(
                    value = deliveryRegion,
                    onValueChange = { deliveryRegion = it; errorText = null },
                    label = { Text("Delivery county / town") },
                    leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("basket_delivery_region")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(KenyanRegions.counties) { county ->
                        FilterChip(
                            selected = deliveryRegion.equals(county, ignoreCase = true),
                            onClick = { deliveryRegion = county; errorText = null },
                            label = { Text(county) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Agro-dealer or drop-off note (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = {
                        if (deliveryRegion.trim().length < 2) {
                            errorText = "Enter your delivery county or town."
                        } else {
                            onCheckout(selectedPlan, deliveryRegion, notes)
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_basket_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        val prefix = if (selectedPlan == PaymentPlan.HARVEST_CREDIT) {
                            "Review & Sign"
                        } else {
                            "Submit ${cartItems.size} Item${if (cartItems.size == 1) "" else "s"}"
                        }
                        Text("$prefix • ${formatKes(totalKes)}")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MyInputOrdersSheet(
    ordersState: UiState<List<InputOrder>>,
    onDismiss: () -> Unit,
    onCancelOrder: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("My Input Orders", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Track your pembejeo requests synced in real time.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            when (ordersState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                }
                is UiState.Error -> {
                    EmptyStateCard(
                        icon = Icons.Filled.Agriculture,
                        title = "Could not load orders",
                        message = ordersState.message
                    )
                }
                is UiState.Success -> {
                    if (ordersState.data.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Filled.Storefront,
                            title = "No input orders yet",
                            message = "Tap any seed, fertilizer, or agrochemical card to place your first order in KSh."
                        )
                    } else {
                        ordersState.data.forEach { order ->
                            val status = InputOrderStatus.fromRaw(order.status)
                            val plan = PaymentPlan.fromRaw(order.paymentPlan)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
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
                                    Text(order.inputName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${order.quantity} × ${order.unit} • ${order.deliveryRegion}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (order.totalPrice > 0) "Est. ${formatKes(order.totalPrice)}" else "Custom quote pending",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (status == InputOrderStatus.REQUESTED) {
                                        TextButton(
                                            onClick = { onCancelOrder(order.id) },
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text("Cancel Request", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomInputRequestSheet(
    defaultRegion: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        category: InputCategory,
        qty: Int,
        unit: String,
        plan: PaymentPlan,
        region: String,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(InputCategory.CUSTOM) }
    var qtyText by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("pack") }
    var plan by remember { mutableStateOf(PaymentPlan.HARVEST_CREDIT) }
    var region by remember { mutableStateOf(defaultRegion) }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Request Custom Farm Input", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Need specialized seedlings, greenhouse netting, bulk co-op fertilizer, or soil testing? Request a supplier quote in KSh.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(InputCategory.entries) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorText = null },
                label = { Text("Input name or specification") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_input_name_field")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PaymentPlan.entries) { p ->
                    FilterChip(
                        selected = plan == p,
                        onClick = { plan = p },
                        label = { Text(p.label) }
                    )
                }
            }
            OutlinedTextField(
                value = region,
                onValueChange = { region = it; errorText = null },
                label = { Text("Delivery county / town") },
                placeholder = { Text("e.g., Nakuru, Meru, Machakos") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(KenyanRegions.counties) { county ->
                    FilterChip(
                        selected = region.equals(county, ignoreCase = true),
                        onClick = { region = county; errorText = null },
                        label = { Text(county) }
                    )
                }
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Crop type, shamba location, or acreage") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Button(
                onClick = {
                    val qty = qtyText.toIntOrNull() ?: 0
                    when {
                        name.trim().length < 2 -> errorText = "Enter the input you need."
                        qty !in 1..10_000 -> errorText = "Enter a valid quantity."
                        region.trim().length < 2 -> errorText = "Enter your delivery county or town."
                        else -> onSubmit(name, category, qty, unit.ifBlank { "pack" }, plan, region, notes)
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_custom_input_button")
            ) {
                Text("Submit Quote Request")
            }
        }
    }
}

@Composable
private fun PaymentPlanSelector(
    availablePlans: List<PaymentPlan>,
    selectedPlan: PaymentPlan,
    onSelect: (PaymentPlan) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        availablePlans.forEach { plan ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selectedPlan == plan) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(plan) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = selectedPlan == plan, onClick = { onSelect(plan) })
                    Column {
                        Text(plan.label, style = MaterialTheme.typography.labelLarge)
                        Text(
                            plan.helper,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InputSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(82.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
