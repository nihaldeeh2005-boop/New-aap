package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ApprovalStatus
import com.example.data.ConnectionStatus
import com.example.data.DataSourceType
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.ui.components.AiErrorBox
import com.example.ui.components.CategoryProfitBarChart
import com.example.ui.components.DataSourceBadge
import com.example.ui.components.IntegrityBanner
import com.example.ui.components.MetricValueText
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlertRoseBg
import com.example.ui.theme.AmethystCardElevated
import com.example.ui.theme.AmethystOutline
import com.example.ui.theme.DeepRoyalViolet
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
import com.example.viewmodel.DashboardSnapshot

enum class ModuleTarget {
    RESEARCH,
    CREATOR,
    STORE,
    MARKETING,
    SUPPORT,
    SALES,
    PROFIT,
    AUTOMATION
}

private data class ModuleTileSpec(
    val target: ModuleTarget,
    val titleHi: String,
    val titleEn: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun DashboardScreen(
    snapshot: DashboardSnapshot,
    language: AppLanguage,
    onNavigateToModule: (ModuleTarget) -> Unit,
    onOpenSettings: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onGenerateDailyReport: () -> Unit,
    reportGenerating: Boolean
) {
    val real = snapshot.realMetrics
    val demo = snapshot.demoMetrics
    val demoOn = snapshot.settings.demoModeEnabled

    val modules = listOf(
        ModuleTileSpec(
            target = ModuleTarget.RESEARCH,
            titleHi = "प्रोडक्ट रिसर्च AI",
            titleEn = "Product Research AI",
            badge = "Gemini Live",
            icon = Icons.Rounded.Search,
            accent = ElectricOrchid
        ),
        ModuleTileSpec(
            target = ModuleTarget.CREATOR,
            titleHi = "डिजिटल प्रोडक्ट क्रिएटर",
            titleEn = "Digital Product Creator",
            badge = "${snapshot.realProductsCount} ${tr(language, "रियल", "Real")}",
            icon = Icons.Rounded.AutoAwesome,
            accent = LuminousLavender
        ),
        ModuleTileSpec(
            target = ModuleTarget.STORE,
            titleHi = "AI स्टोर मैनेजर",
            titleEn = "AI Store Manager",
            badge = snapshot.settings.storeProvider,
            icon = Icons.Rounded.Storefront,
            accent = InfoCyan
        ),
        ModuleTileSpec(
            target = ModuleTarget.MARKETING,
            titleHi = "मार्केटिंग AI",
            titleEn = "Marketing AI",
            badge = tr(language, "कैंपेन ड्राफ्ट", "Campaigns"),
            icon = Icons.Rounded.Campaign,
            accent = ElectricOrchid
        ),
        ModuleTileSpec(
            target = ModuleTarget.SUPPORT,
            titleHi = "कस्टमर सपोर्ट AI",
            titleEn = "Customer Support AI",
            badge = tr(language, "मंजूरी गेट", "Approval Gate"),
            icon = Icons.Rounded.SupportAgent,
            accent = VerifiedEmerald
        ),
        ModuleTileSpec(
            target = ModuleTarget.SALES,
            titleHi = "सेल्स ट्रैकर",
            titleEn = "Sales Tracker",
            badge = "${real.totalOrders} ${tr(language, "रियल ऑर्डर", "Real Orders")}",
            icon = Icons.Rounded.ReceiptLong,
            accent = VerifiedEmerald
        ),
        ModuleTileSpec(
            target = ModuleTarget.PROFIT,
            titleHi = "प्रॉफिट डैशबोर्ड",
            titleEn = "Profit Dashboard",
            badge = formatInr(real.netProfitInr),
            icon = Icons.Rounded.Insights,
            accent = LuminousLavender
        ),
        ModuleTileSpec(
            target = ModuleTarget.AUTOMATION,
            titleHi = "डेली ऑटोमेशन",
            titleEn = "Daily Automation",
            badge = "${snapshot.pendingApprovalsCount} ${tr(language, "मंजूरी", "Pending")}",
            icon = Icons.Rounded.Schedule,
            accent = DemoAmber
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (snapshot.streamError != null) {
            item {
                AiErrorBox(message = snapshot.streamError)
            }
        }

        item {
            IntegrityBanner(
                demoModeEnabled = demoOn,
                language = language,
                onToggleDemo = { onToggleDemoMode(!demoOn) }
            )
        }

        // Executive Real Verified Revenue & Profit Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                DeepRoyalViolet.copy(alpha = 0.65f),
                                AmethystCardElevated,
                                ObsidianVoid
                            )
                        )
                    )
                    .border(1.dp, ElectricOrchid.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = tr(language, "रियल वेरिफाइड प्रॉफिट लेजर", "Real Verified Profit Ledger"),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = tr(
                                    language,
                                    "स्टिकर्स • प्लानर्स • ई-बुक्स • टेम्पलेट्स",
                                    "Stickers • Planners • Ebooks • Templates"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        DataSourceBadge(dataSource = DataSourceType.REAL, language = language)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricValueText(
                            value = formatInr(real.netProfitInr),
                            label = tr(language, "रियल नेट प्रॉफिट", "Real Net Profit"),
                            accent = VerifiedEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        MetricValueText(
                            value = formatInr(real.grossRevenueInr),
                            label = tr(language, "कुल रियल बिक्री", "Real Gross Sales"),
                            accent = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricValueText(
                            value = formatInr(real.verifiedPayoutsInr),
                            label = tr(language, "वेरिफाइड पेआउट", "Verified Payouts"),
                            accent = VerifiedEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        MetricValueText(
                            value = formatInr(real.pendingSettlementInr),
                            label = tr(language, "सेटलमेंट बाकी", "Pending Settlement"),
                            accent = InfoCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricValueText(
                            value = "${real.paidOrDeliveredOrders}",
                            label = tr(language, "वेरिफाइड ऑर्डर", "Verified Orders"),
                            accent = LuminousLavender,
                            modifier = Modifier.weight(1f)
                        )
                        MetricValueText(
                            value = "${String.format("%.1f", real.profitMarginPercent)}%",
                            label = tr(language, "प्रॉफिट मार्जिन", "Profit Margin"),
                            accent = ElectricOrchid,
                            modifier = Modifier.weight(1f)
                        )
                        MetricValueText(
                            value = "${snapshot.pendingApprovalsCount}",
                            label = tr(language, "मंजूरी बाकी", "Approvals"),
                            accent = if (snapshot.pendingApprovalsCount > 0) DemoAmber else TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (real.totalOrders == 0) {
                        Text(
                            text = tr(
                                language,
                                "अभी तक कोई रियल ऑर्डर रिकॉर्ड नहीं हुआ है — रेवेन्यू और पेआउट ईमानदारी से ₹0 दिखाए जा रहे हैं।",
                                "No verified real orders recorded yet — revenue & payouts stay honestly at ₹0."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = LuminousLavender
                        )
                    }
                }
            }
        }

        // Production Setup Readiness Card (Honest Live Verification Status)
        item {
            val s = snapshot.settings
            val statusPairs = listOf(
                tr(language, "बैकएंड सर्वर", "Backend Server") to ConnectionStatus.safeValueOf(s.backendConnectionStatus),
                tr(language, "स्टोर (${s.storeProvider})", "Store (${s.storeProvider})") to ConnectionStatus.safeValueOf(s.storeConnectionStatus),
                tr(language, "पेमेंट (${s.paymentProvider})", "Payment (${s.paymentProvider})") to ConnectionStatus.safeValueOf(s.paymentConnectionStatus),
                tr(language, "फाइल स्टोरेज", "File Storage") to ConnectionStatus.safeValueOf(s.storageConnectionStatus),
                tr(language, "डेली शेड्यूलर", "Daily Scheduler") to ConnectionStatus.safeValueOf(s.schedulerConnectionStatus)
            )
            val missingCount = s.missingCredentials.size
            ObsidianCard(
                elevated = true,
                accentBorder = if (missingCount == 0 && statusPairs.all { it.second == ConnectionStatus.VERIFIED }) {
                    VerifiedEmerald.copy(alpha = 0.55f)
                } else {
                    DemoAmber.copy(alpha = 0.55f)
                },
                onClick = onOpenSettings
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(language, "प्रोडक्शन सेटअप स्थिति", "Production Setup Readiness"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = tr(
                                language,
                                "Auth + Firestore + AI सक्रिय • बाहरी इंटीग्रेशन तभी वेरिफाइड दिखते हैं जब लाइव टेस्ट पास हो",
                                "Auth + Firestore + AI LIVE • External modules show Verified only after a real test"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    StatusPill(
                        text = if (missingCount > 0) "$missingCount ${tr(language, "कमी", "Missing")}" else tr(language, "सेटअप देखें", "Check Setup"),
                        textColor = if (missingCount > 0) AlertRose else InfoCyan,
                        containerColor = if (missingCount > 0) AlertRoseBg else InfoCyanBg
                    )
                }
                Spacer(Modifier.height(10.dp))
                statusPairs.forEach { (label, st) ->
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
            }
        }

        // Clearly Segregated Demo Sandbox Summary (ONLY shown if Demo Mode is ON)
        if (demoOn) {
            item {
                ObsidianCard(
                    elevated = false,
                    accentBorder = DemoAmber.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(language, "डेमो प्रीव्यू लेजर (असली बिक्री नहीं)", "Demo Preview Ledger (Not Real Sales)"),
                            style = MaterialTheme.typography.titleMedium,
                            color = DemoAmber
                        )
                        DataSourceBadge(dataSource = DataSourceType.DEMO, language = language)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricValueText(
                            value = formatInr(demo.grossRevenueInr),
                            label = tr(language, "डेमो बिक्री", "Demo Gross"),
                            accent = DemoAmber,
                            modifier = Modifier.weight(1f)
                        )
                        MetricValueText(
                            value = formatInr(demo.netProfitInr),
                            label = tr(language, "डेमो प्रॉफिट", "Demo Profit"),
                            accent = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricValueText(
                            value = "${demo.totalOrders}",
                            label = tr(language, "डेमो ऑर्डर", "Demo Orders"),
                            accent = TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    CategoryProfitBarChart(
                        categoryProfits = demo.categoryNetProfit,
                        language = language,
                        barColor = DemoAmber
                    )
                }
            }
        }

        // 8 Autonomous AI Modules Command Grid
        item {
            SectionHeader(
                title = tr(language, "8 स्वायत्त AI मॉड्यूल", "8 Autonomous AI Modules"),
                subtitle = tr(
                    language,
                    "किसी भी मॉड्यूल पर टैप करें और लाइव Gemini AI या बिज़नेस टूल्स चलाएँ",
                    "Tap any module to launch live Gemini AI or business controls"
                )
            )
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 600.dp) 4 else 2
                val rows = modules.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { tile ->
                                ModuleCommandTile(
                                    tile = tile,
                                    language = language,
                                    onClick = { onNavigateToModule(tile.target) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Pending Human Approvals Preview
        item {
            val pending = snapshot.approvals.filter {
                ApprovalStatus.safeValueOf(it.status) == ApprovalStatus.PENDING
            }
            ObsidianCard(
                elevated = true,
                onClick = { onNavigateToModule(ModuleTarget.AUTOMATION) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(language, "मंजूरी नियंत्रण (Approval Queue)", "Approval Controls"),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    StatusPill(
                        text = "${pending.size} ${tr(language, "बाकी", "Pending")}",
                        textColor = if (pending.isNotEmpty()) DemoAmber else VerifiedEmerald,
                        containerColor = if (pending.isNotEmpty()) DemoAmberBg else VerifiedEmeraldBg
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (pending.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = VerifiedEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr(
                                language,
                                "सभी AI ड्राफ्ट और प्रकाशन अनुरोध समीक्षा के लिए स्पष्ट हैं।",
                                "All AI drafts and publishing requests are up to date."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                } else {
                    pending.take(2).forEach { req ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = req.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = req.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                text = req.moduleType,
                                textColor = InfoCyan,
                                containerColor = InfoCyanBg
                            )
                        }
                    }
                }
            }
        }

        // Latest Executive Daily Report Card
        item {
            val latestReport = snapshot.reports.firstOrNull()
            ObsidianCard(
                elevated = true,
                accentBorder = AmethystOutline
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(language, "दैनिक CEO रिपोर्ट", "Daily Executive Report"),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Button(
                        onClick = onGenerateDailyReport,
                        enabled = !reportGenerating,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalViolet,
                            contentColor = TextPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("dashboard_generate_report_button")
                    ) {
                        Text(
                            text = if (reportGenerating) {
                                tr(language, "तैयार हो रही...", "Generating...")
                            } else {
                                tr(language, "AI रिपोर्ट बनाएँ", "Generate AI Report")
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (latestReport == null) {
                    Text(
                        text = tr(
                            language,
                            "अभी तक कोई दैनिक रिपोर्ट नहीं बनी है। अपने असली वेरिफाइड आंकड़ों से लाइव Gemini ब्रीफिंग बनाने के लिए ऊपर टैप करें।",
                            "No daily report saved yet. Tap above to synthesize a live Gemini briefing strictly from your verified real data."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    Text(
                        text = "${latestReport.reportDate} • ${latestReport.headline}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = LuminousLavender
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = latestReport.executiveSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${tr(language, "रिपोर्टेड रियल रेवेन्यू", "Verified Revenue")}: ${formatInr(latestReport.realRevenueInr)} • ${latestReport.realOrdersCount} ${tr(language, "ऑर्डर", "Orders")}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = VerifiedEmerald
                    )
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun ModuleCommandTile(
    tile: ModuleTileSpec,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(AmethystCardElevated.copy(alpha = 0.72f))
            .border(1.dp, tile.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("module_tile_${tile.target.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tile.accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = tile.titleEn,
                    tint = tile.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = tile.badge,
                style = MaterialTheme.typography.labelSmall,
                color = tile.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = if (language == AppLanguage.HINDI) tile.titleHi else tile.titleEn,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
