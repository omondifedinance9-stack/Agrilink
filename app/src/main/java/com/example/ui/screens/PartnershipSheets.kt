package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.AgreementStatus
import com.example.data.KenyanRegions
import com.example.data.PartnershipAgreement
import com.example.data.PartnershipCheckoutDraft
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatKes
import com.example.ui.components.formatNumber
import java.util.Locale

private val ProfitShareSplits = listOf(60, 70, 75, 80)
private val QuickCrops = listOf("Maize", "Hass Avocado", "Tomato", "French Beans", "Coffee", "Rice", "Potato")
private val QuickHarvestUnits = listOf("90 kg bag", "kg", "crate", "debe", "ton")

private fun encodeStrokes(strokes: List<List<Offset>>): String? {
    if (strokes.isEmpty()) return null
    val builder = StringBuilder()
    for (stroke in strokes) {
        if (stroke.size < 2) continue
        if (builder.isNotEmpty()) builder.append(';')
        val step = (stroke.size / 40).coerceAtLeast(1)
        var first = true
        var i = 0
        while (i < stroke.size) {
            val pt = stroke[i]
            if (!first) builder.append(' ')
            builder.append(
                String.format(
                    Locale.US,
                    "%.3f,%.3f",
                    pt.x.coerceIn(0f, 1f),
                    pt.y.coerceIn(0f, 1f)
                )
            )
            first = false
            i += step
        }
        if (builder.length > 35_000) break
    }
    return builder.toString().takeIf { it.isNotBlank() }?.take(35_000)
}

private fun decodeStrokes(encoded: String?): List<List<Offset>> {
    if (encoded.isNullOrBlank()) return emptyList()
    return encoded.split(';').mapNotNull { strokeStr ->
        val pts = strokeStr.trim().split(' ').mapNotNull { pair ->
            val parts = pair.split(',')
            if (parts.size != 2) return@mapNotNull null
            val x = parts[0].toFloatOrNull() ?: return@mapNotNull null
            val y = parts[1].toFloatOrNull() ?: return@mapNotNull null
            Offset(x, y)
        }
        pts.takeIf { it.size >= 2 }
    }
}

@Composable
private fun SignaturePad(
    strokes: MutableList<List<Offset>>,
    modifier: Modifier = Modifier
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val inkColor = MaterialTheme.colorScheme.primary
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Draw,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Draw your signature", style = MaterialTheme.typography.labelLarge)
            }
            TextButton(
                onClick = {
                    strokes.clear()
                    activeStroke = emptyList()
                }
            ) {
                Text("Clear")
            }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(14.dp))
                .onSizeChanged { boxSize = it }
                .pointerInput(boxSize) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            if (boxSize.width > 0 && boxSize.height > 0) {
                                activeStroke = listOf(
                                    Offset(
                                        (offset.x / boxSize.width).coerceIn(0f, 1f),
                                        (offset.y / boxSize.height).coerceIn(0f, 1f)
                                    )
                                )
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            if (boxSize.width > 0 && boxSize.height > 0) {
                                val nx = (change.position.x / boxSize.width).coerceIn(0f, 1f)
                                val ny = (change.position.y / boxSize.height).coerceIn(0f, 1f)
                                activeStroke = activeStroke + Offset(nx, ny)
                            }
                        },
                        onDragEnd = {
                            if (activeStroke.size >= 2) {
                                strokes.add(activeStroke)
                            }
                            activeStroke = emptyList()
                        },
                        onDragCancel = {
                            activeStroke = emptyList()
                        }
                    )
                }
                .testTag("signature_pad_canvas")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (strokes.isEmpty() && activeStroke.isEmpty()) {
                    Text(
                        text = "Sign here with your finger",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baselineY = size.height * 0.78f
                    drawLine(
                        color = borderColor,
                        start = Offset(24f, baselineY),
                        end = Offset(size.width - 24f, baselineY),
                        strokeWidth = 2f
                    )
                    val all = if (activeStroke.size >= 2) strokes + listOf(activeStroke) else strokes
                    all.forEach { stroke ->
                        val path = Path().apply {
                            moveTo(stroke.first().x * size.width, stroke.first().y * size.height)
                            for (i in 1 until stroke.size) {
                                lineTo(stroke[i].x * size.width, stroke[i].y * size.height)
                            }
                        }
                        drawPath(
                            path = path,
                            color = inkColor,
                            style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SignaturePreview(
    encodedStrokes: String?,
    tint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val decoded = remember(encodedStrokes) { decodeStrokes(encodedStrokes) }
    if (decoded.isEmpty()) return
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
    ) {
        decoded.forEach { stroke ->
            val path = Path().apply {
                moveTo(stroke.first().x * size.width, stroke.first().y * size.height)
                for (i in 1 until stroke.size) {
                    lineTo(stroke[i].x * size.width, stroke[i].y * size.height)
                }
            }
            drawPath(
                path = path,
                color = tint,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PartnershipAgreementSheet(
    draft: PartnershipCheckoutDraft,
    defaultFarmerName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSignAndSubmit: (
        county: String,
        targetCrop: String,
        acreage: Double,
        expectedHarvestQty: Double,
        harvestUnit: String,
        expectedHarvestWindow: String,
        farmerProfitSharePct: Int,
        signedByName: String,
        signatureStrokes: String?,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val totalInputValueKes = remember(draft) { draft.items.sumOf { it.item.unitPriceKes * it.quantity } }
    val inferredCrop = remember(draft) {
        draft.items.firstOrNull()?.item?.suitableCrops?.firstOrNull() ?: "Maize"
    }

    var county by remember { mutableStateOf(draft.deliveryRegion) }
    var targetCrop by remember { mutableStateOf(inferredCrop) }
    var acreageText by remember { mutableStateOf("1") }
    var expectedQtyText by remember { mutableStateOf("15") }
    var harvestUnit by remember { mutableStateOf("90 kg bag") }
    var expectedWindow by remember { mutableStateOf("Next Harvest (3–4 months)") }
    var farmerSharePct by remember { mutableIntStateOf(70) }
    var estPriceText by remember { mutableStateOf("3200") }
    var signedByName by remember { mutableStateOf(defaultFarmerName) }
    var termsAccepted by remember { mutableStateOf(false) }
    val signatureStrokes = remember { mutableStateListOf<List<Offset>>() }
    var errorText by remember { mutableStateOf<String?>(null) }

    val partnerSharePct = 100 - farmerSharePct
    val estQty = expectedQtyText.toDoubleOrNull() ?: 0.0
    val estUnitPrice = estPriceText.toDoubleOrNull() ?: 0.0
    val estGrossSale = estQty * estUnitPrice
    val estNetProfit = (estGrossSale - totalInputValueKes).coerceAtLeast(0.0)
    val estFarmerShare = estNetProfit * farmerSharePct / 100.0
    val estPartnerShare = estNetProfit * partnerSharePct / 100.0

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Handshake,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text("Harvest Profit-Share Agreement", style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                text = "Receive certified inputs now, deliver your harvest to Agrilink for marketing, recover the input cost first, and split the remaining net profit.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Inputs summary card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Inputs Supplied Under Partnership",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    draft.items.forEach { entry ->
                        Text(
                            text = "• ${entry.quantity}× ${entry.item.name} (${formatKes(entry.item.unitPriceKes * entry.quantity)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Total Input Value to Recover: ${formatKes(totalInputValueKes)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            OutlinedTextField(
                value = targetCrop,
                onValueChange = { targetCrop = it; errorText = null },
                label = { Text("Crop committed for marketing") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QuickCrops) { crop ->
                    FilterChip(
                        selected = targetCrop.equals(crop, ignoreCase = true),
                        onClick = { targetCrop = crop; errorText = null },
                        label = { Text(crop) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = county,
                    onValueChange = { county = it; errorText = null },
                    label = { Text("County") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = acreageText,
                    onValueChange = { acreageText = it; errorText = null },
                    label = { Text("Acreage") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.7f)
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(KenyanRegions.counties) { c ->
                    FilterChip(
                        selected = county.equals(c, ignoreCase = true),
                        onClick = { county = c; errorText = null },
                        label = { Text(c) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = expectedQtyText,
                    onValueChange = { expectedQtyText = it; errorText = null },
                    label = { Text("Est. harvest qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = harvestUnit,
                    onValueChange = { harvestUnit = it; errorText = null },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QuickHarvestUnits) { unit ->
                    FilterChip(
                        selected = harvestUnit.equals(unit, ignoreCase = true),
                        onClick = { harvestUnit = unit },
                        label = { Text(unit) }
                    )
                }
            }
            OutlinedTextField(
                value = expectedWindow,
                onValueChange = { expectedWindow = it; errorText = null },
                label = { Text("Expected harvest window") },
                placeholder = { Text("e.g., Aug–Sep 2027") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider()

            Text("Profit-Share Split (Farmer / Agrilink)", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProfitShareSplits) { split ->
                    FilterChip(
                        selected = farmerSharePct == split,
                        onClick = { farmerSharePct = split },
                        label = { Text("$split% / ${100 - split}%") },
                        modifier = Modifier.testTag("profit_split_$split")
                    )
                }
            }

            OutlinedTextField(
                value = estPriceText,
                onValueChange = { estPriceText = it },
                label = { Text("Est. market price per $harvestUnit (KSh, optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (estGrossSale > 0.0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Estimated Profit-Share Projection", style = MaterialTheme.typography.labelLarge)
                        ProjectionRow("Estimated gross sale", formatKes(estGrossSale))
                        ProjectionRow("Less input cost recovery", "− ${formatKes(totalInputValueKes)}")
                        ProjectionRow("Estimated net profit", formatKes(estNetProfit), bold = true)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        ProjectionRow("Farmer share ($farmerSharePct%)", formatKes(estFarmerShare), bold = true)
                        ProjectionRow("Agrilink marketing share ($partnerSharePct%)", formatKes(estPartnerShare))
                    }
                }
            }

            // Terms block
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Key Agreement Terms", style = MaterialTheme.typography.labelLarge)
                    Text("1. Certified inputs listed above are supplied in kind for the committed crop (zero cash interest or loan origination).", style = MaterialTheme.typography.bodySmall)
                    Text("2. At harvest, the farmer delivers the committed produce to Agrilink for local or export marketing.", style = MaterialTheme.typography.bodySmall)
                    Text("3. Gross sales first recover the input value (${formatKes(totalInputValueKes)}); remaining net profit is split $farmerSharePct% Farmer / $partnerSharePct% Agrilink.", style = MaterialTheme.typography.bodySmall)
                    Text("4. Digital partnership record only — not a bank/loan contract.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { termsAccepted = !termsAccepted; errorText = null }
            ) {
                Checkbox(
                    checked = termsAccepted,
                    onCheckedChange = { termsAccepted = it; errorText = null },
                    modifier = Modifier.testTag("agreement_terms_checkbox")
                )
                Text(
                    text = "I have read and agree to return my harvest for marketing under this $farmerSharePct% / $partnerSharePct% profit-share partnership.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            OutlinedTextField(
                value = signedByName,
                onValueChange = { signedByName = it; errorText = null },
                label = { Text("Typed full name (confirmation)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("agreement_signer_name_input")
            )

            SignaturePad(strokes = signatureStrokes)

            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val acreage = acreageText.toDoubleOrNull() ?: 0.0
                    val expQty = expectedQtyText.toDoubleOrNull() ?: 0.0
                    when {
                        targetCrop.trim().length < 2 -> errorText = "Enter your target crop."
                        county.trim().length < 2 -> errorText = "Enter your county."
                        acreage <= 0.0 -> errorText = "Enter a valid acreage above 0."
                        expQty <= 0.0 -> errorText = "Enter an expected harvest quantity."
                        expectedWindow.trim().length < 2 -> errorText = "Enter the expected harvest window."
                        !termsAccepted -> errorText = "Please accept the partnership agreement terms."
                        signedByName.trim().length < 2 -> errorText = "Enter your full name to sign."
                        else -> {
                            onSignAndSubmit(
                                county,
                                targetCrop,
                                acreage,
                                expQty,
                                harvestUnit.ifBlank { "kg" },
                                expectedWindow,
                                farmerSharePct,
                                signedByName,
                                encodeStrokes(signatureStrokes.toList()),
                                draft.notes
                            )
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_and_submit_agreement_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Sign & Submit Inputs • ${formatKes(totalInputValueKes)}")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PartnershipAgreementCard(
    agreement: PartnershipAgreement,
    onShare: () -> Unit,
    onRecordDelivery: () -> Unit,
    onSettle: () -> Unit,
    onCancel: () -> Unit
) {
    val status = AgreementStatus.fromRaw(agreement.status)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("agreement_card_${agreement.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = "${agreement.farmerProfitSharePct}/${agreement.partnerProfitSharePct} Split",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        icon = Icons.Filled.Handshake
                    )
                    StatusPill(
                        text = status.label,
                        containerColor = when (status) {
                            AgreementStatus.SETTLED -> MaterialTheme.colorScheme.primaryContainer
                            AgreementStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
                            AgreementStatus.HARVEST_DELIVERED -> MaterialTheme.colorScheme.tertiaryContainer
                            AgreementStatus.SIGNED -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = when (status) {
                            AgreementStatus.SETTLED -> MaterialTheme.colorScheme.onPrimaryContainer
                            AgreementStatus.CANCELLED -> MaterialTheme.colorScheme.onErrorContainer
                            AgreementStatus.HARVEST_DELIVERED -> MaterialTheme.colorScheme.onTertiaryContainer
                            AgreementStatus.SIGNED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Text(
                    text = "#${agreement.id.take(6).uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${agreement.targetCrop} • ${agreement.county}",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Inputs: ${agreement.inputSummary}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ProjectionRow("Inputs to recover", formatKes(agreement.inputValueKes), bold = true)
                    ProjectionRow(
                        "Committed harvest",
                        "${formatNumber(agreement.expectedHarvestQty)} ${agreement.harvestUnit} (${formatNumber(agreement.acreage)} ac)"
                    )
                    ProjectionRow("Harvest window", agreement.expectedHarvestWindow)
                    if (agreement.deliveredHarvestQty != null) {
                        ProjectionRow(
                            "Delivered harvest",
                            "${formatNumber(agreement.deliveredHarvestQty)} ${agreement.harvestUnit}",
                            bold = true
                        )
                    }
                    if (agreement.grossSaleKes != null) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        ProjectionRow("Gross market sale", formatKes(agreement.grossSaleKes))
                        ProjectionRow("Farmer share (${agreement.farmerProfitSharePct}%)", formatKes(agreement.farmerNetShareKes ?: 0.0), bold = true)
                        ProjectionRow("Agrilink share (${agreement.partnerProfitSharePct}%)", formatKes(agreement.partnerNetShareKes ?: 0.0))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Signed by ${agreement.signedByName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!agreement.signatureStrokes.isNullOrBlank()) {
                    SignaturePreview(
                        encodedStrokes = agreement.signatureStrokes,
                        modifier = Modifier
                            .width(96.dp)
                            .height(34.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
                when (status) {
                    AgreementStatus.SIGNED -> {
                        Button(
                            onClick = onRecordDelivery,
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Text("Record Harvest")
                        }
                    }
                    AgreementStatus.HARVEST_DELIVERED -> {
                        Button(
                            onClick = onSettle,
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Text("Settle Profit")
                        }
                    }
                    else -> Unit
                }
            }
            if (status == AgreementStatus.SIGNED) {
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Cancel Agreement", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MyAgreementsSheet(
    agreementsState: UiState<List<PartnershipAgreement>>,
    onDismiss: () -> Unit,
    onShare: (PartnershipAgreement) -> Unit,
    onRecordDelivery: (PartnershipAgreement) -> Unit,
    onSettle: (PartnershipAgreement) -> Unit,
    onCancel: (String) -> Unit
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
            Text("My Profit-Share Agreements", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Signed input-for-harvest partnerships synced with your account.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            when (agreementsState) {
                is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                is UiState.Error -> EmptyStateCard(
                    icon = Icons.Filled.Handshake,
                    title = "Could not load agreements",
                    message = agreementsState.message
                )
                is UiState.Success -> {
                    if (agreementsState.data.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Filled.Agriculture,
                            title = "No signed agreements yet",
                            message = "Choose Harvest Profit-Share when ordering farm inputs to review terms, pick a profit split, and sign."
                        )
                    } else {
                        agreementsState.data.forEach { agreement ->
                            PartnershipAgreementCard(
                                agreement = agreement,
                                onShare = { onShare(agreement) },
                                onRecordDelivery = { onRecordDelivery(agreement) },
                                onSettle = { onSettle(agreement) },
                                onCancel = { onCancel(agreement.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordHarvestDeliverySheet(
    agreement: PartnershipAgreement,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (deliveredQty: Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var qtyText by remember { mutableStateOf(formatNumber(agreement.expectedHarvestQty)) }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Record Harvest Delivery", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "${agreement.targetCrop} • Committed ${formatNumber(agreement.expectedHarvestQty)} ${agreement.harvestUnit}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = qtyText,
                onValueChange = { qtyText = it; errorText = null },
                label = { Text("Actual delivered quantity (${agreement.harvestUnit})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (errorText != null) {
                Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val qty = qtyText.toDoubleOrNull() ?: 0.0
                    if (qty <= 0.0) errorText = "Enter a valid quantity above 0."
                    else onSubmit(qty)
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Confirm Harvest Delivered")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettleAgreementSheet(
    agreement: PartnershipAgreement,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (grossSaleKes: Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var grossText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val gross = grossText.toDoubleOrNull() ?: 0.0
    val net = (gross - agreement.inputValueKes).coerceAtLeast(0.0)
    val farmerShare = net * agreement.farmerProfitSharePct / 100.0
    val partnerShare = net * agreement.partnerProfitSharePct / 100.0

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Settle Profit Share", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Input cost to recover: ${formatKes(agreement.inputValueKes)} • Split ${agreement.farmerProfitSharePct}% / ${agreement.partnerProfitSharePct}%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = grossText,
                onValueChange = { grossText = it; errorText = null },
                label = { Text("Gross harvest market sale (KSh)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (gross > 0.0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ProjectionRow("Gross sale", formatKes(gross))
                        ProjectionRow("Input cost recovered", "− ${formatKes(agreement.inputValueKes)}")
                        ProjectionRow("Net profit", formatKes(net), bold = true)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        ProjectionRow("Farmer share (${agreement.farmerProfitSharePct}%)", formatKes(farmerShare), bold = true)
                        ProjectionRow("Agrilink share (${agreement.partnerProfitSharePct}%)", formatKes(partnerShare))
                    }
                }
            }
            if (errorText != null) {
                Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    if (gross <= 0.0) errorText = "Enter the gross harvest sale in KSh."
                    else onSubmit(gross)
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Record Final Settlement")
            }
        }
    }
}

@Composable
private fun ProjectionRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        )
    }
}
