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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLog
import com.example.data.ApprovalRequest
import com.example.data.ApprovalStatus
import com.example.data.DailyReport
import com.example.data.DataSourceType
import com.example.data.JobRunStatus
import com.example.data.ScheduledTask
import com.example.data.TaskCadence
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.ui.components.DataSourceBadge
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.InfoNoteBanner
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
import com.example.viewmodel.DashboardSnapshot
import java.text.SimpleDateFormat
import java.util.Locale

enum class AutomationTab(val hiLabel: String, val enLabel: String) {
    APPROVALS("मंजूरी नियंत्रण", "Approvals"),
    TASKS("टास्क शेड्यूलर", "Task Scheduler"),
    REPORTS("दैनिक रिपोर्ट", "Daily Reports"),
    LOGS("एक्टिविटी लॉग्स", "Activity Logs")
}

@Composable
fun AutomationScreen(
    snapshot: DashboardSnapshot,
    language: AppLanguage,
    reportGenerating: Boolean,
    onCreateTask: (String, String, TaskCadence, String, Boolean) -> Unit,
    onToggleTask: (ScheduledTask) -> Unit,
    onDeleteTask: (ScheduledTask) -> Unit,
    onCheckJobRun: (ScheduledTask) -> Unit,
    onResolveApproval: (ApprovalRequest, Boolean, String) -> Unit,
    onGenerateDailyReport: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(AutomationTab.APPROVALS) }
    var showAddTaskDialog by remember { mutableStateOf(false) }

    if (showAddTaskDialog) {
        AddScheduledTaskDialog(
            language = language,
            onDismiss = { showAddTaskDialog = false },
            onSubmit = { title, module, cadence, time, reqApproval ->
                onCreateTask(title, module, cadence, time, reqApproval)
                showAddTaskDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = tr(language, "डेली ऑटोमेशन और नियंत्रण", "Daily Automation & Controls"),
                subtitle = tr(
                    language,
                    "मानव मंजूरी, शेड्यूल्ड टास्क, वेरिफाइड रिपोर्ट और ऑडिट लॉग्स",
                    "Human approval controls, task scheduling, daily reports & audit logs"
                )
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AutomationTab.entries.forEach { tab ->
                    val suffix = if (tab == AutomationTab.APPROVALS && snapshot.pendingApprovalsCount > 0) {
                        " (${snapshot.pendingApprovalsCount})"
                    } else ""
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text((if (language == AppLanguage.HINDI) tab.hiLabel else tab.enLabel) + suffix) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalViolet,
                            selectedLabelColor = TextPrimary,
                            containerColor = AmethystCardElevated,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("automation_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (selectedTab) {
            AutomationTab.APPROVALS -> {
                item {
                    InfoNoteBanner(
                        text = tr(
                            language,
                            "कोई भी AI आउटपुट आपकी मंजूरी के बिना बाहरी रूप से पब्लिश या सेंड नहीं होता। स्वीकृत या अस्वीकृत निर्णय ऑडिट के लिए लॉक हो जाते हैं।",
                            "No AI draft publishes or sends externally without approval. Decisions are permanently locked in Firestore for audit safety."
                        )
                    )
                }
                if (snapshot.approvals.isEmpty()) {
                    item {
                        EmptyPlaceholderCard(
                            icon = Icons.Rounded.VerifiedUser,
                            title = tr(language, "कोई मंजूरी अनुरोध नहीं", "No Approval Requests Yet"),
                            description = tr(
                                language,
                                "AI स्टूडियो से कोई प्रोडक्ट ब्लूप्रिंट, मार्केटिंग कैंपेन या सपोर्ट उत्तर सबमिट करें।",
                                "Submit a blueprint, marketing campaign, or support reply from AI Studio to review it here."
                            )
                        )
                    }
                } else {
                    items(snapshot.approvals, key = { it.id }) { req ->
                        ApprovalCard(
                            request = req,
                            language = language,
                            onApprove = { onResolveApproval(req, true, "Approved by CEO") },
                            onReject = { onResolveApproval(req, false, "Rejected by CEO") }
                        )
                    }
                }
            }

            AutomationTab.TASKS -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(language, "शेड्यूल्ड जॉब्स (${snapshot.tasks.size})", "Scheduled Jobs (${snapshot.tasks.size})"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Button(
                            onClick = { showAddTaskDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricOrchid, contentColor = ObsidianVoid),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("add_scheduled_task_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(tr(language, "नया टास्क", "Add Task"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item {
                    val webhookConfigured = snapshot.settings.backendWebhookUrl.isNotBlank()
                    InfoNoteBanner(
                        text = if (webhookConfigured) {
                            tr(
                                language,
                                "बैकएंड क्रॉन वेबहुक सेट है: ${snapshot.settings.backendWebhookUrl}",
                                "Backend scheduler webhook configured: ${snapshot.settings.backendWebhookUrl}"
                            )
                        } else {
                            tr(
                                language,
                                "टास्क शेड्यूल Firestore में सेव होते हैं। ऑटोमैटिक बैकग्राउंड रन के लिए Settings में अपना सर्वर-साइड वेबहुक जोड़ें — ऐप फेक ऑटोमेशन रन नहीं दिखाता।",
                                "Schedules are saved in Firestore. Connect a backend cron webhook in Settings for unattended runs — executions are never faked."
                            )
                        }
                    )
                }

                if (snapshot.tasks.isEmpty()) {
                    item {
                        EmptyPlaceholderCard(
                            icon = Icons.Rounded.Schedule,
                            title = tr(language, "कोई शेड्यूल्ड टास्क नहीं", "No Scheduled Tasks"),
                            description = tr(
                                language,
                                "सुबह 9:00 बजे दैनिक रिसर्च, मार्केटिंग ड्राफ्ट या दैनिक रिपोर्ट शेड्यूल करें।",
                                "Schedule daily niche research, campaign drafting, or executive reports."
                            )
                        )
                    }
                } else {
                    items(snapshot.tasks, key = { it.id }) { task ->
                        ScheduledTaskCard(
                            task = task,
                            language = language,
                            onToggle = { onToggleTask(task) },
                            onDelete = { onDeleteTask(task) },
                            onCheckRun = { onCheckJobRun(task) }
                        )
                    }
                }

                // Honest Job Runs Audit History
                item {
                    SectionHeader(
                        title = tr(language, "जॉब रन ऑडिट इतिहास", "Job Runs Audit History"),
                        subtitle = tr(
                            language,
                            "कम्प्लीट, मंजूरी के लिए रुके या बिना बैकएंड स्किप हुए जॉब्स का असली रिकॉर्ड",
                            "Honest log of completed, authorization-paused, or skipped runs"
                        )
                    )
                }

                if (snapshot.jobRuns.isEmpty()) {
                    item {
                        InfoNoteBanner(
                            text = tr(
                                language,
                                "अभी तक कोई जॉब रन रिकॉर्ड नहीं है। किसी भी टास्क पर 'जॉब चेक करें' दबाएँ या Cloud Scheduler कनेक्ट करें।",
                                "No job runs recorded yet. Tap 'Check / Test Job' on any task or configure Cloud Scheduler."
                            )
                        )
                    }
                } else {
                    items(snapshot.jobRuns, key = { it.id }) { run ->
                        val st = JobRunStatus.safeValueOf(run.status)
                        val (c, bg) = when (st) {
                            JobRunStatus.COMPLETED -> VerifiedEmerald to VerifiedEmeraldBg
                            JobRunStatus.AWAITING_AUTHORIZATION -> InfoCyan to InfoCyanBg
                            JobRunStatus.SKIPPED_MISSING_BACKEND -> DemoAmber to DemoAmberBg
                            JobRunStatus.FAILED -> AlertRose to AlertRoseBg
                        }
                        ObsidianCard(elevated = false, accentBorder = c.copy(alpha = 0.4f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${run.moduleType} • ${run.triggerSource}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = LuminousLavender
                                )
                                StatusPill(
                                    text = if (language == AppLanguage.HINDI) st.hiLabel else st.enLabel,
                                    textColor = c,
                                    containerColor = bg
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(run.taskTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(run.resultSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }

            AutomationTab.REPORTS -> {
                item {
                    Button(
                        onClick = onGenerateDailyReport,
                        enabled = !reportGenerating,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricOrchid, contentColor = ObsidianVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("automation_generate_report_button")
                    ) {
                        Text(
                            text = if (reportGenerating) {
                                tr(language, "Gemini AI दैनिक रिपोर्ट बना रहा है...", "Gemini AI is generating your briefing...")
                            } else {
                                tr(language, "आज की वेरिफाइड दैनिक रिपोर्ट बनाएँ (AI)", "Generate Today's Verified Daily Report (AI)")
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (snapshot.reports.isEmpty()) {
                    item {
                        EmptyPlaceholderCard(
                            icon = Icons.Rounded.Description,
                            title = tr(language, "कोई दैनिक रिपोर्ट नहीं", "No Daily Reports Saved"),
                            description = tr(
                                language,
                                "ऊपर बटन दबाकर अपने असली ऑर्डर, प्रोडक्ट और मंजूरी आंकड़ों के आधार पर लाइव रिपोर्ट बनाएँ।",
                                "Tap above to generate an honest executive report based strictly on your real catalog and verified orders."
                            )
                        )
                    }
                } else {
                    items(snapshot.reports, key = { it.id }) { report ->
                        DailyReportCard(report = report, language = language)
                    }
                }
            }

            AutomationTab.LOGS -> {
                if (snapshot.logs.isEmpty()) {
                    item {
                        EmptyPlaceholderCard(
                            icon = Icons.Rounded.History,
                            title = tr(language, "एक्टिविटी लॉग खाली है", "Activity Log Is Empty"),
                            description = tr(
                                language,
                                "हर AI रिसर्च, ब्लूप्रिंट, ऑर्डर और मंजूरी निर्णय यहाँ सुरक्षित रूप से दर्ज होगा।",
                                "Every AI generation, approval decision, and order event is logged immutably here."
                            )
                        )
                    }
                } else {
                    items(snapshot.logs, key = { it.id }) { log ->
                        ActivityLogCard(log = log, language = language)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun ApprovalCard(
    request: ApprovalRequest,
    language: AppLanguage,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val status = ApprovalStatus.safeValueOf(request.status)
    val (color, bg) = when (status) {
        ApprovalStatus.PENDING -> DemoAmber to DemoAmberBg
        ApprovalStatus.APPROVED -> VerifiedEmerald to VerifiedEmeraldBg
        ApprovalStatus.REJECTED -> AlertRose to AlertRoseBg
    }

    ObsidianCard(
        elevated = status == ApprovalStatus.PENDING,
        accentBorder = color.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(text = request.moduleType, textColor = InfoCyan, containerColor = InfoCyanBg)
            StatusPill(
                text = if (language == AppLanguage.HINDI) status.hiLabel else status.enLabel,
                textColor = color,
                containerColor = bg
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(request.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(request.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        if (request.payloadPreview.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = request.payloadPreview.take(450),
                style = MaterialTheme.typography.bodySmall,
                color = LuminousLavender
            )
        }
        if (status == ApprovalStatus.PENDING) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onApprove,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald, contentColor = ObsidianVoid),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("approve_button_${request.id}")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" ${tr(language, "स्वीकृत करें", "Approve")}", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onReject,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reject_button_${request.id}")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = AlertRose, modifier = Modifier.size(16.dp))
                    Text(" ${tr(language, "अस्वीकार", "Reject")}", color = AlertRose)
                }
            }
        } else if (!request.decisionNote.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${tr(language, "निर्णय", "Decision")}: ${request.decisionNote}",
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

@Composable
private fun ScheduledTaskCard(
    task: ScheduledTask,
    language: AppLanguage,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onCheckRun: () -> Unit
) {
    val cadence = TaskCadence.safeValueOf(task.cadence)
    ObsidianCard(elevated = task.enabled) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    text = "${task.moduleType} • ${if (language == AppLanguage.HINDI) cadence.hiLabel else cadence.enLabel} • ${task.scheduledTime}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = LuminousLavender
                )
            }
            Switch(checked = task.enabled, onCheckedChange = { onToggle() })
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = TextSecondary, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill(
                text = if (task.enabled) tr(language, "सक्रिय शेड्यूल", "SCHEDULED") else tr(language, "रोका गया", "PAUSED"),
                textColor = if (task.enabled) VerifiedEmerald else TextSecondary,
                containerColor = if (task.enabled) VerifiedEmeraldBg else AmethystCardElevated
            )
            if (task.requiresApproval) {
                StatusPill(
                    text = tr(language, "मंजूरी अनिवार्य", "APPROVAL REQUIRED"),
                    textColor = DemoAmber,
                    containerColor = DemoAmberBg
                )
            }
        }
        if (task.lastRunNote.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(task.lastRunNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onCheckRun,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            modifier = Modifier.testTag("check_job_run_${task.id}")
        ) {
            Text(tr(language, "जॉब स्थिति चेक / ट्रिगर करें", "Check / Test Job Readiness"), style = MaterialTheme.typography.labelSmall, color = ElectricOrchid)
        }
    }
}

@Composable
private fun DailyReportCard(
    report: DailyReport,
    language: AppLanguage
) {
    ObsidianCard(elevated = true, accentBorder = ElectricOrchid.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = report.reportDate,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                color = ElectricOrchid
            )
            StatusPill(
                text = "${tr(language, "रियल", "REAL")}: ${formatInr(report.realRevenueInr)}",
                textColor = VerifiedEmerald,
                containerColor = VerifiedEmeraldBg
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(report.headline, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(report.executiveSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        if (report.actionItems.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = tr(language, "प्राथमिक एक्शन आइटम:", "Prioritized Action Items:"),
                style = MaterialTheme.typography.labelLarge,
                color = LuminousLavender
            )
            Spacer(Modifier.height(4.dp))
            report.actionItems.forEachIndexed { idx, item ->
                Text("${idx + 1}. $item", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            }
        }
    }
}

@Composable
private fun ActivityLogCard(
    log: ActivityLog,
    language: AppLanguage
) {
    val formatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
    val timeStr = log.createdAt?.toDate()?.let { formatter.format(it) } ?: "Just now"
    val source = DataSourceType.safeValueOf(log.dataSource)

    ObsidianCard(elevated = false) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(text = log.moduleType, textColor = LuminousLavender, containerColor = AmethystCardElevated)
                DataSourceBadge(dataSource = source, language = language)
            }
            Text(
                text = timeStr,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = TextSecondary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(log.actionTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
        if (log.detail.isNotBlank()) {
            Text(log.detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun AddScheduledTaskDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSubmit: (String, String, TaskCadence, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var moduleType by remember { mutableStateOf("RESEARCH") }
    var cadence by remember { mutableStateOf(TaskCadence.DAILY) }
    var time by remember { mutableStateOf("09:00 IST") }
    var requiresApproval by remember { mutableStateOf(true) }

    val moduleOptions = listOf("RESEARCH", "CREATOR", "STORE", "MARKETING", "SUPPORT", "REPORT")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(language, "नया ऑटोमेशन टास्क शेड्यूल करें", "Schedule Automation Task")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(tr(language, "टास्क का नाम", "Task Title")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text(tr(language, "समय (जैसे 09:00 IST)", "Time (e.g. 09:00 IST)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    moduleOptions.forEach { mod ->
                        FilterChip(
                            selected = moduleType == mod,
                            onClick = { moduleType = mod },
                            label = { Text(mod) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskCadence.entries.forEach { c ->
                        FilterChip(
                            selected = cadence == c,
                            onClick = { cadence = c },
                            label = { Text(if (language == AppLanguage.HINDI) c.hiLabel else c.enLabel) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr(language, "रन से पहले मंजूरी अनिवार्य", "Require Approval Gate"), style = MaterialTheme.typography.bodySmall)
                    Switch(checked = requiresApproval, onCheckedChange = { requiresApproval = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().length >= 2) {
                        onSubmit(title.trim(), moduleType, cadence, time.trim(), requiresApproval)
                    }
                }
            ) {
                Text(tr(language, "सेव करें", "Save Task"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr(language, "रद्द करें", "Cancel"))
            }
        }
    )
}
