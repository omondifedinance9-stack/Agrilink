package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AgrilinkRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        return uid
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    // --- USER PROFILE ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String?
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Agrilink Member" }.take(80)
                val payload = linkedMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
                    "role" to UserRole.FARMER.name,
                    "verified" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        role: UserRole,
        farmOrCompany: String?,
        region: String?,
        phone: String?
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim()
            require(cleanName.length in 1..80) { "Name must be between 1 and 80 characters." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = linkedMapOf<String, Any?>(
                "displayName" to cleanName,
                "role" to role.name,
                "farmOrCompany" to farmOrCompany?.trim()?.take(100),
                "region" to region?.trim()?.take(80),
                "phone" to phone?.trim()?.take(30),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- PRODUCE LISTINGS ---

    fun observeActiveListings(): Flow<List<ProduceListing>> = flow {
        val uid = requireUserId()
        val path = "produceListings"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", ListingStatus.ACTIVE.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProduceListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMyListings(userId: String): Flow<List<ProduceListing>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "produceListings"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProduceListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createProduceListing(
        farmerName: String,
        title: String,
        category: ProduceCategory,
        description: String?,
        region: String,
        pricePerUnit: Double,
        unit: String,
        availableQuantity: Double,
        grade: ProduceGrade,
        exportReady: Boolean,
        harvestWindow: String?,
        photoBase64List: List<String> = emptyList()
    ): Result<Unit> {
        var docPath = "produceListings"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanRegion = region.trim()
            val cleanUnit = unit.trim().ifBlank { "kg" }
            val cleanFarmer = farmerName.trim().ifBlank { "Local Farmer" }.take(80)
            val cleanPhotos = photoBase64List.map { it.trim() }.filter { it.isNotEmpty() }.take(MAX_PRODUCE_PHOTOS)
            val coverPhoto = cleanPhotos.firstOrNull()
            require(cleanTitle.length in 2..80) { "Crop title must be 2–80 characters." }
            require(cleanRegion.length in 2..80) { "Region must be 2–80 characters." }
            require(pricePerUnit > 0.0 && pricePerUnit <= 1_000_000.0) { "Enter a valid price above 0." }
            require(availableQuantity >= 0.0 && availableQuantity <= 10_000_000.0) { "Enter a valid quantity." }
            require(cleanUnit.length in 1..20) { "Unit must be 1–20 characters." }
            require(cleanPhotos.all { it.length <= 200_000 }) { "One or more selected photos exceed allowed size." }

            val docRef = db.collection("produceListings").document()
            docPath = docRef.path
            val payload = linkedMapOf<String, Any?>(
                "ownerId" to uid,
                "farmerName" to cleanFarmer,
                "title" to cleanTitle,
                "category" to category.name,
                "description" to description?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
                "region" to cleanRegion,
                "pricePerUnit" to pricePerUnit,
                "unit" to cleanUnit,
                "availableQuantity" to availableQuantity,
                "grade" to grade.name,
                "exportReady" to exportReady,
                "status" to ListingStatus.ACTIVE.name,
                "harvestWindow" to harvestWindow?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
                "photoBase64" to coverPhoto,
                "photoBase64List" to cleanPhotos.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProduceListing(
        listingId: String,
        farmerName: String,
        title: String,
        category: ProduceCategory,
        description: String?,
        region: String,
        pricePerUnit: Double,
        unit: String,
        availableQuantity: Double,
        grade: ProduceGrade,
        exportReady: Boolean,
        harvestWindow: String?,
        photoBase64List: List<String>
    ): Result<Unit> {
        var docPath = "produceListings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID is required." }
            val cleanTitle = title.trim()
            val cleanRegion = region.trim()
            val cleanUnit = unit.trim().ifBlank { "kg" }
            val cleanFarmer = farmerName.trim().ifBlank { "Local Farmer" }.take(80)
            val cleanPhotos = photoBase64List.map { it.trim() }.filter { it.isNotEmpty() }.take(MAX_PRODUCE_PHOTOS)
            val coverPhoto = cleanPhotos.firstOrNull()
            require(cleanTitle.length in 2..80) { "Crop title must be 2–80 characters." }
            require(cleanRegion.length in 2..80) { "Region must be 2–80 characters." }
            require(pricePerUnit > 0.0 && pricePerUnit <= 1_000_000.0) { "Enter a valid price above 0." }
            require(availableQuantity >= 0.0 && availableQuantity <= 10_000_000.0) { "Enter a valid quantity." }
            require(cleanUnit.length in 1..20) { "Unit must be 1–20 characters." }
            require(cleanPhotos.all { it.length <= 200_000 }) { "One or more selected photos exceed allowed size." }

            val docRef = db.collection("produceListings").document(listingId)
            docPath = docRef.path
            val updates = linkedMapOf<String, Any>(
                "farmerName" to cleanFarmer,
                "title" to cleanTitle,
                "category" to category.name,
                "description" to (description?.trim()?.takeIf { it.isNotEmpty() }?.take(600) ?: FieldValue.delete()),
                "region" to cleanRegion,
                "pricePerUnit" to pricePerUnit,
                "unit" to cleanUnit,
                "availableQuantity" to availableQuantity,
                "grade" to grade.name,
                "exportReady" to exportReady,
                "harvestWindow" to (harvestWindow?.trim()?.takeIf { it.isNotEmpty() }?.take(60) ?: FieldValue.delete()),
                "photoBase64" to (coverPhoto ?: FieldValue.delete()),
                "photoBase64List" to (cleanPhotos.takeIf { it.isNotEmpty() } ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleListingExportReady(listingId: String, exportReady: Boolean): Result<Unit> {
        var docPath = "produceListings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID is required." }
            val docRef = db.collection("produceListings").document(listingId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "exportReady" to exportReady,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListingStatus(listingId: String, status: ListingStatus): Result<Unit> {
        var docPath = "produceListings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID is required." }
            val docRef = db.collection("produceListings").document(listingId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProduceListing(listingId: String): Result<Unit> {
        var docPath = "produceListings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Listing ID is required." }
            val docRef = db.collection("produceListings").document(listingId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- TRADE ORDERS (LOCAL & EXPORT) ---

    fun observeMyOrders(userId: String): Flow<List<TradeOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TradeOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun placeTradeOrder(
        sellerId: String,
        sellerName: String,
        listingId: String,
        listingTitle: String,
        orderType: OrderType,
        buyerName: String,
        quantity: Double,
        unit: String,
        unitPrice: Double,
        destination: String,
        notes: String?
    ): Result<Unit> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            require(sellerId.isNotBlank()) { "Seller ID missing." }
            require(sellerId != uid) { "You cannot place an order on your own listing." }
            require(quantity > 0.0 && quantity <= 10_000_000.0) { "Enter a valid order quantity." }
            require(unitPrice > 0.0 && unitPrice <= 1_000_000.0) { "Invalid unit price." }
            val cleanDest = destination.trim()
            require(cleanDest.length in 2..120) { "Enter a valid delivery destination." }
            val totalPrice = quantity * unitPrice
            require(totalPrice > 0.0 && totalPrice <= 1_000_000_000.0) { "Order total out of allowed range." }

            val docRef = db.collection("orders").document()
            docPath = docRef.path
            val payload = linkedMapOf<String, Any?>(
                "buyerId" to uid,
                "sellerId" to sellerId,
                "participantUids" to listOf(uid, sellerId),
                "listingId" to listingId,
                "listingTitle" to listingTitle.trim().take(100),
                "orderType" to orderType.name,
                "buyerName" to buyerName.trim().ifBlank { "Agrilink Buyer" }.take(80),
                "sellerName" to sellerName.trim().ifBlank { "Agrilink Farmer" }.take(80),
                "quantity" to quantity,
                "unit" to unit.trim().ifBlank { "kg" }.take(20),
                "unitPrice" to unitPrice,
                "totalPrice" to totalPrice,
                "destination" to cleanDest,
                "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
                "status" to OrderStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTradeOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit> {
        var docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID missing." }
            val docRef = db.collection("orders").document(orderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- FARM INPUT ORDERS ---

    fun observeMyInputOrders(userId: String): Flow<List<InputOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "inputOrders"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        InputOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun placeInputOrder(
        farmerName: String,
        inputSku: String,
        inputName: String,
        category: InputCategory,
        quantity: Int,
        unit: String,
        unitPrice: Double,
        paymentPlan: PaymentPlan,
        deliveryRegion: String,
        notes: String?
    ): Result<Unit> {
        var docPath = "inputOrders"
        return try {
            val uid = requireUserId()
            val cleanName = inputName.trim()
            val cleanRegion = deliveryRegion.trim()
            require(cleanName.length in 2..100) { "Input name must be 2–100 characters." }
            require(quantity in 1..10_000) { "Quantity must be between 1 and 10,000." }
            require(unitPrice >= 0.0 && unitPrice <= 100_000.0) { "Invalid unit price." }
            require(cleanRegion.length in 2..100) { "Enter a valid delivery region." }

            val docRef = db.collection("inputOrders").document()
            docPath = docRef.path
            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "farmerName" to farmerName.trim().ifBlank { "Agrilink Farmer" }.take(80),
                "inputSku" to inputSku.trim().ifBlank { "CUSTOM_REQUEST" }.take(60),
                "inputName" to cleanName,
                "category" to category.name,
                "quantity" to quantity.toLong(),
                "unit" to unit.trim().ifBlank { "pack" }.take(24),
                "unitPrice" to unitPrice,
                "totalPrice" to quantity * unitPrice,
                "paymentPlan" to paymentPlan.name,
                "deliveryRegion" to cleanRegion,
                "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
                "status" to InputOrderStatus.REQUESTED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelInputOrder(orderId: String): Result<Unit> {
        var docPath = "inputOrders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Input order ID missing." }
            val docRef = db.collection("inputOrders").document(orderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to InputOrderStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- INTERNATIONAL EXPORT CAMPAIGNS ---

    fun observeLiveExportCampaigns(): Flow<List<ExportCampaign>> = flow {
        val uid = requireUserId()
        val path = "exportCampaigns"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", CampaignStatus.LIVE.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ExportCampaign::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMyExportCampaigns(userId: String): Flow<List<ExportCampaign>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "exportCampaigns"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ExportCampaign::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createExportCampaign(
        exporterName: String,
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
    ): Result<Unit> {
        var docPath = "exportCampaigns"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanCrop = cropName.trim()
            val cleanOrigin = originRegion.trim()
            val cleanPitch = pitch.trim()
            require(cleanTitle.length in 2..100) { "Campaign title must be 2–100 characters." }
            require(cleanCrop.length in 2..60) { "Crop name must be 2–60 characters." }
            require(cleanOrigin.length in 2..80) { "Origin region must be 2–80 characters." }
            require(volumeMt > 0.0 && volumeMt <= 100_000.0) { "Enter a valid volume in metric tons." }
            require(fobPricePerMt > 0.0 && fobPricePerMt <= 1_000_000.0) { "Enter a valid price per MT." }
            require(cleanPitch.length in 5..1000) { "Marketing pitch must be at least 5 characters." }

            val docRef = db.collection("exportCampaigns").document()
            docPath = docRef.path
            val payload = mapOf(
                "ownerId" to uid,
                "exporterName" to exporterName.trim().ifBlank { "Agrilink Exporter" }.take(80),
                "title" to cleanTitle,
                "cropName" to cleanCrop,
                "originRegion" to cleanOrigin,
                "targetMarket" to targetMarket.name,
                "volumeMt" to volumeMt,
                "fobPricePerMt" to fobPricePerMt,
                "incoterm" to incoterm.name,
                "pitch" to cleanPitch,
                "certifications" to certifications.distinct().take(10),
                "status" to if (publishLive) CampaignStatus.LIVE.name else CampaignStatus.DRAFT.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateExportCampaignStatus(campaignId: String, status: CampaignStatus): Result<Unit> {
        var docPath = "exportCampaigns/$campaignId"
        return try {
            requireUserId()
            require(campaignId.isNotBlank()) { "Campaign ID missing." }
            val docRef = db.collection("exportCampaigns").document(campaignId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- HARVEST MARKETING & PROFIT-SHARE AGREEMENTS ---

    fun observeMyAgreements(userId: String): Flow<List<PartnershipAgreement>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "partnershipAgreements"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PartnershipAgreement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createPartnershipAgreement(
        farmerName: String,
        county: String,
        targetCrop: String,
        acreage: Double,
        inputSummary: String,
        inputValueKes: Double,
        expectedHarvestQty: Double,
        harvestUnit: String,
        expectedHarvestWindow: String,
        farmerProfitSharePct: Int,
        signedByName: String,
        signatureStrokes: String?,
        termsAccepted: Boolean
    ): Result<String> {
        var docPath = "partnershipAgreements"
        return try {
            val uid = requireUserId()
            val cleanCounty = county.trim()
            val cleanCrop = targetCrop.trim()
            val cleanSummary = inputSummary.trim()
            val cleanUnit = harvestUnit.trim().ifBlank { "kg" }
            val cleanWindow = expectedHarvestWindow.trim()
            val cleanSigner = signedByName.trim()
            val cleanFarmer = farmerName.trim().ifBlank { cleanSigner }.take(80)
            val safeStrokes = signatureStrokes?.takeIf { it.isNotBlank() }?.take(40_000)

            require(termsAccepted) { "Please confirm you accept the partnership terms." }
            require(cleanCounty.length in 2..80) { "Enter your county (2–80 characters)." }
            require(cleanCrop.length in 2..60) { "Enter the target crop (2–60 characters)." }
            require(acreage > 0.0 && acreage <= 10_000.0) { "Enter a valid acreage above 0." }
            require(cleanSummary.length in 2..300) { "Input summary is required." }
            require(inputValueKes >= 0.0 && inputValueKes <= 10_000_000.0) { "Input value out of allowed range." }
            require(expectedHarvestQty > 0.0 && expectedHarvestQty <= 10_000_000.0) { "Enter expected harvest quantity." }
            require(cleanUnit.length in 1..20) { "Harvest unit must be 1–20 characters." }
            require(cleanWindow.length in 2..60) { "Enter the expected harvest window." }
            require(farmerProfitSharePct in 50..90) { "Farmer share must be between 50% and 90%." }
            require(cleanSigner.length in 2..80) { "Enter your full name to sign." }

            val partnerSharePct = 100 - farmerProfitSharePct
            val docRef = db.collection("partnershipAgreements").document()
            docPath = docRef.path
            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "farmerName" to cleanFarmer,
                "county" to cleanCounty,
                "targetCrop" to cleanCrop,
                "acreage" to acreage,
                "inputSummary" to cleanSummary,
                "inputValueKes" to inputValueKes,
                "expectedHarvestQty" to expectedHarvestQty,
                "harvestUnit" to cleanUnit,
                "expectedHarvestWindow" to cleanWindow,
                "farmerProfitSharePct" to farmerProfitSharePct,
                "partnerProfitSharePct" to partnerSharePct,
                "signedByName" to cleanSigner,
                "signatureStrokes" to safeStrokes,
                "termsAccepted" to true,
                "status" to AgreementStatus.SIGNED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordHarvestDelivery(
        agreementId: String,
        deliveredQty: Double
    ): Result<Unit> {
        var docPath = "partnershipAgreements/$agreementId"
        return try {
            requireUserId()
            require(agreementId.isNotBlank()) { "Agreement ID missing." }
            require(deliveredQty > 0.0 && deliveredQty <= 10_000_000.0) { "Enter a valid delivered quantity." }
            val docRef = db.collection("partnershipAgreements").document(agreementId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to AgreementStatus.HARVEST_DELIVERED.name,
                    "deliveredHarvestQty" to deliveredQty,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun settlePartnershipAgreement(
        agreement: PartnershipAgreement,
        grossSaleKes: Double
    ): Result<Unit> {
        var docPath = "partnershipAgreements/${agreement.id}"
        return try {
            requireUserId()
            require(agreement.id.isNotBlank()) { "Agreement ID missing." }
            require(grossSaleKes >= 0.0 && grossSaleKes <= 100_000_000.0) { "Enter a valid gross sale value." }
            val netProfit = (grossSaleKes - agreement.inputValueKes).coerceAtLeast(0.0)
            val farmerShare = netProfit * agreement.farmerProfitSharePct / 100.0
            val partnerShare = netProfit * agreement.partnerProfitSharePct / 100.0
            val docRef = db.collection("partnershipAgreements").document(agreement.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to AgreementStatus.SETTLED.name,
                    "grossSaleKes" to grossSaleKes,
                    "farmerNetShareKes" to farmerShare,
                    "partnerNetShareKes" to partnerShare,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelPartnershipAgreement(agreementId: String): Result<Unit> {
        var docPath = "partnershipAgreements/$agreementId"
        return try {
            requireUserId()
            require(agreementId.isNotBlank()) { "Agreement ID missing." }
            val docRef = db.collection("partnershipAgreements").document(agreementId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to AgreementStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- INVESTOR & BUYER BULK DEMAND BOARD ---

    fun observeOpenBulkDemands(): Flow<List<BulkDemand>> = flow {
        val uid = requireUserId()
        val path = "bulkDemands"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", DemandStatus.OPEN.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BulkDemand::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMyBulkDemands(userId: String): Flow<List<BulkDemand>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "bulkDemands"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BulkDemand::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createBulkDemand(
        investorName: String,
        title: String,
        cropName: String,
        category: ProduceCategory,
        targetCounty: String,
        requiredQuantity: Double,
        unit: String,
        offeredPricePerUnitKes: Double,
        minLotSize: Double?,
        deliveryDeadline: String,
        qualityNotes: String?
    ): Result<Unit> {
        var docPath = "bulkDemands"
        return try {
            val uid = requireUserId()
            val cleanInvestor = investorName.trim().ifBlank { "Agrilink Buyer" }.take(80)
            val cleanTitle = title.trim()
            val cleanCrop = cropName.trim()
            val cleanCounty = targetCounty.trim()
            val cleanUnit = unit.trim().ifBlank { "ton" }
            val cleanDeadline = deliveryDeadline.trim()
            val safeMinLot = minLotSize?.takeIf { it > 0.0 && it <= 10_000_000.0 }

            require(cleanTitle.length in 2..100) { "Demand title must be 2–100 characters." }
            require(cleanCrop.length in 2..60) { "Crop name must be 2–60 characters." }
            require(cleanCounty.length in 2..80) { "County or delivery hub must be 2–80 characters." }
            require(requiredQuantity > 0.0 && requiredQuantity <= 10_000_000.0) { "Enter a valid target volume." }
            require(cleanUnit.length in 1..20) { "Unit must be 1–20 characters." }
            require(offeredPricePerUnitKes > 0.0 && offeredPricePerUnitKes <= 1_000_000.0) { "Enter a valid offer price in KSh." }
            require(cleanDeadline.length in 2..60) { "Enter a delivery window or deadline." }

            val docRef = db.collection("bulkDemands").document()
            docPath = docRef.path
            val payload = linkedMapOf<String, Any?>(
                "ownerId" to uid,
                "investorName" to cleanInvestor,
                "title" to cleanTitle,
                "cropName" to cleanCrop,
                "category" to category.name,
                "targetCounty" to cleanCounty,
                "requiredQuantity" to requiredQuantity,
                "unit" to cleanUnit,
                "offeredPricePerUnitKes" to offeredPricePerUnitKes,
                "minLotSize" to safeMinLot,
                "deliveryDeadline" to cleanDeadline,
                "qualityNotes" to qualityNotes?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
                "status" to DemandStatus.OPEN.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBulkDemandStatus(demandId: String, status: DemandStatus): Result<Unit> {
        var docPath = "bulkDemands/$demandId"
        return try {
            requireUserId()
            require(demandId.isNotBlank()) { "Demand ID missing." }
            val docRef = db.collection("bulkDemands").document(demandId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBulkDemand(demandId: String): Result<Unit> {
        var docPath = "bulkDemands/$demandId"
        return try {
            requireUserId()
            require(demandId.isNotBlank()) { "Demand ID missing." }
            val docRef = db.collection("bulkDemands").document(demandId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- FARMER SUPPLY OFFERS ---

    fun observeMySupplyOffers(userId: String): Flow<List<SupplyOffer>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "supplyOffers"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupplyOffer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun submitSupplyOffer(
        demand: BulkDemand,
        farmerName: String,
        offeredQuantity: Double,
        offeredPricePerUnitKes: Double,
        county: String,
        notes: String?
    ): Result<Unit> {
        var docPath = "supplyOffers"
        return try {
            val uid = requireUserId()
            require(demand.ownerId.isNotBlank()) { "Buyer ID missing." }
            require(demand.ownerId != uid) { "You cannot submit an offer to your own demand post." }
            require(offeredQuantity > 0.0 && offeredQuantity <= 10_000_000.0) { "Enter a valid supply volume." }
            require(offeredPricePerUnitKes > 0.0 && offeredPricePerUnitKes <= 1_000_000.0) { "Enter a valid price in KSh." }
            val cleanCounty = county.trim()
            require(cleanCounty.length in 2..80) { "Enter your county of origin." }
            val totalValue = offeredQuantity * offeredPricePerUnitKes
            require(totalValue > 0.0 && totalValue <= 1_000_000_000.0) { "Offer total out of allowed range." }

            val docRef = db.collection("supplyOffers").document()
            docPath = docRef.path
            val payload = linkedMapOf<String, Any?>(
                "farmerId" to uid,
                "investorId" to demand.ownerId,
                "participantUids" to listOf(uid, demand.ownerId),
                "demandId" to demand.id,
                "demandTitle" to demand.title.trim().take(100),
                "farmerName" to farmerName.trim().ifBlank { "Agrilink Farmer" }.take(80),
                "investorName" to demand.investorName.trim().ifBlank { "Agrilink Buyer" }.take(80),
                "offeredQuantity" to offeredQuantity,
                "unit" to demand.unit.trim().ifBlank { "ton" }.take(20),
                "offeredPricePerUnitKes" to offeredPricePerUnitKes,
                "totalValueKes" to totalValue,
                "county" to cleanCounty,
                "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
                "status" to SupplyOfferStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSupplyOfferStatus(offerId: String, newStatus: SupplyOfferStatus): Result<Unit> {
        var docPath = "supplyOffers/$offerId"
        return try {
            requireUserId()
            require(offerId.isNotBlank()) { "Offer ID missing." }
            val docRef = db.collection("supplyOffers").document(offerId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
