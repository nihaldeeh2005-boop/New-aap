package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProductCategory(val hiLabel: String, val enLabel: String) {
    STICKERS("क्यूट एनिमल स्टिकर्स", "Cute Animal Stickers"),
    PLANNERS("प्रिंटेबल प्लानर्स", "Printable Planners"),
    EBOOKS("ई-बुक्स", "Ebooks"),
    TEMPLATES("सोशल मीडिया टेम्पलेट्स", "Social Media Templates");

    companion object {
        fun safeValueOf(raw: String?): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: STICKERS
    }
}

enum class ProductStatus(val hiLabel: String, val enLabel: String) {
    DRAFT("ड्राफ्ट", "Draft"),
    AWAITING_APPROVAL("मंजूरी बाकी", "Awaiting Approval"),
    READY_TO_PUBLISH("पब्लिश के लिए तैयार", "Ready to Publish"),
    PUBLISHED_EXTERNAL("एक्सटर्नल स्टोर पर लाइव", "Published External"),
    PAUSED("रोका गया", "Paused");

    companion object {
        fun safeValueOf(raw: String?): ProductStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class DataSourceType(val hiLabel: String, val enLabel: String) {
    REAL("रियल वेरिफाइड", "Real Verified"),
    DEMO("डेमो प्रीव्यू", "Demo Preview");

    companion object {
        fun safeValueOf(raw: String?): DataSourceType =
            entries.firstOrNull { it.name == raw } ?: REAL
    }
}

enum class OrderStatus(val hiLabel: String, val enLabel: String) {
    PENDING("पेंडिंग", "Pending"),
    PAID("भुगतान प्राप्त", "Paid"),
    DELIVERED("डिलीवर हुआ", "Delivered"),
    REFUNDED("रिफंडेड", "Refunded");

    companion object {
        fun safeValueOf(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class SalesChannel(val hiLabel: String, val enLabel: String) {
    GUMROAD("Gumroad", "Gumroad"),
    SHOPIFY("Shopify", "Shopify"),
    ETSY("Etsy", "Etsy"),
    DIRECT_UPI("डायरेक्ट UPI", "Direct UPI"),
    DEMO_SIM("डेमो सिमुलेशन", "Demo Preview");

    companion object {
        fun safeValueOf(raw: String?): SalesChannel =
            entries.firstOrNull { it.name == raw } ?: DIRECT_UPI
    }
}

enum class ApprovalStatus(val hiLabel: String, val enLabel: String) {
    PENDING("मंजूरी बाकी", "Pending"),
    APPROVED("स्वीकृत", "Approved"),
    REJECTED("अस्वीकृत", "Rejected");

    companion object {
        fun safeValueOf(raw: String?): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class TaskCadence(val hiLabel: String, val enLabel: String) {
    DAILY("रोज़ाना", "Daily"),
    WEEKLY("साप्ताहिक", "Weekly"),
    ONCE("एक बार", "One-Time");

    companion object {
        fun safeValueOf(raw: String?): TaskCadence =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

enum class StoreProvider(val label: String) {
    NONE("Not Configured"),
    GUMROAD("Gumroad"),
    SHOPIFY("Shopify"),
    ETSY("Etsy"),
    PAYHIP("Payhip");

    companion object {
        fun safeValueOf(raw: String?): StoreProvider =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class PaymentProvider(val label: String) {
    NONE("Not Configured"),
    RAZORPAY("Razorpay"),
    STRIPE("Stripe"),
    LEMON_SQUEEZY("Lemon Squeezy");

    companion object {
        fun safeValueOf(raw: String?): PaymentProvider =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class StorageProvider(val label: String) {
    NONE("Not Configured"),
    FIREBASE_STORAGE("Firebase Storage"),
    CLOUDFLARE_R2("Cloudflare R2"),
    AWS_S3("AWS S3");

    companion object {
        fun safeValueOf(raw: String?): StorageProvider =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class ConnectionStatus(val hiLabel: String, val enLabel: String) {
    NOT_CONFIGURED("सेट नहीं", "Not Configured"),
    CONFIGURED_UNTESTED("टेस्ट बाकी", "Untested"),
    VERIFIED("वेरिफाइड", "Verified"),
    TEST_FAILED("टेस्ट विफल", "Test Failed");

    companion object {
        fun safeValueOf(raw: String?): ConnectionStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_CONFIGURED
    }
}

enum class AssetStorageStatus(val hiLabel: String, val enLabel: String) {
    LOCAL_DRAFT_ONLY("केवल लोकल मैनिफेस्ट", "Local Manifest Only"),
    UPLOAD_PENDING_BACKEND("बैकएंड अपलोड बाकी", "Upload Pending Backend"),
    STORED_VERIFIED("वेरिफाइड स्टोर्ड", "Stored Verified");

    companion object {
        fun safeValueOf(raw: String?): AssetStorageStatus =
            entries.firstOrNull { it.name == raw } ?: LOCAL_DRAFT_ONLY
    }
}

enum class QaDecision(val hiLabel: String, val enLabel: String) {
    PASSED("QA पास", "QA Passed"),
    NEEDS_REVISION("सुधार आवश्यक", "Needs Revision"),
    REJECTED("अस्वीकृत", "Rejected");

    companion object {
        fun safeValueOf(raw: String?): QaDecision =
            entries.firstOrNull { it.name == raw } ?: NEEDS_REVISION
    }
}

enum class DeliveryStatus(val hiLabel: String, val enLabel: String) {
    AWAITING_BACKEND_SETUP("बैकएंड सेटअप बाकी", "Awaiting Backend Setup"),
    QUEUED_FOR_DISPATCH("डिस्पैच कतार में", "Queued for Dispatch"),
    DELIVERED_VERIFIED("वेरिफाइड डिलीवर", "Delivered Verified"),
    FAILED("विफल", "Failed");

    companion object {
        fun safeValueOf(raw: String?): DeliveryStatus =
            entries.firstOrNull { it.name == raw } ?: AWAITING_BACKEND_SETUP
    }
}

enum class JobRunStatus(val hiLabel: String, val enLabel: String) {
    SKIPPED_MISSING_BACKEND("बैकएंड सेट नहीं — स्किप", "Skipped (No Backend)"),
    AWAITING_AUTHORIZATION("मंजूरी की प्रतीक्षा", "Awaiting Authorization"),
    COMPLETED("पूर्ण", "Completed"),
    FAILED("विफल", "Failed");

    companion object {
        fun safeValueOf(raw: String?): JobRunStatus =
            entries.firstOrNull { it.name == raw } ?: SKIPPED_MISSING_BACKEND
    }
}

@Keep
@IgnoreExtraProperties
data class DigitalProduct(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = ProductCategory.STICKERS.name,
    val description: String = "",
    val outline: String = "",
    val priceInr: Double = 0.0,
    val estimatedCostInr: Double = 0.0,
    val status: String = ProductStatus.DRAFT.name,
    val dataSource: String = DataSourceType.REAL.name,
    val seoTags: List<String> = emptyList(),
    val externalUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FileAsset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val fileName: String = "",
    val mimeType: String = "application/zip",
    val fileSizeKb: Long = 0L,
    val storageProvider: String = StorageProvider.NONE.name,
    val storagePath: String = "",
    val sha256Checksum: String = "",
    val status: String = AssetStorageStatus.LOCAL_DRAFT_ONLY.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QualityReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val originalityChecked: Boolean = false,
    val filesCompleteChecked: Boolean = false,
    val pricingVerified: Boolean = false,
    val licenseIncluded: Boolean = false,
    val qualityScore: Long = 0L,
    val reviewNotes: String = "",
    val decision: String = QaDecision.NEEDS_REVISION.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SalesOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val category: String = ProductCategory.STICKERS.name,
    val buyerName: String = "",
    val grossAmountInr: Double = 0.0,
    val platformFeeInr: Double = 0.0,
    val netProfitInr: Double = 0.0,
    val status: String = OrderStatus.PAID.name,
    val dataSource: String = DataSourceType.REAL.name,
    val channel: String = SalesChannel.DIRECT_UPI.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DigitalDelivery(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val productTitle: String = "",
    val buyerName: String = "",
    val deliveryChannel: String = "UNCONFIGURED",
    val assetPath: String = "",
    val status: String = DeliveryStatus.AWAITING_BACKEND_SETUP.name,
    val failureReason: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScheduledTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val moduleType: String = "RESEARCH",
    val cadence: String = TaskCadence.DAILY.name,
    val scheduledTime: String = "09:00 IST",
    val enabled: Boolean = true,
    val requiresApproval: Boolean = true,
    val status: String = "SCHEDULED",
    val lastRunNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JobRunRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val moduleType: String = "AUTOMATION",
    val triggerSource: String = "MANUAL_APP",
    val status: String = JobRunStatus.SKIPPED_MISSING_BACKEND.name,
    val resultSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ApprovalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val moduleType: String = "CREATOR",
    val summary: String = "",
    val payloadPreview: String = "",
    val status: String = ApprovalStatus.PENDING.name,
    val decisionNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val moduleType: String = "AUTOMATION",
    val actionTitle: String = "",
    val detail: String = "",
    val severity: String = "INFO",
    val dataSource: String = DataSourceType.REAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reportDate: String = "",
    val language: String = "HI",
    val headline: String = "",
    val executiveSummary: String = "",
    val realRevenueInr: Double = 0.0,
    val realOrdersCount: Long = 0L,
    val pendingApprovalsCount: Long = 0L,
    val actionItems: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IntegrationSettings(
    @DocumentId val id: String = "config",
    val userId: String = "",
    val storeProvider: String = StoreProvider.NONE.name,
    val storePublicUrl: String = "",
    val paymentProvider: String = PaymentProvider.NONE.name,
    val storageProvider: String = StorageProvider.NONE.name,
    val storageBucketName: String = "",
    val currency: String = "INR",
    val backendWebhookUrl: String = "",
    val schedulerTimeIst: String = "09:00 IST",
    val requireApprovalBeforePublish: Boolean = true,
    val requireQaPassBeforePublish: Boolean = true,
    val requireApprovalBeforeSpend: Boolean = true,
    val requireApprovalBeforeSupportSend: Boolean = true,
    val demoModeEnabled: Boolean = false,
    val backendConnectionStatus: String = ConnectionStatus.NOT_CONFIGURED.name,
    val storeConnectionStatus: String = ConnectionStatus.NOT_CONFIGURED.name,
    val paymentConnectionStatus: String = ConnectionStatus.NOT_CONFIGURED.name,
    val storageConnectionStatus: String = ConnectionStatus.NOT_CONFIGURED.name,
    val schedulerConnectionStatus: String = ConnectionStatus.NOT_CONFIGURED.name,
    val missingCredentials: List<String> = emptyList(),
    val lastTestSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// AI Structured Output Models (in-memory domain objects from Gemini JSON)
data class ProductResearchIdea(
    val title: String,
    val category: ProductCategory,
    val demandScore: Int,
    val targetAudience: String,
    val suggestedPriceInr: Double,
    val whyItSells: String,
    val seoKeywords: List<String>
)

data class GeneratedProductBlueprint(
    val title: String,
    val category: ProductCategory,
    val description: String,
    val outline: String,
    val suggestedPriceInr: Double,
    val estimatedCostInr: Double,
    val seoTags: List<String>
)

data class StoreOptimizationResult(
    val optimizedTitle: String,
    val optimizedDescription: String,
    val suggestedPriceInr: Double,
    val seoTags: List<String>,
    val storeReadinessChecklist: List<String>
)

data class QualityAuditResult(
    val qualityScore: Int,
    val originalityVerdict: String,
    val missingItems: List<String>,
    val recommendation: String
)

data class MarketingCampaignResult(
    val campaignHeadline: String,
    val instagramReelsScript: String,
    val pinterestSeoPin: String,
    val whatsappBroadcast: String,
    val callToAction: String
)

data class SupportReplyResult(
    val detectedIntent: String,
    val suggestedReply: String,
    val policyNote: String,
    val needsHumanRefundReview: Boolean
)

data class DailyBriefingResult(
    val headline: String,
    val executiveSummary: String,
    val actionItems: List<String>
)
