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
    NONE("Not Connected"),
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
    NONE("Not Connected"),
    RAZORPAY("Razorpay"),
    STRIPE("Stripe"),
    LEMON_SQUEEZY("Lemon Squeezy");

    companion object {
        fun safeValueOf(raw: String?): PaymentProvider =
            entries.firstOrNull { it.name == raw } ?: NONE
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
    val currency: String = "INR",
    val backendWebhookUrl: String = "",
    val schedulerTimeIst: String = "09:00 IST",
    val requireApprovalBeforePublish: Boolean = true,
    val requireApprovalBeforeSupportSend: Boolean = true,
    val demoModeEnabled: Boolean = false,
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
