package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CeoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- REALTIME SNAPSHOT FLOWS (11 PER-USER COLLECTIONS) ---

    fun observeProducts(userId: String): Flow<List<DigitalProduct>> = observeCollection(
        userId = userId,
        subcollection = "products",
        clazz = DigitalProduct::class.java
    )

    fun observeFileAssets(userId: String): Flow<List<FileAsset>> = observeCollection(
        userId = userId,
        subcollection = "file_assets",
        clazz = FileAsset::class.java
    )

    fun observeQualityReviews(userId: String): Flow<List<QualityReview>> = observeCollection(
        userId = userId,
        subcollection = "quality_reviews",
        clazz = QualityReview::class.java
    )

    fun observeOrders(userId: String): Flow<List<SalesOrder>> = observeCollection(
        userId = userId,
        subcollection = "orders",
        clazz = SalesOrder::class.java
    )

    fun observeDigitalDeliveries(userId: String): Flow<List<DigitalDelivery>> = observeCollection(
        userId = userId,
        subcollection = "digital_deliveries",
        clazz = DigitalDelivery::class.java
    )

    fun observeScheduledTasks(userId: String): Flow<List<ScheduledTask>> = observeCollection(
        userId = userId,
        subcollection = "scheduled_tasks",
        clazz = ScheduledTask::class.java
    )

    fun observeJobRuns(userId: String): Flow<List<JobRunRecord>> = observeCollection(
        userId = userId,
        subcollection = "job_runs",
        clazz = JobRunRecord::class.java,
        limitCount = 40L
    )

    fun observeApprovals(userId: String): Flow<List<ApprovalRequest>> = observeCollection(
        userId = userId,
        subcollection = "approvals",
        clazz = ApprovalRequest::class.java
    )

    fun observeActivityLogs(userId: String): Flow<List<ActivityLog>> = observeCollection(
        userId = userId,
        subcollection = "activity_logs",
        clazz = ActivityLog::class.java,
        limitCount = 60L
    )

    fun observeDailyReports(userId: String): Flow<List<DailyReport>> = observeCollection(
        userId = userId,
        subcollection = "daily_reports",
        clazz = DailyReport::class.java,
        limitCount = 20L
    )

    fun observeIntegrationSettings(userId: String): Flow<IntegrationSettings> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/integration_settings/config"
        emitAll(
            userDoc(uid).collection("integration_settings").document("config")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            IntegrationSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: IntegrationSettings(userId = uid)
                    } else {
                        IntegrationSettings(userId = uid)
                    }
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    private fun <T : Any> observeCollection(
        userId: String,
        subcollection: String,
        clazz: Class<T>,
        limitCount: Long = 100L
    ): Flow<List<T>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limitCount)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private fun handleFlowError(
        error: Throwable,
        uid: String,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- PRODUCTS ---

    suspend fun createProduct(
        userId: String,
        title: String,
        category: ProductCategory,
        description: String,
        outline: String,
        priceInr: Double,
        estimatedCostInr: Double,
        status: ProductStatus,
        dataSource: DataSourceType,
        seoTags: List<String>,
        externalUrl: String? = null
    ): Result<String> {
        var docPath = "users/$userId/products"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.length >= 2) { "Product title must be at least 2 characters." }
            val cleanDesc = description.trim().ifBlank { cleanTitle }.take(2000)
            val docRef = userDoc(uid).collection("products").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to category.name,
                "description" to cleanDesc,
                "outline" to outline.trim().take(3000),
                "priceInr" to priceInr.coerceIn(0.0, 1000000.0),
                "estimatedCostInr" to estimatedCostInr.coerceIn(0.0, 1000000.0),
                "status" to status.name,
                "dataSource" to dataSource.name,
                "seoTags" to seoTags.map { it.trim() }.filter { it.isNotBlank() }.take(10),
                "externalUrl" to externalUrl?.trim()?.takeIf { it.isNotBlank() }?.take(500),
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

    suspend fun updateProductStatus(
        userId: String,
        productId: String,
        newStatus: ProductStatus
    ): Result<Unit> {
        val docPath = "users/$userId/products/$productId"
        return try {
            val uid = requireUserId(userId)
            require(productId.isNotBlank()) { "Product ID must not be blank." }
            userDoc(uid).collection("products").document(productId)
                .update(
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

    suspend fun applyProductOptimization(
        userId: String,
        productId: String,
        optimizedTitle: String,
        optimizedDescription: String,
        suggestedPriceInr: Double,
        seoTags: List<String>
    ): Result<Unit> {
        val docPath = "users/$userId/products/$productId"
        return try {
            val uid = requireUserId(userId)
            require(productId.isNotBlank()) { "Product ID must not be blank." }
            userDoc(uid).collection("products").document(productId)
                .update(
                    mapOf(
                        "title" to optimizedTitle.trim().take(140),
                        "description" to optimizedDescription.trim().take(2000),
                        "priceInr" to suggestedPriceInr.coerceIn(0.0, 1000000.0),
                        "seoTags" to seoTags.map { it.trim() }.filter { it.isNotBlank() }.take(10),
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

    suspend fun deleteProduct(userId: String, productId: String): Result<Unit> {
        val docPath = "users/$userId/products/$productId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- FILE STORAGE ASSETS ---

    suspend fun registerFileAsset(
        userId: String,
        productId: String,
        productTitle: String,
        fileName: String,
        mimeType: String,
        fileSizeKb: Long,
        storageProvider: StorageProvider,
        storagePath: String,
        sha256Checksum: String,
        status: AssetStorageStatus
    ): Result<String> {
        var docPath = "users/$userId/file_assets"
        return try {
            val uid = requireUserId(userId)
            val cleanFile = fileName.trim().take(160)
            require(cleanFile.length >= 2) { "File name must be at least 2 characters." }
            val docRef = userDoc(uid).collection("file_assets").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "productId" to productId.trim().take(128),
                "productTitle" to productTitle.trim().ifBlank { cleanFile }.take(140),
                "fileName" to cleanFile,
                "mimeType" to mimeType.trim().ifBlank { "application/zip" }.take(80),
                "fileSizeKb" to fileSizeKb.coerceIn(0L, 5000000L),
                "storageProvider" to storageProvider.name,
                "storagePath" to storagePath.trim().take(400),
                "sha256Checksum" to sha256Checksum.trim().ifBlank { "pending-server-hash" }.take(128),
                "status" to status.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFileAsset(userId: String, assetId: String): Result<Unit> {
        val docPath = "users/$userId/file_assets/$assetId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("file_assets").document(assetId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- QUALITY REVIEWS ---

    suspend fun saveQualityReview(
        userId: String,
        productId: String,
        productTitle: String,
        originalityChecked: Boolean,
        filesCompleteChecked: Boolean,
        pricingVerified: Boolean,
        licenseIncluded: Boolean,
        qualityScore: Long,
        reviewNotes: String,
        decision: QaDecision
    ): Result<String> {
        var docPath = "users/$userId/quality_reviews"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("quality_reviews").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "productId" to productId.trim().take(128),
                "productTitle" to productTitle.trim().take(140),
                "originalityChecked" to originalityChecked,
                "filesCompleteChecked" to filesCompleteChecked,
                "pricingVerified" to pricingVerified,
                "licenseIncluded" to licenseIncluded,
                "qualityScore" to qualityScore.coerceIn(0L, 100L),
                "reviewNotes" to reviewNotes.trim().take(1500),
                "decision" to decision.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- SALES ORDERS (STRICT REAL VS DEMO SEPARATION) ---

    suspend fun recordOrder(
        userId: String,
        orderNumber: String,
        productId: String,
        productTitle: String,
        category: ProductCategory,
        buyerName: String,
        grossAmountInr: Double,
        platformFeeInr: Double,
        status: OrderStatus,
        dataSource: DataSourceType,
        channel: SalesChannel
    ): Result<String> {
        var docPath = "users/$userId/orders"
        return try {
            val uid = requireUserId(userId)
            val cleanOrderNo = orderNumber.trim().take(64)
            val cleanTitle = productTitle.trim().take(140)
            val cleanBuyer = buyerName.trim().take(120)
            require(cleanOrderNo.length >= 2) { "Order number must be at least 2 characters." }
            require(cleanTitle.length >= 2) { "Product title must be at least 2 characters." }
            require(cleanBuyer.isNotEmpty()) { "Buyer name is required." }

            val safeGross = grossAmountInr.coerceIn(0.0, 10000000.0)
            val safeFee = platformFeeInr.coerceIn(0.0, 10000000.0)
            val netProfit = (safeGross - safeFee).coerceIn(-10000000.0, 10000000.0)

            val docRef = userDoc(uid).collection("orders").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "orderNumber" to cleanOrderNo,
                "productId" to productId.take(128),
                "productTitle" to cleanTitle,
                "category" to category.name,
                "buyerName" to cleanBuyer,
                "grossAmountInr" to safeGross,
                "platformFeeInr" to safeFee,
                "netProfitInr" to netProfit,
                "status" to status.name,
                "dataSource" to dataSource.name,
                "channel" to channel.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        userId: String,
        orderId: String,
        newStatus: OrderStatus
    ): Result<Unit> {
        val docPath = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("orders").document(orderId)
                .update(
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

    // --- AUTOMATED DIGITAL DELIVERIES ---

    suspend fun createDigitalDelivery(
        userId: String,
        orderId: String,
        orderNumber: String,
        productTitle: String,
        buyerName: String,
        deliveryChannel: String,
        assetPath: String,
        status: DeliveryStatus,
        failureReason: String?
    ): Result<String> {
        var docPath = "users/$userId/digital_deliveries"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("digital_deliveries").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "orderId" to orderId.trim().take(128),
                "orderNumber" to orderNumber.trim().take(64),
                "productTitle" to productTitle.trim().take(140),
                "buyerName" to buyerName.trim().take(120),
                "deliveryChannel" to deliveryChannel.trim().take(60),
                "assetPath" to assetPath.trim().take(400),
                "status" to status.name,
                "failureReason" to failureReason?.trim()?.takeIf { it.isNotBlank() }?.take(500),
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

    // --- SCHEDULED TASKS & JOB RUNS ---

    suspend fun createScheduledTask(
        userId: String,
        title: String,
        moduleType: String,
        cadence: TaskCadence,
        scheduledTime: String,
        requiresApproval: Boolean,
        lastRunNote: String
    ): Result<String> {
        var docPath = "users/$userId/scheduled_tasks"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.length >= 2) { "Task title must be at least 2 characters." }
            val docRef = userDoc(uid).collection("scheduled_tasks").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "moduleType" to moduleType,
                "cadence" to cadence.name,
                "scheduledTime" to scheduledTime.trim().ifBlank { "09:00 IST" }.take(40),
                "enabled" to true,
                "requiresApproval" to requiresApproval,
                "status" to "SCHEDULED",
                "lastRunNote" to lastRunNote.take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleScheduledTask(
        userId: String,
        taskId: String,
        enabled: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/scheduled_tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("scheduled_tasks").document(taskId)
                .update(
                    mapOf(
                        "enabled" to enabled,
                        "status" to if (enabled) "SCHEDULED" else "PAUSED",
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

    suspend fun deleteScheduledTask(userId: String, taskId: String): Result<Unit> {
        val docPath = "users/$userId/scheduled_tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("scheduled_tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordJobRun(
        userId: String,
        taskId: String,
        taskTitle: String,
        moduleType: String,
        triggerSource: String,
        status: JobRunStatus,
        resultSummary: String
    ): Result<String> {
        var docPath = "users/$userId/job_runs"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("job_runs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "taskId" to taskId.trim().take(128),
                "taskTitle" to taskTitle.trim().take(140),
                "moduleType" to moduleType.trim().take(40),
                "triggerSource" to triggerSource.trim().take(40),
                "status" to status.name,
                "resultSummary" to resultSummary.trim().take(1000),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- APPROVAL QUEUE ---

    suspend fun createApprovalRequest(
        userId: String,
        title: String,
        moduleType: String,
        summary: String,
        payloadPreview: String
    ): Result<String> {
        var docPath = "users/$userId/approvals"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("approvals").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().take(160),
                "moduleType" to moduleType,
                "summary" to summary.trim().take(1000),
                "payloadPreview" to payloadPreview.trim().take(4000),
                "status" to ApprovalStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resolveApproval(
        userId: String,
        approvalId: String,
        approved: Boolean,
        decisionNote: String
    ): Result<Unit> {
        val docPath = "users/$userId/approvals/$approvalId"
        return try {
            val uid = requireUserId(userId)
            val payload = mapOf(
                "status" to if (approved) ApprovalStatus.APPROVED.name else ApprovalStatus.REJECTED.name,
                "decisionNote" to decisionNote.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).collection("approvals").document(approvalId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- ACTIVITY LOGS ---

    suspend fun logActivity(
        userId: String,
        moduleType: String,
        actionTitle: String,
        detail: String,
        severity: String = "INFO",
        dataSource: DataSourceType = DataSourceType.REAL
    ): Result<Unit> {
        var docPath = "users/$userId/activity_logs"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("activity_logs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "moduleType" to moduleType,
                "actionTitle" to actionTitle.trim().take(160),
                "detail" to detail.trim().take(1500),
                "severity" to severity,
                "dataSource" to dataSource.name,
                "createdAt" to FieldValue.serverTimestamp()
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

    // --- DAILY REPORTS ---

    suspend fun saveDailyReport(
        userId: String,
        languageCode: String,
        headline: String,
        executiveSummary: String,
        realRevenueInr: Double,
        realOrdersCount: Long,
        pendingApprovalsCount: Long,
        actionItems: List<String>
    ): Result<String> {
        var docPath = "users/$userId/daily_reports"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("daily_reports").document()
            docPath = docRef.path
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val payload = mapOf(
                "userId" to uid,
                "reportDate" to today,
                "language" to if (languageCode == "EN") "EN" else "HI",
                "headline" to headline.trim().take(240),
                "executiveSummary" to executiveSummary.trim().take(4000),
                "realRevenueInr" to realRevenueInr.coerceAtLeast(0.0),
                "realOrdersCount" to realOrdersCount.coerceAtLeast(0L),
                "pendingApprovalsCount" to pendingApprovalsCount.coerceAtLeast(0L),
                "actionItems" to actionItems.map { it.trim() }.filter { it.isNotBlank() }.take(10),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- INTEGRATION SETTINGS (NON-SECRET METADATA + LIVE VERIFICATION STATE) ---

    suspend fun saveIntegrationSettings(
        userId: String,
        settings: IntegrationSettings
    ): Result<Unit> {
        val docPath = "users/$userId/integration_settings/config"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("integration_settings").document("config")
            val existingSnap = docRef.get().await()
            val commonFields = mapOf(
                "storeProvider" to settings.storeProvider,
                "storePublicUrl" to settings.storePublicUrl.trim().take(300),
                "paymentProvider" to settings.paymentProvider,
                "storageProvider" to settings.storageProvider,
                "storageBucketName" to settings.storageBucketName.trim().take(200),
                "currency" to settings.currency,
                "backendWebhookUrl" to settings.backendWebhookUrl.trim().take(300),
                "schedulerTimeIst" to settings.schedulerTimeIst.trim().ifBlank { "09:00 IST" }.take(32),
                "requireApprovalBeforePublish" to settings.requireApprovalBeforePublish,
                "requireQaPassBeforePublish" to settings.requireQaPassBeforePublish,
                "requireApprovalBeforeSpend" to settings.requireApprovalBeforeSpend,
                "requireApprovalBeforeSupportSend" to settings.requireApprovalBeforeSupportSend,
                "demoModeEnabled" to settings.demoModeEnabled,
                "backendConnectionStatus" to settings.backendConnectionStatus,
                "storeConnectionStatus" to settings.storeConnectionStatus,
                "paymentConnectionStatus" to settings.paymentConnectionStatus,
                "storageConnectionStatus" to settings.storageConnectionStatus,
                "schedulerConnectionStatus" to settings.schedulerConnectionStatus,
                "missingCredentials" to settings.missingCredentials.map { it.trim() }.filter { it.isNotBlank() }.take(12),
                "lastTestSummary" to settings.lastTestSummary.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingSnap.exists()) {
                docRef.update(commonFields).await()
            } else {
                docRef.set(
                    commonFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- EXPLICIT OPT-IN DEMO SANDBOX DATASET (CLEARLY TAGGED dataSource = DEMO) ---

    suspend fun loadDemoSandboxDataset(userId: String): Result<Unit> {
        return try {
            val uid = requireUserId(userId)
            val existingDemoProducts = userDoc(uid).collection("products")
                .whereEqualTo("dataSource", DataSourceType.DEMO.name)
                .get().await()
            if (existingDemoProducts.isEmpty) {
                val p1 = createProduct(
                    userId = uid,
                    title = "Kawaii Red Panda & Cat Sticker Pack (40 PNGs)",
                    category = ProductCategory.STICKERS,
                    description = "Sample demo product: 40 hand-illustrated cute animal stickers with transparent background for GoodNotes, WhatsApp & iPad journals.",
                    outline = "40 high-res 300 DPI PNG stickers + GoodNotes sticker sheet + print-ready PDF.",
                    priceInr = 249.0,
                    estimatedCostInr = 25.0,
                    status = ProductStatus.READY_TO_PUBLISH,
                    dataSource = DataSourceType.DEMO,
                    seoTags = listOf("cute animal stickers", "kawaii png", "goodnotes stickers", "red panda")
                ).getOrNull().orEmpty()

                val p2 = createProduct(
                    userId = uid,
                    title = "2026 Focus & Habit Printable Planner (A4 + US Letter)",
                    category = ProductCategory.PLANNERS,
                    description = "Sample demo product: Minimalist daily, weekly, and monthly printable productivity planner with budget & study trackers.",
                    outline = "52-page print-ready PDF (A4 & US Letter) + interactive hyperlinked tablet edition.",
                    priceInr = 399.0,
                    estimatedCostInr = 35.0,
                    status = ProductStatus.PUBLISHED_EXTERNAL,
                    dataSource = DataSourceType.DEMO,
                    seoTags = listOf("printable planner", "habit tracker pdf", "study planner", "minimal planner")
                ).getOrNull().orEmpty()

                val p3 = createProduct(
                    userId = uid,
                    title = "Creator Reels & Carousel Template Vault (60 Slides)",
                    category = ProductCategory.TEMPLATES,
                    description = "Sample demo product: Editable dark-luxury Instagram carousel and Reel cover templates for coaches and digital brands.",
                    outline = "60 editable social media layouts + font pairing guide + color swatch sheet.",
                    priceInr = 499.0,
                    estimatedCostInr = 40.0,
                    status = ProductStatus.AWAITING_APPROVAL,
                    dataSource = DataSourceType.DEMO,
                    seoTags = listOf("social media templates", "instagram carousel", "reels cover", "creator kit")
                ).getOrNull().orEmpty()

                val p4 = createProduct(
                    userId = uid,
                    title = "Zero-to-Launch Digital Downloads Playbook (Ebook)",
                    category = ProductCategory.EBOOKS,
                    description = "Sample demo product: Practical 68-page bilingual ebook on creating, licensing, and launching original digital products.",
                    outline = "8 chapters PDF + EPUB + niche validation worksheet + launch checklist.",
                    priceInr = 349.0,
                    estimatedCostInr = 30.0,
                    status = ProductStatus.DRAFT,
                    dataSource = DataSourceType.DEMO,
                    seoTags = listOf("digital business ebook", "creator playbook", "passive income guide")
                ).getOrNull().orEmpty()

                recordOrder(
                    userId = uid,
                    orderNumber = "DEMO-1001",
                    productId = p1,
                    productTitle = "Kawaii Red Panda & Cat Sticker Pack (40 PNGs)",
                    category = ProductCategory.STICKERS,
                    buyerName = "Ananya S. (Demo Buyer)",
                    grossAmountInr = 249.0,
                    platformFeeInr = 28.0,
                    status = OrderStatus.DELIVERED,
                    dataSource = DataSourceType.DEMO,
                    channel = SalesChannel.DEMO_SIM
                )
                recordOrder(
                    userId = uid,
                    orderNumber = "DEMO-1002",
                    productId = p2,
                    productTitle = "2026 Focus & Habit Printable Planner (A4 + US Letter)",
                    category = ProductCategory.PLANNERS,
                    buyerName = "Rohan M. (Demo Buyer)",
                    grossAmountInr = 399.0,
                    platformFeeInr = 44.0,
                    status = OrderStatus.PAID,
                    dataSource = DataSourceType.DEMO,
                    channel = SalesChannel.DEMO_SIM
                )
                recordOrder(
                    userId = uid,
                    orderNumber = "DEMO-1003",
                    productId = p3,
                    productTitle = "Creator Reels & Carousel Template Vault (60 Slides)",
                    category = ProductCategory.TEMPLATES,
                    buyerName = "Priya K. (Demo Buyer)",
                    grossAmountInr = 499.0,
                    platformFeeInr = 55.0,
                    status = OrderStatus.DELIVERED,
                    dataSource = DataSourceType.DEMO,
                    channel = SalesChannel.DEMO_SIM
                )
                recordOrder(
                    userId = uid,
                    orderNumber = "DEMO-1004",
                    productId = p4,
                    productTitle = "Zero-to-Launch Digital Downloads Playbook (Ebook)",
                    category = ProductCategory.EBOOKS,
                    buyerName = "Kabir D. (Demo Buyer)",
                    grossAmountInr = 349.0,
                    platformFeeInr = 39.0,
                    status = OrderStatus.PENDING,
                    dataSource = DataSourceType.DEMO,
                    channel = SalesChannel.DEMO_SIM
                )

                logActivity(
                    userId = uid,
                    moduleType = "AUTOMATION",
                    actionTitle = "Demo Sandbox Loaded",
                    detail = "Loaded 4 clearly-badged DEMO products and 4 DEMO preview orders. Real revenue totals remain completely separate.",
                    severity = "WARNING",
                    dataSource = DataSourceType.DEMO
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId/demo_sandbox")
            Result.failure(e)
        }
    }

    suspend fun clearDemoSandboxDataset(userId: String): Result<Unit> {
        return try {
            val uid = requireUserId(userId)
            val demoProducts = userDoc(uid).collection("products")
                .whereEqualTo("dataSource", DataSourceType.DEMO.name).get().await()
            for (doc in demoProducts.documents) {
                doc.reference.delete().await()
            }
            val demoOrders = userDoc(uid).collection("orders")
                .whereEqualTo("dataSource", DataSourceType.DEMO.name).get().await()
            for (doc in demoOrders.documents) {
                doc.reference.delete().await()
            }
            val demoLogs = userDoc(uid).collection("activity_logs")
                .whereEqualTo("dataSource", DataSourceType.DEMO.name).get().await()
            for (doc in demoLogs.documents) {
                doc.reference.delete().await()
            }
            logActivity(
                userId = uid,
                moduleType = "AUTOMATION",
                actionTitle = "Demo Sandbox Cleared",
                detail = "Removed all DEMO tagged products, orders, and logs. Only verified REAL data remains.",
                severity = "INFO",
                dataSource = DataSourceType.REAL
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId/demo_sandbox")
            Result.failure(e)
        }
    }
}
