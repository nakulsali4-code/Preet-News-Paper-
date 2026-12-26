package com.example.ui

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
import androidx.compose.material.icons.rounded.SystemUpdate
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.R
import com.example.data.AppConstants
import com.example.data.BannerTheme
import com.example.data.PersonalSettingsStore
import com.example.data.UserSettings
import com.example.ui.components.UpdateCheckDialog
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.screens.EntryScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.OwnerLinePickerDialog
import com.example.ui.screens.RatesScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WallpaperBackgroundLayer
import com.example.ui.screens.bannerBrush
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.RoyalNavyDark
import com.example.ui.theme.RoyalNavyLight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.theme.RichRainbowColors
import com.example.ui.theme.SlateBg
import com.example.ui.theme.SlateText
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun PreetNewsApp(
    state: AppUiState,
    toasts: SharedFlow<ToastEvent>,
    viewModel: AppViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toasts) {
        toasts.collect { toast ->
            snackbarHostState.showSnackbar(message = toast.message)
        }
    }

    if (!state.isLoggedIn) {
        LoginScreen(
            isLoading = state.isLoggingIn,
            errorMessage = state.loginError,
            onLogin = viewModel::login
        )
        return
    }

    val context = LocalContext.current
    val currentUser = state.currentUser ?: return
    val allowedTabs = state.allowedTabs()

    // Strictly personal per-staff settings stored locally on this device
    var userSettings by remember(currentUser.id) {
        mutableStateOf(PersonalSettingsStore.load(context, currentUser.id))
    }
    var showSettings by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    val lang = userSettings.language
    val dailyQuote = remember(lang, userSettings.customQuote) {
        userSettings.customQuote.takeIf { it.isNotBlank() }
            ?: AppStrings.quotes(lang).random()
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, userSettings.fontScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * userSettings.fontScale.factor
        )
    }

    CompositionLocalProvider(
        LocalAppSettings provides userSettings,
        LocalDensity provides scaledDensity
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = SlateBg,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AppTopHeader(
                            state = state,
                            settings = userSettings,
                            onLogout = viewModel::logout,
                            onOpenSettings = { showSettings = !showSettings },
                            onOpenLineSwitcher = {
                                showSettings = false
                                viewModel.openLineSwitcher()
                            },
                            onOpenNotes = {
                                showSettings = false
                                viewModel.switchTab(AppTab.NOTES)
                            }
                        )
                        if (userSettings.showQuoteBanner) {
                            PositiveQuoteBanner(
                                quote = dailyQuote,
                                settings = userSettings,
                                onOpenUpdate = { showUpdateDialog = true }
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!isWide) {
                        NavigationBar(
                            containerColor = Color.White,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            allowedTabs.forEach { tab ->
                                val selected = !showSettings && state.currentTab == tab
                                val tabText = AppStrings.tabLabel(tab, lang)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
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
                                    label = {
                                        Text(
                                            text = tabText,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = RoyalNavy,
                                        selectedTextColor = RoyalNavy,
                                        indicatorColor = Color(0xFFDBEAFE)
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
                            containerColor = Color.White,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            allowedTabs.forEach { tab ->
                                val selected = !showSettings && state.currentTab == tab
                                val tabText = AppStrings.tabLabel(tab, lang)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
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
                                alpha = 0.24f,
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
                                onOpenUpdate = { showUpdateDialog = true },
                                onSyncNow = viewModel::refreshNow,
                                onLogout = viewModel::logout,
                                onBack = { showSettings = false },
                                onShowToast = viewModel::showToast
                            )
                        } else {
                            when (state.currentTab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    state = state,
                                    onRefresh = viewModel::refreshNow,
                                    onEditEntry = viewModel::startEditingEntry,
                                    onDeleteEntry = viewModel::deleteEntry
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
                                    onShowToast = viewModel::showToast,
                                    onOpenUpdate = { showUpdateDialog = true }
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

            if (state.showLinePicker) {
                OwnerLinePickerDialog(
                    pendingLine = state.pendingOwnerLine,
                    isVerifying = state.isVerifyingLinePassword,
                    errorMessage = state.linePasswordError,
                    onSelectLine = viewModel::selectOwnerLine,
                    onVerifyLine = viewModel::verifyPendingOwnerLine,
                    onCancelPending = viewModel::cancelPendingOwnerLine
                )
            }

            if (showUpdateDialog) {
                UpdateCheckDialog(
                    onDismiss = { showUpdateDialog = false },
                    onSyncDataNow = viewModel::refreshNow,
                    onShowToast = viewModel::showToast
                )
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
    onOpenNotes: () -> Unit
) {
    val lang = settings.language
    val lineText = AppConstants.LINE_SHORT_GU[state.activeLine()] ?: state.activeLine()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.horizontalGradient(colors = RichRainbowColors)
            )
            .windowInsetsPadding(WindowInsets.statusBars)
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
                Image(
                    painter = painterResource(R.drawable.ic_launcher_art_v2_1798257973446),
                    contentDescription = stringResource(R.string.cd_app_logo),
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                )
                Spacer(modifier = Modifier.width(6.dp))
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
                        Surface(
                            color = Color.White.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = AppStrings.tabLabel(state.currentTab, lang),
                                color = RoyalNavy,
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (state.currentUser?.isOwner == true) {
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
    onOpenUpdate: () -> Unit
) {
    val isYellow = settings.bannerTheme == BannerTheme.ELECTRIC_YELLOW
    val bgBrush = if (isYellow) {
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
                    .padding(start = 8.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = starTint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = quote,
                    color = textColor,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                // Direct in-app Update button so users never have to browse GitHub manually
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(onClick = onOpenUpdate)
                        .testTag("header_update_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = EmeraldGreen,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.5.dp, Color.White),
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = AppStrings.updateBtn(settings.language),
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = AppStrings.updateBtn(settings.language),
                                color = Color.White,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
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
