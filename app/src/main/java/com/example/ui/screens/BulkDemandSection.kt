package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BulkDemand
import com.example.data.DemandStatus
import com.example.data.KenyanRegions
import com.example.data.ProduceCategory
import com.example.data.SupplyOffer
import com.example.data.SupplyOfferStatus
import com.example.ui.components.StatusPill
import com.example.ui.components.formatKes
import com.example.ui.components.formatNumber

private val DemandUnits = listOf("ton", "90 kg bag", "kg", "crate")

@Composable
fun BulkDemandCard(
    demand: BulkDemand,
    isOwner: Boolean,
    incomingOfferCount: Int,
    onClick: () -> Unit
) {
    val status = DemandStatus.fromRaw(demand.status)
    val category = ProduceCategory.fromRaw(demand.category)
    val totalBudgetKes = demand.requiredQuantity * demand.offeredPricePerUnitKes

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("bulk_demand_card_${demand.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = status.label,
                    containerColor = when (status) {
                        DemandStatus.OPEN -> MaterialTheme.colorScheme.primaryContainer
                        DemandStatus.FULFILLED -> MaterialTheme.colorScheme.secondaryContainer
                        DemandStatus.CLOSED -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = when (status) {
                        DemandStatus.OPEN -> MaterialTheme.colorScheme.onPrimaryContainer
                        DemandStatus.FULFILLED -> MaterialTheme.colorScheme.onSecondaryContainer
                        DemandStatus.CLOSED -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                StatusPill(
                    text = category.label,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isOwner) {
                    StatusPill(
                        text = if (incomingOfferCount > 0) "Yours • $incomingOfferCount offers" else "Yours",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            Text(
                text = demand.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.BusinessCenter,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = demand.investorName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = demand.targetCounty,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Target Volume",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "${formatNumber(demand.requiredQuantity)} ${demand.unit} • ${demand.cropName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Offer Rate",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "${formatKes(demand.offeredPricePerUnitKes)} / ${demand.unit}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Deadline: ${demand.deliveryDeadline}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Est. ${formatKes(totalBudgetKes)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun SupplyOfferCard(
    offer: SupplyOffer,
    isInvestor: Boolean,
    isBusy: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onWithdraw: () -> Unit
) {
    val status = SupplyOfferStatus.fromRaw(offer.status)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("supply_offer_card_${offer.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isInvestor) offer.farmerName else offer.demandTitle,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = status.label,
                    containerColor = when (status) {
                        SupplyOfferStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer
                        SupplyOfferStatus.ACCEPTED -> MaterialTheme.colorScheme.primaryContainer
                        SupplyOfferStatus.DECLINED, SupplyOfferStatus.WITHDRAWN -> MaterialTheme.colorScheme.errorContainer
                    },
                    contentColor = when (status) {
                        SupplyOfferStatus.PENDING -> MaterialTheme.colorScheme.onSecondaryContainer
                        SupplyOfferStatus.ACCEPTED -> MaterialTheme.colorScheme.onPrimaryContainer
                        SupplyOfferStatus.DECLINED, SupplyOfferStatus.WITHDRAWN -> MaterialTheme.colorScheme.onErrorContainer
                    }
                )
            }

            Text(
                text = "${formatNumber(offer.offeredQuantity)} ${offer.unit} @ ${formatKes(offer.offeredPricePerUnitKes)}/${offer.unit} • ${formatKes(offer.totalValueKes)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = if (isInvestor) {
                    "From ${offer.county} County"
                } else {
                    "To ${offer.investorName} • From ${offer.county}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!offer.notes.isNullOrBlank()) {
                Text(
                    text = offer.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (status == SupplyOfferStatus.PENDING) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    if (isInvestor) {
                        Button(
                            onClick = onAccept,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("accept_offer_${offer.id}")
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Accept")
                        }
                        OutlinedButton(
                            onClick = onDecline,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("decline_offer_${offer.id}")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Decline")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onWithdraw,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_offer_${offer.id}")
                        ) {
                            Text("Withdraw Offer")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemandDetailSheet(
    demand: BulkDemand,
    isOwner: Boolean,
    relatedOffers: List<SupplyOffer>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpenOfferSupply: () -> Unit,
    onAcceptOffer: (String) -> Unit,
    onDeclineOffer: (String) -> Unit,
    onWithdrawOffer: (String) -> Unit,
    onMarkFulfilled: () -> Unit,
    onReopenDemand: () -> Unit,
    onDeleteDemand: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val status = DemandStatus.fromRaw(demand.status)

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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(
                    text = status.label,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                StatusPill(
                    text = ProduceCategory.fromRaw(demand.category).label,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(text = demand.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Published by ${demand.investorName} • Delivery hub: ${demand.targetCounty}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Crop Needed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(demand.cropName, style = MaterialTheme.typography.titleSmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Offer Price", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${formatKes(demand.offeredPricePerUnitKes)} / ${demand.unit}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total Required", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${formatNumber(demand.requiredQuantity)} ${demand.unit}", style = MaterialTheme.typography.titleSmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Deadline", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(demand.deliveryDeadline, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    if (demand.minLotSize != null && demand.minLotSize > 0.0) {
                        Text(
                            text = "Minimum farmer lot: ${formatNumber(demand.minLotSize)} ${demand.unit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!demand.qualityNotes.isNullOrBlank()) {
                Text("Quality & Grading Requirements", style = MaterialTheme.typography.labelLarge)
                Text(demand.qualityNotes, style = MaterialTheme.typography.bodyMedium)
            }

            HorizontalDivider()

            if (isOwner) {
                Text(
                    text = "Incoming Farmer Supply Offers (${relatedOffers.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                if (relatedOffers.isEmpty()) {
                    Text(
                        text = "No supply offers yet. Farmers browsing the Buyer Demand board will appear here once they respond.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    relatedOffers.forEach { offer ->
                        SupplyOfferCard(
                            offer = offer,
                            isInvestor = true,
                            isBusy = isBusy,
                            onAccept = { onAcceptOffer(offer.id) },
                            onDecline = { onDeclineOffer(offer.id) },
                            onWithdraw = {}
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (status == DemandStatus.OPEN) {
                        Button(
                            onClick = onMarkFulfilled,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mark_demand_fulfilled_button")
                        ) {
                            Text("Mark Fulfilled")
                        }
                    } else {
                        Button(
                            onClick = onReopenDemand,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reopen_demand_button")
                        ) {
                            Text("Reopen")
                        }
                    }
                    OutlinedButton(
                        onClick = onDeleteDemand,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("delete_demand_button")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remove")
                    }
                }
            } else {
                if (relatedOffers.isNotEmpty()) {
                    Text("Your Submitted Offers", style = MaterialTheme.typography.titleSmall)
                    relatedOffers.forEach { offer ->
                        SupplyOfferCard(
                            offer = offer,
                            isInvestor = false,
                            isBusy = isBusy,
                            onAccept = {},
                            onDecline = {},
                            onWithdraw = { onWithdrawOffer(offer.id) }
                        )
                    }
                }

                Button(
                    onClick = onOpenOfferSupply,
                    enabled = !isBusy && status == DemandStatus.OPEN,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("open_offer_supply_button")
                ) {
                    Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (status == DemandStatus.OPEN) "Offer Supply to Buyer" else "Demand Closed")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PublishBulkDemandSheet(
    defaultCounty: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPublish: (
        title: String,
        cropName: String,
        category: ProduceCategory,
        targetCounty: String,
        requiredQuantity: Double,
        unit: String,
        offeredPricePerUnitKes: Double,
        minLotSize: Double?,
        deliveryDeadline: String,
        qualityNotes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var cropName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ProduceCategory.GRAINS) }
    var targetCounty by remember { mutableStateOf(defaultCounty) }
    var qtyText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("ton") }
    var priceText by remember { mutableStateOf("") }
    var minLotText by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("Next 30 days") }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedQty = qtyText.toDoubleOrNull() ?: 0.0
    val parsedPrice = priceText.toDoubleOrNull() ?: 0.0
    val parsedMinLot = minLotText.toDoubleOrNull()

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
            Text("Publish Bulk Buyer Demand", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Tell Kenyan farmers and cooperatives what you want to source in bulk, target county, and your indicative price in KSh.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("Demand headline (e.g., Need 20 tons Dry Maize)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("demand_title_input")
            )

            OutlinedTextField(
                value = cropName,
                onValueChange = { cropName = it; validationError = null },
                label = { Text("Crop / product (e.g., Hass Avocado, Pishori Rice)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("demand_crop_input")
            )

            Text("Category", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProduceCategory.entries) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) }
                    )
                }
            }

            OutlinedTextField(
                value = targetCounty,
                onValueChange = { targetCounty = it; validationError = null },
                label = { Text("Delivery county / hub (e.g., Nairobi, Nakuru)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("demand_county_input")
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(KenyanRegions.counties) { county ->
                    FilterChip(
                        selected = targetCounty.equals(county, ignoreCase = true),
                        onClick = { targetCounty = county; validationError = null },
                        label = { Text(county) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it; validationError = null },
                    label = { Text("Volume ($unit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("demand_qty_input")
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it; validationError = null },
                    label = { Text("Offer / $unit") },
                    prefix = { Text("KSh ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("demand_price_input")
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DemandUnits.forEach { preset ->
                    FilterChip(
                        selected = unit.equals(preset, ignoreCase = true),
                        onClick = { unit = preset },
                        label = { Text(preset) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minLotText,
                    onValueChange = { minLotText = it },
                    label = { Text("Min lot (opt.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it; validationError = null },
                    label = { Text("Delivery window") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("demand_deadline_input")
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Moisture, grading, packing & pickup notes (optional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (parsedQty > 0 && parsedPrice > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Indicative Total Budget", style = MaterialTheme.typography.labelMedium)
                        Text(
                            formatKes(parsedQty * parsedPrice),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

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
                        title.trim().length < 2 -> validationError = "Enter a demand headline."
                        cropName.trim().length < 2 -> validationError = "Enter the crop or product name."
                        targetCounty.trim().length < 2 -> validationError = "Select or enter the delivery county."
                        parsedQty <= 0.0 -> validationError = "Enter a target bulk volume above 0."
                        parsedPrice <= 0.0 -> validationError = "Enter your indicative offer price in KSh."
                        deadline.trim().length < 2 -> validationError = "Enter a delivery window or deadline."
                        else -> onPublish(
                            title,
                            cropName,
                            category,
                            targetCounty,
                            parsedQty,
                            unit,
                            parsedPrice,
                            parsedMinLot,
                            deadline,
                            notes
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_bulk_demand_button")
            ) {
                Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isBusy) "Publishing..." else "Publish Bulk Demand")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfferSupplySheet(
    demand: BulkDemand,
    defaultCounty: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (offeredQuantity: Double, offeredPricePerUnitKes: Double, county: String, notes: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialQty = demand.minLotSize?.takeIf { it > 0 } ?: demand.requiredQuantity
    var qtyText by remember { mutableStateOf(formatNumber(initialQty).replace(",", "")) }
    var priceText by remember { mutableStateOf(formatNumber(demand.offeredPricePerUnitKes).replace(",", "")) }
    var county by remember { mutableStateOf(defaultCounty.ifBlank { demand.targetCounty }) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedQty = qtyText.toDoubleOrNull() ?: 0.0
    val parsedPrice = priceText.toDoubleOrNull() ?: 0.0
    val estTotal = parsedQty * parsedPrice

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
            Text("Offer Supply", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Responding to ${demand.investorName}: ${demand.title} (${formatNumber(demand.requiredQuantity)} ${demand.unit})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it; validationError = null },
                    label = { Text("Your volume (${demand.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("supply_offer_qty_input")
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it; validationError = null },
                    label = { Text("Rate / ${demand.unit}") },
                    prefix = { Text("KSh ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("supply_offer_price_input")
                )
            }

            OutlinedTextField(
                value = county,
                onValueChange = { county = it; validationError = null },
                label = { Text("Your county / loading point") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("supply_offer_county_input")
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Harvest readiness, grading & delivery terms (optional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (estTotal > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Estimated Offer Value", style = MaterialTheme.typography.labelMedium)
                        Text(
                            formatKes(estTotal),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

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
                        parsedPrice <= 0.0 -> validationError = "Enter a valid price in KSh."
                        county.trim().length < 2 -> validationError = "Enter your county of origin."
                        else -> onSubmit(parsedQty, parsedPrice, county, notes)
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_supply_offer_button")
            ) {
                Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isBusy) "Sending..." else "Send Supply Offer")
            }
        }
    }
}
