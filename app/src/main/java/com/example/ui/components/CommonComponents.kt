package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AgreementStatus
import com.example.data.ExportCampaign
import com.example.data.PartnershipAgreement
import com.example.data.ProduceCategory
import com.example.data.TargetMarket
import com.example.data.decodePhotoBase64
import java.text.NumberFormat
import java.util.Locale

const val USD_TO_KES_INDICATIVE = 129.0

fun formatKes(amount: Double): String {
    val formatter = NumberFormat.getIntegerInstance(Locale.US)
    val rounded = kotlin.math.round(amount).toLong()
    return if (amount % 1.0 == 0.0 || amount >= 100.0) {
        "KSh ${formatter.format(rounded)}"
    } else {
        String.format(Locale.US, "KSh %,.2f", amount)
    }
}

fun formatUsd(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale.US)
    formatter.maximumFractionDigits = if (amount >= 100.0 && amount % 1.0 == 0.0) 0 else 2
    return formatter.format(amount)
}

fun formatNumber(value: Double): String {
    return if (value % 1.0 == 0.0) {
        NumberFormat.getIntegerInstance(Locale.US).format(value.toLong())
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}

@Composable
fun AgrilinkAsyncImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun ProducePhotoImage(
    photoBase64: String?,
    category: ProduceCategory,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val fallbackRes = if (category == ProduceCategory.COFFEE_TEA || category == ProduceCategory.GRAINS) {
        R.drawable.img_hero_harvest
    } else {
        R.drawable.img_produce_market
    }
    val photoBytes = remember(photoBase64) { decodePhotoBase64(photoBase64) }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(fallbackRes)
    } else {
        null
    }
    AsyncImage(
        model = photoBytes ?: fallbackRes,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun EditorialHeroBanner(
    @DrawableRes imageRes: Int,
    eyebrow: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    badgeText: String? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(186.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        AgrilinkAsyncImage(
            resId = imageRes,
            contentDescription = title,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.14f),
                            Color.Black.copy(alpha = 0.48f),
                            Color.Black.copy(alpha = 0.80f)
                        )
                    )
                )
        )
        if (badgeText != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondary,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp)
        ) {
            Text(
                text = eyebrow.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFFD88E),
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

fun shareExportBrochure(context: Context, campaign: ExportCampaign) {
    val market = TargetMarket.fromRaw(campaign.targetMarket)
    val certs = if (campaign.certifications.isEmpty()) "Available on request" else campaign.certifications.joinToString(", ")
    val brochureText = buildString {
        appendLine("AGRILINK KENYA — INTERNATIONAL EXPORT OFFER")
        appendLine("============================================")
        appendLine(campaign.title)
        appendLine()
        appendLine("Crop: ${campaign.cropName}")
        appendLine("Kenyan Origin: ${campaign.originRegion}, Kenya")
        appendLine("Exporter / Co-op: ${campaign.exporterName}")
        appendLine("Target Corridor: ${market.label} — ${market.primaryPort}")
        appendLine("Available Volume: ${formatNumber(campaign.volumeMt)} MT")
        appendLine("Indicative Price: ${formatUsd(campaign.fobPricePerMt)} / MT (${campaign.incoterm})")
        appendLine("Certifications: $certs")
        appendLine()
        appendLine(campaign.pitch)
        appendLine()
        append("Connect directly with this Kenyan exporter on Agrilink to request samples or schedule shipment from Mombasa / JKIA.")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Kenya Export Offer: ${campaign.title}")
        putExtra(Intent.EXTRA_TEXT, brochureText)
    }
    context.startActivity(Intent.createChooser(intent, "Share Export Brochure"))
}

fun sharePartnershipAgreement(context: Context, agreement: PartnershipAgreement) {
    val status = AgreementStatus.fromRaw(agreement.status)
    val summary = buildString {
        appendLine("AGRILINK KENYA — HARVEST PROFIT-SHARE AGREEMENT")
        appendLine("================================================")
        appendLine("Ref: #${agreement.id.take(6).uppercase()}")
        appendLine("Status: ${status.label}")
        appendLine("Farmer: ${agreement.farmerName} (${agreement.county} County)")
        appendLine("Crop: ${agreement.targetCrop} • ${formatNumber(agreement.acreage)} acres")
        appendLine()
        appendLine("Inputs Supplied: ${agreement.inputSummary}")
        appendLine("Input Value (to recover): ${formatKes(agreement.inputValueKes)}")
        appendLine("Committed Harvest: ${formatNumber(agreement.expectedHarvestQty)} ${agreement.harvestUnit} (${agreement.expectedHarvestWindow})")
        appendLine("Profit-Share Split: ${agreement.farmerProfitSharePct}% Farmer / ${agreement.partnerProfitSharePct}% Agrilink")
        if (agreement.deliveredHarvestQty != null) {
            appendLine("Delivered Harvest: ${formatNumber(agreement.deliveredHarvestQty)} ${agreement.harvestUnit}")
        }
        if (agreement.grossSaleKes != null) {
            appendLine("Gross Market Sale: ${formatKes(agreement.grossSaleKes)}")
            appendLine("Farmer Net Profit Share: ${formatKes(agreement.farmerNetShareKes ?: 0.0)}")
            appendLine("Agrilink Net Profit Share: ${formatKes(agreement.partnerNetShareKes ?: 0.0)}")
        }
        appendLine()
        appendLine("Signed by: ${agreement.signedByName}")
        append("Record generated on Agrilink Kenya (informal partnership record; keep for seasonal reconciliation).")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Agrilink Agreement: ${agreement.targetCrop}")
        putExtra(Intent.EXTRA_TEXT, summary)
    }
    context.startActivity(Intent.createChooser(intent, "Share Partnership Agreement"))
}
