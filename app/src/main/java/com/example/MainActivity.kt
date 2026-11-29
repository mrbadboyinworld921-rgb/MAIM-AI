package com.example

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.ai.MindEvolutionWorker
import com.example.ai.configureAppCheck
import com.example.accessibility.ScreenAssistHandoff
import com.example.data.cloud.MaimCloudRepository
import com.example.data.cloud.authStateFlow
import com.example.data.cloud.signOutCloudBackend
import com.example.data.local.MaimDatabase
import com.example.data.local.SecurityPreferencesRepository
import com.example.device.DeviceControlManager
import com.example.ui.components.ConfirmationHudDialog
import com.example.ui.screens.BriefingToolsScreen
import com.example.ui.screens.HudCoreScreen
import com.example.ui.screens.OwnerPhoneAuthScreen
import com.example.ui.screens.SecurityGateScreen
import com.example.ui.screens.SecuritySettingsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.HoloBlueDeep
import com.example.ui.theme.HoloSurfaceElevated
import com.example.ui.theme.MaimHudTheme
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TelemetrySurface
import com.example.viewmodel.AssistantViewModel
import com.example.viewmodel.SecurityViewModel
import com.example.voice.VoiceControllerProvider
import com.example.voice.VoiceListeningService
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.firestore.FirebaseFirestore
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.tasks.await

const val ROUTE_HUD = "hud_core"
const val ROUTE_VAULT = "local_vault"
const val ROUTE_BRIEFING = "briefing_tools"
const val ROUTE_SECURITY = "security_settings"

data class HudNavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val hudDestinations = listOf(
    HudNavDestination(
        route = ROUTE_HUD,
        labelRes = R.string.nav_hud,
        selectedIcon = Icons.Filled.GraphicEq,
        unselectedIcon = Icons.Outlined.GraphicEq,
        testTag = "nav_hud_tab"
    ),
    HudNavDestination(
        route = ROUTE_VAULT,
        labelRes = R.string.nav_vault,
        selectedIcon = Icons.Filled.FolderSpecial,
        unselectedIcon = Icons.Outlined.FolderSpecial,
        testTag = "nav_vault_tab"
    ),
    HudNavDestination(
        route = ROUTE_BRIEFING,
        labelRes = R.string.nav_tools,
        selectedIcon = Icons.Filled.Build,
        unselectedIcon = Icons.Outlined.Build,
        testTag = "nav_tools_tab"
    ),
    HudNavDestination(
        route = ROUTE_SECURITY,
        labelRes = R.string.nav_security,
        selectedIcon = Icons.Filled.Security,
        unselectedIcon = Icons.Outlined.Security,
        testTag = "nav_security_tab"
    )
)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Initialize Firebase App Check with launch intent before any Compose UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MaimHudTheme {
                MaimAppRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@Composable
fun MaimAppRoot(
    securityViewModel: SecurityViewModel = viewModel()
) {
    val securityPrefs by securityViewModel.preferences.collectAsStateWithLifecycle()
    val isUnlocked by securityViewModel.isUnlocked.collectAsStateWithLifecycle()
    val pinError by securityViewModel.pinError.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val securityPrefsRepository = remember(context) { SecurityPreferencesRepository(context) }

    if (!isUnlocked) {
        SecurityGateScreen(
            hasPinConfigured = securityPrefs.hasPinConfigured,
            biometricEnabled = securityPrefs.biometricEnabled,
            pinError = pinError,
            onCreatePin = securityViewModel::createInitialPin,
            onSubmitPin = securityViewModel::submitUnlockPin,
            onBiometricAuthenticated = securityViewModel::unlockViaBiometric,
            onClearError = securityViewModel::clearError
        )
        return
    }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    val cachedOwnerUid = securityPrefs.ownerPhoneUid

    var ownerAuthAttempt by remember { mutableStateOf(0) }
    var ownerAuthError by remember { mutableStateOf<String?>(null) }
    var ownerAccessGranted by remember(user?.uid) { mutableStateOf(false) }
    var isCheckingOwnerAccess by remember(user?.uid) { mutableStateOf(user != null) }

    LaunchedEffect(user?.uid, ownerAuthAttempt, cachedOwnerUid) {
        if (user == null) {
            ownerAccessGranted = false
            isCheckingOwnerAccess = false
        } else if (cachedOwnerUid == user.uid) {
            ownerAccessGranted = true
            isCheckingOwnerAccess = false
            ownerAuthError = null
        } else {
            isCheckingOwnerAccess = true
            ownerAuthError = null
            try {
                val response = FirebaseFunctions.getInstance("us-central1")
                    .getHttpsCallable("verifyOwnerPhone")
                    .call()
                    .await()
                ownerAccessGranted =
                    (response.data as? Map<*, *>)?.get("authorized") == true
                if (!ownerAccessGranted) {
                    ownerAuthError = "Owner authorization was not confirmed."
                    auth.signOut()
                } else {
                    securityPrefsRepository.setOwnerPhoneUid(user.uid)
                }
            } catch (e: FirebaseFunctionsException) {
                ownerAccessGranted = false
                ownerAuthError = when (e.code) {
                    FirebaseFunctionsException.Code.PERMISSION_DENIED ->
                        "This phone number is not authorized."
                    FirebaseFunctionsException.Code.UNAUTHENTICATED ->
                        "Sign in with your phone number again."
                    else ->
                        "Could not verify owner access. Check your internet connection and try again."
                }
                if (e.code == FirebaseFunctionsException.Code.PERMISSION_DENIED) {
                    auth.signOut()
                }
            } catch (_: Exception) {
                ownerAccessGranted = false
                ownerAuthError =
                    "Could not verify owner access. Check your internet connection and try again."
            } finally {
                isCheckingOwnerAccess = false
            }
        }
    }

    when {
        isCheckingOwnerAccess -> OwnerPhoneAuthScreen(
            errorMessage = null,
            verificationInProgress = true,
            onSignedIn = {}
        )
        user == null || !ownerAccessGranted -> OwnerPhoneAuthScreen(
            errorMessage = ownerAuthError,
            onSignedIn = {
                ownerAuthError = null
                ownerAuthAttempt += 1
            }
        )
        else -> key("${user.uid}:$ownerAuthAttempt") {
            MaimAuthenticatedRoot(
                currentUserId = user.uid,
                authSessionId = ownerAuthAttempt,
                userDisplayName = user.displayName,
                securityViewModel = securityViewModel
            )
        }
    }
}

@Composable
private fun MaimAuthenticatedRoot(
    currentUserId: String?,
    authSessionId: Int,
    userDisplayName: String?,
    securityViewModel: SecurityViewModel
) {
    val assistantViewModel: AssistantViewModel = viewModel(
        key = "${currentUserId ?: "standalone_local"}:$authSessionId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val optionalCloudRepo = if (currentUserId != null) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val firestore = FirebaseFirestore.getInstance(databaseId)
                    MaimCloudRepository(firestore)
                } else {
                    null
                }
                AssistantViewModel(
                    db = MaimDatabase.getInstance(app),
                    prefsRepo = SecurityPreferencesRepository(app),
                    deviceManager = DeviceControlManager(app),
                    voiceController = VoiceControllerProvider.get(app),
                    cloudRepo = optionalCloudRepo,
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    ownerPhoneVerified = true
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route ?: ROUTE_HUD
    val screenAssistSnapshot by ScreenAssistHandoff.snapshot.collectAsStateWithLifecycle()

    LaunchedEffect(screenAssistSnapshot, currentRoute) {
        if (screenAssistSnapshot != null && currentRoute != ROUTE_HUD) {
            navController.navigate(ROUTE_HUD) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(Unit) {
        val evolutionWork = PeriodicWorkRequestBuilder<MindEvolutionWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "maim_autonomous_evolution",
            ExistingPeriodicWorkPolicy.KEEP,
            evolutionWork
        )
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasRequestedBatchPermissions by remember { mutableStateOf(false) }

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val batchPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO]
            ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
        hasAudioPermission = micGranted
        assistantViewModel.onMicPermissionChanged(micGranted)
    }

    val requestAllPermissionsOnce: () -> Unit = {
        val missing = requiredPermissions.filter { perm ->
            ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            batchPermissionLauncher.launch(missing.toTypedArray())
        }
    }

    LaunchedEffect(hasAudioPermission) {
        if (!hasRequestedBatchPermissions) {
            hasRequestedBatchPermissions = true
            val missing = requiredPermissions.filter { perm ->
                ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
            }
            if (missing.isNotEmpty()) {
                batchPermissionLauncher.launch(missing.toTypedArray())
            } else {
                assistantViewModel.onMicPermissionChanged(true)
            }
        } else if (hasAudioPermission) {
            assistantViewModel.onMicPermissionChanged(true)
        }
    }

    val liveVoiceMode by assistantViewModel.liveVoiceMode.collectAsStateWithLifecycle()
    val activeSkill by assistantViewModel.activeSkill.collectAsStateWithLifecycle()
    val missingVoiceData by assistantViewModel.voiceController.missingVoiceData.collectAsStateWithLifecycle()
    val missingSpeechService by assistantViewModel.voiceController.missingSpeechService.collectAsStateWithLifecycle()
    val activeVoiceProfile by assistantViewModel.voiceController.activeVoiceProfile.collectAsStateWithLifecycle()

    LaunchedEffect(missingVoiceData) {
        if (missingVoiceData) {
            assistantViewModel.voiceController.autoInstallMissingComponentsIfNeeded(context)
        }
    }

    val mindStats by assistantViewModel.mindStats.collectAsStateWithLifecycle()
    val cloudBackendState by assistantViewModel.cloudBackendState.collectAsStateWithLifecycle()
    val mindConcepts by assistantViewModel.mindConcepts.collectAsStateWithLifecycle()
    val evolutionLogs by assistantViewModel.evolutionLogs.collectAsStateWithLifecycle()
    val installedPhoneApps by assistantViewModel.installedPhoneApps.collectAsStateWithLifecycle()
    val connectedApps by assistantViewModel.connectedApps.collectAsStateWithLifecycle()
    val connectedWebs by assistantViewModel.connectedWebs.collectAsStateWithLifecycle()
    val securityEvents by assistantViewModel.securityEvents.collectAsStateWithLifecycle()
    val selfHealLogs by assistantViewModel.selfHealLogs.collectAsStateWithLifecycle()

    val clockText by assistantViewModel.clockText.collectAsStateWithLifecycle()
    val dateText by assistantViewModel.dateText.collectAsStateWithLifecycle()
    val telemetry by assistantViewModel.telemetry.collectAsStateWithLifecycle()
    val coreState by assistantViewModel.coreState.collectAsStateWithLifecycle()
    val streamingReply by assistantViewModel.streamingText.collectAsStateWithLifecycle()
    val messages by assistantViewModel.messages.collectAsStateWithLifecycle()
    val tasks by assistantViewModel.tasks.collectAsStateWithLifecycle()
    val notes by assistantViewModel.notes.collectAsStateWithLifecycle()
    val memories by assistantViewModel.memories.collectAsStateWithLifecycle()
    val prefs by assistantViewModel.preferences.collectAsStateWithLifecycle()
    val pendingAction by assistantViewModel.pendingAction.collectAsStateWithLifecycle()
    val errorBanner by assistantViewModel.errorBanner.collectAsStateWithLifecycle()
    val statusBanner by assistantViewModel.statusBanner.collectAsStateWithLifecycle()
    val lastPickedDoc by assistantViewModel.lastPickedDoc.collectAsStateWithLifecycle()

    val rmsLevel by assistantViewModel.voiceController.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by assistantViewModel.voiceController.partialText.collectAsStateWithLifecycle()
    val isListening by assistantViewModel.voiceController.isListening.collectAsStateWithLifecycle()
    val isWakeArmed by assistantViewModel.voiceController.isWakeMode.collectAsStateWithLifecycle()
    val voiceError by assistantViewModel.voiceController.voiceStatusError.collectAsStateWithLifecycle()

    LaunchedEffect(hasAudioPermission, prefs.continuousConversation, prefs.wakeWordEnabled) {
        if (hasAudioPermission && (prefs.continuousConversation || prefs.wakeWordEnabled)) {
            VoiceListeningService.start(context)
        } else {
            VoiceListeningService.stop(context)
        }
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(ROUTE_HUD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (currentRoute != ROUTE_HUD) {
        BackHandler { navigateTab(ROUTE_HUD) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianVoid, TelemetrySurface, ObsidianVoid)
                )
            )
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = TelemetrySurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        hudDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ArcCyan,
                                    selectedTextColor = ArcCyan,
                                    indicatorColor = HoloBlueDeep,
                                    unselectedIconColor = SoftIce,
                                    unselectedTextColor = SoftIce
                                ),
                                modifier = Modifier.testTag(dest.testTag)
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = TelemetrySurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        hudDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ArcCyan,
                                    selectedTextColor = ArcCyan,
                                    indicatorColor = HoloSurfaceElevated,
                                    unselectedIconColor = SoftIce,
                                    unselectedTextColor = SoftIce
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HUD
                    ) {
                        composable(ROUTE_HUD) {
                            val activity = context as? FragmentActivity
                            HudCoreScreen(
                                clockText = clockText,
                                dateText = dateText,
                                telemetry = telemetry,
                                mindStats = mindStats,
                                mindMode = prefs.mindMode,
                                coreState = coreState,
                                rmsLevel = rmsLevel,
                                partialTranscript = partialTranscript,
                                streamingReply = streamingReply,
                                messages = messages,
                                isListening = isListening,
                                isWakeArmed = isWakeArmed,
                                wakeWordEnabled = prefs.wakeWordEnabled,
                                liveVoiceMode = liveVoiceMode,
                                activeSkill = activeSkill,
                                errorBanner = errorBanner ?: voiceError,
                                statusBanner = statusBanner,
                                hasAudioPermission = hasAudioPermission,
                                activeVoiceProfile = activeVoiceProfile,
                                screenAssistSnapshot = screenAssistSnapshot,
                                onExplainVisibleScreen = { snapshot ->
                                    assistantViewModel.explainVisibleScreen(snapshot)
                                    ScreenAssistHandoff.clear()
                                },
                                onLearnVisiblePage = { snapshot ->
                                    assistantViewModel.learnVisiblePage(snapshot)
                                    ScreenAssistHandoff.clear()
                                },
                                onDismissScreenAssist = ScreenAssistHandoff::clear,
                                needsVoiceInstaller = missingVoiceData || missingSpeechService,
                                onInstallMissingVoice = {
                                    if (missingVoiceData) {
                                        assistantViewModel.voiceController.launchTtsVoiceInstaller(context)
                                    } else {
                                        assistantViewModel.voiceController.launchSpeechServiceInstaller(context)
                                    }
                                },
                                onRequestAudioPermission = requestAllPermissionsOnce,
                                onCoreTap = {
                                    assistantViewModel.onCoreTapped(hasAudioPermission) {
                                        requestAllPermissionsOnce()
                                    }
                                },
                                onToggleLiveVoiceMode = {
                                    assistantViewModel.toggleLiveVoiceMode(hasAudioPermission) {
                                        requestAllPermissionsOnce()
                                    }
                                },
                                onInterruptAndListen = {
                                    assistantViewModel.interruptSpeechAndListen(hasAudioPermission) {
                                        requestAllPermissionsOnce()
                                    }
                                },
                                onSendCommand = { cmd ->
                                    assistantViewModel.sendCommand(cmd, activity)
                                },
                                onActivateSkill = { skill ->
                                    assistantViewModel.activateSkill(skill, activity)
                                },
                                onClearSkill = assistantViewModel::clearActiveSkill,
                                onRetryLast = {
                                    assistantViewModel.retryLastCommand(activity)
                                },
                                onShareText = assistantViewModel::shareReplyText,
                                onAnalyzeImage = assistantViewModel::analyzeImage,
                                onSummarizeDocument = assistantViewModel::summarizeDocument,
                                onDismissBanners = assistantViewModel::dismissBanners,
                                onLockClicked = {
                                    assistantViewModel.voiceController.stopAllListening()
                                    VoiceListeningService.stop(context)
                                    securityViewModel.lockVault()
                                }
                            )
                        }

                        composable(ROUTE_VAULT) {
                            VaultScreen(
                                mindStats = mindStats,
                                cloudState = cloudBackendState,
                                mindConcepts = mindConcepts,
                                evolutionLogs = evolutionLogs,
                                tasks = tasks,
                                notes = notes,
                                memories = memories,
                                onTeachMaim = assistantViewModel::teachMaim,
                                onEvolveNow = assistantViewModel::triggerMindEvolutionNow,
                                onDeleteConcept = assistantViewModel::deleteMindConcept,
                                onAddTask = { title, priority, mins ->
                                    if (mins != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (!granted) {
                                            requestAllPermissionsOnce()
                                        }
                                    }
                                    assistantViewModel.addTask(title, priority, mins)
                                },
                                onToggleTask = assistantViewModel::toggleTaskComplete,
                                onDeleteTask = assistantViewModel::requestDeleteTask,
                                onAddNote = assistantViewModel::addNote,
                                onDeleteNote = assistantViewModel::requestDeleteNote,
                                onRequestSaveMemory = assistantViewModel::requestSaveMemory,
                                onDeleteMemory = assistantViewModel::deleteMemory
                            )
                        }

                        composable(ROUTE_BRIEFING) {
                            BriefingToolsScreen(
                                telemetry = telemetry,
                                pendingTaskCount = tasks.count { !it.isCompleted },
                                lastPickedDocName = lastPickedDoc?.second,
                                installedPhoneApps = installedPhoneApps,
                                connectedApps = connectedApps,
                                connectedWebs = connectedWebs,
                                securityEvents = securityEvents,
                                selfHealLogs = selfHealLogs,
                                strictFirewallEnabled = prefs.strictFirewallEnabled,
                                autoSelfHealEnabled = prefs.autoSelfHealEnabled,
                                isAdminAuthorityActive = prefs.adminAuthorityActive,
                                onGenerateDailyBriefing = {
                                    assistantViewModel.triggerDailyBriefing()
                                    navigateTab(ROUTE_HUD)
                                },
                                onVolumeChanged = assistantViewModel::setMediaVolume,
                                onBrightnessChanged = assistantViewModel::setBrightness,
                                onRequestSystemBrightness = assistantViewModel::requestSystemBrightnessAccess,
                                onOpenQuickApp = assistantViewModel::openQuickApp,
                                onSetQuickAlarm = assistantViewModel::openAlarmQuickIntent,
                                onCreateCalendarEvent = assistantViewModel::openCalendarQuickIntent,
                                onSearchGoogle = assistantViewModel::searchGoogleQuick,
                                onLearnWithGoogle = assistantViewModel::startGoogleLearning,
                                onSummarizeUrl = { url ->
                                    assistantViewModel.summarizeWebsite(url)
                                    navigateTab(ROUTE_HUD)
                                },
                                onSummarizeDocument = { uri ->
                                    assistantViewModel.summarizeDocument(uri)
                                    navigateTab(ROUTE_HUD)
                                },
                                onRequestDeleteLastDocument = assistantViewModel::requestDeleteLastDocument,
                                onRefreshInstalledApps = assistantViewModel::refreshInstalledApps,
                                onAddConnectedApp = assistantViewModel::addConnectedApp,
                                onDeleteConnectedApp = assistantViewModel::deleteConnectedApp,
                                onAddConnectedWeb = assistantViewModel::addConnectedWeb,
                                onDeleteConnectedWeb = assistantViewModel::deleteConnectedWeb,
                                onRunConnectedWeb = { web, q ->
                                    assistantViewModel.runConnectedWebQuick(web, q)
                                    navigateTab(ROUTE_HUD)
                                },
                                onToggleStrictFirewall = assistantViewModel::setStrictFirewallEnabled,
                                onToggleAutoSelfHeal = assistantViewModel::setAutoSelfHealEnabled,
                                onRunSelfHealNow = assistantViewModel::triggerSelfHealNow,
                                onClearSecurityLogs = assistantViewModel::clearSecurityEvents,
                                onRevokeAdminAuthority = {
                                    assistantViewModel.revokeAdminAuthority {
                                        assistantViewModel.voiceController.stopAllListening()
                                        VoiceListeningService.stop(context)
                                        signOutCloudBackend(credentialManager, scope)
                                    }
                                },
                                onAskCodingLanguage = { prompt ->
                                    assistantViewModel.sendCommand(prompt, context as? FragmentActivity)
                                    navigateTab(ROUTE_HUD)
                                },
                                onOpenCodespaces = { repository ->
                                    val workspaceUri = if (repository == null) {
                                        Uri.parse("https://github.com/codespaces/new")
                                    } else {
                                        Uri.parse("https://github.com/codespaces/new")
                                            .buildUpon()
                                            .appendQueryParameter("repo", repository)
                                            .build()
                                    }
                                    try {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, workspaceUri)
                                        )
                                    } catch (error: ActivityNotFoundException) {
                                        Toast.makeText(
                                            context,
                                            "No browser is available to open GitHub Codespaces.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            )
                        }

                        composable(ROUTE_SECURITY) {
                            SecuritySettingsScreen(
                                preferences = prefs,
                                isCloudSignedIn = currentUserId != null,
                                missingVoiceData = missingVoiceData,
                                missingSpeechService = missingSpeechService,
                                activeVoiceProfile = activeVoiceProfile,
                                onSetLanguageMode = assistantViewModel::setLanguageMode,
                                onSetFlirtyModeEnabled = assistantViewModel::setFlirtyModeEnabled,
                                onSetElevenLabsVoiceEnabled = assistantViewModel::setElevenLabsVoiceEnabled,
                                onSetMindMode = assistantViewModel::setMindMode,
                                onSetAutoEvolve = assistantViewModel::setAutoEvolveEnabled,
                                onSetWakeWord = assistantViewModel::setWakeWordEnabled,
                                onSetContinuous = assistantViewModel::setContinuousConversation,
                                onSetAutoSpeak = assistantViewModel::setAutoSpeak,
                                onSetSpeechRate = assistantViewModel::setTtsRate,
                                onSetTtsPitch = assistantViewModel::setTtsPitch,
                                onTestFemaleVoice = assistantViewModel::testFemaleVoice,
                                onSetHonorific = assistantViewModel::setHonorific,
                                onSetBiometricEnabled = securityViewModel::setBiometricEnabled,
                                onChangePin = securityViewModel::changePin,
                                onRequestClearHistory = assistantViewModel::requestClearChatHistory,
                                onLockVault = {
                                    assistantViewModel.voiceController.stopAllListening()
                                    VoiceListeningService.stop(context)
                                    securityViewModel.lockVault()
                                },
                                onRevokeAdminAuthority = {
                                    assistantViewModel.revokeAdminAuthority {
                                        assistantViewModel.voiceController.stopAllListening()
                                        VoiceListeningService.stop(context)
                                        signOutCloudBackend(credentialManager, scope)
                                    }
                                },
                                onCloudSignOut = {
                                    assistantViewModel.revokeAdminAuthority {
                                        assistantViewModel.voiceController.stopAllListening()
                                        VoiceListeningService.stop(context)
                                        signOutCloudBackend(credentialManager, scope)
                                    }
                                },
                                onRequestAllPermissions = requestAllPermissionsOnce,
                                onInstallTtsVoicePack = {
                                    assistantViewModel.voiceController.launchTtsVoiceInstaller(context)
                                },
                                onInstallSpeechService = {
                                    assistantViewModel.voiceController.launchSpeechServiceInstaller(context)
                                },
                                onRequestSystemBrightness = assistantViewModel::requestSystemBrightnessAccess,
                                onOpenScreenAssistSettings = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingAction?.let { action ->
        ConfirmationHudDialog(
            action = action,
            onConfirm = assistantViewModel::confirmPendingAction,
            onDismiss = assistantViewModel::dismissPendingAction
        )
    }
}
