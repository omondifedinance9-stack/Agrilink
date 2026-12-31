package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String, val tagline: String) {
    FARMER("Farmer", "List harvests, order inputs & go global"),
    BUYER("Buyer", "Source direct from local farmers"),
    EXPORTER("Exporter", "Market produce to overseas corridors");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: FARMER
    }
}

enum class ProduceCategory(val label: String) {
    VEGETABLES("Vegetables"),
    FRUITS("Fruits"),
    GRAINS("Grains"),
    COFFEE_TEA("Coffee & Tea"),
    LEGUMES("Legumes"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): ProduceCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class ProduceGrade(val label: String) {
    GRADE_A("Grade A"),
    GRADE_B("Grade B"),
    ORGANIC("Organic"),
    EXPORT_GRADE("Export Grade");

    companion object {
        fun fromRaw(raw: String?): ProduceGrade =
            entries.firstOrNull { it.name == raw } ?: GRADE_A
    }
}

enum class ListingStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    SOLD_OUT("Sold Out");

    companion object {
        fun fromRaw(raw: String?): ListingStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class OrderType(val label: String) {
    DIRECT_LOCAL("Direct Local"),
    EXPORT("Export Inquiry");

    companion object {
        fun fromRaw(raw: String?): OrderType =
            entries.firstOrNull { it.name == raw } ?: DIRECT_LOCAL
    }
}

enum class OrderStatus(val label: String) {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    DISPATCHED("Dispatched"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class InputCategory(val label: String) {
    SEEDS("Seeds"),
    FERTILIZER("Fertilizers"),
    IRRIGATION("Irrigation"),
    CROP_CARE("Agrochemicals"),
    TOOLS("Tools"),
    CUSTOM("Custom");

    companion object {
        fun fromRaw(raw: String?): InputCategory =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

enum class PaymentPlan(val label: String, val helper: String) {
    PAY_ON_DELIVERY("M-Pesa / Cash on Delivery", "Pay at farm gate or county agro-dealer"),
    HARVEST_CREDIT("Harvest Profit-Share", "Inputs returned via harvest marketing & profit share"),
    PREPAID("M-Pesa Till / Voucher", "Priority dispatch from county depot");

    companion object {
        fun fromRaw(raw: String?): PaymentPlan =
            entries.firstOrNull { it.name == raw } ?: PAY_ON_DELIVERY
    }
}

enum class InputOrderStatus(val label: String) {
    REQUESTED("Requested"),
    APPROVED("Approved"),
    DISPATCHED("Dispatched"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): InputOrderStatus =
            entries.firstOrNull { it.name == raw } ?: REQUESTED
    }
}

enum class TargetMarket(val label: String, val primaryPort: String) {
    EUROPE("Europe", "Rotterdam, NL (ex-Mombasa / JKIA)"),
    MIDDLE_EAST("Middle East", "Jebel Ali, UAE (ex-Mombasa / JKIA)"),
    UNITED_KINGDOM("United Kingdom", "London Tilbury (ex-JKIA)"),
    ASIA_PACIFIC("Asia-Pacific", "Singapore / Yokohama (ex-Mombasa)"),
    NORTH_AMERICA("North America", "Newark / LA (ex-Mombasa)");

    companion object {
        fun fromRaw(raw: String?): TargetMarket =
            entries.firstOrNull { it.name == raw } ?: EUROPE
    }
}

enum class Incoterm(val label: String, val summary: String) {
    FOB("FOB", "Free on Board — seller loads vessel at origin port"),
    CIF("CIF", "Cost, Insurance & Freight to buyer destination port"),
    CFR("CFR", "Cost & Freight paid to destination port"),
    EXW("EXW", "Ex Works — buyer collects from farm packhouse");

    companion object {
        fun fromRaw(raw: String?): Incoterm =
            entries.firstOrNull { it.name == raw } ?: FOB
    }
}

enum class CampaignStatus(val label: String) {
    DRAFT("Draft"),
    LIVE("Live"),
    MATCHED("Matched"),
    SHIPPED("Shipped");

    companion object {
        fun fromRaw(raw: String?): CampaignStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val role: String = UserRole.FARMER.name,
    val farmOrCompany: String? = null,
    val region: String? = null,
    val phone: String? = null,
    val verified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProduceListing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val farmerName: String = "",
    val title: String = "",
    val category: String = ProduceCategory.FRUITS.name,
    val description: String? = null,
    val region: String = "",
    val pricePerUnit: Double = 0.0,
    val unit: String = "kg",
    val availableQuantity: Double = 0.0,
    val grade: String = ProduceGrade.GRADE_A.name,
    val exportReady: Boolean = false,
    val status: String = ListingStatus.ACTIVE.name,
    val harvestWindow: String? = null,
    val photoBase64: String? = null,
    val photoBase64List: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun allPhotos(): List<String> {
        val list = photoBase64List.filter { it.isNotBlank() }
        return if (list.isNotEmpty()) list
        else listOfNotNull(photoBase64?.takeIf { it.isNotBlank() })
    }
}

@Keep
@IgnoreExtraProperties
data class TradeOrder(
    @DocumentId val id: String = "",
    val buyerId: String = "",
    val sellerId: String = "",
    val participantUids: List<String> = emptyList(),
    val listingId: String = "",
    val listingTitle: String = "",
    val orderType: String = OrderType.DIRECT_LOCAL.name,
    val buyerName: String = "",
    val sellerName: String = "",
    val quantity: Double = 0.0,
    val unit: String = "kg",
    val unitPrice: Double = 0.0,
    val totalPrice: Double = 0.0,
    val destination: String = "",
    val notes: String? = null,
    val status: String = OrderStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InputOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val farmerName: String = "",
    val inputSku: String = "",
    val inputName: String = "",
    val category: String = InputCategory.SEEDS.name,
    val quantity: Long = 1L,
    val unit: String = "pack",
    val unitPrice: Double = 0.0,
    val totalPrice: Double = 0.0,
    val paymentPlan: String = PaymentPlan.PAY_ON_DELIVERY.name,
    val deliveryRegion: String = "",
    val notes: String? = null,
    val status: String = InputOrderStatus.REQUESTED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExportCampaign(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val exporterName: String = "",
    val title: String = "",
    val cropName: String = "",
    val originRegion: String = "",
    val targetMarket: String = TargetMarket.EUROPE.name,
    val volumeMt: Double = 0.0,
    val fobPricePerMt: Double = 0.0,
    val incoterm: String = Incoterm.FOB.name,
    val pitch: String = "",
    val certifications: List<String> = emptyList(),
    val status: String = CampaignStatus.LIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class AgreementStatus(val label: String) {
    SIGNED("Signed"),
    HARVEST_DELIVERED("Harvest Delivered"),
    SETTLED("Settled"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): AgreementStatus =
            entries.firstOrNull { it.name == raw } ?: SIGNED
    }
}

@Keep
@IgnoreExtraProperties
data class PartnershipAgreement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val farmerName: String = "",
    val county: String = "",
    val targetCrop: String = "",
    val acreage: Double = 1.0,
    val inputSummary: String = "",
    val inputValueKes: Double = 0.0,
    val expectedHarvestQty: Double = 0.0,
    val harvestUnit: String = "90 kg bag",
    val expectedHarvestWindow: String = "",
    val farmerProfitSharePct: Int = 70,
    val partnerProfitSharePct: Int = 30,
    val signedByName: String = "",
    val signatureStrokes: String? = null,
    val termsAccepted: Boolean = false,
    val status: String = AgreementStatus.SIGNED.name,
    val deliveredHarvestQty: Double? = null,
    val grossSaleKes: Double? = null,
    val farmerNetShareKes: Double? = null,
    val partnerNetShareKes: Double? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PartnershipCheckoutDraft(
    val items: List<InputCartItem>,
    val deliveryRegion: String,
    val notes: String,
    val clearBasketOnSuccess: Boolean
)

enum class DemandStatus(val label: String) {
    OPEN("Open"),
    FULFILLED("Fulfilled"),
    CLOSED("Closed");

    companion object {
        fun fromRaw(raw: String?): DemandStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class SupplyOfferStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    DECLINED("Declined"),
    WITHDRAWN("Withdrawn");

    companion object {
        fun fromRaw(raw: String?): SupplyOfferStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class BulkDemand(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val investorName: String = "",
    val title: String = "",
    val cropName: String = "",
    val category: String = ProduceCategory.GRAINS.name,
    val targetCounty: String = "",
    val requiredQuantity: Double = 0.0,
    val unit: String = "ton",
    val offeredPricePerUnitKes: Double = 0.0,
    val minLotSize: Double? = null,
    val deliveryDeadline: String = "",
    val qualityNotes: String? = null,
    val status: String = DemandStatus.OPEN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupplyOffer(
    @DocumentId val id: String = "",
    val farmerId: String = "",
    val investorId: String = "",
    val participantUids: List<String> = emptyList(),
    val demandId: String = "",
    val demandTitle: String = "",
    val farmerName: String = "",
    val investorName: String = "",
    val offeredQuantity: Double = 0.0,
    val unit: String = "ton",
    val offeredPricePerUnitKes: Double = 0.0,
    val totalValueKes: Double = 0.0,
    val county: String = "",
    val notes: String? = null,
    val status: String = SupplyOfferStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object KenyanRegions {
    val counties = listOf(
        "Kiambu", "Murang'a", "Nyeri", "Kirinyaga", "Meru", "Embu",
        "Nakuru", "Uasin Gishu", "Trans Nzoia", "Machakos", "Makueni",
        "Kajiado", "Kisii", "Narok", "Laikipia", "Kisumu", "Kakamega", "Kilifi"
    )
    val majorLocalMarkets = listOf(
        "Wakulima Market, Nairobi",
        "Kongowea Market, Mombasa",
        "Kibuye Market, Kisumu",
        "Wakulima Market, Nakuru",
        "Eldoret Municipal Market"
    )
}

// Bundled Agrilink Kenya Agro-Supply Catalog (prices in KSh)
data class FarmInputCatalogItem(
    val sku: String,
    val name: String,
    val category: InputCategory,
    val unit: String,
    val unitPriceKes: Double,
    val highlight: String,
    val summary: String,
    val certification: String,
    val certShortCode: String,
    val supplierName: String,
    val applicationRate: String,
    val suitableCrops: List<String>,
    val countyDepots: List<String>,
    val safetyNote: String? = null,
    val supportsHarvestCredit: Boolean = true
)

data class InputCartItem(
    val item: FarmInputCatalogItem,
    val quantity: Int
)

object FarmInputCatalog {
    val items = listOf(
        // --- SEEDS (KEPHIS-Certified) ---
        FarmInputCatalogItem(
            sku = "SEED-MAIZE-H614",
            name = "H614D Highland Maize Seed",
            category = InputCategory.SEEDS,
            unit = "10 kg bag",
            unitPriceKes = 2950.0,
            highlight = "High yield",
            summary = "Top-yielding Kenyan highland hybrid suited for Trans Nzoia, Uasin Gishu, Nakuru & Nyeri.",
            certification = "KEPHIS Certified",
            certShortCode = "KEPHIS",
            supplierName = "Rift Valley Seed Depot",
            applicationRate = "10 kg per acre (75 × 30 cm spacing)",
            suitableCrops = listOf("Maize", "Silage"),
            countyDepots = listOf("Trans Nzoia", "Uasin Gishu", "Nakuru", "Nyeri")
        ),
        FarmInputCatalogItem(
            sku = "SEED-MAIZE-KAT",
            name = "Katumani Dryland Maize Seed",
            category = InputCategory.SEEDS,
            unit = "2 kg pack",
            unitPriceKes = 620.0,
            highlight = "Drought-tolerant",
            summary = "Early-maturing (90–100 days) open-pollinated maize bred for semi-arid Eastern & Rift regions.",
            certification = "KEPHIS Certified",
            certShortCode = "KEPHIS",
            supplierName = "Ukambani Agro-Seed Hub",
            applicationRate = "8–10 kg per acre",
            suitableCrops = listOf("Maize"),
            countyDepots = listOf("Machakos", "Makueni", "Kajiado")
        ),
        FarmInputCatalogItem(
            sku = "SEED-RICE-MWEA",
            name = "Mwea Pishori Aromatic Rice Seed",
            category = InputCategory.SEEDS,
            unit = "5 kg pack",
            unitPriceKes = 1400.0,
            highlight = "Pure Basmati 370",
            summary = "Fragrant high-demand paddy seed ideal for Mwea, Kirinyaga, Ahero & Bunyala irrigation schemes.",
            certification = "KEPHIS Certified",
            certShortCode = "KEPHIS",
            supplierName = "Kirinyaga Rice Growers Store",
            applicationRate = "10–12 kg nursery per acre",
            suitableCrops = listOf("Rice", "Paddy"),
            countyDepots = listOf("Kirinyaga", "Kisumu", "Embu")
        ),
        FarmInputCatalogItem(
            sku = "SEED-TOM-F1",
            name = "Anna F1 Plum Tomato Seed",
            category = InputCategory.SEEDS,
            unit = "25 g pouch",
            unitPriceKes = 2350.0,
            highlight = "Wilt-tolerant",
            summary = "Heavy-fruiting determinate hybrid preferred by Kirinyaga, Loitoktok & Kajiado growers.",
            certification = "KEPHIS Certified",
            certShortCode = "KEPHIS",
            supplierName = "Central Highlands Seeds",
            applicationRate = "2 pouches (50 g) per acre",
            suitableCrops = listOf("Tomato"),
            countyDepots = listOf("Kirinyaga", "Kajiado", "Kiambu", "Nakuru")
        ),
        FarmInputCatalogItem(
            sku = "SEED-BEAN-FR",
            name = "Export Fine French Bean Seed",
            category = InputCategory.SEEDS,
            unit = "2 kg pack",
            unitPriceKes = 2100.0,
            highlight = "JKIA export spec",
            summary = "Uniform extra-fine pods bred for UK & EU fresh export specs from Meru, Embu & Naivasha.",
            certification = "KEPHIS Certified",
            certShortCode = "KEPHIS",
            supplierName = "Mt. Kenya Export Inputs",
            applicationRate = "16–20 kg per acre",
            suitableCrops = listOf("French Beans", "Horticulture"),
            countyDepots = listOf("Meru", "Embu", "Nakuru", "Kiambu")
        ),

        // --- FERTILIZERS (KEBS-Certified) ---
        FarmInputCatalogItem(
            sku = "FERT-DAP-1846",
            name = "DAP 18-46-0 Planting Fertilizer",
            category = InputCategory.FERTILIZER,
            unit = "50 kg bag",
            unitPriceKes = 5200.0,
            highlight = "Strong roots",
            summary = "High-phosphorus basal fertilizer supporting rapid root establishment in maize, beans & potatoes.",
            certification = "KEBS Certified",
            certShortCode = "KEBS",
            supplierName = "Highland Soil Nutrition Co.",
            applicationRate = "50 kg per acre at planting",
            suitableCrops = listOf("Maize", "Beans", "Potato", "Wheat"),
            countyDepots = listOf("Nakuru", "Uasin Gishu", "Trans Nzoia", "Narok")
        ),
        FarmInputCatalogItem(
            sku = "FERT-NPK-2323",
            name = "NPK 23-23-0 Planting Fertilizer",
            category = InputCategory.FERTILIZER,
            unit = "50 kg bag",
            unitPriceKes = 4800.0,
            highlight = "Acidic-soil safe",
            summary = "Balanced nitrogen-phosphorus granules tailored for Kenyan acidic highland soils.",
            certification = "KEBS Certified",
            certShortCode = "KEBS",
            supplierName = "Highland Soil Nutrition Co.",
            applicationRate = "50 kg per acre at planting",
            suitableCrops = listOf("Maize", "Tea", "Coffee", "Potato"),
            countyDepots = listOf("Kiambu", "Nyeri", "Murang'a", "Meru", "Kisii")
        ),
        FarmInputCatalogItem(
            sku = "FERT-CAN-26",
            name = "CAN 26% Top-Dressing Fertilizer",
            category = InputCategory.FERTILIZER,
            unit = "50 kg bag",
            unitPriceKes = 3950.0,
            highlight = "Fast uptake",
            summary = "Calcium ammonium nitrate for boosting vegetative vigor in maize, coffee, tea & horticulture.",
            certification = "KEBS Certified",
            certShortCode = "KEBS",
            supplierName = "Savannah Agri-Nutrition",
            applicationRate = "50 kg per acre at knee height",
            suitableCrops = listOf("Maize", "Coffee", "Tea", "Sukuma Wiki"),
            countyDepots = listOf("Nakuru", "Kiambu", "Nyeri", "Trans Nzoia", "Kakamega")
        ),
        FarmInputCatalogItem(
            sku = "FERT-ORG-BIO",
            name = "Organic Humus Compost Booster",
            category = InputCategory.FERTILIZER,
            unit = "50 kg bag",
            unitPriceKes = 2400.0,
            highlight = "Organic export",
            summary = "Bio-enriched compost supporting soil carbon and organic avocado/herb export audits.",
            certification = "Organic Standard",
            certShortCode = "ORGANIC",
            supplierName = "Green Soil Kenya Collective",
            applicationRate = "1–2 handfuls per planting hole",
            suitableCrops = listOf("Avocado", "Coffee", "Herbs", "Tomato"),
            countyDepots = listOf("Murang'a", "Kiambu", "Meru", "Laikipia")
        ),

        // --- AGROCHEMICALS (PCPB-Registered) ---
        FarmInputCatalogItem(
            sku = "CARE-NEEM-BIO",
            name = "Neem Bio-Spray (Zero Residue)",
            category = InputCategory.CROP_CARE,
            unit = "1 L bottle",
            unitPriceKes = 1750.0,
            highlight = "EU MRL safe",
            summary = "Botanical pest control against aphids, whiteflies & thrips compliant with EU & KEPHIS residue limits.",
            certification = "PCPB Registered",
            certShortCode = "PCPB",
            supplierName = "BioShield Agro-Depot",
            applicationRate = "30–50 ml per 20 L knapsack",
            suitableCrops = listOf("French Beans", "Tomato", "Avocado", "Cabbage"),
            countyDepots = listOf("Kiambu", "Meru", "Nakuru", "Kajiado"),
            safetyNote = "0–1 day PHI • Spray early morning or late evening to protect pollinators."
        ),
        FarmInputCatalogItem(
            sku = "CARE-CU-FUNG",
            name = "Copper Fungicide Shield",
            category = InputCategory.CROP_CARE,
            unit = "1 kg pack",
            unitPriceKes = 2450.0,
            highlight = "Coffee & avocado",
            summary = "Protective wettable powder controlling CBD, coffee leaf rust & late blight in high-rainfall zones.",
            certification = "PCPB Registered",
            certShortCode = "PCPB",
            supplierName = "Highland Crop Protection",
            applicationRate = "40–60 g per 20 L knapsack",
            suitableCrops = listOf("Coffee", "Avocado", "Tomato", "Potato"),
            countyDepots = listOf("Nyeri", "Kiambu", "Murang'a", "Kirinyaga"),
            safetyNote = "14-day PHI • Wear gloves, mask & eye protection when mixing."
        ),
        FarmInputCatalogItem(
            sku = "CARE-FAW-CTRL",
            name = "Fall Armyworm Bio-Control",
            category = InputCategory.CROP_CARE,
            unit = "250 ml bottle",
            unitPriceKes = 1650.0,
            highlight = "Fast knock-down",
            summary = "Targeted larvicide formulated for early whorl protection against fall armyworm in maize.",
            certification = "PCPB Registered",
            certShortCode = "PCPB",
            supplierName = "Rift Valley CropCare",
            applicationRate = "10–15 ml per 20 L knapsack",
            suitableCrops = listOf("Maize", "Sorghum", "Tomato"),
            countyDepots = listOf("Trans Nzoia", "Uasin Gishu", "Nakuru", "Kakamega"),
            safetyNote = "7-day PHI • Wear PPE and triple-rinse container after use."
        ),
        FarmInputCatalogItem(
            sku = "CARE-BLIGHT-PRO",
            name = "Blight Control Fungicide (WP)",
            category = InputCategory.CROP_CARE,
            unit = "1 kg pack",
            unitPriceKes = 2150.0,
            highlight = "Rainfast shield",
            summary = "Dual-action systemic and contact fungicide guarding potatoes & tomatoes against late blight.",
            certification = "PCPB Registered",
            certShortCode = "PCPB",
            supplierName = "Highland Crop Protection",
            applicationRate = "50 g per 20 L knapsack every 7–10 days",
            suitableCrops = listOf("Potato", "Tomato", "Onion"),
            countyDepots = listOf("Nakuru", "Nyeri", "Narok", "Kisii"),
            safetyNote = "7-day PHI • Store away from food, feed, and children."
        ),

        // --- IRRIGATION & TOOLS ---
        FarmInputCatalogItem(
            sku = "IRR-DRIP-QTR",
            name = "Quarter-Acre Gravity Drip Kit",
            category = InputCategory.IRRIGATION,
            unit = "complete kit",
            unitPriceKes = 18500.0,
            highlight = "Saves 60% water",
            summary = "UV-treated drip lines, filter & tank fittings—built for Machakos, Makueni, Kitui & Kajiado.",
            certification = "KEBS Certified",
            certShortCode = "KEBS",
            supplierName = "Savannah Drip & Water Ltd.",
            applicationRate = "Covers 0.25 acre (1,000 m²)",
            suitableCrops = listOf("Tomato", "Onion", "Capsicum", "Herbs"),
            countyDepots = listOf("Machakos", "Makueni", "Kajiado", "Laikipia")
        ),
        FarmInputCatalogItem(
            sku = "TOOL-SOIL-PH",
            name = "Field Soil pH & Moisture Probe",
            category = InputCategory.TOOLS,
            unit = "unit",
            unitPriceKes = 3600.0,
            highlight = "Battery-free",
            summary = "Instant shamba check to prevent wasted fertilizer and optimize lime & drip timing.",
            certification = "Quality Verified",
            certShortCode = "VERIFIED",
            supplierName = "Mkulima Tools Collective",
            applicationRate = "Insert 10–15 cm into moist soil",
            suitableCrops = listOf("All Crops"),
            countyDepots = listOf("Kiambu", "Nakuru", "Eldoret", "Kisumu"),
            supportsHarvestCredit = false
        ),
        FarmInputCatalogItem(
            sku = "TOOL-PRUNE-KIT",
            name = "Export Avocado Pruning Shears",
            category = InputCategory.TOOLS,
            unit = "pair",
            unitPriceKes = 2750.0,
            highlight = "Clean stem cut",
            summary = "Hardened steel clippers preventing stem bruising on export Hass avocados & mangoes.",
            certification = "Quality Verified",
            certShortCode = "VERIFIED",
            supplierName = "Mkulima Tools Collective",
            applicationRate = "Disinfect blades between trees",
            suitableCrops = listOf("Avocado", "Mango", "Coffee", "Macadamia"),
            countyDepots = listOf("Murang'a", "Kiambu", "Makueni", "Meru"),
            supportsHarvestCredit = false
        )
    )
}

data class ExportCorridor(
    val market: TargetMarket,
    val transitDays: String,
    val hotCrops: String,
    val requiredCerts: List<String>
)

object ExportCorridors {
    val all = listOf(
        ExportCorridor(
            market = TargetMarket.EUROPE,
            transitDays = "22–28 days ex-Mombasa • 1 day ex-JKIA",
            hotCrops = "Murang'a Hass Avocados, Meru French Beans, Nyeri Arabica",
            requiredCerts = listOf("GlobalG.A.P.", "KEPHIS Phytosanitary", "MRL Lab Test")
        ),
        ExportCorridor(
            market = TargetMarket.MIDDLE_EAST,
            transitDays = "9–14 days ex-Mombasa • 5 hrs ex-JKIA",
            hotCrops = "Makueni Mangoes, Fresh Herbs, Pineapples, Macadamia",
            requiredCerts = listOf("KEPHIS Phytosanitary", "AFA-HCD License", "Certificate of Origin")
        ),
        ExportCorridor(
            market = TargetMarket.UNITED_KINGDOM,
            transitDays = "21–26 days ex-Mombasa • 9 hrs ex-JKIA",
            hotCrops = "Fine Beans, Snow Peas, Kericho Tea, Cut Flowers",
            requiredCerts = listOf("GlobalG.A.P.", "SMETA Audit", "KEPHIS Phytosanitary")
        ),
        ExportCorridor(
            market = TargetMarket.ASIA_PACIFIC,
            transitDays = "18–25 days ex-Mombasa",
            hotCrops = "Macadamia, Kilifi Cashews, Kenyan AA Coffee, Sesame",
            requiredCerts = listOf("KEPHIS Phytosanitary", "Fumigation", "Certificate of Origin")
        )
    )

    val certificationOptions = listOf(
        "KEPHIS Phytosanitary",
        "AFA-HCD License",
        "GlobalG.A.P.",
        "Organic Certified",
        "Fairtrade",
        "MRL Lab Test",
        "Cold-Chain Log",
        "SMETA Audit",
        "Certificate of Origin"
    )
}
