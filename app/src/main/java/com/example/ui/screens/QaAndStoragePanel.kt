package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import com.example.data.AssetStorageStatus
import com.example.data.DigitalProduct
import com.example.data.FileAsset
import com.example.data.QaDecision
import com.example.data.QualityAuditResult
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.ui.components.AiErrorBox
import com.example.ui.components.AiLoadingBox
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.InfoNoteBanner
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlertRoseBg
import com.example.ui.theme.DemoAmber
import com.example.ui.theme.DemoAmberBg
import com.example.ui.theme.ElectricOrchid
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.InfoCyanBg
import com.example.ui.theme.LuminousLavender
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.DashboardSnapshot

@Composable
fun QaAndStoragePanel(
    snapshot: DashboardSnapshot,
    language: AppLanguage,
    qaAuditState: AiTaskState<Pair<String, QualityAuditResult>>,
    onRunAiQualityAudit: (DigitalProduct) -> Unit,
    onSubmitQualityReview: (DigitalProduct, Boolean, Boolean, Boolean, Boolean, Int, String) -> Unit,
    onRegisterFileAsset: (String, String, String, String, Long, String) -> Unit,
    onDeleteFileAsset: (FileAsset) -> Unit
) {
    var selectedProductId by remember(snapshot.products) {
        mutableStateOf(snapshot.products.firstOrNull()?.id.orEmpty())
    }
    val selectedProduct = snapshot.products.firstOrNull { it.id == selectedProductId }
        ?: snapshot.products.firstOrNull()

    var originalityOk by remember(selectedProduct?.id) { mutableStateOf(true) }
    var filesOk by remember(selectedProduct?.id) { mutableStateOf(false) }
    var pricingOk by remember(selectedProduct?.id) { mutableStateOf(true) }
    var licenseOk by remember(selectedProduct?.id) { mutableStateOf(false) }
    var reviewNotes by remember(selectedProduct?.id) { mutableStateOf("") }
    var showAddAssetDialog by remember { mutableStateOf(false) }

    val activeAudit = (qaAuditState as? AiTaskState.Success)?.data
        ?.takeIf { it.first == selectedProduct?.id }?.second

    if (showAddAssetDialog) {
        RegisterFileAssetDialog(
            products = snapshot.products,
            initialProduct = selectedProduct,
            language = language,
            onDismiss = { showAddAssetDialog = false },
            onSubmit = { prodId, prodTitle, fileName, mime, sizeKb, checksum ->
                onRegisterFileAsset(prodId, prodTitle, fileName, mime, sizeKb, checksum)
                showAddAssetDialog = false
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        InfoNoteBanner(
            text = tr(
                language,
                "पब्लिश से पहले हर डिजिटल प्रोडक्ट को QA पास (ओरिजिनैलिटी + फाइल चेक + लाइसेंस) और मानव मंजूरी पार करनी होगी। जब तक क्लाउड स्टोरेज वेरिफाइड न हो, फाइल केवल लोकल मैनिफेस्ट के रूप में सेव होती है।",
                "Every product must pass Quality Review (originality + file completeness + license) and human approval before publish. File assets stay marked LOCAL_DRAFT_ONLY until cloud storage is verified."
            )
        )

        // SECTION 1: QUALITY REVIEW GATE
        SectionHeader(
            title = tr(language, "क्वालिटी रिव्यू गेट (QA)", "Quality Review Gate (QA)"),
            subtitle = tr(language, "AI ओरिजिनैलिटी ऑडिट + 4-पॉइंट वेरिफिकेशन", "AI originality audit + 4-point pre-publish checklist")
        )

        if (snapshot.products.isEmpty()) {
            EmptyPlaceholderCard(
                icon = Icons.Rounded.FactCheck,
                title = tr(language, "रिव्यू के लिए कोई प्रोडक्ट नहीं", "No Products to Audit"),
                description = tr(
                    language,
                    "पहले AI स्टूडियो में एक डिजिटल प्रोडक्ट ब्लूप्रिंट बनाएँ, फिर यहाँ QA रिव्यू पूरा करें।",
                    "Create a digital product blueprint in AI Studio first, then run QA review here."
                )
            )
        } else {
            ObsidianCard(elevated = true, accentBorder = ElectricOrchid.copy(alpha = 0.45f)) {
                Text(
                    text = tr(language, "प्रोडक्ट चुनें:", "Select Product:"),
                    style = MaterialTheme.typography.labelLarge,
                    color = LuminousLavender
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    snapshot.products.forEach { prod ->
                        FilterChip(
                            selected = selectedProduct?.id == prod.id,
                            onClick = { selectedProductId = prod.id },
                            label = { Text(prod.title.take(28)) }
                        )
                    }
                }

                if (selectedProduct != null) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onRunAiQualityAudit(selectedProduct) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_ai_qa_audit_button")
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  ${tr(language, "Gemini AI क्वालिटी व ओरिजिनैलिटी ऑडिट चलाएँ", "Run Gemini AI Quality & Originality Audit")}")
                    }

                    if (qaAuditState is AiTaskState.Loading) {
                        Spacer(Modifier.height(10.dp))
                        AiLoadingBox(tr(language, "AI क्वालिटी और कॉपीराइट सुरक्षा जांच रहा है...", "AI is auditing product quality and originality..."))
                    } else if (qaAuditState is AiTaskState.Error) {
                        Spacer(Modifier.height(10.dp))
                        AiErrorBox(qaAuditState.message)
                    }

                    if (activeAudit != null) {
                        Spacer(Modifier.height(10.dp))
                        ObsidianCard(elevated = false, accentBorder = InfoCyan.copy(alpha = 0.5f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr(language, "AI ऑडिट स्कोर", "AI Audit Score"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InfoCyan
                                )
                                StatusPill(
                                    text = "${activeAudit.qualityScore}/100",
                                    textColor = if (activeAudit.qualityScore >= 70) VerifiedEmerald else DemoAmber,
                                    containerColor = if (activeAudit.qualityScore >= 70) VerifiedEmeraldBg else DemoAmberBg
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(activeAudit.originalityVerdict, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            if (activeAudit.missingItems.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                activeAudit.missingItems.forEach { item ->
                                    Text("• $item", style = MaterialTheme.typography.bodySmall, color = DemoAmber)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(activeAudit.recommendation, style = MaterialTheme.typography.labelMedium, color = LuminousLavender)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    QaCheckRow(
                        label = tr(language, "100% ओरिजिनल आर्टवर्क/कॉपीराइट सुरक्षित", "100% Original & Copyright Safe"),
                        checked = originalityOk,
                        onCheckedChange = { originalityOk = it }
                    )
                    QaCheckRow(
                        label = tr(language, "सभी डिलीवरेबल फाइलें (PNG/PDF/ZIP) तैयार", "All Deliverable Files Complete (PNG/PDF/ZIP)"),
                        checked = filesOk,
                        onCheckedChange = { filesOk = it }
                    )
                    QaCheckRow(
                        label = tr(language, "मूल्य और शुल्क मार्जिन सत्यापित", "Pricing & Fee Margin Verified"),
                        checked = pricingOk,
                        onCheckedChange = { pricingOk = it }
                    )
                    QaCheckRow(
                        label = tr(language, "पर्सनल/कमर्शियल लाइसेंस PDF संलग्न", "Personal/Commercial License PDF Included"),
                        checked = licenseOk,
                        onCheckedChange = { licenseOk = it }
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = reviewNotes,
                        onValueChange = { reviewNotes = it },
                        label = { Text(tr(language, "QA रिव्यू नोट्स (वैकल्पिक)", "QA Review Notes (Optional)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    val computedScore = activeAudit?.qualityScore ?: listOf(originalityOk, filesOk, pricingOk, licenseOk).count { it } * 25
                    Button(
                        onClick = {
                            onSubmitQualityReview(
                                selectedProduct,
                                originalityOk,
                                filesOk,
                                pricingOk,
                                licenseOk,
                                computedScore,
                                reviewNotes
                            )
                            reviewNotes = ""
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald, contentColor = ObsidianVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_qa_review_button")
                    ) {
                        Text(
                            text = tr(language, "QA रिव्यू सेव करें ($computedScore/100)", "Submit Quality Review ($computedScore/100)"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Recorded QA Reviews History
        if (snapshot.qualityReviews.isNotEmpty()) {
            snapshot.qualityReviews.take(5).forEach { rev ->
                val dec = QaDecision.safeValueOf(rev.decision)
                val (c, bg) = when (dec) {
                    QaDecision.PASSED -> VerifiedEmerald to VerifiedEmeraldBg
                    QaDecision.NEEDS_REVISION -> DemoAmber to DemoAmberBg
                    QaDecision.REJECTED -> AlertRose to AlertRoseBg
                }
                ObsidianCard(elevated = false, accentBorder = c.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(rev.productTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                        StatusPill(
                            text = "${if (language == AppLanguage.HINDI) dec.hiLabel else dec.enLabel} • ${rev.qualityScore}",
                            textColor = c,
                            containerColor = bg
                        )
                    }
                    if (rev.reviewNotes.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(rev.reviewNotes, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        // SECTION 2: FILE STORAGE MANIFESTS
        SectionHeader(
            title = tr(language, "फाइल स्टोरेज मैनिफेस्ट", "File Storage Manifests"),
            subtitle = tr(language, "डिजिटल डिलीवरी के लिए ZIP/PDF एसेट रजिस्ट्री", "ZIP/PDF deliverable asset registry for digital fulfillment"),
            trailing = {
                Button(
                    onClick = { showAddAssetDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricOrchid, contentColor = ObsidianVoid),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("register_file_asset_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(tr(language, "फाइल जोड़ें", "Add File"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        )

        if (snapshot.fileAssets.isEmpty()) {
            EmptyPlaceholderCard(
                icon = Icons.Rounded.FolderZip,
                title = tr(language, "कोई फाइल एसेट रजिस्टर्ड नहीं", "No File Assets Registered"),
                description = tr(
                    language,
                    "अपने स्टिकर पैक, प्लानर PDF या ई-बुक का मैनिफेस्ट जोड़ें। बिना क्लाउड बकेट वेरिफिकेशन के फेक अपलोड नहीं दिखाया जाएगा।",
                    "Register your sticker pack ZIP, planner PDF, or ebook bundle manifest. Cloud uploads are never faked without verified storage."
                )
            )
        } else {
            snapshot.fileAssets.forEach { asset ->
                val status = AssetStorageStatus.safeValueOf(asset.status)
                val (sc, sbg) = when (status) {
                    AssetStorageStatus.STORED_VERIFIED -> VerifiedEmerald to VerifiedEmeraldBg
                    AssetStorageStatus.UPLOAD_PENDING_BACKEND -> InfoCyan to InfoCyanBg
                    AssetStorageStatus.LOCAL_DRAFT_ONLY -> DemoAmber to DemoAmberBg
                }
                ObsidianCard(elevated = false) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(asset.fileName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "${asset.productTitle} • ${asset.fileSizeKb} KB • ${asset.storageProvider}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = LuminousLavender
                            )
                        }
                        IconButton(onClick = { onDeleteFileAsset(asset) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete file asset", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = asset.storagePath,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            text = if (language == AppLanguage.HINDI) status.hiLabel else status.enLabel,
                            textColor = sc,
                            containerColor = sbg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QaCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
    }
}

@Composable
private fun RegisterFileAssetDialog(
    products: List<DigitalProduct>,
    initialProduct: DigitalProduct?,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, Long, String) -> Unit
) {
    var chosenProduct by remember { mutableStateOf(initialProduct) }
    var fileName by remember { mutableStateOf("") }
    var mimeType by remember { mutableStateOf("application/zip") }
    var sizeKbText by remember { mutableStateOf("2500") }
    var checksum by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(language, "प्रोडक्ट फाइल मैनिफेस्ट जोड़ें", "Register Product File Asset")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (products.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        products.forEach { p ->
                            FilterChip(
                                selected = chosenProduct?.id == p.id,
                                onClick = { chosenProduct = p },
                                label = { Text(p.title.take(22)) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text(tr(language, "फाइल का नाम (जैसे stickers-v1.zip)", "File Name (e.g. stickers-v1.zip)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("application/zip", "application/pdf", "image/png").forEach { mt ->
                        FilterChip(
                            selected = mimeType == mt,
                            onClick = { mimeType = mt },
                            label = { Text(mt.substringAfter("/").uppercase()) }
                        )
                    }
                }
                OutlinedTextField(
                    value = sizeKbText,
                    onValueChange = { sizeKbText = it },
                    label = { Text(tr(language, "फाइल साइज (KB)", "File Size (KB)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = checksum,
                    onValueChange = { checksum = it },
                    label = { Text(tr(language, "SHA-256 चेकसम (वैकल्पिक)", "SHA-256 Checksum (Optional)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fileName.trim().length >= 2) {
                        onSubmit(
                            chosenProduct?.id ?: "unlinked",
                            chosenProduct?.title ?: fileName.trim(),
                            fileName.trim(),
                            mimeType,
                            sizeKbText.toLongOrNull() ?: 0L,
                            checksum.trim()
                        )
                    }
                }
            ) {
                Text(tr(language, "रजिस्टर करें", "Register"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr(language, "रद्द करें", "Cancel"))
            }
        }
    )
}
