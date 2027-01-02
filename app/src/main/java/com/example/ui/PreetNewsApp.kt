package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.R
import com.example.data.AllowedEmailsRepository
import com.example.data.AppConstants
import com.example.data.AppUpdater
import com.example.data.BannerTheme
import com.example.data.BusinessLogic
import com.example.data.PersonalPasswordStore
import com.example.data.PersonalSettingsStore
import androidx.core.content.ContextCompat
import com.example.data.SuvicharManager
import com.example.data.UpdateCheckResult
import com.example.data.UserSettings
import com.example.data.isCreatorEmail
import com.example.suvichar.SuvicharScreenOnService
import com.example.suvichar.SuvicharWidgetProvider
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.onGoogleIdPickerClicked
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutGoogle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ApprovedEmailsDialog
import com.example.ui.components.BuildInProgressBlockScreen
import com.example.ui.components.ForceUpdateScreen
import com.example.ui.components.UpdateCheckDialog
import com.example.ui.components.WhatsAppSendDialog
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.screens.EmailGateScreen
import com.example.ui.screens.EmailGateState
import com.example.ui.screens.EntryScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.OwnerLinePickerDialog
import com.example.ui.screens.RatesScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WallpaperBackgroundLayer
import com.example.ui.screens.bannerBrush
import com.google.firebase.auth.FirebaseAuth
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.RoyalNavyDark
import com.example.ui.theme.RoyalNavyLight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.theme.PreetNewsTheme
import com.example.ui.theme.PreetNewsTheme
import com.example.ui.theme.RichRainbowColors
import com.example.ui.theme.SlateBg
import com.example.ui.theme.SlateText
import com.example.ui.theme.bottomBarContainerColor
import com.example.ui.theme.bottomBarIndicatorColor
import com.example.ui.theme.bottomBarSelectedColor
import com.example.ui.theme.bottomBarUnselectedColor
import com.example.ui.theme.effectivePrimaryColor
import com.example.ui.theme.headerBrush
import com.example.ui.theme.scaffoldBgColor
import com.example.ui.theme.bottomBarContainerColor
import com.example.ui.theme.bottomBarIndicatorColor
import com.example.ui.theme.bottomBarSelectedColor
import com.example.ui.theme.bottomBarUnselectedColor
import com.example.ui.theme.effectivePrimaryColor
import com.example.ui.theme.headerBrush
import com.example.ui.theme.scaffoldBgColor
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun PreetNewsApp(
    state: AppUiState,
    toasts: SharedFlow<ToastEvent>,
    viewModel: AppViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showApprovedEmailsDialog by remember { mutableStateOf(false) }

    val credentialManager = remember(context) { CredentialManager.create(context) }
    val allowedEmailsRepository = remember(context) { AllowedEmailsRepository(context) }
    val firebaseAuth = remember { FirebaseAuth.getInstance() }
    var firebaseUser by remember { mutableStateOf(firebaseAuth.currentUser) }
    var autoSignInTried by remember { mutableStateOf(false) }
    var interactiveSignInStarted by remember { mutableStateOf(false) }
    var approvalCheckTick by remember { mutableIntStateOf(0) }
    var gateState by remember {
        mutableStateOf<EmailGateState>(
            if (firebaseAuth.currentUser != null) EmailGateState.Checking else EmailGateState.NeedsSignIn()
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var requiredUpdate by remember { mutableStateOf<UpdateCheckResult.Found?>(null) }
    var activeBuild by remember { mutableStateOf<com.example.data.BuildInProgress?>(null) }
    var updateCheckTick by remember { mutableIntStateOf(0) }
    var isRecheckingUpdate by remember { mutableStateOf(false) }

    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            firebaseUser = auth.currentUser
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }

    // Automatically re-check for active builds and updates every time the app starts or returns to foreground.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                updateCheckTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var pendingWhatsAppText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.whatsAppEvents.collect { msg ->
            pendingWhatsAppText = msg
        }
    }

    LaunchedEffect(updateCheckTick, firebaseUser?.uid) {
        isRecheckingUpdate = true
        try {
            val cloudTarget = if (firebaseUser != null) {
                allowedEmailsRepository.fetchSharedUpdateTarget().getOrNull()
            } else null
            if (!cloudTarget.isNullOrBlank()) {
                AppUpdater.saveTarget(context, cloudTarget)
            }
            val runningBuild = AppUpdater.checkBuildInProgress(context, cloudTarget)
            activeBuild = runningBuild
            val check = AppUpdater.checkLatestUpdate(context, cloudTarget)
            when (check) {
                is UpdateCheckResult.Found -> {
                    val isNewer = AppUpdater.isNewerVersion(check.tagName, BuildConfig.VERSION_NAME)
                    requiredUpdate = if (isNewer) check else null
                }
                is UpdateCheckResult.NotFound -> {
                    requiredUpdate = null
                }
                is UpdateCheckResult.Error -> {
                    // Preserve known required update if offline so it cannot be bypassed.
                }
            }
        } finally {
            isRecheckingUpdate = false
        }
    }

    // Auto-poll every 20 seconds while a build is running so the app switches straight to ForceUpdateScreen when ready.
    LaunchedEffect(activeBuild != null) {
        if (activeBuild != null) {
            while (true) {
                kotlinx.coroutines.delay(20_000L)
                updateCheckTick++
            }
        }
    }

    // Keep ViewModel mutation guard synced with update/build lock state.
    LaunchedEffect(activeBuild, requiredUpdate) {
        viewModel.isLockedForUpdateOrBuild = (activeBuild != null || requiredUpdate != null)
    }

    // Attempt silent Google Sign-In once on cold start when no session exists yet.
    LaunchedEffect(Unit) {
        if (firebaseAuth.currentUser == null && !autoSignInTried && !interactiveSignInStarted) {
            autoSignInTried = true
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    val u = firebaseAuth.currentUser
                    if (u != null) {
                        firebaseUser = u
                        gateState = EmailGateState.Checking
                        approvalCheckTick++
                    }
                },
                onUnauthenticated = {
                    if (!interactiveSignInStarted && firebaseAuth.currentUser == null) {
                        gateState = EmailGateState.NeedsSignIn()
                    }
                }
            )
        }
    }

    // Verify signed-in Google email against creator-managed Firestore allowlist.
    LaunchedEffect(firebaseUser?.uid, firebaseUser?.email, approvalCheckTick) {
        val user = firebaseUser
        if (user == null) {
            showApprovedEmailsDialog = false
            gateState = EmailGateState.NeedsSignIn()
            return@LaunchedEffect
        }
        val email = user.email.orEmpty().trim()
        if (!user.isEmailVerified || email.isBlank()) {
            gateState = EmailGateState.NotApproved(email.ifBlank { "Unknown" })
            return@LaunchedEffect
        }
        gateState = EmailGateState.Checking
        val result = allowedEmailsRepository.checkMyApproval(email)
        gateState = result.fold(
            onSuccess = { approved ->
                if (approved) EmailGateState.Approved(email)
                else EmailGateState.NotApproved(email)
            },
            onFailure = { error ->
                EmailGateState.Error(
                    email = email,
                    message = error.localizedMessage ?: "ઇન્ટરનેટ તપાસો અને ફરી પ્રયાસ કરો."
                )
            }
        )
    }

    LaunchedEffect(toasts) {
        toasts.collect { toast ->
            snackbarHostState.showSnackbar(message = toast.message)
        }
    }

    // Active build gate: blocks opening the app or making ANY entry while an APK build/update is running.
    val currentBuild = activeBuild
    if (currentBuild != null) {
        BuildInProgressBlockScreen(
            build = currentBuild,
            isRechecking = isRecheckingUpdate,
            onRecheck = { updateCheckTick++ }
        )
        return
    }

    // Mandatory update gate: blocks the entire app until the newer APK version is installed.
    val forcedUpdate = requiredUpdate
    if (forcedUpdate != null) {
        ForceUpdateScreen(
            update = forcedUpdate,
            isRechecking = isRecheckingUpdate,
            onUpdateNow = {
                val ok = AppUpdater.openDownloadUrl(context, forcedUpdate.downloadUrl)
                if (!ok) {
                    viewModel.showToast("ડાઉનલોડ લિંક ખુલી શકી નથી", true)
                }
            },
            onRecheck = { updateCheckTick++ }
        )
        return
    }

    // Gate entire app behind 1-time verified & approved Google email login.
    // Firebase Auth persists the session permanently until app uninstall or account switch.
    val currentGate = gateState
    if (currentGate !is EmailGateState.Approved || firebaseUser == null) {
        val handleAuthSuccess: () -> Unit = {
            val u = firebaseAuth.currentUser
            if (u != null) {
                firebaseUser = u
                gateState = EmailGateState.Checking
                approvalCheckTick++
            } else {
                gateState = EmailGateState.NeedsSignIn(
                    isBusy = false,
                    errorMessage = "Google સેશન સેવ ન થયું. ફરી પ્રયાસ કરો."
                )
            }
        }
        val handleAuthCancelled: (String?) -> Unit = { detail ->
            val msg = if (!detail.isNullOrBlank()) {
                "Google લોગિન પૂર્ણ થયું નથી ($detail). ફરી પ્રયાસ કરો અથવા 'બીજી રીતથી લોગિન કરો' દબાવો."
            } else {
                "Google લોગિન પૂર્ણ થયું નથી. ફરી પ્રયાસ કરો અથવા 'બીજી રીતથી લોગિન કરો' દબાવો."
            }
            gateState = EmailGateState.NeedsSignIn(isBusy = false, errorMessage = msg)
        }
        EmailGateScreen(
            gateState = currentGate,
            onGoogleSignIn = {
                interactiveSignInStarted = true
                gateState = EmailGateState.NeedsSignIn(isBusy = true)
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    onAuthSuccess = handleAuthSuccess,
                    onAuthError = { msg ->
                        gateState = EmailGateState.NeedsSignIn(isBusy = false, errorMessage = msg)
                    },
                    onAuthCancelled = handleAuthCancelled
                )
            },
            onGoogleIdPicker = {
                interactiveSignInStarted = true
                gateState = EmailGateState.NeedsSignIn(isBusy = true)
                onGoogleIdPickerClicked(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    onAuthSuccess = handleAuthSuccess,
                    onAuthError = { msg ->
                        gateState = EmailGateState.NeedsSignIn(isBusy = false, errorMessage = msg)
                    },
                    onAuthCancelled = handleAuthCancelled
                )
            },
            onRetryCheck = { approvalCheckTick++ },
            onSwitchAccount = {
                interactiveSignInStarted = false
                viewModel.logout()
                signOutGoogle(credentialManager, scope) {
                    firebaseUser = null
                    gateState = EmailGateState.NeedsSignIn()
                }
            }
        )
        return
    }

    val verifiedGoogleEmail = currentGate.email
    val isCreatorAccount = isCreatorEmail(verifiedGoogleEmail)
    val googleUid = firebaseUser!!.uid
    LaunchedEffect(isCreatorAccount) {
        viewModel.setCreatorDevice(isCreatorAccount)
    }

    key(googleUid) {
        val currentUser = state.currentUser
        if (!state.isLoggedIn || currentUser == null) {
            Box(modifier = Modifier.fillMaxSize()) {
                LoginScreen(
                    isLoading = state.isLoggingIn,
                    errorMessage = state.loginError,
                    allowAccountSwitch = isCreatorAccount,
                    onLogin = viewModel::login,
                    onFingerprintLogin = viewModel::loginWithFingerprint,
                    onOpenUpdate = { showUpdateDialog = true }
                )
            }
            if (showUpdateDialog) {
                UpdateCheckDialog(
                    onDismiss = { showUpdateDialog = false },
                    onSyncDataNow = viewModel::refreshNow,
                    onShowToast = viewModel::showToast,
                    onSaveTargetCloud = if (isCreatorAccount) {
                        { newTarget -> allowedEmailsRepository.saveSharedUpdateTarget(newTarget) }
                    } else null
                )
            }
        } else {
            val allowedTabs = state.allowedTabs()

    // Strictly personal per-staff settings stored locally on this device
    var userSettings by remember(currentUser.id) {
        mutableStateOf(PersonalSettingsStore.load(context, currentUser.id))
    }
    var showSettings by remember { mutableStateOf(false) }

    // Apply each staff member's preferred start screen once after login (if allowed for them).
    LaunchedEffect(currentUser.id) {
        val preferred = when (userSettings.startScreenTab) {
            com.example.data.StartScreenTab.DASHBOARD -> AppTab.DASHBOARD
            com.example.data.StartScreenTab.ENTRY -> AppTab.ENTRY
            com.example.data.StartScreenTab.DIRECTORY -> AppTab.DIRECTORY
            com.example.data.StartScreenTab.BILLING -> AppTab.BILLING
        }
        if (preferred in allowedTabs && preferred != AppTab.DASHBOARD) {
            viewModel.switchTab(preferred)
        }
    }

    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val lang = userSettings.language
    val suvicharTotal = remember(lang) { SuvicharManager.totalQuotesCount(context, lang) }
    val liveQuote by SuvicharManager.currentQuoteFlow.collectAsStateWithLifecycle()
    LaunchedEffect(lang, currentUser.id) {
        SuvicharManager.ensureInitialized(context, lang)
    }

    // Request notification permission once on Android 13+ so full Suvichar appears on lock screen on every screen-on (for ALL 3 staff).
    var notifPrompted by remember(currentUser.id) { mutableStateOf(false) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && SuvicharManager.isScreenOnEnabled(context)) {
            SuvicharScreenOnService.start(context)
            SuvicharScreenOnService.postNotification(context)
        }
    }
    LaunchedEffect(currentUser.id) {
        if (SuvicharManager.isScreenOnEnabled(context)) {
            val hasNotifPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
            if (hasNotifPerm) {
                SuvicharScreenOnService.start(context)
                SuvicharScreenOnService.postNotification(context)
            } else if (!notifPrompted) {
                notifPrompted = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    var quoteOverriddenByRefresh by remember(userSettings.customQuote) {
        mutableStateOf(false)
    }
    val nextQuote: () -> Unit = {
        val next = SuvicharManager.nextQuote(context, lang)
        quoteOverriddenByRefresh = true
        if (SuvicharManager.isScreenOnEnabled(context)) {
            SuvicharScreenOnService.postNotification(context, next)
        }
        SuvicharWidgetProvider.updateAll(context, next)
    }
    val dailyQuote = if (userSettings.customQuote.isNotBlank() && !quoteOverriddenByRefresh) {
        userSettings.customQuote
    } else {
        liveQuote.ifBlank { SuvicharManager.getCurrentQuote(context, lang) }
    }
    LaunchedEffect(dailyQuote) {
        if (dailyQuote.isNotBlank()) {
            if (SuvicharManager.isScreenOnEnabled(context)) {
                SuvicharScreenOnService.postNotification(context, dailyQuote)
            }
            SuvicharWidgetProvider.updateAll(context, dailyQuote)
        }
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, userSettings.customFontScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * userSettings.effectiveFontScale()
        )
    }

    PreetNewsTheme(settings = userSettings) {
        CompositionLocalProvider(
            LocalAppSettings provides userSettings,
            LocalDensity provides scaledDensity
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 600.dp

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = scaffoldBgColor(userSettings),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AppTopHeader(
                                state = state,
                                settings = userSettings,
                                onLogout = viewModel::logout,
                                onOpenSettings = {
                                    if (userSettings.hapticOnTap) {
                                        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    }
                                    showSettings = !showSettings
                                },
                                onOpenLineSwitcher = {
                                    showSettings = false
                                    viewModel.openLineSwitcher()
                                },
                                onOpenNotes = {
                                    showSettings = false
                                    viewModel.switchTab(AppTab.NOTES)
                                },
                                applyStatusBarInset = true
                            )
                            if (userSettings.showQuoteBanner) {
                                PositiveQuoteBanner(
                                    quote = dailyQuote,
                                    settings = userSettings,
                                    onClick = {
                                        if (userSettings.hapticOnTap) {
                                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                        }
                                        nextQuote()
                                    }
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!isWide) {
                            NavigationBar(
                                containerColor = bottomBarContainerColor(userSettings),
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                allowedTabs.forEach { tab ->
                                    val selected = !showSettings && state.currentTab == tab
                                    val tabText = AppStrings.tabLabel(tab, lang)
                                    NavigationBarItem(
                                        selected = selected,
                                        alwaysShowLabel = userSettings.showNavLabels,
                                        onClick = {
                                            if (userSettings.hapticOnTap) {
                                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                            }
                                            showSettings = false
                                            viewModel.switchTab(tab)
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tabText,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        },
                                        label = if (userSettings.showNavLabels) {
                                            {
                                                Text(
                                                    text = tabText,
                                                    fontSize = 10.sp,
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                    maxLines = 1
                                                )
                                            }
                                        } else null,
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = bottomBarSelectedColor(userSettings),
                                            selectedTextColor = bottomBarSelectedColor(userSettings),
                                            unselectedIconColor = bottomBarUnselectedColor(userSettings),
                                            unselectedTextColor = bottomBarUnselectedColor(userSettings),
                                            indicatorColor = bottomBarIndicatorColor(userSettings)
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                        if (isWide) {
                            NavigationRail(
                                containerColor = bottomBarContainerColor(userSettings),
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                allowedTabs.forEach { tab ->
                                    val selected = !showSettings && state.currentTab == tab
                                    val tabText = AppStrings.tabLabel(tab, lang)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            if (userSettings.hapticOnTap) {
                                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                            }
                                            showSettings = false
                                            viewModel.switchTab(tab)
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tabText
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tabText,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            // Optional personal subtle wallpaper inside app screens
                            if (userSettings.applyWallpaperInApp) {
                                WallpaperBackgroundLayer(
                                    preset = userSettings.wallpaperPreset,
                                    customPath = userSettings.customWallpaperPath,
                                    alpha = userSettings.wallpaperAlpha,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                        if (showSettings) {
                            SettingsScreen(
                                user = currentUser,
                                settings = userSettings,
                                onSettingsChanged = { updated ->
                                    userSettings = updated
                                    PersonalSettingsStore.save(context, currentUser.id, updated)
                                },
                                onResetSettings = {
                                    userSettings = PersonalSettingsStore.reset(context, currentUser.id)
                                },
                                onSyncNow = {
                                    nextQuote()
                                    viewModel.refreshNow()
                                },
                                onLogout = viewModel::logout,
                                onBack = { showSettings = false },
                                onShowToast = viewModel::showToast,
                                googleEmail = verifiedGoogleEmail,
                                isCreator = isCreatorAccount,
                                onManageApprovedEmails = if (isCreatorAccount) {
                                    { showApprovedEmailsDialog = true }
                                } else null,
                                onSwitchGoogleAccount = {
                                    showApprovedEmailsDialog = false
                                    showSettings = false
                                    PersonalPasswordStore.clearLastStaffId(context)
                                    PersonalPasswordStore.setNakulMultiAccountEnabled(context, false)
                                    viewModel.logout()
                                    signOutGoogle(credentialManager, scope) {
                                        firebaseUser = null
                                        gateState = EmailGateState.NeedsSignIn()
                                    }
                                },
                                hasCustomPassword = viewModel.hasCustomPasswordForCurrentUser(),
                                isFingerprintEnabled = viewModel.isFingerprintEnabledForCurrentUser(),
                                onSetFingerprintEnabled = { enabled ->
                                    viewModel.setFingerprintEnabledForCurrentUser(enabled)
                                },
                                onChangePassword = { cur, next, confirm ->
                                    viewModel.changeOwnPassword(cur, next, confirm)
                                },
                                onResetPassword = { cur ->
                                    viewModel.resetOwnPasswordToDefault(cur)
                                },
                                nakulFullAccess = state.db.nakulFullAccess,
                                onToggleNakulFullAccess = if (currentUser.isOwner) {
                                    viewModel::toggleNakulFullAccess
                                } else null,
                                lockedWhatsAppGroupLink = state.db.lockedWhatsAppGroupLink,
                                lockedWhatsAppGroupLabel = state.db.lockedWhatsAppGroupLabel,
                                canEditLockedWhatsAppGroup = isCreatorAccount || currentUser.id == "STAFF03",
                                onSaveLockedWhatsAppGroup = viewModel::saveLockedWhatsAppGroup
                            )
                        } else {
                            when (state.currentTab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    state = state,
                                    onRefresh = {
                                        nextQuote()
                                        viewModel.refreshNow()
                                    },
                                    onEditEntry = viewModel::startEditingEntry,
                                    onDeleteEntry = viewModel::deleteEntry,
                                    suvicharQuote = dailyQuote,
                                    suvicharCount = suvicharTotal,
                                    onNextSuvichar = nextQuote
                                )

                                AppTab.ENTRY -> EntryScreen(
                                    state = state,
                                    onAddSociety = viewModel::addSociety,
                                    onAddBuilding = viewModel::addBuildingOrShop,
                                    onAddWings = viewModel::addWingsToBuilding,
                                    onSaveEntries = viewModel::savePaperEntries,
                                    onStartEdit = viewModel::startEditingEntry,
                                    onClearEdit = viewModel::clearEditingEntry,
                                    onDeleteEntry = viewModel::deleteEntry,
                                    onDeleteHouse = viewModel::deleteHouse,
                                    onGeneratePhoto = viewModel::generateLinePhoto,
                                    onClearPhoto = viewModel::clearGeneratedPhoto,
                                    onReorderPlaces = viewModel::saveCustomPlaceOrder,
                                    onReorderHouses = viewModel::saveCustomHouseOrder,
                                    canEditLockedWhatsAppGroup = isCreatorAccount || currentUser.id == "STAFF03",
                                    onSaveLockedWhatsAppGroup = viewModel::saveLockedWhatsAppGroup,
                                    onShowToast = viewModel::showToast
                                )

                                AppTab.DIRECTORY -> DirectoryScreen(
                                    state = state,
                                    onSaveWings = viewModel::saveWingsForBuilding,
                                    onDeleteBuilding = viewModel::deleteBuilding,
                                    onDeleteSociety = viewModel::deleteSociety
                                )

                                AppTab.BILLING -> BillingScreen(
                                    state = state,
                                    onGenerateBills = viewModel::generateMonthlyBills,
                                    onSavePayments = viewModel::savePaymentsBatch
                                )

                                AppTab.RATES -> RatesScreen(
                                    state = state,
                                    onSaveRates = viewModel::saveRates
                                )

                                AppTab.REPORTS -> ReportsScreen(state = state)

                                AppTab.NOTES -> NotesScreen(
                                    state = state,
                                    onBack = { viewModel.switchTab(AppTab.DASHBOARD) },
                                    onSaveNotes = viewModel::saveOwnerNotes,
                                    onAddReminder = viewModel::addReminder,
                                    onDeleteReminder = viewModel::deleteReminder
                                )
                            }
                        }
                    }
                }
            }

            if (state.showLinePicker && state.canSwitchLines()) {
                OwnerLinePickerDialog(
                    pendingLine = state.pendingOwnerLine,
                    isVerifying = state.isVerifyingLinePassword,
                    errorMessage = state.linePasswordError,
                    onSelectLine = viewModel::selectOwnerLine,
                    onVerifyLine = viewModel::verifyPendingOwnerLine,
                    onCancelPending = viewModel::cancelPendingOwnerLine
                )
            }

            if (showApprovedEmailsDialog && isCreatorAccount) {
                ApprovedEmailsDialog(
                    repository = allowedEmailsRepository,
                    onDismiss = { showApprovedEmailsDialog = false },
                    onShowToast = viewModel::showToast
                )
            }

            pendingWhatsAppText?.let { msgText ->
                WhatsAppSendDialog(
                    title = "WhatsApp પર મોકલો?",
                    previewText = msgText,
                    confirmLabel = "WhatsApp પર મોકલો",
                    isPhoto = false,
                    lockedGroupLink = state.db.lockedWhatsAppGroupLink,
                    lockedGroupLabel = state.db.lockedWhatsAppGroupLabel,
                    onSendDirect = {
                        pendingWhatsAppText = null
                        BusinessLogic.openWhatsAppDirectText(
                            context = context,
                            text = msgText,
                            lockedGroupLink = state.db.lockedWhatsAppGroupLink,
                            lockedGroupLabel = state.db.lockedWhatsAppGroupLabel
                        )
                    },
                    onOpenLockedGroup = {
                        BusinessLogic.openLockedWhatsAppGroup(
                            context = context,
                            lockedGroupLink = state.db.lockedWhatsAppGroupLink,
                            lockedGroupLabel = state.db.lockedWhatsAppGroupLabel
                        )
                    },
                    onDismiss = { pendingWhatsAppText = null }
                )
            }
        }
    }
    }
        }
    }
}

@Composable
private fun AppTopHeader(
    state: AppUiState,
    settings: UserSettings,
    onLogout: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLineSwitcher: () -> Unit,
    onOpenNotes: () -> Unit,
    applyStatusBarInset: Boolean = true
) {
    val lang = settings.language
    val lineText = AppConstants.LINE_SHORT_GU[state.activeLine()] ?: state.activeLine()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(brush = headerBrush(settings))
            .then(
                if (applyStatusBarInset) Modifier.windowInsetsPadding(WindowInsets.statusBars)
                else Modifier
            )
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (settings.showHeaderLogo) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_art_v2_1798257973446),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "PREET NEWS PAPER",
                            color = Color.White,
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.ExtraBold,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.35f),
                                    offset = Offset(0f, 1f),
                                    blurRadius = 3f
                                )
                            )
                        )
                        if (state.isSyncing) {
                            Spacer(modifier = Modifier.width(4.dp))
                            CircularProgressIndicator(
                                color = AmberGold,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (settings.showHeaderTabBadge) {
                            Surface(
                                color = Color.White.copy(alpha = 0.94f),
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    text = AppStrings.tabLabel(state.currentTab, lang),
                                    color = effectivePrimaryColor(settings),
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (settings.showHeaderLineBadge) {
                            Surface(
                                color = AmberGold,
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    text = lineText,
                                    color = SlateText,
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (state.canSwitchLines()) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 42.dp, minHeight = 48.dp)
                            .clickable(onClick = onOpenLineSwitcher),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                text = AppStrings.lineBtn(lang),
                                color = RoyalNavy,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                if (state.currentUser?.isOwner == true) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 42.dp, minHeight = 48.dp)
                            .clickable(onClick = onOpenNotes),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = AmberGold,
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                text = AppStrings.notesBtn(lang),
                                color = SlateText,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                // Personal Settings button available to every staff member
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(onClick = onOpenSettings)
                        .testTag("header_settings_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = Color(0xFF0F172A).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = AppStrings.settingsTitle(lang),
                            tint = Color.White,
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 5.dp)
                                .size(16.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(onClick = onLogout)
                        .testTag("logout_button"),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Surface(
                        color = CrimsonRed,
                        shape = RoundedCornerShape(8.dp),
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = AppStrings.logoutBtn(lang),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PositiveQuoteBanner(
    quote: String,
    settings: UserSettings,
    onClick: () -> Unit = {}
) {
    val isYellow = settings.bannerTheme == BannerTheme.ELECTRIC_YELLOW
    val bgBrush = if (isYellow && settings.animateQuoteBanner) {
        val pulse = rememberInfiniteTransition(label = "quote_banner_glow")
        val leftColor by pulse.animateColor(
            initialValue = Color(0xFFFFEA00),
            targetValue = Color(0xFFFFAB00),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "left_glow"
        )
        val rightColor by pulse.animateColor(
            initialValue = Color(0xFFFFC400),
            targetValue = Color(0xFFFFF100),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "right_glow"
        )
        Brush.horizontalGradient(listOf(leftColor, Color(0xFFFFF176), rightColor))
    } else {
        bannerBrush(settings.bannerTheme)
    }

    val textColor = if (isYellow) Color(0xFF090D16) else Color.White
    val starTint = if (isYellow) CrimsonRed else Color(0xFFFFEA00)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("positive_quote_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(CrimsonRed)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = bgBrush)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (settings.showQuoteStars) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = starTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = quote,
                    color = textColor,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                if (settings.showQuoteStars) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = starTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(CrimsonRed)
        )
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    AppTab.ENTRY -> if (selected) Icons.Rounded.Newspaper else Icons.Outlined.Newspaper
    AppTab.DIRECTORY -> if (selected) Icons.Rounded.Apartment else Icons.Outlined.Apartment
    AppTab.BILLING -> if (selected) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
    AppTab.RATES -> if (selected) Icons.Rounded.CurrencyRupee else Icons.Outlined.CurrencyRupee
    AppTab.REPORTS -> if (selected) Icons.Rounded.BarChart else Icons.Outlined.BarChart
    AppTab.NOTES -> Icons.Rounded.Dashboard
}
