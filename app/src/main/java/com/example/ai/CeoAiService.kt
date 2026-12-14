package com.example.ai

import android.util.Log
import com.example.data.DailyBriefingResult
import com.example.data.DigitalProduct
import com.example.data.GeneratedProductBlueprint
import com.example.data.MarketingCampaignResult
import com.example.data.ProductCategory
import com.example.data.ProductResearchIdea
import com.example.data.QualityAuditResult
import com.example.data.StoreOptimizationResult
import com.example.data.SupportReplyResult
import com.example.i18n.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "CeoAiService"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val TIMEOUT_MS = 60_000L

class CeoAiService {

    private val researchModel by lazy {
        val ideaSchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Original digital product title"),
                "category" to Schema.enumeration(
                    values = listOf("STICKERS", "PLANNERS", "EBOOKS", "TEMPLATES"),
                    description = "Product category"
                ),
                "demandScore" to Schema.integer(description = "Demand score from 1 to 100"),
                "targetAudience" to Schema.string(description = "Specific buyer persona"),
                "suggestedPriceInr" to Schema.double(description = "Realistic price in INR"),
                "whyItSells" to Schema.string(description = "Concise market reasoning"),
                "seoKeywords" to Schema.array(
                    items = Schema.string(),
                    description = "Up to 5 high-intent SEO tags"
                )
            )
        )
        val rootSchema = Schema.obj(
            properties = mapOf(
                "ideas" to Schema.array(items = ideaSchema, description = "3 to 4 original digital product ideas")
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = rootSchema
            }
        )
    }

    private val creatorModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Compelling original product title under 90 chars"),
                "description" to Schema.string(description = "High-converting store listing description"),
                "outline" to Schema.string(description = "Detailed list of included files, sticker sheets, pages, chapters, or template frames"),
                "suggestedPriceInr" to Schema.double(description = "Recommended price in INR"),
                "estimatedCostInr" to Schema.double(description = "Estimated tool/payment fee cost per unit in INR"),
                "seoTags" to Schema.array(items = Schema.string(), description = "Up to 8 SEO keywords")
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val storeOptimizerModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "optimizedTitle" to Schema.string(),
                "optimizedDescription" to Schema.string(),
                "suggestedPriceInr" to Schema.double(),
                "seoTags" to Schema.array(items = Schema.string()),
                "storeReadinessChecklist" to Schema.array(items = Schema.string())
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val marketingModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "campaignHeadline" to Schema.string(),
                "instagramReelsScript" to Schema.string(),
                "pinterestSeoPin" to Schema.string(),
                "whatsappBroadcast" to Schema.string(),
                "callToAction" to Schema.string()
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val supportModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "detectedIntent" to Schema.string(),
                "suggestedReply" to Schema.string(),
                "policyNote" to Schema.string(),
                "needsHumanRefundReview" to Schema.boolean()
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val reportModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "headline" to Schema.string(),
                "executiveSummary" to Schema.string(),
                "actionItems" to Schema.array(items = Schema.string())
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val qualityAuditModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "qualityScore" to Schema.integer(description = "Quality score 0 to 100"),
                "originalityVerdict" to Schema.string(description = "Honest originality and copyright safety assessment"),
                "missingItems" to Schema.array(items = Schema.string(), description = "Missing files, license, or listing items"),
                "recommendation" to Schema.string(description = "Actionable next step before publishing")
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private fun languageInstruction(language: AppLanguage): String =
        if (language == AppLanguage.HINDI) {
            "Respond strictly in natural, modern Hindi (Devanagari script, easy business Hindi)."
        } else {
            "Respond strictly in clear, concise executive English."
        }

    suspend fun researchProducts(
        nichePrompt: String,
        category: ProductCategory,
        language: AppLanguage
    ): Result<List<ProductResearchIdea>> = runAiCall("Product Research AI") {
        val prompt = """
            You are Product Research AI inside AI Digital CEO.
            The business sells 100% ORIGINAL digital products: cute animal stickers, printable planners, ebooks, and social media templates.
            Focus category: ${category.name} (${category.enLabel}).
            User focus / topic: "${nichePrompt.ifBlank { "trending original digital downloads for Indian & global creators" }}".
            Generate 3 realistic, copyright-safe, original digital product opportunities.
            Do NOT fabricate past revenue claims. Give realistic INR pricing (e.g., 149 to 999 INR).
            ${languageInstruction(language)}
        """.trimIndent()

        val text = researchModel.generateContent(prompt).text
            ?: throw IllegalStateException("AI returned an empty research response.")
        val json = JSONObject(text)
        val arr = json.getJSONArray("ideas")
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val tagsArr = obj.optJSONArray("seoKeywords")
            val tags = if (tagsArr != null) {
                (0 until tagsArr.length()).map { idx -> tagsArr.getString(idx) }.take(8)
            } else emptyList()
            ProductResearchIdea(
                title = obj.getString("title").take(130),
                category = ProductCategory.safeValueOf(obj.optString("category", category.name)),
                demandScore = obj.optInt("demandScore", 78).coerceIn(1, 100),
                targetAudience = obj.optString("targetAudience", ""),
                suggestedPriceInr = obj.optDouble("suggestedPriceInr", 299.0).coerceAtLeast(49.0),
                whyItSells = obj.optString("whyItSells", ""),
                seoKeywords = tags
            )
        }
    }

    suspend fun createDigitalProductBlueprint(
        concept: String,
        category: ProductCategory,
        language: AppLanguage
    ): Result<GeneratedProductBlueprint> = runAiCall("Digital Product Creator") {
        val prompt = """
            You are Digital Product Creator inside AI Digital CEO.
            Create a complete, original, ready-to-produce digital product blueprint.
            Category: ${category.name} (${category.enLabel}).
            Concept: "$concept".
            Include a clear deliverables outline (exact sticker pack list / printable planner page plan / ebook chapters / Canva-style social media template layouts) so the creator can package authentic files.
            Keep title under 90 characters, description under 900 characters, outline under 1500 characters.
            ${languageInstruction(language)}
        """.trimIndent()

        val text = creatorModel.generateContent(prompt).text
            ?: throw IllegalStateException("AI returned an empty blueprint response.")
        val json = JSONObject(text)
        val tagsArr = json.optJSONArray("seoTags")
        val tags = if (tagsArr != null) {
            (0 until tagsArr.length()).map { idx -> tagsArr.getString(idx) }.take(8)
        } else emptyList()

        GeneratedProductBlueprint(
            title = json.getString("title").take(130),
            category = category,
            description = json.getString("description").take(1800),
            outline = json.getString("outline").take(2800),
            suggestedPriceInr = json.optDouble("suggestedPriceInr", 299.0).coerceIn(0.0, 100000.0),
            estimatedCostInr = json.optDouble("estimatedCostInr", 35.0).coerceIn(0.0, 50000.0),
            seoTags = tags
        )
    }

    suspend fun optimizeStoreListing(
        product: DigitalProduct,
        language: AppLanguage
    ): Result<StoreOptimizationResult> = runAiCall("AI Store Manager") {
        val prompt = """
            You are AI Store Manager inside AI Digital CEO.
            Optimize this digital product listing for conversion and organic search without faking reviews or external uploads.
            Product Title: ${product.title}
            Category: ${product.category}
            Current Description: ${product.description}
            Current Price (INR): ${product.priceInr}
            Provide an improved title, crisp description, recommended INR price, up to 8 SEO tags, and a 4-point human pre-publish checklist (file QA, mockup preview, license PDF, external store publish).
            ${languageInstruction(language)}
        """.trimIndent()

        val text = storeOptimizerModel.generateContent(prompt).text
            ?: throw IllegalStateException("AI returned an empty store optimization response.")
        val json = JSONObject(text)
        val tagsArr = json.optJSONArray("seoTags")
        val checklistArr = json.optJSONArray("storeReadinessChecklist")
        StoreOptimizationResult(
            optimizedTitle = json.getString("optimizedTitle").take(130),
            optimizedDescription = json.getString("optimizedDescription").take(1800),
            suggestedPriceInr = json.optDouble("suggestedPriceInr", product.priceInr).coerceIn(0.0, 100000.0),
            seoTags = if (tagsArr != null) (0 until tagsArr.length()).map { tagsArr.getString(it) }.take(8) else emptyList(),
            storeReadinessChecklist = if (checklistArr != null) (0 until checklistArr.length()).map { checklistArr.getString(it) }.take(6) else emptyList()
        )
    }

    suspend fun generateMarketingCampaign(
        productTitle: String,
        category: ProductCategory,
        offerNote: String,
        language: AppLanguage
    ): Result<MarketingCampaignResult> = runAiCall("Marketing AI") {
        val prompt = """
            You are Marketing AI inside AI Digital CEO.
            Draft an authentic, non-spammy launch campaign for this digital product:
            Product: "$productTitle" (${category.enLabel})
            Offer/Angle: "${offerNote.ifBlank { "Instant digital download, original artwork" }}".
            Create:
            1. campaignHeadline
            2. instagramReelsScript (15-second hook + visual cues)
            3. pinterestSeoPin (pin title + description + hashtags)
            4. whatsappBroadcast (short warm message for buyer community)
            5. callToAction
            Reminder: Never claim fake sales counts or fake urgency.
            ${languageInstruction(language)}
        """.trimIndent()

        val text = marketingModel.generateContent(prompt).text
            ?: throw IllegalStateException("AI returned an empty campaign response.")
        val json = JSONObject(text)
        MarketingCampaignResult(
            campaignHeadline = json.getString("campaignHeadline"),
            instagramReelsScript = json.getString("instagramReelsScript"),
            pinterestSeoPin = json.getString("pinterestSeoPin"),
            whatsappBroadcast = json.getString("whatsappBroadcast"),
            callToAction = json.getString("callToAction")
        )
    }

    suspend fun draftCustomerSupportReply(
        customerMessage: String,
        productContext: String,
        language: AppLanguage
    ): Result<SupportReplyResult> = runAiCall("Customer Support AI") {
        val prompt = """
            You are Customer Support AI inside AI Digital CEO for an original digital downloads store (stickers, printable planners, ebooks, templates).
            Customer Inquiry: "$customerMessage"
            Product Context: "${productContext.ifBlank { "Digital download order" }}"
            Draft a polite, clear, honest reply. Never promise an automated refund without human review — flag needsHumanRefundReview=true if the buyer mentions refund, chargeback, or duplicate charge.
            ${languageInstruction(language)}
        """.trimIndent()

        val text = supportModel.generateContent(prompt).text
            ?: throw IllegalStateException("AI returned an empty support reply.")
        val json = JSONObject(text)
        SupportReplyResult(
            detectedIntent = json.getString("detectedIntent"),
            suggestedReply = json.getString("suggestedReply"),
            policyNote = json.getString("policyNote"),
            needsHumanRefundReview = json.optBoolean("needsHumanRefundReview", false)
        )
    }

    suspend fun generateDailyExecutiveReport(
        realRevenueInr: Double,
        realProfitInr: Double,
        realOrdersCount: Int,
        realProductsCount: Int,
        pendingApprovalsCount: Int,
        activeTasksCount: Int,
        storeConnected: Boolean,
        paymentConnected: Boolean,
        language: AppLanguage
    ): Result<DailyBriefingResult> = runAiCall("Daily Report AI") {
        val prompt = """
            You are AI Digital CEO preparing today's verified executive daily report.
            STRICT HONESTY RULE: Report ONLY these verified real metrics. Do NOT invent or inflate sales. If real revenue is 0, state transparently that no verified real orders have been recorded yet and recommend concrete next steps.
            Verified Real Metrics:
            - Real Revenue (INR): $realRevenueInr
            - Real Net Profit (INR): $realProfitInr
            - Real Orders Count: $realOrdersCount
            - Real Catalog Products: $realProductsCount
            - Pending Human Approvals: $pendingApprovalsCount
            - Active Scheduled Tasks: $activeTasksCount
            - External Store Connected: $storeConnected
            - Payment Gateway Connected: $paymentConnected
            Produce a sharp executive headline, a 3-4 sentence executiveSummary, and 4 concrete prioritized actionItems.
            ${languageInstruction(language)}
        """.trimIndent()

        val text = reportModel.generateContent(prompt).text
            ?: throw IllegalStateException("AI returned an empty daily report.")
        val json = JSONObject(text)
        val itemsArr = json.optJSONArray("actionItems")
        val items = if (itemsArr != null) {
            (0 until itemsArr.length()).map { itemsArr.getString(it) }.take(8)
        } else emptyList()
        DailyBriefingResult(
            headline = json.getString("headline").take(220),
            executiveSummary = json.getString("executiveSummary").take(3500),
            actionItems = items
        )
    }

    suspend fun runQualityReviewAudit(
        product: DigitalProduct,
        language: AppLanguage
    ): Result<QualityAuditResult> = runAiCall("Quality Review AI") {
        val prompt = """
            You are Quality Review AI inside AI Digital CEO.
            Perform an honest, rigorous pre-publish quality & copyright originality audit for this digital product:
            Title: ${product.title}
            Category: ${product.category}
            Description: ${product.description}
            Deliverables Outline: ${product.outline}
            Price (INR): ${product.priceInr}
            SEO Tags: ${product.seoTags.joinToString(", ")}
            Return:
            - qualityScore (integer 0 to 100 — do not inflate scores for incomplete outlines)
            - originalityVerdict (copyright safety & originality check)
            - missingItems (up to 6 concrete missing files, mockups, license PDFs, or QA items)
            - recommendation (next required step before human publish approval)
            ${languageInstruction(language)}
        """.trimIndent()

        val text = qualityAuditModel.generateContent(prompt).text
            ?: throw IllegalStateException("AI returned an empty quality audit response.")
        val json = JSONObject(text)
        val missingArr = json.optJSONArray("missingItems")
        val missingItems = if (missingArr != null) {
            (0 until missingArr.length()).map { missingArr.getString(it) }.take(6)
        } else emptyList()

        QualityAuditResult(
            qualityScore = json.optInt("qualityScore", 65).coerceIn(0, 100),
            originalityVerdict = json.optString("originalityVerdict", "").take(600),
            missingItems = missingItems,
            recommendation = json.optString("recommendation", "").take(600)
        )
    }

    private suspend fun <T> runAiCall(moduleName: String, block: suspend () -> T): Result<T> {
        return try {
            val result = withTimeout(TIMEOUT_MS) { block() }
            Result.success(result)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "$moduleName timed out after 60s", e)
            Result.failure(IllegalStateException("$moduleName timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "$moduleName failed", e)
            Result.failure(e)
        }
    }
}
