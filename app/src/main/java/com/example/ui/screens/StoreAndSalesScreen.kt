package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DataSourceType
import com.example.data.DeliveryStatus
import com.example.data.DigitalProduct
import com.example.data.FileAsset
import com.example.data.OrderStatus
import com.example.data.ProductCategory
import com.example.data.ProductStatus
import com.example.data.QualityAuditResult
import com.example.data.SalesChannel
import com.example.data.SalesOrder
import com.example.data.StoreOptimizationResult
import com.example.data.StoreProvider
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.ui.components.AiErrorBox
import com.example.ui.components.AiLoadingBox
import com.example.ui.components.CategoryProfitBarChart
import com.example.ui.components.DataSourceBadge
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.InfoNoteBanner
import com.example.ui.components.MetricValueText
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlertRoseBg
import com.example.ui.theme.AmethystCardElevated
import com.example.ui.theme.DemoAmber
import com.example.ui.theme.DemoAmberBg
import com.example.ui.theme.ElectricOrchid
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.InfoCyanBg
import com.example.ui.theme.LuminousLavender
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.DashboardSnapshot

enum class CommerceTab(val hiLabel: String, val enLabel: String) {
    STORE("AI स्टोर मैनेजर", "Store Manager"),
    QA_STORAGE("QA और स्टोरेज", "QA & Storage"),
    SALES("सेल्स व डिलीवरी", "Sales & Delivery"),
    PROFIT("प्रॉफिट डैशबोर्ड", "Profit Dashboard")
}

private enum class SourceFilter(val hiLabel: String, val enLabel: String) {
    REAL_ONLY("केवल रियल", "Real Only"),
    ALL("सभी (रियल + डेमो)", "All (Tagged)"),
    DEMO_ONLY("केवल डेमो", "Demo Only")
}

@Composable
fun StoreAndSalesScreen(
    selectedTab: CommerceTab,
    onSelectTab: (CommerceTab) -> Unit,
    snapshot: DashboardSnapshot,
    language: AppLanguage,
    optimizerState: AiTaskState<Pair<String, StoreOptimizationResult>>,
    qaAuditState: AiTaskState<Pair<String, QualityAuditResult>>,
    onOptimizeProduct: (DigitalProduct) -> Unit,
    onApplyOptimization: (DigitalProduct, StoreOptimizationResult) -> Unit,
    onUpdateProductStatus: (DigitalProduct, ProductStatus) -> Unit,
    onDeleteProduct: (DigitalProduct) -> Unit,
    onRunAiQualityAudit: (DigitalProduct) -> Unit,
    onSubmitQualityReview: (DigitalProduct, Boolean, Boolean, Boolean, Boolean, Int, String) -> Unit,
    onRegisterFileAsset: (String, String, String, String, Long, String) -> Unit,
    onDeleteFileAsset: (FileAsset) -> Unit,
    onRecordRealOrder: (String, String, ProductCategory, String, Double, Double, OrderStatus, SalesChannel) -> Unit,
    onUpdateOrderStatus: (SalesOrder, OrderStatus) -> Unit,
    onTriggerDigitalDelivery: (SalesOrder) -> Unit,
    onLoadDemoSandbox: () -> Unit,
    onClearDemoSandbox: () -> Unit
) {
    var sourceFilter by remember { mutableStateOf(SourceFilter.ALL) }
    var showAddOrderDialog by remember { mutableStateOf(false) }

    val filteredProducts = remember(snapshot.products, sourceFilter) {
        snapshot.products.filter {
            when (sourceFilter) {
                SourceFilter.REAL_ONLY -> DataSourceType.safeValueOf(it.dataSource) == DataSourceType.REAL
                SourceFilter.DEMO_ONLY -> DataSourceType.safeValueOf(it.dataSource) == DataSourceType.DEMO
                SourceFilter.ALL -> true
            }
        }
    }

    val filteredOrders = remember(snapshot.orders, sourceFilter) {
        snapshot.orders.filter {
            when (sourceFilter) {
                SourceFilter.REAL_ONLY -> DataSourceType.safeValueOf(it.dataSource) == DataSourceType.REAL
                SourceFilter.DEMO_ONLY -> DataSourceType.safeValueOf(it.dataSource) == DataSourceType.DEMO
                SourceFilter.ALL -> true
            }
        }
    }

    if (showAddOrderDialog) {
        RecordRealOrderDialog(
            language = language,
            onDismiss = { showAddOrderDialog = false },
            onSubmit = { orderNo, prodTitle, cat, buyer, gross, fee, status, channel ->
                onRecordRealOrder(orderNo, prodTitle, cat, buyer, gross, fee, status, channel)
                showAddOrderDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CommerceTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        label = { Text(if (language == AppLanguage.HINDI) tab.hiLabel else tab.enLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalViolet,
                            selectedLabelColor = TextPrimary,
                            containerColor = AmethystCardElevated,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("commerce_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (selectedTab) {
            CommerceTab.STORE -> {
                item {
                    val provider = StoreProvider.safeValueOf(snapshot.settings.storeProvider)
                    InfoNoteBanner(
                        text = if (provider == StoreProvider.NONE) {
                            tr(
                                language,
                                "बाहरी स्टोर अभी कनेक्ट नहीं है। यहाँ सभी प्रोडक्ट का असली स्टेटस ट्रैक होता है — कोई भी फेक अपलोड नहीं दिखाया जाता।",
                                "External store not connected yet. Catalog status is tracked honestly here — external uploads are never faked."
                            )
                        } else {
                            tr(
                                language,
                                "कॉन्फ़िगर किया गया स्टोर: ${provider.label} (${snapshot.settings.storePublicUrl.ifBlank { "URL सेट करें" }})",
                                "Configured Storefront: ${provider.label} (${snapshot.settings.storePublicUrl.ifBlank { "Add public URL in Settings" }})"
                            )
                        }
                    )
                }

                item {
                    SourceFilterBar(
                        filter = sourceFilter,
                        language = language,
                        onSelect = { sourceFilter = it }
                    )
                }

                if (optimizerState is AiTaskState.Loading) {
                    item {
                        AiLoadingBox(tr(language, "AI स्टोर मैनेजर SEO और प्राइसिंग ऑप्टिमाइज़ कर रहा है...", "AI Store Manager is optimizing listing SEO & pricing..."))
                    }
                } else if (optimizerState is AiTaskState.Error) {
                    item { AiErrorBox(optimizerState.message) }
                }

                if (filteredProducts.isEmpty()) {
                    item {
                        EmptyPlaceholderCard(
                            icon = Icons.Rounded.Storefront,
                            title = tr(language, "इस फ़िल्टर में कोई प्रोडक्ट नहीं", "No Products in This Filter"),
                            description = tr(
                                language,
                                "AI स्टूडियो से नया डिजिटल प्रोडक्ट बनाएँ या नीचे से डेमो सैंडबॉक्स प्रीव्यू लोड करें।",
                                "Create a real blueprint in AI Studio or load the clearly-labeled Demo Sandbox below."
                            )
                        )
                    }
                    item {
                        OutlinedButton(
                            onClick = onLoadDemoSandbox,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("load_demo_catalog_button")
                        ) {
                            Text(tr(language, "लेबल किया गया डेमो सैंडबॉक्स लोड करें", "Load Clearly-Labeled Demo Sandbox"))
                        }
                    }
                } else {
                    items(filteredProducts, key = { it.id }) { product ->
                        val activeOpt = (optimizerState as? AiTaskState.Success)?.data
                            ?.takeIf { it.first == product.id }?.second
                        ProductCatalogCard(
                            product = product,
                            language = language,
                            optimization = activeOpt,
                            onOptimize = { onOptimizeProduct(product) },
                            onApplyOptimization = { opt -> onApplyOptimization(product, opt) },
                            onUpdateStatus = { newSt -> onUpdateProductStatus(product, newSt) },
                            onDelete = { onDeleteProduct(product) }
                        )
                    }
                }
            }

            CommerceTab.QA_STORAGE -> {
                item {
                    QaAndStoragePanel(
                        snapshot = snapshot,
                        language = language,
                        qaAuditState = qaAuditState,
                        onRunAiQualityAudit = onRunAiQualityAudit,
                        onSubmitQualityReview = onSubmitQualityReview,
                        onRegisterFileAsset = onRegisterFileAsset,
                        onDeleteFileAsset = onDeleteFileAsset
                    )
                }
            }

            CommerceTab.SALES -> {
                item {
                    SectionHeader(
                        title = tr(language, "सेल्स और ऑर्डर ट्रैकर", "Sales & Order Tracker"),
                        subtitle = tr(language, "रियल वेरिफाइड ऑर्डर और डेमो डेटा स्पष्ट रूप से अलग", "Verified Real Orders strictly separated from Demo Preview"),
                        trailing = {
                            Button(
                                onClick = { showAddOrderDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald, contentColor = ObsidianVoid),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("record_real_order_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(tr(language, "रियल ऑर्डर", "Real Order"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                }

                item {
                    SourceFilterBar(
                        filter = sourceFilter,
                        language = language,
                        onSelect = { sourceFilter = it }
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onLoadDemoSandbox,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(tr(language, "डेमो लोड करें", "Load Demo"), style = MaterialTheme.typography.labelMedium)
                        }
                        if (snapshot.demoMetrics.totalOrders > 0 || snapshot.demoProductsCount > 0) {
                            OutlinedButton(
                                onClick = onClearDemoSandbox,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(tr(language, "डेमो हटाएँ", "Clear Demo"), style = MaterialTheme.typography.labelMedium, color = DemoAmber)
                            }
                        }
                    }
                }

                if (filteredOrders.isEmpty()) {
                    item {
                        EmptyPlaceholderCard(
                            icon = Icons.Rounded.ReceiptLong,
                            title = tr(language, "कोई ऑर्डर रिकॉर्ड नहीं", "No Orders Recorded"),
                            description = tr(
                                language,
                                "फेक ऑर्डर नहीं बनाए जाते। अपना असली UPI / Gumroad / Shopify / Etsy ऑर्डर दर्ज करें।",
                                "Orders are never fabricated. Tap 'Real Order' to log a verified sale from your store or UPI."
                            )
                        )
                    }
                } else {
                    items(filteredOrders, key = { it.id }) { order ->
                        OrderItemCard(
                            order = order,
                            language = language,
                            onUpdateStatus = { newSt -> onUpdateOrderStatus(order, newSt) },
                            onTriggerDelivery = { onTriggerDigitalDelivery(order) }
                        )
                    }
                }

                // Automated Digital Delivery Ledger
                item {
                    SectionHeader(
                        title = tr(language, "ऑटोमैटिक डिजिटल डिलीवरी लेजर", "Automated Digital Delivery Ledger"),
                        subtitle = tr(
                            language,
                            "भुगतान के बाद साइन्ड डाउनलोड लिंक डिस्पैच की असली स्थिति",
                            "Honest fulfillment status for post-payment digital downloads"
                        )
                    )
                }

                if (snapshot.deliveries.isEmpty()) {
                    item {
                        InfoNoteBanner(
                            text = tr(
                                language,
                                "अभी तक कोई डिजिटल डिलीवरी रिकॉर्ड नहीं है। किसी रियल पेड ऑर्डर पर 'डिजिटल डिलीवरी' दबाएँ या बैकएंड पेमेंट वेबहुक कनेक्ट करें।",
                                "No digital deliveries yet. Tap 'Queue Delivery' on a real paid order or connect your backend payment webhook."
                            )
                        )
                    }
                } else {
                    items(snapshot.deliveries, key = { it.id }) { del ->
                        val st = DeliveryStatus.safeValueOf(del.status)
                        val (c, bg) = when (st) {
                            DeliveryStatus.DELIVERED_VERIFIED -> VerifiedEmerald to VerifiedEmeraldBg
                            DeliveryStatus.QUEUED_FOR_DISPATCH -> InfoCyan to InfoCyanBg
                            DeliveryStatus.AWAITING_BACKEND_SETUP -> DemoAmber to DemoAmberBg
                            DeliveryStatus.FAILED -> AlertRose to AlertRoseBg
                        }
                        ObsidianCard(elevated = false, accentBorder = c.copy(alpha = 0.4f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${del.orderNumber} • ${del.buyerName}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = LuminousLavender
                                )
                                StatusPill(
                                    text = if (language == AppLanguage.HINDI) st.hiLabel else st.enLabel,
                                    textColor = c,
                                    containerColor = bg
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(del.productTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            if (!del.failureReason.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(del.failureReason, style = MaterialTheme.typography.bodySmall, color = c)
                            }
                        }
                    }
                }
            }

            CommerceTab.PROFIT -> {
                item {
                    ProfitDashboardPanel(snapshot = snapshot, language = language)
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SourceFilterBar(
    filter: SourceFilter,
    language: AppLanguage,
    onSelect: (SourceFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SourceFilter.entries.forEach { sf ->
            FilterChip(
                selected = filter == sf,
                onClick = { onSelect(sf) },
                label = { Text(if (language == AppLanguage.HINDI) sf.hiLabel else sf.enLabel) }
            )
        }
    }
}

@Composable
private fun ProductCatalogCard(
    product: DigitalProduct,
    language: AppLanguage,
    optimization: StoreOptimizationResult?,
    onOptimize: () -> Unit,
    onApplyOptimization: (StoreOptimizationResult) -> Unit,
    onUpdateStatus: (ProductStatus) -> Unit,
    onDelete: () -> Unit
) {
    val category = ProductCategory.safeValueOf(product.category)
    val status = ProductStatus.safeValueOf(product.status)
    val source = DataSourceType.safeValueOf(product.dataSource)

    ObsidianCard(
        elevated = source == DataSourceType.REAL,
        accentBorder = if (source == DataSourceType.DEMO) DemoAmber.copy(alpha = 0.45f) else ElectricOrchid.copy(alpha = 0.3f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DataSourceBadge(dataSource = source, language = language)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(
                    text = if (language == AppLanguage.HINDI) status.hiLabel else status.enLabel,
                    textColor = InfoCyan,
                    containerColor = InfoCyanBg
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete product", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(product.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${if (language == AppLanguage.HINDI) category.hiLabel else category.enLabel} • ${formatInr(product.priceInr)} (${tr(language, "लागत", "Cost")}: ${formatInr(product.estimatedCostInr)})",
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
            color = LuminousLavender
        )
        Spacer(Modifier.height(6.dp))
        Text(product.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        if (product.seoTags.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "SEO: ${product.seoTags.joinToString(" • ")}",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricOrchid
            )
        }
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOptimize,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(" ${tr(language, "AI SEO ऑप्टिमाइज़", "AI Optimize")}", style = MaterialTheme.typography.labelMedium)
            }
            if (status == ProductStatus.DRAFT) {
                OutlinedButton(
                    onClick = { onUpdateStatus(ProductStatus.AWAITING_APPROVAL) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(tr(language, "मंजूरी के लिए भेजें", "Request Approval"), style = MaterialTheme.typography.labelMedium)
                }
            }
            if (status == ProductStatus.AWAITING_APPROVAL || status == ProductStatus.PAUSED) {
                OutlinedButton(
                    onClick = { onUpdateStatus(ProductStatus.READY_TO_PUBLISH) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(tr(language, "पब्लिश के लिए तैयार", "Mark Ready"), style = MaterialTheme.typography.labelMedium)
                }
            }
            if (status == ProductStatus.READY_TO_PUBLISH) {
                OutlinedButton(
                    onClick = { onUpdateStatus(ProductStatus.PUBLISHED_EXTERNAL) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(tr(language, "एक्सटर्नल लाइव मार्क करें", "Mark Published Externally"), style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (optimization != null) {
            Spacer(Modifier.height(12.dp))
            ObsidianCard(elevated = true, accentBorder = ElectricOrchid.copy(alpha = 0.6f)) {
                Text(
                    text = tr(language, "AI ऑप्टिमाइज़ेशन सुझाव:", "AI Listing Optimization Suggestion:"),
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricOrchid
                )
                Spacer(Modifier.height(4.dp))
                Text(optimization.optimizedTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(optimization.optimizedDescription, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${tr(language, "सुझाया मूल्य", "Suggested Price")}: ${formatInr(optimization.suggestedPriceInr)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = VerifiedEmerald
                )
                if (optimization.storeReadinessChecklist.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    optimization.storeReadinessChecklist.forEach { step ->
                        Text("• $step", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onApplyOptimization(optimization) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricOrchid, contentColor = ObsidianVoid),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(tr(language, "सुझाव लागू करें", "Apply to Catalog Listing"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun OrderItemCard(
    order: SalesOrder,
    language: AppLanguage,
    onUpdateStatus: (OrderStatus) -> Unit,
    onTriggerDelivery: () -> Unit
) {
    val source = DataSourceType.safeValueOf(order.dataSource)
    val status = OrderStatus.safeValueOf(order.status)
    val channel = SalesChannel.safeValueOf(order.channel)

    val (stColor, stBg) = when (status) {
        OrderStatus.DELIVERED, OrderStatus.PAID -> VerifiedEmerald to VerifiedEmeraldBg
        OrderStatus.PENDING -> DemoAmber to DemoAmberBg
        OrderStatus.REFUNDED -> AlertRose to AlertRoseBg
    }

    ObsidianCard(
        elevated = source == DataSourceType.REAL,
        accentBorder = if (source == DataSourceType.DEMO) DemoAmber.copy(alpha = 0.5f) else VerifiedEmerald.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${order.orderNumber} • ${if (language == AppLanguage.HINDI) channel.hiLabel else channel.enLabel}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                color = LuminousLavender
            )
            DataSourceBadge(dataSource = source, language = language)
        }
        Spacer(Modifier.height(6.dp))
        Text(order.productTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(
            text = "${tr(language, "ग्राहक", "Buyer")}: ${order.buyerName}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${tr(language, "बिक्री", "Gross")}: ${formatInr(order.grossAmountInr)}  |  ${tr(language, "शुल्क", "Fee")}: ${formatInr(order.platformFeeInr)}  |  ${tr(language, "नेट", "Net")}: ${formatInr(order.netProfitInr)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            StatusPill(
                text = if (language == AppLanguage.HINDI) status.hiLabel else status.enLabel,
                textColor = stColor,
                containerColor = stBg
            )
        }
        if (status != OrderStatus.REFUNDED) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (source == DataSourceType.REAL && (status == OrderStatus.PAID || status == OrderStatus.DELIVERED)) {
                    OutlinedButton(
                        onClick = onTriggerDelivery,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(tr(language, "डिजिटल डिलीवरी", "Queue Delivery"), style = MaterialTheme.typography.labelSmall, color = ElectricOrchid)
                    }
                }
                if (status != OrderStatus.DELIVERED) {
                    OutlinedButton(
                        onClick = { onUpdateStatus(OrderStatus.DELIVERED) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(tr(language, "डिलीवर मार्क करें", "Mark Delivered"), style = MaterialTheme.typography.labelSmall)
                    }
                }
                OutlinedButton(
                    onClick = { onUpdateStatus(OrderStatus.REFUNDED) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(tr(language, "रिफंडेड", "Mark Refunded"), style = MaterialTheme.typography.labelSmall, color = AlertRose)
                }
            }
        }
    }
}

@Composable
private fun ProfitDashboardPanel(
    snapshot: DashboardSnapshot,
    language: AppLanguage
) {
    val real = snapshot.realMetrics
    val demo = snapshot.demoMetrics

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ObsidianCard(elevated = true, accentBorder = VerifiedEmerald.copy(alpha = 0.45f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(language, "रियल वेरिफाइड P&L (लाभ-हानि)", "Real Verified P&L"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                DataSourceBadge(dataSource = DataSourceType.REAL, language = language)
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricValueText(formatInr(real.grossRevenueInr), tr(language, "कुल बिक्री", "Gross Sales"), TextPrimary, Modifier.weight(1f))
                MetricValueText(formatInr(real.platformFeesInr), tr(language, "गेटवे/स्टोर शुल्क", "Fees"), AlertRose, Modifier.weight(1f))
                MetricValueText(formatInr(real.netProfitInr), tr(language, "शुद्ध लाभ", "Net Profit"), VerifiedEmerald, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricValueText(formatInr(real.verifiedPayoutsInr), tr(language, "वेरिफाइड पेआउट", "Verified Payouts"), VerifiedEmerald, Modifier.weight(1f))
                MetricValueText(formatInr(real.pendingSettlementInr), tr(language, "सेटलमेंट बाकी", "Pending Settlement"), InfoCyan, Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            CategoryProfitBarChart(
                categoryProfits = real.categoryNetProfit,
                language = language,
                barColor = VerifiedEmerald
            )
        }

        ObsidianCard(elevated = false, accentBorder = DemoAmber.copy(alpha = 0.45f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(language, "डेमो सैंडबॉक्स P&L (अलग से)", "Demo Sandbox P&L (Isolated)"),
                    style = MaterialTheme.typography.titleMedium,
                    color = DemoAmber
                )
                DataSourceBadge(dataSource = DataSourceType.DEMO, language = language)
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricValueText(formatInr(demo.grossRevenueInr), tr(language, "डेमो बिक्री", "Demo Gross"), DemoAmber, Modifier.weight(1f))
                MetricValueText(formatInr(demo.platformFeesInr), tr(language, "डेमो शुल्क", "Demo Fees"), TextSecondary, Modifier.weight(1f))
                MetricValueText(formatInr(demo.netProfitInr), tr(language, "डेमो नेट", "Demo Net"), TextPrimary, Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            CategoryProfitBarChart(
                categoryProfits = demo.categoryNetProfit,
                language = language,
                barColor = DemoAmber
            )
        }
    }
}

@Composable
private fun RecordRealOrderDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSubmit: (String, String, ProductCategory, String, Double, Double, OrderStatus, SalesChannel) -> Unit
) {
    var orderNo by remember { mutableStateOf("ORD-${System.currentTimeMillis() % 100000}") }
    var productTitle by remember { mutableStateOf("") }
    var buyerName by remember { mutableStateOf("") }
    var grossText by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("0") }
    var category by remember { mutableStateOf(ProductCategory.STICKERS) }
    var channel by remember { mutableStateOf(SalesChannel.DIRECT_UPI) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(tr(language, "वेरिफाइड रियल ऑर्डर दर्ज करें", "Record Verified Real Order"))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = orderNo,
                    onValueChange = { orderNo = it },
                    label = { Text(tr(language, "ऑर्डर नंबर / पेमेंट रिफ़रेंस", "Order # / Payment Ref")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = productTitle,
                    onValueChange = { productTitle = it },
                    label = { Text(tr(language, "प्रोडक्ट का नाम", "Product Title")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = buyerName,
                    onValueChange = { buyerName = it },
                    label = { Text(tr(language, "ग्राहक का नाम", "Buyer Name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grossText,
                        onValueChange = { grossText = it },
                        label = { Text(tr(language, "राशि (₹)", "Gross ₹")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it },
                        label = { Text(tr(language, "शुल्क (₹)", "Fee ₹")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProductCategory.entries.forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(if (language == AppLanguage.HINDI) c.hiLabel else c.enLabel) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(SalesChannel.DIRECT_UPI, SalesChannel.GUMROAD, SalesChannel.SHOPIFY, SalesChannel.ETSY).forEach { ch ->
                        FilterChip(
                            selected = channel == ch,
                            onClick = { channel = ch },
                            label = { Text(if (language == AppLanguage.HINDI) ch.hiLabel else ch.enLabel) }
                        )
                    }
                }
                if (errorText != null) {
                    Text(errorText!!, color = AlertRose, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val gross = grossText.toDoubleOrNull()
                    val fee = feeText.toDoubleOrNull() ?: 0.0
                    if (productTitle.trim().length < 2 || buyerName.isBlank() || gross == null || gross < 0) {
                        errorText = tr(language, "कृपया सभी विवरण सही से भरें।", "Please fill valid product, buyer, and amount.")
                    } else {
                        onSubmit(orderNo.trim(), productTitle.trim(), category, buyerName.trim(), gross, fee, OrderStatus.PAID, channel)
                    }
                }
            ) {
                Text(tr(language, "सेव करें", "Save Real Order"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr(language, "रद्द करें", "Cancel"))
            }
        }
    )
}
