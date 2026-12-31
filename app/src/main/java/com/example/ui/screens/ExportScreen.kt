package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CampaignStatus
import com.example.data.ExportCampaign
import com.example.data.ExportCorridor
import com.example.data.ExportCorridors
import com.example.data.Incoterm
import com.example.data.KenyanRegions
import com.example.data.TargetMarket
import com.example.ui.UiState
import com.example.ui.components.EditorialHeroBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.USD_TO_KES_INDICATIVE
import com.example.ui.components.formatKes
import com.example.ui.components.formatNumber
import com.example.ui.components.formatUsd
import com.example.ui.components.shareExportBrochure

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    liveCampaignsState: UiState<List<ExportCampaign>>,
    myCampaignsState: UiState<List<ExportCampaign>>,
    currentUserId: String,
    defaultRegion: String,
    isBusy: Boolean,
    onCreateCampaign: (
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
    ) -> Unit,
    onSendInquiry: (
        campaign: ExportCampaign,
        volumeMt: Double,
        destinationPort: String,
        notes: String,
        onDone: () -> Unit
    ) -> Unit,
    onUpdateCampaignStatus: (String, CampaignStatus) -> Unit
) {
    val context = LocalContext.current
    var showCreateSheet by remember { mutableStateOf(false) }
    var inquiryTarget by remember { mutableStateOf<ExportCampaign?>(null) }
    var selectedMarketFilter by remember { mutableStateOf<TargetMarket?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_export_campaign_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Launch export campaign")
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
                EditorialHeroBanner(
                    imageRes = R.drawable.img_global_export,
                    eyebrow = "Kenya Global Export Hub",
                    title = "Export Kenyan Crops Worldwide",
                    subtitle = "From Mombasa Port & JKIA to EU, Middle East, UK & Asia buyers with shareable brochures.",
                    badgeText = "EX-MOMBASA • JKIA"
                )
            }

            item {
                Text(
                    text = "Kenya Export Corridors",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(ExportCorridors.all, key = { it.market.name }) { corridor ->
                        CorridorCard(corridor = corridor)
                    }
                }
            }

            // My campaigns section if user has any drafts/owned campaigns
            val myList = (myCampaignsState as? UiState.Success)?.data.orEmpty()
            if (myList.isNotEmpty()) {
                item {
                    Text(
                        text = "Your Export Campaigns",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                items(myList, key = { "my_${it.id}" }) { campaign ->
                    ExportCampaignCard(
                        campaign = campaign,
                        isOwner = true,
                        onShare = { shareExportBrochure(context, campaign) },
                        onInquire = {},
                        onPublish = { onUpdateCampaignStatus(campaign.id, CampaignStatus.LIVE) },
                        onMarkShipped = { onUpdateCampaignStatus(campaign.id, CampaignStatus.SHIPPED) }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Global Showcase",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedMarketFilter == null,
                            onClick = { selectedMarketFilter = null },
                            label = { Text("All Markets") }
                        )
                    }
                    items(TargetMarket.entries) { m ->
                        FilterChip(
                            selected = selectedMarketFilter == m,
                            onClick = { selectedMarketFilter = m },
                            label = { Text(m.label) }
                        )
                    }
                }
            }

            when (liveCampaignsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }
                    }
                }

                is UiState.Error -> {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Public,
                            title = "Export hub unavailable",
                            message = liveCampaignsState.message
                        )
                    }
                }

                is UiState.Success -> {
                    val filtered = liveCampaignsState.data.filter {
                        selectedMarketFilter == null || it.targetMarket == selectedMarketFilter?.name
                    }
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Public,
                                title = "No live export offers yet",
                                message = "Publish a Kenyan export pitch from Mombasa Port or JKIA and share ready-made trade brochures with overseas importers.",
                                actionLabel = "Launch Export Campaign",
                                onAction = { showCreateSheet = true }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { campaign ->
                            ExportCampaignCard(
                                campaign = campaign,
                                isOwner = campaign.ownerId == currentUserId,
                                onShare = { shareExportBrochure(context, campaign) },
                                onInquire = { inquiryTarget = campaign },
                                onPublish = { onUpdateCampaignStatus(campaign.id, CampaignStatus.LIVE) },
                                onMarkShipped = { onUpdateCampaignStatus(campaign.id, CampaignStatus.SHIPPED) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateExportCampaignSheet(
            defaultRegion = defaultRegion,
            isBusy = isBusy,
            onDismiss = { showCreateSheet = false },
            onSubmit = { title, crop, origin, market, vol, price, incoterm, pitch, certs, live ->
                onCreateCampaign(title, crop, origin, market, vol, price, incoterm, pitch, certs, live) {
                    showCreateSheet = false
                }
            }
        )
    }

    inquiryTarget?.let { campaign ->
        ExportInquirySheet(
            campaign = campaign,
            isBusy = isBusy,
            onDismiss = { inquiryTarget = null },
            onSubmit = { volMt, port, notes ->
                onSendInquiry(campaign, volMt, port, notes) {
                    inquiryTarget = null
                }
            }
        )
    }
}

@Composable
private fun CorridorCard(corridor: ExportCorridor) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.width(248.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(corridor.market.label, style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = corridor.market.primaryPort,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = corridor.hotCrops,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = corridor.transitDays,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Needs: ${corridor.requiredCerts.joinToString(", ")}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExportCampaignCard(
    campaign: ExportCampaign,
    isOwner: Boolean,
    onShare: () -> Unit,
    onInquire: () -> Unit,
    onPublish: () -> Unit,
    onMarkShipped: () -> Unit
) {
    val market = TargetMarket.fromRaw(campaign.targetMarket)
    val status = CampaignStatus.fromRaw(campaign.status)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("export_card_${campaign.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = market.label,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        icon = Icons.Filled.Public
                    )
                    StatusPill(
                        text = status.label,
                        containerColor = when (status) {
                            CampaignStatus.LIVE -> MaterialTheme.colorScheme.secondaryContainer
                            CampaignStatus.SHIPPED -> MaterialTheme.colorScheme.tertiaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = when (status) {
                            CampaignStatus.LIVE -> MaterialTheme.colorScheme.onSecondaryContainer
                            CampaignStatus.SHIPPED -> MaterialTheme.colorScheme.onTertiaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Text(
                    text = campaign.incoterm,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(text = campaign.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${campaign.cropName} • ${campaign.originRegion} • ${campaign.exporterName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(text = campaign.pitch, style = MaterialTheme.typography.bodyMedium)

            if (campaign.certifications.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    campaign.certifications.forEach { cert ->
                        StatusPill(
                            text = cert,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            icon = Icons.Filled.CheckCircle
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Volume", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${formatNumber(campaign.volumeMt)} MT", style = MaterialTheme.typography.titleSmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Indicative ${campaign.incoterm}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${formatUsd(campaign.fobPricePerMt)} / MT",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "≈ ${formatKes(campaign.fobPricePerMt * USD_TO_KES_INDICATIVE)} / MT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_brochure_${campaign.id}")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Pitch")
                }
                if (isOwner) {
                    if (status == CampaignStatus.DRAFT) {
                        Button(onClick = onPublish, modifier = Modifier.weight(1f)) {
                            Text("Publish Live")
                        }
                    } else if (status == CampaignStatus.LIVE) {
                        Button(onClick = onMarkShipped, modifier = Modifier.weight(1f)) {
                            Text("Mark Shipped")
                        }
                    }
                } else {
                    Button(
                        onClick = onInquire,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_inquiry_${campaign.id}")
                    ) {
                        Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Inquire")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreateExportCampaignSheet(
    defaultRegion: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        cropName: String,
        originRegion: String,
        targetMarket: TargetMarket,
        volumeMt: Double,
        fobPricePerMt: Double,
        incoterm: Incoterm,
        pitch: String,
        certifications: List<String>,
        publishLive: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var cropName by remember { mutableStateOf("") }
    var originRegion by remember { mutableStateOf(defaultRegion) }
    var market by remember { mutableStateOf(TargetMarket.EUROPE) }
    var volumeText by remember { mutableStateOf("18") }
    var priceText by remember { mutableStateOf("") }
    var incoterm by remember { mutableStateOf(Incoterm.FOB) }
    var pitch by remember { mutableStateOf("") }
    val selectedCerts = remember { mutableStateListOf("KEPHIS Phytosanitary") }
    var publishLive by remember { mutableStateOf(true) }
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
            Text("Launch Export Campaign", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Create a global buyer pitch and export brochure in seconds.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; errorText = null },
                label = { Text("Campaign headline (e.g., Nyeri AA Arabica Lot)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_title_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = cropName,
                    onValueChange = { cropName = it; errorText = null },
                    label = { Text("Crop") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = originRegion,
                    onValueChange = { originRegion = it; errorText = null },
                    label = { Text("Origin county") },
                    placeholder = { Text("Murang'a") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(KenyanRegions.counties) { county ->
                    FilterChip(
                        selected = originRegion.equals(county, ignoreCase = true),
                        onClick = { originRegion = county; errorText = null },
                        label = { Text(county) }
                    )
                }
            }

            Text("Target Market Corridor", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TargetMarket.entries) { m ->
                    FilterChip(
                        selected = market == m,
                        onClick = { market = m },
                        label = { Text(m.label) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = volumeText,
                    onValueChange = { volumeText = it },
                    label = { Text("Volume (MT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("USD / MT") },
                    supportingText = {
                        val parsed = priceText.toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) {
                            Text("≈ ${formatKes(parsed * USD_TO_KES_INDICATIVE)} / MT")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Incoterm", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Incoterm.entries) { term ->
                    FilterChip(
                        selected = incoterm == term,
                        onClick = { incoterm = term },
                        label = { Text(term.label) }
                    )
                }
            }

            Text("Export Certifications Ready", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ExportCorridors.certificationOptions.forEach { cert ->
                    val selected = selectedCerts.contains(cert)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (selected) selectedCerts.remove(cert) else selectedCerts.add(cert)
                        },
                        label = { Text(cert) }
                    )
                }
            }

            OutlinedTextField(
                value = pitch,
                onValueChange = { pitch = it; errorText = null },
                label = { Text("International buyer pitch & quality highlights") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_pitch_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Publish Live Immediately", style = MaterialTheme.typography.titleSmall)
                    Text("Visible to all signed-in international buyers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = publishLive, onCheckedChange = { publishLive = it })
            }

            if (errorText != null) {
                Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val vol = volumeText.toDoubleOrNull() ?: 0.0
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    when {
                        title.trim().length < 2 -> errorText = "Enter a campaign headline."
                        cropName.trim().length < 2 -> errorText = "Enter the crop name."
                        originRegion.trim().length < 2 -> errorText = "Enter the Kenyan origin county."
                        vol <= 0.0 -> errorText = "Enter a valid volume in MT."
                        price <= 0.0 -> errorText = "Enter a valid USD price per MT."
                        pitch.trim().length < 5 -> errorText = "Write a brief marketing pitch."
                        else -> onSubmit(
                            title, cropName, originRegion, market, vol, price, incoterm,
                            pitch, selectedCerts.toList(), publishLive
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("publish_export_campaign_button")
            ) {
                Text(if (publishLive) "Publish Global Campaign" else "Save Draft")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportInquirySheet(
    campaign: ExportCampaign,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (volumeMt: Double, destinationPort: String, notes: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val market = TargetMarket.fromRaw(campaign.targetMarket)
    var volText by remember { mutableStateOf(formatNumber(campaign.volumeMt)) }
    var port by remember { mutableStateOf(market.primaryPort) }
    var notes by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val vol = volText.toDoubleOrNull() ?: 0.0

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Send Export Inquiry", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "${campaign.title} • ${formatUsd(campaign.fobPricePerMt)}/MT (${campaign.incoterm}) • ≈ ${formatKes(campaign.fobPricePerMt * USD_TO_KES_INDICATIVE)}/MT",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = volText,
                onValueChange = { volText = it; errorText = null },
                label = { Text("Requested volume (MT)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = port,
                onValueChange = { port = it; errorText = null },
                label = { Text("Destination port") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Sample request / shipment schedule") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            if (errorText != null) {
                Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    when {
                        vol <= 0.0 -> errorText = "Enter a valid volume in MT."
                        port.trim().length < 2 -> errorText = "Enter destination port."
                        else -> onSubmit(vol, port, notes)
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    if (vol > 0) "Send Inquiry • ${formatUsd(vol * campaign.fobPricePerMt)}"
                    else "Send Inquiry"
                )
            }
        }
    }
}
