package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.SettingsRepository
import com.example.data.remote.FirestoreRepository
import com.example.domain.AppLanguage
import com.example.domain.AppSession
import com.example.domain.RolePermissions
import com.example.ui.AuthUiState
import com.example.ui.AuthViewModel
import com.example.ui.MainViewModel
import com.example.ui.components.AlRifLogoMark
import com.example.ui.components.AuthGateScreen
import com.example.ui.components.CrashRecoveryScreen
import com.example.ui.components.ExitConfirmationDialog
import com.example.ui.components.PinLockOverlayScreen
import com.example.ui.components.SplashOverlayScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GisMapScreen
import com.example.ui.screens.GuestShell
import com.example.ui.screens.LabAndCompactionScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.RoadsAndStationsScreen
import com.example.ui.screens.WirWorkflowScreen
import com.example.ui.theme.AlRifAlMasryTheme
import kotlinx.coroutines.launch

sealed class AppDestination(
    val route: String,
    val arTitle: String,
    val enTitle: String,
    val icon: ImageVector,
) {
    data object Home : AppDestination("home", "الرئيسية", "Home", Icons.Filled.Dashboard)
    data object Map : AppDestination("map", "الخريطة", "Map", Icons.Filled.Map)
    data object Roads : AppDestination("roads", "المحاور", "Roads", Icons.Filled.Route)
    data object Wir : AppDestination("wir", "الفحوصات", "WIR", Icons.Filled.AddTask)
    data object Lab : AppDestination("lab", "الاختبارات", "Lab", Icons.Filled.Science)
    data object More : AppDestination("more", "المزيد", "More", Icons.Filled.Menu)

    companion object {
        val all = listOf(Home, Map, Roads, Wir, Lab, More)
    }
}

class MainActivity : ComponentActivity() {

    private var pendingSharedText by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        CrashGuard.install(applicationContext)
        extractSharedText(intent)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val settingsRepo = remember { SettingsRepository(context.applicationContext) }
            val firestoreRepo = remember { FirestoreRepository(context.applicationContext) }
            val authViewModel: AuthViewModel = viewModel(
                factory = viewModelFactory { initializer { AuthViewModel(settingsRepo) } },
            )
            val prefs by settingsRepo.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())
            val authState by authViewModel.uiState.collectAsStateWithLifecycle()

            var pendingCrash by remember { mutableStateOf(CrashGuard.readPendingCrash(context)) }
            var splashDismissed by rememberSaveable { mutableStateOf(false) }
            var pinUnlocked by rememberSaveable { mutableStateOf(false) }
            var showExitDialog by remember { mutableStateOf(false) }

            LaunchedEffect(pendingCrash) {
                if (pendingCrash == null) {
                    authViewModel.restoreSavedSession()
                }
            }

            AlRifAlMasryTheme(
                themeMode = prefs.themeMode,
                language = prefs.language,
                reduceMotion = prefs.reduceMotion,
                fontScale = prefs.fontScale,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        pendingCrash != null -> {
                            CrashRecoveryScreen(
                                report = pendingCrash!!,
                                language = prefs.language,
                                onRetry = {
                                    CrashGuard.clearCrashState(context)
                                    pendingCrash = null
                                    authViewModel.restoreSavedSession()
                                },
                                onEnterGuestMode = {
                                    CrashGuard.clearCrashState(context)
                                    pendingCrash = null
                                    authViewModel.enterGuestMode()
                                },
                            )
                        }
                        authState is AuthUiState.Guest -> {
                            BackHandler { showExitDialog = true }
                            GuestShell(
                                preferences = prefs,
                                onRequestSignIn = { authViewModel.exitGuestToLogin() },
                                onSetTheme = { m -> scope.launch { settingsRepo.setThemeMode(m) } },
                                onSetLanguage = { l -> scope.launch { settingsRepo.setLanguage(l) } },
                                onSetReduceMotion = { r -> scope.launch { settingsRepo.setReduceMotion(r) } },
                                onSetFontScale = { f -> scope.launch { settingsRepo.setFontScale(f) } },
                            )
                        }
                        authState is AuthUiState.SignedIn -> {
                            val signedInSession = (authState as AuthUiState.SignedIn).session
                            if (prefs.isPinLockEnabled && !pinUnlocked) {
                                PinLockOverlayScreen(
                                    expectedHash = prefs.pinLockHash,
                                    salt = prefs.pinLockSalt,
                                    language = prefs.language,
                                    onUnlocked = { pinUnlocked = true },
                                    onFallbackReauthenticate = {
                                        pinUnlocked = false
                                        authViewModel.signOut()
                                    },
                                )
                            } else {
                                key(signedInSession.uid) {
                                    AuthenticatedShell(
                                        session = signedInSession,
                                        firestoreRepo = firestoreRepo,
                                        settingsRepo = settingsRepo,
                                        pendingSharedText = pendingSharedText,
                                        onConsumeSharedText = { pendingSharedText = null },
                                        onRequestExitConfirmation = { showExitDialog = true },
                                        onSwitchAccessCode = { newCode -> authViewModel.signInWithAccessCode(newCode) },
                                        onSignOut = {
                                            pinUnlocked = false
                                            authViewModel.signOut()
                                        },
                                    )
                                }
                            }
                        }
                        else -> {
                            BackHandler { showExitDialog = true }
                            AuthGateScreen(
                                authState = authState,
                                language = prefs.language,
                                themeMode = prefs.themeMode,
                                appTitleOverride = prefs.appTitleOverride,
                                customLogoUri = prefs.customLogoUri,
                                onSignInWithCode = { code, name ->
                                    authViewModel.signInWithAccessCode(code, name)
                                },
                                onGuestEntryClick = { authViewModel.enterGuestMode() },
                                onToggleLanguage = { l -> scope.launch { settingsRepo.setLanguage(l) } },
                                onCycleTheme = { t -> scope.launch { settingsRepo.setThemeMode(t) } },
                            )
                        }
                    }

                    if (prefs.splashEnabled && !splashDismissed && pendingCrash == null) {
                        SplashOverlayScreen(
                            durationSec = prefs.splashDurationSec,
                            language = prefs.language,
                            customLogoUri = prefs.customLogoUri,
                            appTitleOverride = prefs.appTitleOverride,
                            onFinished = { splashDismissed = true },
                        )
                    }

                    if (showExitDialog) {
                        ExitConfirmationDialog(
                            language = prefs.language,
                            onConfirmExit = {
                                showExitDialog = false
                                finishAffinity()
                            },
                            onDismiss = { showExitDialog = false },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedText(intent)
    }

    private fun extractSharedText(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.let {
                pendingSharedText = it
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    session: AppSession,
    firestoreRepo: FirestoreRepository,
    settingsRepo: SettingsRepository,
    pendingSharedText: String?,
    onConsumeSharedText: () -> Unit,
    onRequestExitConfirmation: () -> Unit,
    onSwitchAccessCode: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val application = LocalContext.current.applicationContext as android.app.Application
    val vm: MainViewModel = viewModel(
        key = session.uid,
        factory = viewModelFactory {
            initializer { MainViewModel(application, session, firestoreRepo, settingsRepo) }
        },
    )

    val preferences by vm.preferences.collectAsStateWithLifecycle()
    val groundTruth by vm.groundTruth.collectAsStateWithLifecycle()
    val allRoads by vm.allRoads.collectAsStateWithLifecycle()
    val progressMap by vm.roadProgressMap.collectAsStateWithLifecycle()
    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val userRole by vm.userRole.collectAsStateWithLifecycle()
    val isPendingActivation by vm.isPendingActivation.collectAsStateWithLifecycle()
    val accessCodes by vm.accessCodes.collectAsStateWithLifecycle()
    val wirs by vm.roleFilteredWirs.collectAsStateWithLifecycle()
    val soilTests by vm.roleFilteredSoilTests.collectAsStateWithLifecycle()
    val labTests by vm.labTests.collectAsStateWithLifecycle()
    val deliverySections by vm.deliverySections.collectAsStateWithLifecycle()
    val stationRows by vm.stationRows.collectAsStateWithLifecycle()
    val calibrations by vm.calibrations.collectAsStateWithLifecycle()
    val outbox by vm.outboxItems.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val proposals by vm.proposals.collectAsStateWithLifecycle()
    val teamMessages by vm.teamMessages.collectAsStateWithLifecycle()
    val checklist by vm.completenessChecklist.collectAsStateWithLifecycle()
    val selectedRoadCode by vm.selectedRoadCode.collectAsStateWithLifecycle()
    val gpsSnap by vm.gpsSnap.collectAsStateWithLifecycle()
    val sharedInboxText by vm.sharedInboxText.collectAsStateWithLifecycle()
    val parsedBatch by vm.parsedBatch.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
    val aiAnswer by vm.aiAnswer.collectAsStateWithLifecycle()
    val aiLoading by vm.aiLoading.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: AppDestination.Home.route

    var prefillRoad by remember { mutableStateOf<String?>(null) }
    var prefillFrom by remember { mutableStateOf<Double?>(null) }
    var prefillTo by remember { mutableStateOf<Double?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(pendingSharedText) {
        if (!pendingSharedText.isNullOrBlank()) {
            vm.onIncomingSharedText(pendingSharedText)
            onConsumeSharedText()
            navController.navigate(AppDestination.More.route) { launchSingleTop = true }
        }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isAr = preferences.language == AppLanguage.AR
    val headerTitle = preferences.appTitleOverride.ifBlank {
        if (isAr) "الريف المصرى — مكتب د/ حسن مهدي" else "Al-Rif Al-Masry QC"
    }
    val hiddenTabs = preferences.hiddenTabsSet
    val visibleDestinations = remember(hiddenTabs) {
        AppDestination.all.filter { dest ->
            dest == AppDestination.Home || dest == AppDestination.More || !hiddenTabs.contains(dest.route)
        }
    }

    LaunchedEffect(visibleDestinations, currentRoute) {
        if (visibleDestinations.none { it.route == currentRoute }) {
            navigateTab(AppDestination.Home.route)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AlRifLogoMark(customLogoUri = preferences.customLogoUri, size = 34.dp)
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        visibleDestinations.forEach { dest ->
                            NavigationBarItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateTab(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = dest.arTitle) },
                                label = { Text(if (isAr) dest.arTitle else dest.enTitle) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        visibleDestinations.forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateTab(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = dest.arTitle) },
                                label = { Text(if (isAr) dest.arTitle else dest.enTitle) },
                                modifier = Modifier.testTag("rail_${dest.route}"),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppDestination.Home.route,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                ) {
                    composable(AppDestination.Home.route) {
                        BackHandler { onRequestExitConfirmation() }
                        DashboardScreen(
                            groundTruth = groundTruth,
                            userProfile = userProfile,
                            userRole = userRole,
                            isPendingActivation = isPendingActivation,
                            preferences = preferences,
                            roads = allRoads,
                            deliverySections = deliverySections,
                            wirs = wirs,
                            outbox = outbox,
                            checklistItems = checklist,
                            onSelectProject = vm::setActiveProject,
                            onQuickAction = { actionRoute -> navigateTab(actionRoute) },
                            onFlushOutbox = vm::flushOutbox,
                            onCompleteOnboarding = { vm.setOnboardingCompleted(true) },
                        )
                    }
                    composable(AppDestination.Map.route) {
                        BackHandler { navigateTab(AppDestination.Home.route) }
                        GisMapScreen(
                            roads = allRoads,
                            progressMap = progressMap,
                            selectedRoadCode = selectedRoadCode,
                            gpsSnap = gpsSnap,
                            language = preferences.language,
                            canCreateWir = RolePermissions.canCreateOrSubmitWir(userRole),
                            canImportGis = RolePermissions.canImportDeliveriesOrGis(userRole),
                            onSelectRoad = vm::selectRoad,
                            onGpsFix = vm::snapGpsCoordinate,
                            onImportKmlOrKmz = vm::importKmlOrKmzBytes,
                            onImportDxf = vm::importDxfText,
                            onUpsertRoad = vm::upsertCustomRoad,
                            onOpenCreateWirForRoad = { code, fromM, toM ->
                                prefillRoad = code
                                prefillFrom = fromM
                                prefillTo = toM
                                navigateTab(AppDestination.Wir.route)
                            },
                        )
                    }
                    composable(AppDestination.Roads.route) {
                        BackHandler { navigateTab(AppDestination.Home.route) }
                        RoadsAndStationsScreen(
                            roads = allRoads,
                            progressMap = progressMap,
                            stationRows = stationRows,
                            language = preferences.language,
                            canEditCad = RolePermissions.canImportDeliveriesOrGis(userRole),
                            onCreateWirOnInterval = { code, fromM, toM ->
                                prefillRoad = code
                                prefillFrom = fromM
                                prefillTo = toM
                                navigateTab(AppDestination.Wir.route)
                            },
                            onImportStationSheetCsv = vm::importStationSheetCsv,
                            onUpsertRoad = vm::upsertCustomRoad,
                        )
                    }
                    composable(AppDestination.Wir.route) {
                        BackHandler { navigateTab(AppDestination.Home.route) }
                        WirWorkflowScreen(
                            roads = allRoads,
                            wirs = wirs,
                            soilTests = soilTests,
                            prefillRoadCode = prefillRoad,
                            prefillFromM = prefillFrom,
                            prefillToM = prefillTo,
                            language = preferences.language,
                            canCreate = RolePermissions.canCreateOrSubmitWir(userRole),
                            canDecide = RolePermissions.canDecideWir(userRole),
                            onValidateDraft = vm::validateWirDraft,
                            onCreateWir = { r, c, l, s, fm, tm, dm, wm, desc, sub, supId, att, bypass, photos ->
                                prefillRoad = null
                                vm.createAndSubmitWir(r, c, l, s, fm, tm, dm, wm, desc, sub, supId, att, bypass, photos)
                            },
                            onDecideWir = vm::decideWirWithSegments,
                            onWithdrawWir = vm::withdrawWir,
                        )
                    }
                    composable(AppDestination.Lab.route) {
                        BackHandler { navigateTab(AppDestination.Home.route) }
                        LabAndCompactionScreen(
                            roads = allRoads,
                            wirs = wirs,
                            soilTests = soilTests,
                            labTests = labTests,
                            calibrations = calibrations,
                            requiredCompactionDefault = preferences.constants.requiredCompactionSubgradePct,
                            language = preferences.language,
                            onSaveSoilTest = vm::saveSandConeTest,
                            onSaveLabProctor = vm::saveLabProctorTest,
                            onSaveCalibration = vm::saveCalibration,
                        )
                    }
                    composable(AppDestination.More.route) {
                        BackHandler { navigateTab(AppDestination.Home.route) }
                        MoreHubScreen(
                            groundTruth = groundTruth,
                            roads = allRoads,
                            progressMap = progressMap,
                            deliverySections = deliverySections,
                            proposals = proposals,
                            teamMessages = teamMessages,
                            preferences = preferences,
                            userProfile = userProfile,
                            userRole = userRole,
                            accessCodes = accessCodes,
                            outbox = outbox,
                            auditLogs = auditLogs,
                            sharedInboxText = sharedInboxText,
                            parsedBatch = parsedBatch,
                            aiAnswer = aiAnswer,
                            aiLoading = aiLoading,
                            onUpdateInboxText = vm::updateSharedInboxText,
                            onParseWhatsApp = vm::parseWhatsAppInput,
                            onCommitParsed = vm::commitParsedDeliveries,
                            onImportCsvDeliveries = vm::importCsvDeliveries,
                            onImportDxf = vm::importDxfText,
                            onImportKmlOrKmz = vm::importKmlOrKmzBytes,
                            onSubmitVoiceProposal = vm::submitVoiceProposal,
                            onDecideProposalAdmin = vm::decideProposalAdmin,
                            onSendTeamMessage = vm::sendTeamMessage,
                            onFlushOutbox = vm::flushOutbox,
                            onAskAi = vm::askAiCopilot,
                            onSetTheme = vm::setThemeMode,
                            onSetUxMode = vm::setUxMode,
                            onSetLanguage = vm::setLanguage,
                            onSetDigits = vm::setDigitMode,
                            onSetSplash = vm::setSplashConfig,
                            onSetReduceMotion = vm::setReduceMotion,
                            onSetFontScale = vm::setFontScale,
                            onSetUserPin = vm::setUserPin,
                            onClearUserPin = vm::clearUserPin,
                            onReplayOnboarding = {
                                vm.setOnboardingCompleted(false)
                                navigateTab(AppDestination.Home.route)
                            },
                            onSetAppTitleOverride = vm::setAppTitleOverride,
                            onSetCustomLogoUri = vm::setCustomLogoUri,
                            onSetTelegramGroupUrl = vm::setTelegramGroupUrl,
                            onSetHiddenTabsCsv = vm::setHiddenTabsCsv,
                            onSetAiEnabled = vm::setAiCopilotEnabled,
                            onSwitchAccessCode = onSwitchAccessCode,
                            onAddOrUpdateAccessCode = vm::addOrUpdateAccessCode,
                            onToggleAccessCodeActive = vm::toggleAccessCodeActive,
                            onDeleteAccessCode = vm::deleteAccessCode,
                            onSignOut = onSignOut,
                        )
                    }
                }
            }
        }
    }
}
