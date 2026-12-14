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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.IntegrationSettings
import com.example.data.PaymentProvider
import com.example.data.StoreProvider
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AmethystCardElevated
import com.example.ui.theme.DemoAmber
import com.example.ui.theme.ElectricOrchid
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
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveSettings: (IntegrationSettings) -> Unit,
    onLoadDemoSandbox: () -> Unit,
    onClearDemoSandbox: () -> Unit,
    onSignOut: () -> Unit
) {
    var storeProvider by remember(settings.storeProvider) { mutableStateOf(StoreProvider.safeValueOf(settings.storeProvider)) }
    var storePublicUrl by remember(settings.storePublicUrl) { mutableStateOf(settings.storePublicUrl) }
    var paymentProvider by remember(settings.paymentProvider) { mutableStateOf(PaymentProvider.safeValueOf(settings.paymentProvider)) }
    var currency by remember(settings.currency) { mutableStateOf(settings.currency.ifBlank { "INR" }) }
    var backendWebhookUrl by remember(settings.backendWebhookUrl) { mutableStateOf(settings.backendWebhookUrl) }
    var schedulerTimeIst by remember(settings.schedulerTimeIst) { mutableStateOf(settings.schedulerTimeIst.ifBlank { "09:00 IST" }) }
    var requireApprovalPublish by remember(settings.requireApprovalBeforePublish) { mutableStateOf(settings.requireApprovalBeforePublish) }
    var requireApprovalSupport by remember(settings.requireApprovalBeforeSupportSend) { mutableStateOf(settings.requireApprovalBeforeSupportSend) }

    LaunchedEffect(settings) {
        storeProvider = StoreProvider.safeValueOf(settings.storeProvider)
        storePublicUrl = settings.storePublicUrl
        paymentProvider = PaymentProvider.safeValueOf(settings.paymentProvider)
        currency = settings.currency.ifBlank { "INR" }
        backendWebhookUrl = settings.backendWebhookUrl
        schedulerTimeIst = settings.schedulerTimeIst.ifBlank { "09:00 IST" }
        requireApprovalPublish = settings.requireApprovalBeforePublish
        requireApprovalSupport = settings.requireApprovalBeforeSupportSend
    }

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
                    "रियल स्टोर, पेमेंट प्रोवाइडर, डेटाबेस, AI इंजन और बैकएंड क्रॉन जॉब्स",
                    "Real store, payment provider, cloud database, AI engine & backend jobs"
                )
            )
        }

        // Zero-Key Security Architecture Card
        item {
            ObsidianCard(elevated = true, accentBorder = VerifiedEmerald.copy(alpha = 0.55f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = VerifiedEmerald, modifier = Modifier.size(22.dp))
                    Text(
                        text = tr(language, "ज़ीरो-की फ्रंटएंड सुरक्षा गारंटी", "Zero-Key Frontend Security Guarantee"),
                        style = MaterialTheme.typography.titleMedium,
                        color = VerifiedEmerald
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tr(
                        language,
                        "इस ऐप के फ्रंटएंड कोड या APK में कोई भी प्राइवेट API की (AI, Razorpay, Stripe, Gumroad, Shopify) स्टोर या एक्सपोज़ नहीं की जाती। Gemini AI Firebase App Check से चलता है और बाहरी स्टोर/पेमेंट कीज़ केवल आपके सर्वर-साइड वेबहुक बैकएंड में रखी जानी चाहिए।",
                        "No secret API keys (AI, Razorpay, Stripe, Gumroad, Shopify) are ever stored or exposed in frontend code. Gemini AI authenticates via Firebase App Check; external payment/store secrets belong strictly on your server-side webhook backend."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }

        // Live Connected Cloud Infrastructure (Firestore + Firebase AI Logic)
        item {
            ObsidianCard(elevated = true) {
                Text(
                    text = tr(language, "कनेक्टेड क्लाउड इंफ्रास्ट्रक्चर", "Live Connected Cloud Stack"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = VerifiedEmerald, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Firebase Firestore Enterprise", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = tr(language, "जीरो-ट्रस्ट यूज़र आइसोलेशन सक्रिय", "Zero-Trust per-user security rules active"),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    StatusPill(text = "LIVE", textColor = VerifiedEmerald, containerColor = VerifiedEmeraldBg)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ElectricOrchid, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Firebase AI Logic (Gemini 3.8 Flash)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = tr(language, "App Check द्वारा सुरक्षित — API की आवश्यक नहीं", "App Check attested — no client API key"),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    StatusPill(text = "LIVE", textColor = VerifiedEmerald, containerColor = VerifiedEmeraldBg)
                }
            }
        }

        // Bilingual Language Selector (Hindi Default + English)
        item {
            ObsidianCard(elevated = false) {
                Text(
                    text = tr(language, "भाषा सेटिंग (हिन्दी डिफ़ॉल्ट)", "Language Preference (Hindi Default)"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(10.dp))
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

        // Real Store, Payment & Scheduled Backend Jobs Configuration (Non-Secret Metadata Only)
        item {
            ObsidianCard(elevated = true) {
                Text(
                    text = tr(language, "रियल स्टोर प्रोवाइडर", "Real Store Provider"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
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

                Spacer(Modifier.height(16.dp))
                Text(
                    text = tr(language, "पेमेंट प्रोवाइडर", "Payment Provider"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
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
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("INR", "USD").forEach { curr ->
                        FilterChip(
                            selected = currency == curr,
                            onClick = { currency = curr },
                            label = { Text(curr) }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = tr(language, "शेड्यूल्ड बैकएंड जॉब्स (Cloud Scheduler / Webhook)", "Scheduled Backend Jobs (Webhook Relay)"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = backendWebhookUrl,
                    onValueChange = { backendWebhookUrl = it },
                    label = { Text(tr(language, "बैकएंड वेबहुक एंडपॉइंट URL (HTTPS)", "Backend Webhook Endpoint URL (HTTPS)")) },
                    placeholder = { Text("https://api.yourbackend.com/ceo/cron") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = schedulerTimeIst,
                    onValueChange = { schedulerTimeIst = it },
                    label = { Text(tr(language, "दैनिक रिपोर्ट समय (IST)", "Daily Job Time (IST)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(language, "पब्लिश से पहले CEO मंजूरी अनिवार्य", "Require Approval Before Publish"),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = requireApprovalPublish, onCheckedChange = { requireApprovalPublish = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(language, "सपोर्ट उत्तर भेजने से पहले मंजूरी अनिवार्य", "Require Approval Before Support Send"),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = requireApprovalSupport, onCheckedChange = { requireApprovalSupport = it })
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        onSaveSettings(
                            settings.copy(
                                storeProvider = storeProvider.name,
                                storePublicUrl = storePublicUrl.trim(),
                                paymentProvider = paymentProvider.name,
                                currency = currency,
                                backendWebhookUrl = backendWebhookUrl.trim(),
                                schedulerTimeIst = schedulerTimeIst.trim().ifBlank { "09:00 IST" },
                                requireApprovalBeforePublish = requireApprovalPublish,
                                requireApprovalBeforeSupportSend = requireApprovalSupport
                            )
                        )
                    },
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

        // Demo Sandbox Isolation Controls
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
                        "डेमो डेटा पर हमेशा 'DEMO' टैग होता है और यह कभी भी रियल रेवेन्यू में नहीं जुड़ता।",
                        "Demo data is strictly badged DEMO and never mixed with your real verified revenue ledger."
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
