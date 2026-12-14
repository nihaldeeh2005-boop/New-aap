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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ConnectionStatus
import com.example.data.IntegrationSettings
import com.example.data.PaymentProvider
import com.example.data.StorageProvider
import com.example.data.StoreProvider
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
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

@Composable
fun IntegrationsScreen(
    settings: IntegrationSettings,
    userEmail: String?,
    language: AppLanguage,
    testingConnections: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveSettings: (IntegrationSettings) -> Unit,
    onTestLiveIntegrations: (IntegrationSettings) -> Unit,
    onLoadDemoSandbox: () -> Unit,
    onClearDemoSandbox: () -> Unit,
    onSignOut: () -> Unit
) {
    var storeProvider by remember(settings.storeProvider) { mutableStateOf(StoreProvider.safeValueOf(settings.storeProvider)) }
    var storePublicUrl by remember(settings.storePublicUrl) { mutableStateOf(settings.storePublicUrl) }
    var paymentProvider by remember(settings.paymentProvider) { mutableStateOf(PaymentProvider.safeValueOf(settings.paymentProvider)) }
    var storageProvider by remember(settings.storageProvider) { mutableStateOf(StorageProvider.safeValueOf(settings.storageProvider)) }
    var storageBucketName by remember(settings.storageBucketName) { mutableStateOf(settings.storageBucketName) }
    var currency by remember(settings.currency) { mutableStateOf(settings.currency.ifBlank { "INR" }) }
    var backendWebhookUrl by remember(settings.backendWebhookUrl) { mutableStateOf(settings.backendWebhookUrl) }
    var schedulerTimeIst by remember(settings.schedulerTimeIst) { mutableStateOf(settings.schedulerTimeIst.ifBlank { "09:00 IST" }) }
    var requireApprovalPublish by remember(settings.requireApprovalBeforePublish) { mutableStateOf(settings.requireApprovalBeforePublish) }
    var requireQaPassPublish by remember(settings.requireQaPassBeforePublish) { mutableStateOf(settings.requireQaPassBeforePublish) }
    var requireApprovalSpend by remember(settings.requireApprovalBeforeSpend) { mutableStateOf(settings.requireApprovalBeforeSpend) }
    var requireApprovalSupport by remember(settings.requireApprovalBeforeSupportSend) { mutableStateOf(settings.requireApprovalBeforeSupportSend) }

    LaunchedEffect(settings) {
        storeProvider = StoreProvider.safeValueOf(settings.storeProvider)
        storePublicUrl = settings.storePublicUrl
        paymentProvider = PaymentProvider.safeValueOf(settings.paymentProvider)
        storageProvider = StorageProvider.safeValueOf(settings.storageProvider)
        storageBucketName = settings.storageBucketName
        currency = settings.currency.ifBlank { "INR" }
        backendWebhookUrl = settings.backendWebhookUrl
        schedulerTimeIst = settings.schedulerTimeIst.ifBlank { "09:00 IST" }
        requireApprovalPublish = settings.requireApprovalBeforePublish
        requireQaPassPublish = settings.requireQaPassBeforePublish
        requireApprovalSpend = settings.requireApprovalBeforeSpend
        requireApprovalSupport = settings.requireApprovalBeforeSupportSend
    }

    fun buildDraftSettings(): IntegrationSettings = settings.copy(
        storeProvider = storeProvider.name,
        storePublicUrl = storePublicUrl.trim(),
        paymentProvider = paymentProvider.name,
        storageProvider = storageProvider.name,
        storageBucketName = storageBucketName.trim(),
        currency = currency,
        backendWebhookUrl = backendWebhookUrl.trim(),
        schedulerTimeIst = schedulerTimeIst.trim().ifBlank { "09:00 IST" },
        requireApprovalBeforePublish = requireApprovalPublish,
        requireQaPassBeforePublish = requireQaPassPublish,
        requireApprovalBeforeSpend = requireApprovalSpend,
        requireApprovalBeforeSupportSend = requireApprovalSupport
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = tr(language, "इंटीग्रेशन और सिक्योरिटी सेटिंग्स", "Integrations & Security Settings"),
                subtitle = tr(
                    language,
                    "Gumroad / स्टोर, पेमेंट, फाइल स्टोरेज, बैकएंड सर्वर और लाइव टेस्टिंग",
                    "Gumroad/Store, Payment, File Storage, Backend Server & Live Testing"
                )
            )
        }

        // Honest Setup Status & Missing Credentials Card
        item {
            val statuses = listOf(
                tr(language, "बैकएंड सर्वर (/backend)", "Backend Server (/backend)") to ConnectionStatus.safeValueOf(settings.backendConnectionStatus),
                tr(language, "स्टोर (${settings.storeProvider})", "Store (${settings.storeProvider})") to ConnectionStatus.safeValueOf(settings.storeConnectionStatus),
                tr(language, "पेमेंट (${settings.paymentProvider})", "Payment (${settings.paymentProvider})") to ConnectionStatus.safeValueOf(settings.paymentConnectionStatus),
                tr(language, "फाइल स्टोरेज (${settings.storageProvider})", "File Storage (${settings.storageProvider})") to ConnectionStatus.safeValueOf(settings.storageConnectionStatus),
                tr(language, "डेली शेड्यूलर (Cloud Scheduler)", "Daily Scheduler") to ConnectionStatus.safeValueOf(settings.schedulerConnectionStatus)
            )
            ObsidianCard(
                elevated = true,
                accentBorder = if (settings.missingCredentials.isEmpty() && statuses.all { it.second == ConnectionStatus.VERIFIED }) {
                    VerifiedEmerald.copy(alpha = 0.6f)
                } else {
                    DemoAmber.copy(alpha = 0.6f)
                }
            ) {
                Text(
                    text = tr(language, "सेटअप स्थिति और कमी वाले क्रेडेंशियल", "Setup Status & Missing Credentials"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                statuses.forEach { (label, st) ->
                    val (c, bg) = when (st) {
                        ConnectionStatus.VERIFIED -> VerifiedEmerald to VerifiedEmeraldBg
                        ConnectionStatus.CONFIGURED_UNTESTED -> InfoCyan to InfoCyanBg
                        ConnectionStatus.TEST_FAILED -> AlertRose to AlertRoseBg
                        ConnectionStatus.NOT_CONFIGURED -> DemoAmber to DemoAmberBg
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        StatusPill(
                            text = if (language == AppLanguage.HINDI) st.hiLabel else st.enLabel,
                            textColor = c,
                            containerColor = bg
                        )
                    }
                }
                if (settings.missingCredentials.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = tr(language, "बाकी सर्वर क्रेडेंशियल (सेट करना आवश्यक):", "Missing Credentials (Required on Server):"),
                        style = MaterialTheme.typography.labelMedium,
                        color = AlertRose
                    )
                    Spacer(Modifier.height(4.dp))
                    settings.missingCredentials.forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = DemoAmber
                        )
                    }
                }
                if (settings.lastTestSummary.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = settings.lastTestSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = LuminousLavender
                    )
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onTestLiveIntegrations(buildDraftSettings()) },
                    enabled = !testingConnections,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet, contentColor = TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("test_live_connection_button")
                ) {
                    if (testingConnections) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TextPrimary)
                        Text("  ${tr(language, "लाइव कनेक्शन टेस्ट हो रहा है...", "Testing Live Connection...")}")
                    } else {
                        Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  ${tr(language, "लाइव कनेक्शन टेस्ट करें", "Test Live Connection")}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Zero-Key Security Guarantee + Live Firebase Cloud Stack
        item {
            ObsidianCard(elevated = false, accentBorder = VerifiedEmerald.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = VerifiedEmerald, modifier = Modifier.size(20.dp))
                    Text(
                        text = tr(language, "ज़ीरो-की फ्रंटएंड सुरक्षा • लाइव क्लाउड स्टैक", "Zero-Key Security • Live Cloud Stack"),
                        style = MaterialTheme.typography.titleSmall,
                        color = VerifiedEmerald
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(
                        language,
                        "APK में कोई भी प्राइवेट API की नहीं है। Gemini, Gumroad, Razorpay/Stripe और Scheduler सीक्रेट्स केवल आपके /backend सर्वर env में रहते हैं।",
                        "Zero private API keys exist in this APK. Gemini, Gumroad, Razorpay/Stripe & Scheduler secrets live strictly in your /backend server environment."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = VerifiedEmerald, modifier = Modifier.size(16.dp))
                        Text("Firebase Auth + Firestore Enterprise", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    StatusPill(text = "LIVE", textColor = VerifiedEmerald, containerColor = VerifiedEmeraldBg)
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ElectricOrchid, modifier = Modifier.size(16.dp))
                        Text("Firebase AI Logic (App Check)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    StatusPill(text = "LIVE", textColor = VerifiedEmerald, containerColor = VerifiedEmeraldBg)
                }
            }
        }

        // Language Selector
        item {
            ObsidianCard(elevated = false) {
                Text(
                    text = tr(language, "भाषा सेटिंग (हिन्दी डिफ़ॉल्ट)", "Language Preference (Hindi Default)"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { onSelectLanguage(lang) },
                            label = { Text(lang.nativeLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricOrchid,
                                selectedLabelColor = ObsidianVoid,
                                containerColor = AmethystCardElevated,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.testTag("settings_lang_${lang.code.lowercase()}")
                        )
                    }
                }
            }
        }

        // Commerce, Payment, Storage, Backend & Authorization Guardrails
        item {
            ObsidianCard(elevated = true) {
                Text(
                    text = tr(language, "डिजिटल कॉमर्स प्लेटफॉर्म", "Digital Commerce Platform"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StoreProvider.entries.forEach { provider ->
                        FilterChip(
                            selected = storeProvider == provider,
                            onClick = { storeProvider = provider },
                            label = { Text(provider.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = storePublicUrl,
                    onValueChange = { storePublicUrl = it },
                    label = { Text(tr(language, "पब्लिक स्टोरफ्रंट URL (गोपनीय की नहीं)", "Public Storefront URL (non-secret)")) },
                    placeholder = { Text("https://yourbrand.gumroad.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(14.dp))
                Text(
                    text = tr(language, "पेमेंट प्रोवाइडर", "Payment Provider"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentProvider.entries.forEach { provider ->
                        FilterChip(
                            selected = paymentProvider == provider,
                            onClick = { paymentProvider = provider },
                            label = { Text(provider.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("INR", "USD").forEach { curr ->
                        FilterChip(
                            selected = currency == curr,
                            onClick = { currency = curr },
                            label = { Text(curr) }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = tr(language, "क्लाउड फाइल स्टोरेज", "Cloud File Storage"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StorageProvider.entries.forEach { sp ->
                        FilterChip(
                            selected = storageProvider == sp,
                            onClick = { storageProvider = sp },
                            label = { Text(sp.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = storageBucketName,
                    onValueChange = { storageBucketName = it },
                    label = { Text(tr(language, "स्टोरेज बकेट नाम", "Storage Bucket Name")) },
                    placeholder = { Text("gen-lang-client-0593180019.firebasestorage.app") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(14.dp))
                Text(
                    text = tr(language, "बैकएंड सर्वर और डेली शेड्यूलर", "Backend Server & Daily Scheduler"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = backendWebhookUrl,
                    onValueChange = { backendWebhookUrl = it },
                    label = { Text(tr(language, "डिप्लॉय किया गया बैकएंड URL (HTTPS)", "Deployed Backend Base URL (HTTPS)")) },
                    placeholder = { Text("https://ai-digital-ceo-backend-xxxx.a.run.app") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = schedulerTimeIst,
                    onValueChange = { schedulerTimeIst = it },
                    label = { Text(tr(language, "दैनिक क्रॉन समय (IST)", "Daily Job Time (IST)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(14.dp))
                Text(
                    text = tr(language, "सुरक्षा व मंजूरी गार्डरेल्स (Authorization)", "Authorization Guardrails"),
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricOrchid
                )
                GuardrailSwitchRow(
                    label = tr(language, "पब्लिश से पहले CEO मंजूरी अनिवार्य", "Require Approval Before Publish"),
                    checked = requireApprovalPublish,
                    onCheckedChange = { requireApprovalPublish = it }
                )
                GuardrailSwitchRow(
                    label = tr(language, "पब्लिश से पहले QA पास अनिवार्य", "Require QA Pass Before Publish"),
                    checked = requireQaPassPublish,
                    onCheckedChange = { requireQaPassPublish = it }
                )
                GuardrailSwitchRow(
                    label = tr(language, "खर्च से पहले मंजूरी अनिवार्य (₹0 ऑटो-स्पेंड)", "Require Approval Before Spend (₹0 Auto-Spend)"),
                    checked = requireApprovalSpend,
                    onCheckedChange = { requireApprovalSpend = it }
                )
                GuardrailSwitchRow(
                    label = tr(language, "सपोर्ट उत्तर भेजने से पहले मंजूरी अनिवार्य", "Require Approval Before Support Send"),
                    checked = requireApprovalSupport,
                    onCheckedChange = { requireApprovalSupport = it }
                )

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { onSaveSettings(buildDraftSettings()) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricOrchid, contentColor = ObsidianVoid),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_integrations_button")
                ) {
                    Text(tr(language, "सिक्योर इंटीग्रेशन सेटिंग्स सेव करें", "Save Secure Integration Settings"), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Demo Sandbox Controls
        item {
            ObsidianCard(elevated = false, accentBorder = DemoAmber.copy(alpha = 0.45f)) {
                Text(
                    text = tr(language, "डेमो डेटा सैंडबॉक्स नियंत्रण", "Demo Sandbox Controls"),
                    style = MaterialTheme.typography.titleMedium,
                    color = DemoAmber
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(
                        language,
                        "डेमो डेटा हमेशा अलग 'DEMO' टैग के साथ रहता है और कभी भी रियल बिक्री या पेआउट में नहीं जुड़ता।",
                        "Demo data is strictly badged DEMO and never mixed with your real verified revenue or payouts."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onLoadDemoSandbox,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(tr(language, "डेमो लोड करें", "Load Demo Data"))
                    }
                    OutlinedButton(
                        onClick = onClearDemoSandbox,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(tr(language, "डेमो हटाएँ", "Clear Demo Data"), color = DemoAmber)
                    }
                }
            }
        }

        // Authenticated Account & Sign Out
        item {
            ObsidianCard(elevated = false) {
                Text(
                    text = tr(language, "प्रमाणित Google खाता", "Authenticated Account"),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                Text(
                    text = userEmail ?: tr(language, "Google यूज़र", "Signed-in Google User"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                    color = LuminousLavender
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.Rounded.Logout, contentDescription = null, tint = AlertRose, modifier = Modifier.size(18.dp))
                    Text("  ${tr(language, "साइन आउट करें", "Sign Out")}", color = AlertRose, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun GuardrailSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
