package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.KenyanRegions
import com.example.data.MAX_PRODUCE_PHOTOS
import com.example.data.ProduceCategory
import com.example.data.ProduceGrade
import com.example.data.ProduceListing
import com.example.data.compressPhotoUriToBase64
import com.example.data.createTempCameraPhotoUri
import com.example.data.decodePhotoBase64
import com.example.ui.components.StatusPill
import com.example.ui.components.formatKes
import com.example.ui.components.formatNumber
import kotlinx.coroutines.launch

private val QuickUnits = listOf("kg", "90 kg bag", "crate", "debe", "bunch", "ton")
private val QuickQtyAdds = listOf(10, 50, 100)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ListProduceScreen(
    existingListing: ProduceListing? = null,
    defaultRegion: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (
        existingId: String?,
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
        photoBase64List: List<String>
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEditMode = existingListing != null

    var title by remember(existingListing?.id) { mutableStateOf(existingListing?.title.orEmpty()) }
    var category by remember(existingListing?.id) {
        mutableStateOf(ProduceCategory.fromRaw(existingListing?.category))
    }
    var region by remember(existingListing?.id) {
        mutableStateOf(existingListing?.region?.ifBlank { defaultRegion } ?: defaultRegion)
    }
    var priceText by remember(existingListing?.id) {
        mutableStateOf(existingListing?.pricePerUnit?.let { formatNumber(it).replace(",", "") }.orEmpty())
    }
    var unit by remember(existingListing?.id) { mutableStateOf(existingListing?.unit?.ifBlank { "kg" } ?: "kg") }
    var qtyText by remember(existingListing?.id) {
        mutableStateOf(existingListing?.availableQuantity?.let { formatNumber(it).replace(",", "") }.orEmpty())
    }
    var grade by remember(existingListing?.id) {
        mutableStateOf(ProduceGrade.fromRaw(existingListing?.grade))
    }
    var exportReady by remember(existingListing?.id) {
        mutableStateOf(existingListing?.exportReady ?: false)
    }
    var harvestWindow by remember(existingListing?.id) {
        mutableStateOf(existingListing?.harvestWindow ?: "Ready now")
    }
    var description by remember(existingListing?.id) {
        mutableStateOf(existingListing?.description.orEmpty())
    }

    val photos = remember(existingListing?.id) {
        mutableStateListOf<String>().apply {
            addAll(existingListing?.allPhotos().orEmpty().take(MAX_PRODUCE_PHOTOS))
        }
    }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val totalPhotosKb = remember(photos.toList()) {
        photos.sumOf { ((it.length * 3) / 4) / 1024 }
    }

    fun processUris(uris: List<Uri>) {
        val remaining = MAX_PRODUCE_PHOTOS - photos.size
        if (remaining <= 0 || uris.isEmpty()) return
        val batch = uris.take(remaining)
        isProcessingPhoto = true
        errorText = null
        scope.launch {
            var failedCount = 0
            var lastError: String? = null
            for (uri in batch) {
                val result = compressPhotoUriToBase64(context, uri)
                result.onSuccess { compressed ->
                    if (photos.size < MAX_PRODUCE_PHOTOS) {
                        photos.add(compressed.base64)
                    }
                }.onFailure { err ->
                    failedCount++
                    lastError = err.message
                }
            }
            if (failedCount > 0) {
                errorText = lastError ?: "Could not process $failedCount selected photo(s)."
            }
            isProcessingPhoto = false
        }
    }

    // Zero-permission camera capture via FileProvider
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captured ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (captured && uri != null) {
            processUris(listOf(uri))
        }
    }

    // Zero-permission multi-photo picker (used when 2+ slots remain)
    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_PRODUCE_PHOTOS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            processUris(uris)
        }
    }

    // Zero-permission single photo picker (safety fallback when only 1 slot remains)
    val singlePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            processUris(listOf(uri))
        }
    }

    fun launchCameraCapture() {
        if (photos.size >= MAX_PRODUCE_PHOTOS) {
            errorText = "Maximum of $MAX_PRODUCE_PHOTOS photos per listing."
            return
        }
        try {
            val uri = createTempCameraPhotoUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            pendingCameraUri = null
            errorText = "No camera app available on this device. Choose from Gallery instead."
        } catch (e: Exception) {
            pendingCameraUri = null
            errorText = e.message ?: "Could not open camera."
        }
    }

    fun launchBulkGallery() {
        val remaining = MAX_PRODUCE_PHOTOS - photos.size
        if (remaining <= 0) {
            errorText = "Maximum of $MAX_PRODUCE_PHOTOS photos per listing."
            return
        }
        val req = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        if (remaining >= 2) {
            multiPhotoPickerLauncher.launch(req)
        } else {
            singlePhotoPickerLauncher.launch(req)
        }
    }

    val parsedPrice = priceText.toDoubleOrNull() ?: 0.0
    val parsedQty = qtyText.toDoubleOrNull() ?: 0.0
    val totalLotValue = parsedPrice * parsedQty

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Edit Harvest Listing" else "List Produce",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("list_produce_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    if (errorText != null) {
                        Text(
                            text = errorText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Button(
                        onClick = {
                            when {
                                isProcessingPhoto -> errorText = "Please wait for your photo to finish preparing."
                                title.trim().length < 2 -> errorText = "Enter a crop title (at least 2 characters)."
                                region.trim().length < 2 -> errorText = "Select or enter your Kenyan county."
                                parsedPrice <= 0.0 -> errorText = "Enter a valid price above KSh 0."
                                qtyText.isBlank() || parsedQty < 0.0 -> errorText = "Enter your available quantity."
                                else -> onSave(
                                    existingListing?.id,
                                    title,
                                    category,
                                    description,
                                    region,
                                    parsedPrice,
                                    unit.trim().ifBlank { "kg" },
                                    parsedQty,
                                    grade,
                                    exportReady,
                                    harvestWindow,
                                    photos.toList()
                                )
                            }
                        },
                        enabled = !isBusy && !isProcessingPhoto,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_produce_listing_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(if (isEditMode) "Saving changes..." else "Publishing...")
                        } else {
                            Text(
                                text = if (isEditMode) "Save Harvest Changes"
                                else if (totalLotValue > 0) "Publish Listing • ${formatKes(totalLotValue)} lot"
                                else "Publish Listing",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // --- 1. BULK PRODUCE PHOTOS (CAMERA + MULTI-PICKER, UP TO 4) ---
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = if (photos.isEmpty()) {
                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (photos.isNotEmpty()) {
                        val coverBytes = remember(photos.firstOrNull()) { decodePhotoBase64(photos.firstOrNull()) }
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(204.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            ) {
                                AsyncImage(
                                    model = coverBytes,
                                    contentDescription = "Cover produce photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                StatusPill(
                                    text = "${photos.size} / $MAX_PRODUCE_PHOTOS photos • $totalPhotosKb KB",
                                    containerColor = Color.Black.copy(alpha = 0.68f),
                                    contentColor = Color.White,
                                    icon = Icons.Filled.CheckCircle,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                )
                                StatusPill(
                                    text = "Cover",
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    icon = Icons.Filled.Star,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                )
                                if (isProcessingPhoto) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = Color.White)
                                        }
                                    }
                                }
                            }

                            // Thumbnail strip with Cover selection & remove actions
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(photos.toList(), key = { idx, item -> "$idx-${item.hashCode()}" }) { index, b64 ->
                                    val thumbBytes = remember(b64) { decodePhotoBase64(b64) }
                                    val isCover = index == 0
                                    Box(
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (!isCover) {
                                                    val chosen = photos.removeAt(index)
                                                    photos.add(0, chosen)
                                                }
                                            }
                                            .testTag("photo_thumb_$index")
                                    ) {
                                        AsyncImage(
                                            model = thumbBytes,
                                            contentDescription = if (isCover) "Cover photo" else "Photo ${index + 1}. Tap to set as cover",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            color = if (isCover) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.65f),
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(4.dp)
                                        ) {
                                            Text(
                                                text = if (isCover) "Cover" else "Set",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { photos.removeAt(index) },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .testTag("remove_produce_photo_$index")
                                        ) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.92f),
                                                shape = CircleShape,
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Filled.Close,
                                                        contentDescription = "Remove photo ${index + 1}",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (photos.size < MAX_PRODUCE_PHOTOS) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { launchCameraCapture() },
                                        enabled = !isProcessingPhoto,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("take_more_photo_button")
                                    ) {
                                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Take Photo")
                                    }
                                    OutlinedButton(
                                        onClick = { launchBulkGallery() },
                                        enabled = !isProcessingPhoto,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("add_more_gallery_button")
                                    ) {
                                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add More")
                                    }
                                }
                            } else {
                                Text(
                                    text = "All $MAX_PRODUCE_PHOTOS bulk photo slots filled. Tap a thumbnail to make it the cover.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f))
                                .padding(horizontal = 20.dp, vertical = 28.dp)
                                .testTag("add_produce_photo_card")
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(60.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isProcessingPhoto) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(26.dp),
                                            strokeWidth = 2.5.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.AddAPhoto,
                                            contentDescription = "Add bulk harvest photos",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (isProcessingPhoto) "Optimizing photos..." else "Snap or Upload Bulk Photos",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Add up to $MAX_PRODUCE_PHOTOS photos of your sacks, crates, or harvest lot so bulk buyers trust quality.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = { launchCameraCapture() },
                                    enabled = !isProcessingPhoto,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("take_produce_photo_button")
                                ) {
                                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Take Photo")
                                }
                                OutlinedButton(
                                    onClick = { launchBulkGallery() },
                                    enabled = !isProcessingPhoto,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pick_produce_photo_button")
                                ) {
                                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Bulk Gallery")
                                }
                            }
                        }
                    }
                }

                // --- 2. CROP DETAILS ---
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Crop Details", style = MaterialTheme.typography.titleMedium)

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it; errorText = null },
                            label = { Text("Produce name (e.g., Murang'a Hass Avocados)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("listing_title_input")
                        )

                        Text("Category", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ProduceCategory.entries) { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat.label) },
                                    modifier = Modifier.testTag("category_chip_${cat.name.lowercase()}")
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = region,
                                onValueChange = { region = it; errorText = null },
                                label = { Text("County (e.g., Nakuru)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("listing_region_input")
                            )
                            OutlinedTextField(
                                value = harvestWindow,
                                onValueChange = { harvestWindow = it },
                                label = { Text("Harvest window") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text("Quick Select County", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(KenyanRegions.counties) { county ->
                                FilterChip(
                                    selected = region.equals(county, ignoreCase = true),
                                    onClick = { region = county; errorText = null },
                                    label = { Text(county) }
                                )
                            }
                        }

                        Text("Quality Grade", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ProduceGrade.entries) { g ->
                                FilterChip(
                                    selected = grade == g,
                                    onClick = { grade = g },
                                    label = { Text(g.label) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Description, variety & packing notes (optional)") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("listing_description_input")
                        )
                    }
                }

                // --- 3. PRICING & QUANTITIES ---
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Pricing & Available Quantity", style = MaterialTheme.typography.titleMedium)

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = priceText,
                                onValueChange = { priceText = it; errorText = null },
                                label = { Text("Price per $unit (KSh)") },
                                prefix = { Text("KSh ") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("listing_price_input")
                            )
                            OutlinedTextField(
                                value = qtyText,
                                onValueChange = { qtyText = it; errorText = null },
                                label = { Text("Quantity ($unit)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("listing_qty_input")
                            )
                        }

                        Text("Selling Unit", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            QuickUnits.forEach { preset ->
                                FilterChip(
                                    selected = unit.equals(preset, ignoreCase = true),
                                    onClick = { unit = preset },
                                    label = { Text(preset) }
                                )
                            }
                        }

                        Text("Quick-Add Quantity", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuickQtyAdds.forEach { bump ->
                                OutlinedButton(
                                    onClick = {
                                        val next = (qtyText.toDoubleOrNull() ?: 0.0) + bump
                                        qtyText = formatNumber(next).replace(",", "")
                                        errorText = null
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("qty_bump_$bump")
                                ) {
                                    Text("+$bump $unit")
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Estimated Lot Value",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (parsedQty > 0 && parsedPrice > 0) {
                                            "${formatNumber(parsedQty)} $unit × ${formatKes(parsedPrice)}"
                                        } else {
                                            "Enter price and quantity"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                Text(
                                    text = if (totalLotValue > 0) formatKes(totalLotValue) else "KSh 0",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // --- 4. EXPORT READINESS ---
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.Public,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Export-Ready Harvest", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Highlight this lot for international buyers and export corridors",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = exportReady,
                            onCheckedChange = { exportReady = it },
                            modifier = Modifier.testTag("export_ready_switch")
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
