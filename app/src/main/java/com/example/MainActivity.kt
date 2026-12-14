package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.CeoAiService
import com.example.auth.authStateFlow
import com.example.auth.configureAppCheck
import com.example.auth.signOutFromApp
import com.example.data.CeoRepository
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.tr
import com.example.ui.components.CeoBrandEmblem
import com.example.ui.components.LanguageToggleChip
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AiStudioSection
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AutomationScreen
import com.example.ui.screens.CommerceTab
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.IntegrationsScreen
import com.example.ui.screens.ModuleTarget
import com.example.ui.screens.StoreAndSalesScreen
import com.example.ui.theme.AiDigitalCeoTheme
import com.example.ui.theme.AmethystCardElevated
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.DeepVelvetSurface
import com.example.ui.theme.ElectricOrchid
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.CeoViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val languagePrefs = remember(context) { LanguagePreferences(context.applicationContext) }
            val language by languagePrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.HINDI)

            AiDigitalCeoTheme(isHindi = language == AppLanguage.HINDI) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CeoAppRoot(
                        language = language,
                        onSelectLanguage = { next ->
                            scope.launch { languagePrefs.setLanguage(next) }
                        }
                    )
                }
            }
        }
    }
}

private enum class MainDestination(
    val hiLabel: String,
    val enLabel: String,
    val icon: ImageVector
) {
    DASHBOARD("डैशबोर्ड", "Dashboard", Icons.Rounded.Dashboard),
    AI_STUDIO("AI स्टूडियो", "AI Studio", Icons.Rounded.AutoAwesome),
    COMMERCE("स्टोर व सेल्स", "Commerce", Icons.Rounded.Storefront),
    AUTOMATION("ऑटोमेशन", "Automation", Icons.Rounded.Schedule),
    SETTINGS("सेटिंग्स", "Settings", Icons.Rounded.Settings)
}

@Composable
private fun CeoAppRoot(
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(
            language = language,
            onToggleLanguage = {
                onSelectLanguage(if (language == AppLanguage.HINDI) AppLanguage.ENGLISH else AppLanguage.HINDI)
            },
            onAuthSuccess = {}
        )
    } else {
        key(user.uid) {
            CeoWorkspaceScaffold(
                currentUserId = user.uid,
                userEmail = user.email,
                language = language,
                onSelectLanguage = onSelectLanguage
            )
        }
    }
}

@Composable
private fun CeoWorkspaceScaffold(
    currentUserId: String,
    userEmail: String?,
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CeoViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CeoViewModel(
                    repository = CeoRepository(db),
                    aiService = CeoAiService(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val snapshot by viewModel.dashboardState.collectAsStateWithLifecycle()
    val researchState by viewModel.researchState.collectAsStateWithLifecycle()
    val creatorState by viewModel.creatorState.collectAsStateWithLifecycle()
    val optimizerState by viewModel.optimizerState.collectAsStateWithLifecycle()
    val qaAuditState by viewModel.qaAuditState.collectAsStateWithLifecycle()
    val marketingState by viewModel.marketingState.collectAsStateWithLifecycle()
    val supportState by viewModel.supportState.collectAsStateWithLifecycle()
    val reportGenerating by viewModel.reportGenerating.collectAsStateWithLifecycle()
    val testingConnections by viewModel.testingConnections.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var currentDest by rememberSaveable { mutableStateOf(MainDestination.DASHBOARD) }
    var aiSection by rememberSaveable { mutableStateOf(AiStudioSection.RESEARCH) }
    var commerceTab by rememberSaveable { mutableStateOf(CommerceTab.STORE) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    // System back button returns to Dashboard from any secondary tab
    BackHandler(enabled = currentDest != MainDestination.DASHBOARD) {
        currentDest = MainDestination.DASHBOARD
    }

    val navigateToModule: (ModuleTarget) -> Unit = { target ->
        when (target) {
            ModuleTarget.RESEARCH -> {
                aiSection = AiStudioSection.RESEARCH
                currentDest = MainDestination.AI_STUDIO
            }
            ModuleTarget.CREATOR -> {
                aiSection = AiStudioSection.CREATOR
                currentDest = MainDestination.AI_STUDIO
            }
            ModuleTarget.MARKETING -> {
                aiSection = AiStudioSection.MARKETING
                currentDest = MainDestination.AI_STUDIO
            }
            ModuleTarget.SUPPORT -> {
                aiSection = AiStudioSection.SUPPORT
                currentDest = MainDestination.AI_STUDIO
            }
            ModuleTarget.STORE -> {
                commerceTab = CommerceTab.STORE
                currentDest = MainDestination.COMMERCE
            }
            ModuleTarget.SALES -> {
                commerceTab = CommerceTab.SALES
                currentDest = MainDestination.COMMERCE
            }
            ModuleTarget.PROFIT -> {
                commerceTab = CommerceTab.PROFIT
                currentDest = MainDestination.COMMERCE
            }
            ModuleTarget.AUTOMATION -> {
                currentDest = MainDestination.AUTOMATION
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DeepRoyalViolet.copy(alpha = 0.25f),
                        ObsidianVoid,
                        ObsidianVoid
                    )
                )
            )
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CeoTopHeader(
                    language = language,
                    onToggleLanguage = {
                        onSelectLanguage(if (language == AppLanguage.HINDI) AppLanguage.ENGLISH else AppLanguage.HINDI)
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = DeepVelvetSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        MainDestination.entries.forEach { dest ->
                            NavigationBarItem(
                                selected = currentDest == dest,
                                onClick = { currentDest = dest },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.enLabel
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (language == AppLanguage.HINDI) dest.hiLabel else dest.enLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianVoid,
                                    selectedTextColor = ElectricOrchid,
                                    indicatorColor = ElectricOrchid,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = DeepVelvetSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        MainDestination.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = currentDest == dest,
                                onClick = { currentDest = dest },
                                icon = { Icon(dest.icon, contentDescription = dest.enLabel) },
                                label = {
                                    Text(
                                        text = if (language == AppLanguage.HINDI) dest.hiLabel else dest.enLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianVoid,
                                    selectedTextColor = ElectricOrchid,
                                    indicatorColor = ElectricOrchid,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxSize()
                    ) {
                        when (currentDest) {
                            MainDestination.DASHBOARD -> DashboardScreen(
                                snapshot = snapshot,
                                language = language,
                                onNavigateToModule = navigateToModule,
                                onOpenSettings = { currentDest = MainDestination.SETTINGS },
                                onToggleDemoMode = { viewModel.toggleDemoMode(it) },
                                onGenerateDailyReport = { viewModel.generateDailyReport(language) },
                                reportGenerating = reportGenerating
                            )
                            MainDestination.AI_STUDIO -> AiStudioScreen(
                                selectedSection = aiSection,
                                onSelectSection = { aiSection = it },
                                language = language,
                                catalogProducts = snapshot.products,
                                researchState = researchState,
                                creatorState = creatorState,
                                marketingState = marketingState,
                                supportState = supportState,
                                onRunResearch = { prompt, cat -> viewModel.runProductResearch(prompt, cat, language) },
                                onSaveIdeaAsDraft = { viewModel.saveResearchIdeaAsDraft(it) },
                                onRunCreator = { concept, cat -> viewModel.runProductCreator(concept, cat, language) },
                                onSaveBlueprint = { viewModel.saveBlueprintWithApproval(it) },
                                onRunMarketing = { title, cat, offer -> viewModel.runMarketingAi(title, cat, offer, language) },
                                onQueueCampaignApproval = { viewModel.queueCampaignForApproval(it) },
                                onRunSupport = { msg, ctx -> viewModel.runCustomerSupportAi(msg, ctx, language) },
                                onQueueSupportApproval = { viewModel.queueSupportReplyForApproval(it) }
                            )
                            MainDestination.COMMERCE -> StoreAndSalesScreen(
                                selectedTab = commerceTab,
                                onSelectTab = { commerceTab = it },
                                snapshot = snapshot,
                                language = language,
                                optimizerState = optimizerState,
                                qaAuditState = qaAuditState,
                                onOptimizeProduct = { viewModel.optimizeProductListing(it, language) },
                                onApplyOptimization = { prod, opt -> viewModel.applyStoreOptimization(prod, opt) },
                                onUpdateProductStatus = { prod, st -> viewModel.updateProductStatus(prod, st) },
                                onDeleteProduct = { viewModel.deleteProduct(it) },
                                onRunAiQualityAudit = { viewModel.runAiQualityAudit(it, language) },
                                onSubmitQualityReview = { prod, orig, files, price, lic, score, notes ->
                                    viewModel.submitQualityReview(prod, orig, files, price, lic, score, notes)
                                },
                                onRegisterFileAsset = { pid, ptitle, fname, mime, sizeKb, chk ->
                                    viewModel.registerFileAsset(pid, ptitle, fname, mime, sizeKb, chk)
                                },
                                onDeleteFileAsset = { viewModel.deleteFileAsset(it) },
                                onRecordRealOrder = { orderNo, title, cat, buyer, gross, fee, st, ch ->
                                    viewModel.recordVerifiedRealOrder(orderNo, title, cat, buyer, gross, fee, st, ch)
                                },
                                onUpdateOrderStatus = { ord, st -> viewModel.updateOrderStatus(ord, st) },
                                onTriggerDigitalDelivery = { viewModel.triggerDigitalDelivery(it) },
                                onLoadDemoSandbox = { viewModel.loadDemoSandbox() },
                                onClearDemoSandbox = { viewModel.clearDemoSandbox() }
                            )
                            MainDestination.AUTOMATION -> AutomationScreen(
                                snapshot = snapshot,
                                language = language,
                                reportGenerating = reportGenerating,
                                onCreateTask = { title, mod, cad, time, reqApp ->
                                    viewModel.createScheduledTask(title, mod, cad, time, reqApp)
                                },
                                onToggleTask = { viewModel.toggleScheduledTask(it) },
                                onDeleteTask = { viewModel.deleteScheduledTask(it) },
                                onCheckJobRun = { viewModel.checkAndRecordJobRun(it) },
                                onResolveApproval = { req, ok, note -> viewModel.resolveApproval(req, ok, note) },
                                onGenerateDailyReport = { viewModel.generateDailyReport(language) }
                            )
                            MainDestination.SETTINGS -> IntegrationsScreen(
                                settings = snapshot.settings,
                                userEmail = userEmail,
                                language = language,
                                testingConnections = testingConnections,
                                onSelectLanguage = onSelectLanguage,
                                onSaveSettings = { viewModel.saveIntegrationSettings(it) },
                                onTestLiveIntegrations = { viewModel.testLiveIntegrations(it) },
                                onLoadDemoSandbox = { viewModel.loadDemoSandbox() },
                                onClearDemoSandbox = { viewModel.clearDemoSandbox() },
                                onSignOut = {
                                    signOutFromApp(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CeoTopHeader(
    language: AppLanguage,
    onToggleLanguage: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianVoid.copy(alpha = 0.92f))
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CeoBrandEmblem()
            Column {
                Text(
                    text = "AI Digital CEO",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Text(
                    text = tr(language, "स्वायत्त डिजिटल बिज़नेस मैनेजर", "Autonomous Business Command"),
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricOrchid
                )
            }
        }
        LanguageToggleChip(language = language, onToggle = onToggleLanguage)
    }
}
