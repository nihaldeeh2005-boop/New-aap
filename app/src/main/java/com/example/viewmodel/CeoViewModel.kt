package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CeoAiService
import com.example.data.ActivityLog
import com.example.data.ApprovalRequest
import com.example.data.ApprovalStatus
import com.example.data.AssetStorageStatus
import com.example.data.CeoRepository
import com.example.data.ConnectionStatus
import com.example.data.DailyReport
import com.example.data.DataSourceType
import com.example.data.DeliveryStatus
import com.example.data.DigitalDelivery
import com.example.data.DigitalProduct
import com.example.data.FileAsset
import com.example.data.GeneratedProductBlueprint
import com.example.data.IntegrationSettings
import com.example.data.JobRunRecord
import com.example.data.JobRunStatus
import com.example.data.MarketingCampaignResult
import com.example.data.OrderStatus
import com.example.data.PaymentProvider
import com.example.data.ProductCategory
import com.example.data.ProductResearchIdea
import com.example.data.ProductStatus
import com.example.data.QaDecision
import com.example.data.QualityAuditResult
import com.example.data.QualityReview
import com.example.data.SalesChannel
import com.example.data.SalesOrder
import com.example.data.ScheduledTask
import com.example.data.StorageProvider
import com.example.data.StoreOptimizationResult
import com.example.data.StoreProvider
import com.example.data.SupportReplyResult
import com.example.data.TaskCadence
import com.example.i18n.AppLanguage
import com.example.network.IntegrationVerifier
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CeoViewModel"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface StreamState<out T> {
    data object Loading : StreamState<Nothing>
    data class Success<T>(val data: T) : StreamState<T>
    data class Error(val message: String) : StreamState<Nothing>
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class FinancialLedgerMetrics(
    val grossRevenueInr: Double = 0.0,
    val platformFeesInr: Double = 0.0,
    val netProfitInr: Double = 0.0,
    val verifiedPayoutsInr: Double = 0.0,
    val pendingSettlementInr: Double = 0.0,
    val profitMarginPercent: Double = 0.0,
    val paidOrDeliveredOrders: Int = 0,
    val pendingOrders: Int = 0,
    val refundedOrders: Int = 0,
    val totalOrders: Int = 0,
    val categoryNetProfit: Map<ProductCategory, Double> = emptyMap()
)

data class DashboardSnapshot(
    val products: List<DigitalProduct> = emptyList(),
    val fileAssets: List<FileAsset> = emptyList(),
    val qualityReviews: List<QualityReview> = emptyList(),
    val orders: List<SalesOrder> = emptyList(),
    val deliveries: List<DigitalDelivery> = emptyList(),
    val tasks: List<ScheduledTask> = emptyList(),
    val jobRuns: List<JobRunRecord> = emptyList(),
    val approvals: List<ApprovalRequest> = emptyList(),
    val logs: List<ActivityLog> = emptyList(),
    val reports: List<DailyReport> = emptyList(),
    val settings: IntegrationSettings = IntegrationSettings(),
    val realMetrics: FinancialLedgerMetrics = FinancialLedgerMetrics(),
    val demoMetrics: FinancialLedgerMetrics = FinancialLedgerMetrics(),
    val realProductsCount: Int = 0,
    val demoProductsCount: Int = 0,
    val qaPassedCount: Int = 0,
    val pendingApprovalsCount: Int = 0,
    val activeTasksCount: Int = 0,
    val isLoading: Boolean = true,
    val streamError: String? = null
)

class CeoViewModel(
    private val repository: CeoRepository,
    private val aiService: CeoAiService,
    private val currentUserId: String
) : ViewModel() {

    private val productsStream = repository.observeProducts(currentUserId).toStreamState("products")
    private val assetsStream = repository.observeFileAssets(currentUserId).toStreamState("file_assets")
    private val reviewsStream = repository.observeQualityReviews(currentUserId).toStreamState("quality_reviews")
    private val ordersStream = repository.observeOrders(currentUserId).toStreamState("orders")
    private val deliveriesStream = repository.observeDigitalDeliveries(currentUserId).toStreamState("digital_deliveries")
    private val tasksStream = repository.observeScheduledTasks(currentUserId).toStreamState("tasks")
    private val jobRunsStream = repository.observeJobRuns(currentUserId).toStreamState("job_runs")
    private val approvalsStream = repository.observeApprovals(currentUserId).toStreamState("approvals")
    private val logsStream = repository.observeActivityLogs(currentUserId).toStreamState("logs")
    private val reportsStream = repository.observeDailyReports(currentUserId).toStreamState("reports")
    private val settingsStream = repository.observeIntegrationSettings(currentUserId).toStreamState("settings")

    private val groupA = combine(productsStream, assetsStream, reviewsStream, ordersStream) { a, b, c, d ->
        Quad(a, b, c, d)
    }
    private val groupB = combine(deliveriesStream, tasksStream, jobRunsStream, approvalsStream) { a, b, c, d ->
        Quad(a, b, c, d)
    }
    private val groupC = combine(logsStream, reportsStream, settingsStream) { a, b, c ->
        Triple(a, b, c)
    }

    val dashboardState: StateFlow<DashboardSnapshot> = combine(groupA, groupB, groupC) { a, b, c ->
        val products = (a.first as? StreamState.Success)?.data.orEmpty()
        val assets = (a.second as? StreamState.Success)?.data.orEmpty()
        val reviews = (a.third as? StreamState.Success)?.data.orEmpty()
        val orders = (a.fourth as? StreamState.Success)?.data.orEmpty()

        val deliveries = (b.first as? StreamState.Success)?.data.orEmpty()
        val tasks = (b.second as? StreamState.Success)?.data.orEmpty()
        val jobRuns = (b.third as? StreamState.Success)?.data.orEmpty()
        val approvals = (b.fourth as? StreamState.Success)?.data.orEmpty()

        val logs = (c.first as? StreamState.Success)?.data.orEmpty()
        val reports = (c.second as? StreamState.Success)?.data.orEmpty()
        val settings = (c.third as? StreamState.Success)?.data ?: IntegrationSettings(userId = currentUserId)

        val anyError = listOf(
            a.first, a.second, a.third, a.fourth,
            b.first, b.second, b.third, b.fourth,
            c.first, c.second, c.third
        ).filterIsInstance<StreamState.Error>().firstOrNull()?.message

        val anyLoading = listOf(a.first, a.fourth, b.second, b.fourth).all { it is StreamState.Loading }

        val realOrders = orders.filter { DataSourceType.safeValueOf(it.dataSource) == DataSourceType.REAL }
        val demoOrders = orders.filter { DataSourceType.safeValueOf(it.dataSource) == DataSourceType.DEMO }

        DashboardSnapshot(
            products = products,
            fileAssets = assets,
            qualityReviews = reviews,
            orders = orders,
            deliveries = deliveries,
            tasks = tasks,
            jobRuns = jobRuns,
            approvals = approvals,
            logs = logs,
            reports = reports,
            settings = settings,
            realMetrics = computeMetrics(realOrders),
            demoMetrics = computeMetrics(demoOrders),
            realProductsCount = products.count { DataSourceType.safeValueOf(it.dataSource) == DataSourceType.REAL },
            demoProductsCount = products.count { DataSourceType.safeValueOf(it.dataSource) == DataSourceType.DEMO },
            qaPassedCount = reviews.count { QaDecision.safeValueOf(it.decision) == QaDecision.PASSED },
            pendingApprovalsCount = approvals.count { ApprovalStatus.safeValueOf(it.status) == ApprovalStatus.PENDING },
            activeTasksCount = tasks.count { it.enabled },
            isLoading = anyLoading,
            streamError = anyError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = DashboardSnapshot()
    )

    // AI & Verification States
    private val _researchState = MutableStateFlow<AiTaskState<List<ProductResearchIdea>>>(AiTaskState.Idle)
    val researchState: StateFlow<AiTaskState<List<ProductResearchIdea>>> = _researchState.asStateFlow()

    private val _creatorState = MutableStateFlow<AiTaskState<GeneratedProductBlueprint>>(AiTaskState.Idle)
    val creatorState: StateFlow<AiTaskState<GeneratedProductBlueprint>> = _creatorState.asStateFlow()

    private val _optimizerState = MutableStateFlow<AiTaskState<Pair<String, StoreOptimizationResult>>>(AiTaskState.Idle)
    val optimizerState: StateFlow<AiTaskState<Pair<String, StoreOptimizationResult>>> = _optimizerState.asStateFlow()

    private val _qaAuditState = MutableStateFlow<AiTaskState<Pair<String, QualityAuditResult>>>(AiTaskState.Idle)
    val qaAuditState: StateFlow<AiTaskState<Pair<String, QualityAuditResult>>> = _qaAuditState.asStateFlow()

    private val _marketingState = MutableStateFlow<AiTaskState<MarketingCampaignResult>>(AiTaskState.Idle)
    val marketingState: StateFlow<AiTaskState<MarketingCampaignResult>> = _marketingState.asStateFlow()

    private val _supportState = MutableStateFlow<AiTaskState<SupportReplyResult>>(AiTaskState.Idle)
    val supportState: StateFlow<AiTaskState<SupportReplyResult>> = _supportState.asStateFlow()

    private val _reportGenerating = MutableStateFlow(false)
    val reportGenerating: StateFlow<Boolean> = _reportGenerating.asStateFlow()

    private val _testingConnections = MutableStateFlow(false)
    val testingConnections: StateFlow<Boolean> = _testingConnections.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    private fun <T> Flow<T>.toStreamState(label: String): StateFlow<StreamState<T>> =
        this.map<T, StreamState<T>> { StreamState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(StreamState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = StreamState.Loading
            )

    private fun computeMetrics(orders: List<SalesOrder>): FinancialLedgerMetrics {
        if (orders.isEmpty()) return FinancialLedgerMetrics()
        val delivered = orders.filter { OrderStatus.safeValueOf(it.status) == OrderStatus.DELIVERED }
        val paid = orders.filter { OrderStatus.safeValueOf(it.status) == OrderStatus.PAID }
        val activeSales = delivered + paid
        val pending = orders.filter { OrderStatus.safeValueOf(it.status) == OrderStatus.PENDING }
        val gross = activeSales.sumOf { it.grossAmountInr }
        val fees = activeSales.sumOf { it.platformFeeInr }
        val net = activeSales.sumOf { it.netProfitInr }
        val margin = if (gross > 0.0) (net / gross) * 100.0 else 0.0
        val categoryMap = ProductCategory.entries.associateWith { cat ->
            activeSales.filter { ProductCategory.safeValueOf(it.category) == cat }
                .sumOf { it.netProfitInr }
        }
        return FinancialLedgerMetrics(
            grossRevenueInr = gross,
            platformFeesInr = fees,
            netProfitInr = net,
            verifiedPayoutsInr = delivered.sumOf { it.netProfitInr },
            pendingSettlementInr = paid.sumOf { it.netProfitInr } + pending.sumOf { it.netProfitInr },
            profitMarginPercent = margin,
            paidOrDeliveredOrders = activeSales.size,
            pendingOrders = pending.size,
            refundedOrders = orders.count { OrderStatus.safeValueOf(it.status) == OrderStatus.REFUNDED },
            totalOrders = orders.size,
            categoryNetProfit = categoryMap
        )
    }

    // --- 1. PRODUCT RESEARCH AI ---

    fun runProductResearch(nichePrompt: String, category: ProductCategory, language: AppLanguage) {
        viewModelScope.launch {
            _researchState.value = AiTaskState.Loading
            val result = aiService.researchProducts(nichePrompt, category, language)
            result.onSuccess { ideas ->
                _researchState.value = AiTaskState.Success(ideas)
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "RESEARCH",
                    actionTitle = "Product Research AI Completed",
                    detail = "Generated ${ideas.size} original ${category.enLabel} concepts for '$nichePrompt'.",
                    severity = "SUCCESS"
                )
            }.onFailure { err ->
                _researchState.value = AiTaskState.Error(err.localizedMessage ?: "Research AI failed.")
            }
        }
    }

    fun saveResearchIdeaAsDraft(idea: ProductResearchIdea) {
        viewModelScope.launch {
            repository.createProduct(
                userId = currentUserId,
                title = idea.title,
                category = idea.category,
                description = "${idea.whyItSells}\nTarget Audience: ${idea.targetAudience}",
                outline = "Drafted from Product Research AI (Demand Score: ${idea.demandScore}/100). Next step: finalize files in Digital Product Creator & complete QA review.",
                priceInr = idea.suggestedPriceInr,
                estimatedCostInr = (idea.suggestedPriceInr * 0.12).coerceAtLeast(15.0),
                status = ProductStatus.DRAFT,
                dataSource = DataSourceType.REAL,
                seoTags = idea.seoKeywords
            ).onSuccess {
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "RESEARCH",
                    actionTitle = "Saved Product Idea to Catalog",
                    detail = "'${idea.title}' added as REAL Draft product (not published).",
                    severity = "INFO"
                )
                _statusBanner.value = "Draft saved: ${idea.title}"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save draft"
            }
        }
    }

    // --- 2. DIGITAL PRODUCT CREATOR ---

    fun runProductCreator(concept: String, category: ProductCategory, language: AppLanguage) {
        if (concept.isBlank()) {
            _creatorState.value = AiTaskState.Error(
                if (language == AppLanguage.HINDI) "कृपया प्रोडक्ट कॉन्सेप्ट लिखें।" else "Please enter a product concept."
            )
            return
        }
        viewModelScope.launch {
            _creatorState.value = AiTaskState.Loading
            val result = aiService.createDigitalProductBlueprint(concept, category, language)
            result.onSuccess { blueprint ->
                _creatorState.value = AiTaskState.Success(blueprint)
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "CREATOR",
                    actionTitle = "Digital Product Blueprint Created",
                    detail = "AI drafted '${blueprint.title}' (${category.enLabel}). Awaiting QA & approval.",
                    severity = "SUCCESS"
                )
            }.onFailure { err ->
                _creatorState.value = AiTaskState.Error(err.localizedMessage ?: "Creator AI failed.")
            }
        }
    }

    fun saveBlueprintWithApproval(blueprint: GeneratedProductBlueprint) {
        viewModelScope.launch {
            val requireApproval = dashboardState.value.settings.requireApprovalBeforePublish
            val initialStatus = if (requireApproval) ProductStatus.AWAITING_APPROVAL else ProductStatus.DRAFT
            repository.createProduct(
                userId = currentUserId,
                title = blueprint.title,
                category = blueprint.category,
                description = blueprint.description,
                outline = blueprint.outline,
                priceInr = blueprint.suggestedPriceInr,
                estimatedCostInr = blueprint.estimatedCostInr,
                status = initialStatus,
                dataSource = DataSourceType.REAL,
                seoTags = blueprint.seoTags
            ).onSuccess {
                if (requireApproval) {
                    repository.createApprovalRequest(
                        userId = currentUserId,
                        title = "Approve Product: ${blueprint.title}",
                        moduleType = "CREATOR",
                        summary = "Review AI-generated digital product outline, INR ${blueprint.suggestedPriceInr.toInt()} price, attach files, and complete QA before external store publish.",
                        payloadPreview = "${blueprint.description}\n\nOutline:\n${blueprint.outline}"
                    )
                }
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "CREATOR",
                    actionTitle = "Saved Product Blueprint",
                    detail = "'${blueprint.title}' saved as ${initialStatus.enLabel}. Not published externally.",
                    severity = "SUCCESS"
                )
                _statusBanner.value = "Blueprint saved (${initialStatus.enLabel})"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save blueprint"
            }
        }
    }

    // --- 3. AI STORE MANAGER, QUALITY REVIEW & FILE STORAGE ---

    fun optimizeProductListing(product: DigitalProduct, language: AppLanguage) {
        viewModelScope.launch {
            _optimizerState.value = AiTaskState.Loading
            aiService.optimizeStoreListing(product, language).onSuccess { opt ->
                _optimizerState.value = AiTaskState.Success(product.id to opt)
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "STORE",
                    actionTitle = "Store Listing SEO Optimized",
                    detail = "AI generated SEO optimization for '${product.title}'.",
                    severity = "INFO"
                )
            }.onFailure { err ->
                _optimizerState.value = AiTaskState.Error(err.localizedMessage ?: "Optimization failed.")
            }
        }
    }

    fun applyStoreOptimization(product: DigitalProduct, optimization: StoreOptimizationResult) {
        viewModelScope.launch {
            repository.applyProductOptimization(
                userId = currentUserId,
                productId = product.id,
                optimizedTitle = optimization.optimizedTitle,
                optimizedDescription = optimization.optimizedDescription,
                suggestedPriceInr = optimization.suggestedPriceInr,
                seoTags = optimization.seoTags
            ).onSuccess {
                _optimizerState.value = AiTaskState.Idle
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "STORE",
                    actionTitle = "Applied SEO Optimization",
                    detail = "Updated '${optimization.optimizedTitle}' in Firestore catalog.",
                    severity = "SUCCESS"
                )
                _statusBanner.value = "Listing updated: ${optimization.optimizedTitle}"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to apply optimization"
            }
        }
    }

    fun updateProductStatus(product: DigitalProduct, newStatus: ProductStatus) {
        viewModelScope.launch {
            val snap = dashboardState.value
            // Authorization & QA guardrails before Ready/Published
            if (newStatus == ProductStatus.READY_TO_PUBLISH || newStatus == ProductStatus.PUBLISHED_EXTERNAL) {
                if (snap.settings.requireQaPassBeforePublish) {
                    val hasQaPass = snap.qualityReviews.any {
                        it.productId == product.id && QaDecision.safeValueOf(it.decision) == QaDecision.PASSED
                    }
                    if (!hasQaPass) {
                        _statusBanner.value = "Blocked: Quality Review (QA PASS) required before publish."
                        repository.logActivity(
                            userId = currentUserId,
                            moduleType = "QA",
                            actionTitle = "Publish Blocked — QA Required",
                            detail = "'${product.title}' requires a passed Quality Review before moving to ${newStatus.enLabel}.",
                            severity = "WARNING"
                        )
                        return@launch
                    }
                }
                if (newStatus == ProductStatus.PUBLISHED_EXTERNAL &&
                    ConnectionStatus.safeValueOf(snap.settings.storeConnectionStatus) != ConnectionStatus.VERIFIED
                ) {
                    _statusBanner.value = "Blocked: Store integration not verified. Test connection in Settings first."
                    return@launch
                }
            }

            repository.updateProductStatus(currentUserId, product.id, newStatus).onSuccess {
                if (newStatus == ProductStatus.AWAITING_APPROVAL) {
                    repository.createApprovalRequest(
                        userId = currentUserId,
                        title = "Publish Approval: ${product.title}",
                        moduleType = "STORE",
                        summary = "Approve product readiness before publishing to external storefront.",
                        payloadPreview = "Price: INR ${product.priceInr.toInt()} | Tags: ${product.seoTags.joinToString(", ")}"
                    )
                }
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "STORE",
                    actionTitle = "Product Status Changed",
                    detail = "'${product.title}' moved to ${newStatus.enLabel}.",
                    severity = "INFO",
                    dataSource = DataSourceType.safeValueOf(product.dataSource)
                )
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to update status"
            }
        }
    }

    fun deleteProduct(product: DigitalProduct) {
        viewModelScope.launch {
            repository.deleteProduct(currentUserId, product.id).onSuccess {
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "STORE",
                    actionTitle = "Product Removed",
                    detail = "Removed '${product.title}' from catalog.",
                    severity = "WARNING",
                    dataSource = DataSourceType.safeValueOf(product.dataSource)
                )
            }
        }
    }

    fun runAiQualityAudit(product: DigitalProduct, language: AppLanguage) {
        viewModelScope.launch {
            _qaAuditState.value = AiTaskState.Loading
            aiService.runQualityReviewAudit(product, language).onSuccess { audit ->
                _qaAuditState.value = AiTaskState.Success(product.id to audit)
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "QA",
                    actionTitle = "AI Quality Audit Completed",
                    detail = "'${product.title}' scored ${audit.qualityScore}/100.",
                    severity = "INFO"
                )
            }.onFailure { err ->
                _qaAuditState.value = AiTaskState.Error(err.localizedMessage ?: "QA audit failed.")
            }
        }
    }

    fun submitQualityReview(
        product: DigitalProduct,
        originalityChecked: Boolean,
        filesCompleteChecked: Boolean,
        pricingVerified: Boolean,
        licenseIncluded: Boolean,
        qualityScore: Int,
        notes: String
    ) {
        viewModelScope.launch {
            val allPassed = originalityChecked && filesCompleteChecked && pricingVerified && licenseIncluded && qualityScore >= 70
            val decision = if (allPassed) QaDecision.PASSED else QaDecision.NEEDS_REVISION
            repository.saveQualityReview(
                userId = currentUserId,
                productId = product.id,
                productTitle = product.title,
                originalityChecked = originalityChecked,
                filesCompleteChecked = filesCompleteChecked,
                pricingVerified = pricingVerified,
                licenseIncluded = licenseIncluded,
                qualityScore = qualityScore.toLong(),
                reviewNotes = notes.ifBlank { if (allPassed) "All originality & file QA checks verified." else "Revision required before publish." },
                decision = decision
            ).onSuccess {
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "QA",
                    actionTitle = "Quality Review Recorded (${decision.enLabel})",
                    detail = "'${product.title}' QA Score: $qualityScore/100.",
                    severity = if (allPassed) "SUCCESS" else "WARNING"
                )
                _statusBanner.value = "QA Review saved: ${decision.enLabel}"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save QA review"
            }
        }
    }

    fun registerFileAsset(
        productId: String,
        productTitle: String,
        fileName: String,
        mimeType: String,
        fileSizeKb: Long,
        checksum: String
    ) {
        viewModelScope.launch {
            val settings = dashboardState.value.settings
            val provider = StorageProvider.safeValueOf(settings.storageProvider)
            val storageVerified = ConnectionStatus.safeValueOf(settings.storageConnectionStatus) == ConnectionStatus.VERIFIED
            val status = when {
                provider == StorageProvider.NONE -> AssetStorageStatus.LOCAL_DRAFT_ONLY
                storageVerified -> AssetStorageStatus.UPLOAD_PENDING_BACKEND
                else -> AssetStorageStatus.LOCAL_DRAFT_ONLY
            }
            val bucketPrefix = settings.storageBucketName.ifBlank { "unconfigured-bucket" }
            val path = "$bucketPrefix/users/$currentUserId/$fileName"
            repository.registerFileAsset(
                userId = currentUserId,
                productId = productId,
                productTitle = productTitle,
                fileName = fileName,
                mimeType = mimeType,
                fileSizeKb = fileSizeKb,
                storageProvider = provider,
                storagePath = path,
                sha256Checksum = checksum.ifBlank { "pending-server-hash" },
                status = status
            ).onSuccess {
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "STORAGE",
                    actionTitle = "File Asset Manifest Registered",
                    detail = "'$fileName' (${fileSizeKb}KB) recorded as ${status.enLabel}. Actual binary upload requires verified storage backend.",
                    severity = "INFO"
                )
                _statusBanner.value = "Asset manifest saved (${status.enLabel})"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to register asset"
            }
        }
    }

    fun deleteFileAsset(asset: FileAsset) {
        viewModelScope.launch {
            repository.deleteFileAsset(currentUserId, asset.id)
        }
    }

    // --- 4. MARKETING AI ---

    fun runMarketingAi(
        productTitle: String,
        category: ProductCategory,
        offerNote: String,
        language: AppLanguage
    ) {
        if (productTitle.isBlank()) {
            _marketingState.value = AiTaskState.Error(
                if (language == AppLanguage.HINDI) "कृपया प्रोडक्ट का नाम लिखें।" else "Please enter a product title."
            )
            return
        }
        viewModelScope.launch {
            _marketingState.value = AiTaskState.Loading
            aiService.generateMarketingCampaign(productTitle, category, offerNote, language).onSuccess { campaign ->
                _marketingState.value = AiTaskState.Success(campaign)
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "MARKETING",
                    actionTitle = "Marketing Campaign Drafted",
                    detail = "Generated Reels, Pinterest & WhatsApp campaign for '$productTitle'.",
                    severity = "SUCCESS"
                )
            }.onFailure { err ->
                _marketingState.value = AiTaskState.Error(err.localizedMessage ?: "Marketing AI failed.")
            }
        }
    }

    fun queueCampaignForApproval(campaign: MarketingCampaignResult) {
        viewModelScope.launch {
            val preview = "Reels:\n${campaign.instagramReelsScript}\n\nPinterest:\n${campaign.pinterestSeoPin}\n\nWhatsApp:\n${campaign.whatsappBroadcast}"
            repository.createApprovalRequest(
                userId = currentUserId,
                title = "Approve Campaign: ${campaign.campaignHeadline.take(80)}",
                moduleType = "MARKETING",
                summary = "Human approval required before publishing social campaign copy or spending any ad budget.",
                payloadPreview = preview
            ).onSuccess {
                _statusBanner.value = "Queued for approval"
            }
        }
    }

    // --- 5. CUSTOMER SUPPORT AI ---

    fun runCustomerSupportAi(
        customerMessage: String,
        productContext: String,
        language: AppLanguage
    ) {
        if (customerMessage.isBlank()) {
            _supportState.value = AiTaskState.Error(
                if (language == AppLanguage.HINDI) "कृपया ग्राहक का संदेश लिखें।" else "Please enter a customer inquiry."
            )
            return
        }
        viewModelScope.launch {
            _supportState.value = AiTaskState.Loading
            aiService.draftCustomerSupportReply(customerMessage, productContext, language).onSuccess { reply ->
                _supportState.value = AiTaskState.Success(reply)
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "SUPPORT",
                    actionTitle = "Support Reply Drafted",
                    detail = "Intent: ${reply.detectedIntent}. Approval required before sending.",
                    severity = if (reply.needsHumanRefundReview) "WARNING" else "INFO"
                )
            }.onFailure { err ->
                _supportState.value = AiTaskState.Error(err.localizedMessage ?: "Support AI failed.")
            }
        }
    }

    fun queueSupportReplyForApproval(reply: SupportReplyResult) {
        viewModelScope.launch {
            repository.createApprovalRequest(
                userId = currentUserId,
                title = "Approve Support Reply: ${reply.detectedIntent.take(60)}",
                moduleType = "SUPPORT",
                summary = if (reply.needsHumanRefundReview) {
                    "FLAGGED: Refund/billing inquiry — human payment verification mandatory."
                } else {
                    "Review drafted customer support reply before sending."
                },
                payloadPreview = "${reply.suggestedReply}\n\nPolicy Note: ${reply.policyNote}"
            ).onSuccess {
                _statusBanner.value = "Support reply queued for approval"
            }
        }
    }

    // --- 6. SALES TRACKER & AUTOMATED DIGITAL DELIVERY ---

    fun recordVerifiedRealOrder(
        orderNumber: String,
        productTitle: String,
        category: ProductCategory,
        buyerName: String,
        grossAmountInr: Double,
        platformFeeInr: Double,
        status: OrderStatus,
        channel: SalesChannel
    ) {
        viewModelScope.launch {
            repository.recordOrder(
                userId = currentUserId,
                orderNumber = orderNumber,
                productId = "manual_verified",
                productTitle = productTitle,
                category = category,
                buyerName = buyerName,
                grossAmountInr = grossAmountInr,
                platformFeeInr = platformFeeInr,
                status = status,
                dataSource = DataSourceType.REAL,
                channel = channel
            ).onSuccess {
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "SALES",
                    actionTitle = "Verified Real Order Logged",
                    detail = "Order $orderNumber (${channel.enLabel}) for INR ${grossAmountInr.toInt()} recorded.",
                    severity = "SUCCESS",
                    dataSource = DataSourceType.REAL
                )
                _statusBanner.value = "Verified real order $orderNumber saved"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to record order"
            }
        }
    }

    fun updateOrderStatus(order: SalesOrder, newStatus: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(currentUserId, order.id, newStatus).onSuccess {
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "SALES",
                    actionTitle = "Order Status Updated",
                    detail = "Order ${order.orderNumber} -> ${newStatus.enLabel}.",
                    severity = "INFO",
                    dataSource = DataSourceType.safeValueOf(order.dataSource)
                )
            }
        }
    }

    fun triggerDigitalDelivery(order: SalesOrder) {
        viewModelScope.launch {
            val snap = dashboardState.value
            val backendVerified = ConnectionStatus.safeValueOf(snap.settings.backendConnectionStatus) == ConnectionStatus.VERIFIED
            val storageVerified = ConnectionStatus.safeValueOf(snap.settings.storageConnectionStatus) == ConnectionStatus.VERIFIED
            val matchingAsset = snap.fileAssets.firstOrNull {
                it.productTitle.equals(order.productTitle, ignoreCase = true) || it.productId == order.productId
            }

            val (channel, status, reason) = when {
                !backendVerified || !storageVerified -> Triple(
                    "UNCONFIGURED",
                    DeliveryStatus.AWAITING_BACKEND_SETUP,
                    "Automated download delivery requires verified Backend Server & File Storage credentials. Delivery was NOT faked."
                )
                matchingAsset == null -> Triple(
                    "BACKEND_SIGNED_LINK",
                    DeliveryStatus.FAILED,
                    "No file asset manifest attached to '${order.productTitle}'. Register asset in QA & Storage first."
                )
                else -> Triple(
                    "BACKEND_SIGNED_LINK",
                    DeliveryStatus.QUEUED_FOR_DISPATCH,
                    null
                )
            }

            repository.createDigitalDelivery(
                userId = currentUserId,
                orderId = order.id,
                orderNumber = order.orderNumber,
                productTitle = order.productTitle,
                buyerName = order.buyerName,
                deliveryChannel = channel,
                assetPath = matchingAsset?.storagePath ?: "unassigned",
                status = status,
                failureReason = reason
            ).onSuccess {
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "DELIVERY",
                    actionTitle = "Digital Delivery: ${status.enLabel}",
                    detail = reason ?: "Queued signed download link dispatch for order ${order.orderNumber}.",
                    severity = if (status == DeliveryStatus.QUEUED_FOR_DISPATCH) "SUCCESS" else "WARNING"
                )
                _statusBanner.value = reason ?: "Delivery queued for ${order.orderNumber}"
            }
        }
    }

    // --- 7. DAILY AUTOMATION, TASKS, JOB RUNS, APPROVALS & REPORTS ---

    fun createScheduledTask(
        title: String,
        moduleType: String,
        cadence: TaskCadence,
        scheduledTime: String,
        requiresApproval: Boolean
    ) {
        viewModelScope.launch {
            val verified = ConnectionStatus.safeValueOf(dashboardState.value.settings.schedulerConnectionStatus) == ConnectionStatus.VERIFIED
            val runNote = if (verified) {
                "Verified Cloud Scheduler webhook ready ($scheduledTime)."
            } else {
                "Saved in Firestore — backend scheduler not yet verified. Jobs will not fake completion."
            }
            repository.createScheduledTask(
                userId = currentUserId,
                title = title,
                moduleType = moduleType,
                cadence = cadence,
                scheduledTime = scheduledTime,
                requiresApproval = requiresApproval,
                lastRunNote = runNote
            ).onSuccess {
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "AUTOMATION",
                    actionTitle = "Scheduled Task Created",
                    detail = "'$title' (${cadence.enLabel} @ $scheduledTime). Requires approval: $requiresApproval.",
                    severity = "INFO"
                )
                _statusBanner.value = "Scheduled task saved"
            }
        }
    }

    fun toggleScheduledTask(task: ScheduledTask) {
        viewModelScope.launch {
            repository.toggleScheduledTask(currentUserId, task.id, !task.enabled)
        }
    }

    fun deleteScheduledTask(task: ScheduledTask) {
        viewModelScope.launch {
            repository.deleteScheduledTask(currentUserId, task.id)
        }
    }

    fun checkAndRecordJobRun(task: ScheduledTask) {
        viewModelScope.launch {
            val snap = dashboardState.value
            val schedulerVerified = ConnectionStatus.safeValueOf(snap.settings.schedulerConnectionStatus) == ConnectionStatus.VERIFIED
            val (status, summary) = when {
                !schedulerVerified -> JobRunStatus.SKIPPED_MISSING_BACKEND to
                    "Skipped honestly: Backend Scheduler is not verified yet. Configure & test Backend URL + SCHEDULER_AUTH_SECRET first."
                task.requiresApproval -> JobRunStatus.AWAITING_AUTHORIZATION to
                    "Paused at Authorization Gate: Human approval requested before executing '${task.title}'."
                else -> JobRunStatus.AWAITING_AUTHORIZATION to
                    "Ready for Cloud Scheduler trigger via POST /api/v1/scheduler/daily-run."
            }
            if (status == JobRunStatus.AWAITING_AUTHORIZATION && task.requiresApproval) {
                repository.createApprovalRequest(
                    userId = currentUserId,
                    title = "Authorize Job: ${task.title}",
                    moduleType = "AUTOMATION",
                    summary = "Approve scheduled execution for ${task.moduleType} (${task.cadence} @ ${task.scheduledTime}).",
                    payloadPreview = summary
                )
            }
            repository.recordJobRun(
                userId = currentUserId,
                taskId = task.id,
                taskTitle = task.title,
                moduleType = task.moduleType,
                triggerSource = "MANUAL_APP",
                status = status,
                resultSummary = summary
            ).onSuccess {
                _statusBanner.value = status.enLabel
            }
        }
    }

    fun resolveApproval(approval: ApprovalRequest, approved: Boolean, note: String) {
        viewModelScope.launch {
            val decisionText = note.ifBlank { if (approved) "Approved by CEO" else "Rejected by CEO" }
            repository.resolveApproval(currentUserId, approval.id, approved, decisionText).onSuccess {
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "AUTOMATION",
                    actionTitle = if (approved) "Approval Granted" else "Approval Rejected",
                    detail = "'${approval.title}': $decisionText",
                    severity = if (approved) "SUCCESS" else "WARNING"
                )
                _statusBanner.value = if (approved) "Approved" else "Rejected"
            }
        }
    }

    fun generateDailyReport(language: AppLanguage) {
        viewModelScope.launch {
            _reportGenerating.value = true
            val snap = dashboardState.value
            val storeVerified = ConnectionStatus.safeValueOf(snap.settings.storeConnectionStatus) == ConnectionStatus.VERIFIED
            val paymentVerified = ConnectionStatus.safeValueOf(snap.settings.paymentConnectionStatus) == ConnectionStatus.VERIFIED
            aiService.generateDailyExecutiveReport(
                realRevenueInr = snap.realMetrics.grossRevenueInr,
                realProfitInr = snap.realMetrics.netProfitInr,
                realOrdersCount = snap.realMetrics.totalOrders,
                realProductsCount = snap.realProductsCount,
                pendingApprovalsCount = snap.pendingApprovalsCount,
                activeTasksCount = snap.activeTasksCount,
                storeConnected = storeVerified,
                paymentConnected = paymentVerified,
                language = language
            ).onSuccess { briefing ->
                repository.saveDailyReport(
                    userId = currentUserId,
                    languageCode = language.code,
                    headline = briefing.headline,
                    executiveSummary = briefing.executiveSummary,
                    realRevenueInr = snap.realMetrics.grossRevenueInr,
                    realOrdersCount = snap.realMetrics.totalOrders.toLong(),
                    pendingApprovalsCount = snap.pendingApprovalsCount.toLong(),
                    actionItems = briefing.actionItems
                ).onSuccess {
                    repository.logActivity(
                        userId = currentUserId,
                        moduleType = "AUTOMATION",
                        actionTitle = "Daily Executive Report Generated",
                        detail = "Verified briefing created based on ${snap.realMetrics.totalOrders} real orders (INR ${snap.realMetrics.grossRevenueInr.toInt()}).",
                        severity = "SUCCESS"
                    )
                    _statusBanner.value = if (language == AppLanguage.HINDI) "दैनिक रिपोर्ट तैयार!" else "Daily report generated!"
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Report generation failed"
            }
            _reportGenerating.value = false
        }
    }

    // --- 8. INTEGRATION SETTINGS & LIVE CONNECTION VERIFICATION ---

    fun saveIntegrationSettings(settings: IntegrationSettings) {
        viewModelScope.launch {
            val missing = IntegrationVerifier.computeStaticMissingCredentials(settings)
            val normalized = settings.copy(
                backendConnectionStatus = if (settings.backendWebhookUrl.isBlank()) ConnectionStatus.NOT_CONFIGURED.name else ConnectionStatus.CONFIGURED_UNTESTED.name,
                storeConnectionStatus = if (settings.storeProvider == StoreProvider.NONE.name) ConnectionStatus.NOT_CONFIGURED.name else ConnectionStatus.CONFIGURED_UNTESTED.name,
                paymentConnectionStatus = if (settings.paymentProvider == PaymentProvider.NONE.name) ConnectionStatus.NOT_CONFIGURED.name else ConnectionStatus.CONFIGURED_UNTESTED.name,
                storageConnectionStatus = if (settings.storageProvider == StorageProvider.NONE.name) ConnectionStatus.NOT_CONFIGURED.name else ConnectionStatus.CONFIGURED_UNTESTED.name,
                schedulerConnectionStatus = if (settings.backendWebhookUrl.isBlank()) ConnectionStatus.NOT_CONFIGURED.name else ConnectionStatus.CONFIGURED_UNTESTED.name,
                missingCredentials = missing,
                lastTestSummary = "Saved. Tap 'Test Live Connection' to verify server credentials."
            )
            repository.saveIntegrationSettings(currentUserId, normalized).onSuccess {
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "SETTINGS",
                    actionTitle = "Integration Settings Saved (Untested)",
                    detail = "Store: ${normalized.storeProvider}, Payment: ${normalized.paymentProvider}, Storage: ${normalized.storageProvider}. Awaiting live connection test.",
                    severity = "INFO"
                )
                _statusBanner.value = "Settings saved — run Live Connection Test to verify"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save settings"
            }
        }
    }

    fun testLiveIntegrations(settings: IntegrationSettings) {
        viewModelScope.launch {
            _testingConnections.value = true
            val outcome = IntegrationVerifier.verifyIntegrations(settings)
            val updated = settings.copy(
                backendConnectionStatus = outcome.backendStatus.name,
                storeConnectionStatus = outcome.storeStatus.name,
                paymentConnectionStatus = outcome.paymentStatus.name,
                storageConnectionStatus = outcome.storageStatus.name,
                schedulerConnectionStatus = outcome.schedulerStatus.name,
                missingCredentials = outcome.missingCredentials,
                lastTestSummary = outcome.summary
            )
            repository.saveIntegrationSettings(currentUserId, updated)
            repository.logActivity(
                userId = currentUserId,
                moduleType = "SETTINGS",
                actionTitle = "Live Integration Test: ${outcome.backendStatus.enLabel}",
                detail = outcome.summary,
                severity = if (outcome.backendStatus == ConnectionStatus.VERIFIED) "SUCCESS" else "WARNING"
            )
            _statusBanner.value = outcome.summary
            _testingConnections.value = false
        }
    }

    fun toggleDemoMode(enabled: Boolean) {
        viewModelScope.launch {
            val updated = dashboardState.value.settings.copy(demoModeEnabled = enabled)
            repository.saveIntegrationSettings(currentUserId, updated)
            if (enabled && dashboardState.value.demoProductsCount == 0) {
                repository.loadDemoSandboxDataset(currentUserId)
            }
        }
    }

    fun loadDemoSandbox() {
        viewModelScope.launch {
            val updated = dashboardState.value.settings.copy(demoModeEnabled = true)
            repository.saveIntegrationSettings(currentUserId, updated)
            repository.loadDemoSandboxDataset(currentUserId).onSuccess {
                _statusBanner.value = "Demo Sandbox loaded (clearly badged DEMO)"
            }
        }
    }

    fun clearDemoSandbox() {
        viewModelScope.launch {
            val updated = dashboardState.value.settings.copy(demoModeEnabled = false)
            repository.saveIntegrationSettings(currentUserId, updated)
            repository.clearDemoSandboxDataset(currentUserId).onSuccess {
                _statusBanner.value = "Demo data cleared — Live mode only"
            }
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
