package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CeoAiService
import com.example.data.ActivityLog
import com.example.data.ApprovalRequest
import com.example.data.ApprovalStatus
import com.example.data.CeoRepository
import com.example.data.DailyReport
import com.example.data.DataSourceType
import com.example.data.DigitalProduct
import com.example.data.GeneratedProductBlueprint
import com.example.data.IntegrationSettings
import com.example.data.MarketingCampaignResult
import com.example.data.OrderStatus
import com.example.data.PaymentProvider
import com.example.data.ProductCategory
import com.example.data.ProductResearchIdea
import com.example.data.ProductStatus
import com.example.data.SalesChannel
import com.example.data.SalesOrder
import com.example.data.ScheduledTask
import com.example.data.StoreOptimizationResult
import com.example.data.StoreProvider
import com.example.data.SupportReplyResult
import com.example.data.TaskCadence
import com.example.i18n.AppLanguage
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
    val profitMarginPercent: Double = 0.0,
    val paidOrDeliveredOrders: Int = 0,
    val pendingOrders: Int = 0,
    val refundedOrders: Int = 0,
    val totalOrders: Int = 0,
    val categoryNetProfit: Map<ProductCategory, Double> = emptyMap()
)

data class DashboardSnapshot(
    val products: List<DigitalProduct> = emptyList(),
    val orders: List<SalesOrder> = emptyList(),
    val tasks: List<ScheduledTask> = emptyList(),
    val approvals: List<ApprovalRequest> = emptyList(),
    val logs: List<ActivityLog> = emptyList(),
    val reports: List<DailyReport> = emptyList(),
    val settings: IntegrationSettings = IntegrationSettings(),
    val realMetrics: FinancialLedgerMetrics = FinancialLedgerMetrics(),
    val demoMetrics: FinancialLedgerMetrics = FinancialLedgerMetrics(),
    val realProductsCount: Int = 0,
    val demoProductsCount: Int = 0,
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
    private val ordersStream = repository.observeOrders(currentUserId).toStreamState("orders")
    private val tasksStream = repository.observeScheduledTasks(currentUserId).toStreamState("tasks")
    private val approvalsStream = repository.observeApprovals(currentUserId).toStreamState("approvals")
    private val logsStream = repository.observeActivityLogs(currentUserId).toStreamState("logs")
    private val reportsStream = repository.observeDailyReports(currentUserId).toStreamState("reports")
    private val settingsStream = repository.observeIntegrationSettings(currentUserId).toStreamState("settings")

    private val coreStreams = combine(
        productsStream,
        ordersStream,
        tasksStream,
        approvalsStream
    ) { products, orders, tasks, approvals ->
        Quad(products, orders, tasks, approvals)
    }

    private val secondaryStreams = combine(
        logsStream,
        reportsStream,
        settingsStream
    ) { logs, reports, settings ->
        Triple(logs, reports, settings)
    }

    val dashboardState: StateFlow<DashboardSnapshot> = combine(
        coreStreams,
        secondaryStreams
    ) { core, secondary ->
        val products = (core.first as? StreamState.Success)?.data.orEmpty()
        val orders = (core.second as? StreamState.Success)?.data.orEmpty()
        val tasks = (core.third as? StreamState.Success)?.data.orEmpty()
        val approvals = (core.fourth as? StreamState.Success)?.data.orEmpty()
        val logs = (secondary.first as? StreamState.Success)?.data.orEmpty()
        val reports = (secondary.second as? StreamState.Success)?.data.orEmpty()
        val settings = (secondary.third as? StreamState.Success)?.data ?: IntegrationSettings(userId = currentUserId)

        val anyError = listOf(
            core.first, core.second, core.third, core.fourth,
            secondary.first, secondary.second, secondary.third
        ).filterIsInstance<StreamState.Error>().firstOrNull()?.message

        val anyLoading = listOf(core.first, core.second, core.third, core.fourth)
            .all { it is StreamState.Loading }

        val realOrders = orders.filter { DataSourceType.safeValueOf(it.dataSource) == DataSourceType.REAL }
        val demoOrders = orders.filter { DataSourceType.safeValueOf(it.dataSource) == DataSourceType.DEMO }

        DashboardSnapshot(
            products = products,
            orders = orders,
            tasks = tasks,
            approvals = approvals,
            logs = logs,
            reports = reports,
            settings = settings,
            realMetrics = computeMetrics(realOrders),
            demoMetrics = computeMetrics(demoOrders),
            realProductsCount = products.count { DataSourceType.safeValueOf(it.dataSource) == DataSourceType.REAL },
            demoProductsCount = products.count { DataSourceType.safeValueOf(it.dataSource) == DataSourceType.DEMO },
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

    // AI Feature States
    private val _researchState = MutableStateFlow<AiTaskState<List<ProductResearchIdea>>>(AiTaskState.Idle)
    val researchState: StateFlow<AiTaskState<List<ProductResearchIdea>>> = _researchState.asStateFlow()

    private val _creatorState = MutableStateFlow<AiTaskState<GeneratedProductBlueprint>>(AiTaskState.Idle)
    val creatorState: StateFlow<AiTaskState<GeneratedProductBlueprint>> = _creatorState.asStateFlow()

    private val _optimizerState = MutableStateFlow<AiTaskState<Pair<String, StoreOptimizationResult>>>(AiTaskState.Idle)
    val optimizerState: StateFlow<AiTaskState<Pair<String, StoreOptimizationResult>>> = _optimizerState.asStateFlow()

    private val _marketingState = MutableStateFlow<AiTaskState<MarketingCampaignResult>>(AiTaskState.Idle)
    val marketingState: StateFlow<AiTaskState<MarketingCampaignResult>> = _marketingState.asStateFlow()

    private val _supportState = MutableStateFlow<AiTaskState<SupportReplyResult>>(AiTaskState.Idle)
    val supportState: StateFlow<AiTaskState<SupportReplyResult>> = _supportState.asStateFlow()

    private val _reportGenerating = MutableStateFlow(false)
    val reportGenerating: StateFlow<Boolean> = _reportGenerating.asStateFlow()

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
        val activeSales = orders.filter {
            val st = OrderStatus.safeValueOf(it.status)
            st == OrderStatus.PAID || st == OrderStatus.DELIVERED
        }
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
            profitMarginPercent = margin,
            paidOrDeliveredOrders = activeSales.size,
            pendingOrders = orders.count { OrderStatus.safeValueOf(it.status) == OrderStatus.PENDING },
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
            val res = repository.createProduct(
                userId = currentUserId,
                title = idea.title,
                category = idea.category,
                description = "${idea.whyItSells}\nTarget Audience: ${idea.targetAudience}",
                outline = "Drafted from Product Research AI (Demand Score: ${idea.demandScore}/100). Next step: finalize files in Digital Product Creator.",
                priceInr = idea.suggestedPriceInr,
                estimatedCostInr = (idea.suggestedPriceInr * 0.12).coerceAtLeast(15.0),
                status = ProductStatus.DRAFT,
                dataSource = DataSourceType.REAL,
                seoTags = idea.seoKeywords
            )
            res.onSuccess {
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
                    detail = "AI drafted '${blueprint.title}' (${category.enLabel}). Awaiting save & human approval.",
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
            val initialStatus = if (requireApproval) ProductStatus.AWAITING_APPROVAL else ProductStatus.READY_TO_PUBLISH
            val created = repository.createProduct(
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
            )
            created.onSuccess {
                if (requireApproval) {
                    repository.createApprovalRequest(
                        userId = currentUserId,
                        title = "Approve Product: ${blueprint.title}",
                        moduleType = "CREATOR",
                        summary = "Review AI-generated digital product outline, INR ${blueprint.suggestedPriceInr.toInt()} price, and prepare files before external store upload.",
                        payloadPreview = "${blueprint.description}\n\nOutline:\n${blueprint.outline}"
                    )
                }
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "CREATOR",
                    actionTitle = "Saved Product Blueprint",
                    detail = "'${blueprint.title}' saved as ${initialStatus.enLabel}. External store upload requires manual export or connected backend.",
                    severity = "SUCCESS"
                )
                _statusBanner.value = "Blueprint saved (${initialStatus.enLabel})"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save blueprint"
            }
        }
    }

    // --- 3. AI STORE MANAGER ---

    fun optimizeProductListing(product: DigitalProduct, language: AppLanguage) {
        viewModelScope.launch {
            _optimizerState.value = AiTaskState.Loading
            val res = aiService.optimizeStoreListing(product, language)
            res.onSuccess { opt ->
                _optimizerState.value = AiTaskState.Success(product.id to opt)
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "STORE",
                    actionTitle = "Store Listing SEO Optimized",
                    detail = "AI generated SEO optimization for '${product.title}'. Review before applying.",
                    severity = "INFO"
                )
            }.onFailure { err ->
                _optimizerState.value = AiTaskState.Error(err.localizedMessage ?: "Optimization failed.")
            }
        }
    }

    fun applyStoreOptimization(product: DigitalProduct, optimization: StoreOptimizationResult) {
        viewModelScope.launch {
            val res = repository.applyProductOptimization(
                userId = currentUserId,
                productId = product.id,
                optimizedTitle = optimization.optimizedTitle,
                optimizedDescription = optimization.optimizedDescription,
                suggestedPriceInr = optimization.suggestedPriceInr,
                seoTags = optimization.seoTags
            )
            res.onSuccess {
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
            val res = repository.updateProductStatus(currentUserId, product.id, newStatus)
            res.onSuccess {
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
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to delete product"
            }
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
            val res = aiService.generateMarketingCampaign(productTitle, category, offerNote, language)
            res.onSuccess { campaign ->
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
                summary = "Human approval required before publishing social campaign copy.",
                payloadPreview = preview
            ).onSuccess {
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "MARKETING",
                    actionTitle = "Campaign Queued for Approval",
                    detail = "Submitted '${campaign.campaignHeadline.take(60)}' to Approval Controls.",
                    severity = "INFO"
                )
                _statusBanner.value = "Queued for approval"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to queue campaign"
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
            val res = aiService.draftCustomerSupportReply(customerMessage, productContext, language)
            res.onSuccess { reply ->
                _supportState.value = AiTaskState.Success(reply)
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "SUPPORT",
                    actionTitle = "Support Reply Drafted",
                    detail = "Intent: ${reply.detectedIntent}. Human review required before sending.",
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
                    "FLAGGED: Potential refund/billing request — verify payment record before replying."
                } else {
                    "Review drafted customer support reply before sending."
                },
                payloadPreview = "${reply.suggestedReply}\n\nPolicy Note: ${reply.policyNote}"
            ).onSuccess {
                _statusBanner.value = "Support reply queued for approval"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to queue support reply"
            }
        }
    }

    // --- 6. SALES TRACKER (VERIFIED REAL ORDERS) ---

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
            val res = repository.recordOrder(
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
            )
            res.onSuccess {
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
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not update order status"
            }
        }
    }

    // --- 7. DAILY AUTOMATION, TASKS, APPROVALS & REPORTS ---

    fun createScheduledTask(
        title: String,
        moduleType: String,
        cadence: TaskCadence,
        scheduledTime: String,
        requiresApproval: Boolean
    ) {
        viewModelScope.launch {
            val webhookConfigured = dashboardState.value.settings.backendWebhookUrl.isNotBlank()
            val runNote = if (webhookConfigured) {
                "Configured for backend webhook scheduler ($scheduledTime)."
            } else {
                "Saved in Firestore — connect a backend cron webhook in Integrations for unattended execution."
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
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to create task"
            }
        }
    }

    fun toggleScheduledTask(task: ScheduledTask) {
        viewModelScope.launch {
            repository.toggleScheduledTask(currentUserId, task.id, !task.enabled).onSuccess {
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "AUTOMATION",
                    actionTitle = if (!task.enabled) "Task Resumed" else "Task Paused",
                    detail = "'${task.title}' set to ${if (!task.enabled) "SCHEDULED" else "PAUSED"}.",
                    severity = "INFO"
                )
            }
        }
    }

    fun deleteScheduledTask(task: ScheduledTask) {
        viewModelScope.launch {
            repository.deleteScheduledTask(currentUserId, task.id)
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
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not resolve approval"
            }
        }
    }

    fun generateDailyReport(language: AppLanguage) {
        viewModelScope.launch {
            _reportGenerating.value = true
            val snap = dashboardState.value
            val storeConnected = StoreProvider.safeValueOf(snap.settings.storeProvider) != StoreProvider.NONE
            val paymentConnected = PaymentProvider.safeValueOf(snap.settings.paymentProvider) != PaymentProvider.NONE
            val res = aiService.generateDailyExecutiveReport(
                realRevenueInr = snap.realMetrics.grossRevenueInr,
                realProfitInr = snap.realMetrics.netProfitInr,
                realOrdersCount = snap.realMetrics.totalOrders,
                realProductsCount = snap.realProductsCount,
                pendingApprovalsCount = snap.pendingApprovalsCount,
                activeTasksCount = snap.activeTasksCount,
                storeConnected = storeConnected,
                paymentConnected = paymentConnected,
                language = language
            )
            res.onSuccess { briefing ->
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
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to save report"
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Report generation failed"
            }
            _reportGenerating.value = false
        }
    }

    // --- 8. INTEGRATION SETTINGS & EXPLICIT DEMO SANDBOX ---

    fun saveIntegrationSettings(settings: IntegrationSettings) {
        viewModelScope.launch {
            repository.saveIntegrationSettings(currentUserId, settings).onSuccess {
                repository.logActivity(
                    userId = currentUserId,
                    moduleType = "SETTINGS",
                    actionTitle = "Integration Settings Saved",
                    detail = "Store: ${settings.storeProvider}, Payment: ${settings.paymentProvider}, Scheduler: ${settings.schedulerTimeIst}. Zero secrets stored in client.",
                    severity = "SUCCESS"
                )
                _statusBanner.value = "Integration settings saved"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save settings"
            }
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
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to load demo data"
            }
        }
    }

    fun clearDemoSandbox() {
        viewModelScope.launch {
            val updated = dashboardState.value.settings.copy(demoModeEnabled = false)
            repository.saveIntegrationSettings(currentUserId, updated)
            repository.clearDemoSandboxDataset(currentUserId).onSuccess {
                _statusBanner.value = "Demo data cleared — Live mode only"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to clear demo data"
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
