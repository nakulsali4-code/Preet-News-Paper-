package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.AppConstants
import com.example.data.AppLanguage
import com.example.data.BannerTheme
import com.example.data.BiometricAuthHelper
import com.example.data.FontScaleOption
import com.example.data.PersonalSettingsStore
import com.example.data.SuvicharManager
import com.example.data.UserAccount
import com.example.data.UserSettings
import com.example.data.WallpaperPreset
import com.example.data.WhatsAppTargetStore
import com.example.suvichar.SuvicharScreenOnService
import com.example.suvichar.SuvicharWidgetProvider
import com.example.ui.AppStrings
import com.example.ui.components.SettingsAppBehaviorCard
import com.example.ui.components.SettingsFontAndLayoutCard
import com.example.ui.components.SettingsLivePreviewCard
import com.example.ui.components.SettingsThemeColorsCard
import com.example.ui.components.WhatsAppTargetDialog
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RichRainbowColors
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.ui.theme.staffBgColor
import kotlinx.coroutines.launch
import java.io.File

private enum class SettingsHubCategory(val labelGu: String) {
    ALL("બધું"),
    THEME("રંગ & થીમ"),
    LAYOUT("ફોન્ટ & ડિઝાઇન"),
    WALLPAPER("વોલપેપર"),
    QUOTE("સુવિચાર"),
    SECURITY("સુરક્ષા & WA"),
    APP("એપ & ભાષા")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    user: UserAccount,
    settings: UserSettings,
    onSettingsChanged: (UserSettings) -> Unit,
    onResetSettings: () -> Unit,
    onSyncNow: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onShowToast: (String, Boolean) -> Unit,
    googleEmail: String? = null,
    isCreator: Boolean = false,
    onManageApprovedEmails: (() -> Unit)? = null,
    onSwitchGoogleAccount: (() -> Unit)? = null,
    hasCustomPassword: Boolean = false,
    isFingerprintEnabled: Boolean = false,
    onSetFingerprintEnabled: ((Boolean) -> Boolean)? = null,
    onChangePassword: ((current: String, newPw: String, confirmPw: String) -> Pair<Boolean, String>)? = null,
    onResetPassword: ((current: String) -> Pair<Boolean, String>)? = null,
    nakulFullAccess: Boolean = false,
    onToggleNakulFullAccess: (() -> Unit)? = null,
    lockedWhatsAppGroupLink: String = "",
    lockedWhatsAppGroupLabel: String = "",
    canEditLockedWhatsAppGroup: Boolean = false,
    onSaveLockedWhatsAppGroup: ((link: String, label: String) -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = settings.language

    var customQuoteDraft by remember(settings.customQuote) { mutableStateOf(settings.customQuote) }
    var currentPw by remember(user.id) { mutableStateOf("") }
    var newPw by remember(user.id) { mutableStateOf("") }
    var confirmPw by remember(user.id) { mutableStateOf("") }
    var showPw by remember(user.id) { mutableStateOf(false) }
    var customPwActive by remember(user.id, hasCustomPassword) { mutableStateOf(hasCustomPassword) }
    var pwStatusMsg by remember(user.id) { mutableStateOf<Pair<String, Boolean>?>(null) }
    var fingerprintActive by remember(user.id, isFingerprintEnabled) { mutableStateOf(isFingerprintEnabled) }
    val biometricStatus = remember { BiometricAuthHelper.checkStatus(context) }
    var screenOnSuvichar by remember { mutableStateOf(SuvicharManager.isScreenOnEnabled(context)) }
    var showWhatsAppTargetDialog by remember { mutableStateOf(false) }
    var whatsAppTargetConfig by remember { mutableStateOf(WhatsAppTargetStore.load(context)) }
    var selectedCategory by remember { mutableStateOf(SettingsHubCategory.ALL) }
    val showAll = selectedCategory == SettingsHubCategory.ALL
    val activeQuotePreview = remember(settings.customQuote, settings.language) {
        settings.customQuote.trim().ifBlank { SuvicharManager.getCurrentQuote(context, settings.language) }
    }
    val settingsLifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    var autoSelectOn by remember {
        mutableStateOf(com.example.whatsapp.WhatsAppAutoSelectState.isServiceEnabled(context))
    }
    androidx.compose.runtime.DisposableEffect(settingsLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                autoSelectOn = com.example.whatsapp.WhatsAppAutoSelectState.isServiceEnabled(context)
            }
        }
        settingsLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { settingsLifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted && screenOnSuvichar) {
            SuvicharScreenOnService.start(context)
            SuvicharScreenOnService.postNotification(context)
            onShowToast("સ્ક્રીન-ઓન સુવિચાર ચાલુ થઈ ગયો ✓", false)
        } else if (!granted) {
            onShowToast("નોટિફિકેશન પરવાનગી વગર લોક-સ્ક્રીન સુવિચાર નહીં દેખાય", true)
        }
    }

    // Zero-permission Android Photo Picker for custom personal wallpaper
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = PersonalSettingsStore.importCustomWallpaper(context, user.id, uri)
                if (savedPath != null) {
                    onSettingsChanged(
                        settings.copy(
                            wallpaperPreset = WallpaperPreset.CUSTOM,
                            customWallpaperPath = savedPath
                        )
                    )
                    onShowToast(AppStrings.savedToast(lang), false)
                } else {
                    onShowToast("ફોટો સેવ ન થઈ શક્યો", true)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Bar with Back button & personal staff identity badge
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.5.dp, staffBgColor(user.id))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = RoyalNavy,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = AppStrings.settingsTitle(lang),
                                color = RoyalNavy,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            )
                        }
                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppStrings.back(lang), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = staffBgColor(user.id),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                text = "👤 ${user.name}",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            color = SlateMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!googleEmail.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                tint = RoyalNavy,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = googleEmail,
                                color = RoyalNavy,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = AppStrings.settingsOnlyMineNote(lang),
                        color = EmeraldDark,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Live mini-app preview card showing EVERY tweak in real time
        item {
            SettingsLivePreviewCard(
                user = user,
                settings = settings,
                sampleQuote = activeQuotePreview
            )
        }

        // Hub category quick filter chips
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_category_chips")
            ) {
                val accent = com.example.ui.theme.effectivePrimaryColor(settings)
                SettingsHubCategory.entries.forEach { cat ->
                    val sel = selectedCategory == cat
                    Surface(
                        color = if (sel) accent else com.example.ui.theme.cardBgColor(settings),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            if (sel) 2.dp else 1.dp,
                            if (sel) AmberGold else SlateBorder
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { selectedCategory = cat }
                            .testTag("settings_cat_${cat.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = cat.labelGu,
                                color = if (sel) Color.White else if (settings.themeMode == com.example.data.AppThemeMode.DARK) Color(0xFFE2E8F0) else SlateText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Theme & Colors Hub Section
        if (showAll || selectedCategory == SettingsHubCategory.THEME) {
            item {
                SettingsThemeColorsCard(
                    settings = settings,
                    onSettingsChanged = onSettingsChanged,
                    onShowToast = onShowToast
                )
            }
        }

        // Fonts, Cards & Tiny Layout Details
        if (showAll || selectedCategory == SettingsHubCategory.LAYOUT) {
            item {
                SettingsFontAndLayoutCard(
                    settings = settings,
                    onSettingsChanged = onSettingsChanged,
                    onShowToast = onShowToast
                )
            }
        }

        // App Behavior & Daily Details
        if (showAll || selectedCategory == SettingsHubCategory.APP) {
            item {
                SettingsAppBehaviorCard(
                    settings = settings,
                    onSettingsChanged = onSettingsChanged,
                    onShowToast = onShowToast
                )
            }
        }

        // 0. Owner-only permission toggle: allow Nakul into all lines
        if ((showAll || selectedCategory == SettingsHubCategory.SECURITY) && user.isOwner && onToggleNakulFullAccess != null) {
            item {
                SettingsCard(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "નકુલને વધારાની એડમિન પરવાનગી",
                    accent = if (nakulFullAccess) EmeraldDark else CrimsonRed
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                color = if (nakulFullAccess) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (nakulFullAccess) EmeraldGreen.copy(alpha = 0.6f) else CrimsonRed.copy(alpha = 0.5f)
                                )
                            ) {
                                Text(
                                    text = if (nakulFullAccess) "ચાલુ છે ✓" else "બંધ છે",
                                    color = if (nakulFullAccess) EmeraldDark else CrimsonRed,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = if (nakulFullAccess) {
                                    "નકુલ ત્રણેય એકાઉન્ટ અને લાઇન સાથે ડિરેક્ટરી, બિલ, ભાવ અને રિપોર્ટ પણ જોઈ શકશે."
                                } else {
                                    "નકુલ ત્રણેય એકાઉન્ટ/લાઇનમાં લોગિન કરી શકશે, પરંતુ તેના એકાઉન્ટમાં ડિરેક્ટરી, બિલ, ભાવ, રિપોર્ટ બંધ રહેશે."
                                },
                                fontSize = 12.sp,
                                color = SlateText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Switch(
                            checked = nakulFullAccess,
                            onCheckedChange = { onToggleNakulFullAccess() },
                            modifier = Modifier.testTag("settings_nakul_access_switch")
                        )
                    }
                }
            }
        }

        // 1. Language Card (ગુજરાતી / English / हिन्दी)
        if (showAll || selectedCategory == SettingsHubCategory.APP) item {
            SettingsCard(
                icon = Icons.Rounded.Language,
                title = AppStrings.languageHeading(lang),
                accent = RoyalNavy
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguage.entries.forEach { option ->
                        val selected = settings.language == option
                        Button(
                            onClick = {
                                onSettingsChanged(settings.copy(language = option))
                                onShowToast(AppStrings.savedToast(option), false)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) RoyalNavy else Color(0xFFF1F5F9),
                                contentColor = if (selected) Color.White else SlateText
                            ),
                            border = if (selected) BorderStroke(2.dp, AmberGold) else BorderStroke(1.dp, SlateBorder),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("lang_btn_${option.code.lowercase()}")
                        ) {
                            Text(
                                text = option.nativeName,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 2. Wallpaper Card (Built-in presets + Zero-permission Gallery Photo Picker)
        if (showAll || selectedCategory == SettingsHubCategory.WALLPAPER) item {
            SettingsCard(
                icon = Icons.Rounded.Wallpaper,
                title = AppStrings.wallpaperHeading(lang),
                accent = Color(0xFF7C3AED)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WallpaperPreset.entries.forEach { preset ->
                        if (preset == WallpaperPreset.CUSTOM && settings.customWallpaperPath.isBlank()) return@forEach
                        val selected = settings.wallpaperPreset == preset
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(88.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSettingsChanged(settings.copy(wallpaperPreset = preset))
                                    onShowToast(AppStrings.savedToast(lang), false)
                                }
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 84.dp, height = 54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) EmeraldGreen else SlateBorder,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                            ) {
                                WallpaperPreviewFill(preset, settings.customWallpaperPath)
                                if (selected) {
                                    Surface(
                                        color = EmeraldGreen,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(18.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.padding(2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = preset.label(lang),
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (selected) RoyalNavy else SlateText,
                                maxLines = 1
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pick_wallpaper_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(AppStrings.pickGalleryPhoto(lang), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = AppStrings.applyInAppLabel(lang),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateText,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.applyWallpaperInApp,
                        onCheckedChange = {
                            onSettingsChanged(settings.copy(applyWallpaperInApp = it))
                        }
                    )
                }
                if (settings.applyWallpaperInApp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "વોલપેપરની ઝાંખી/ઘાટી અસર",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText
                        )
                        Text(
                            text = "${(settings.wallpaperAlpha * 100).toInt()}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = com.example.ui.theme.effectivePrimaryColor(settings)
                        )
                    }
                    androidx.compose.material3.Slider(
                        value = settings.wallpaperAlpha,
                        onValueChange = { a ->
                            onSettingsChanged(settings.copy(wallpaperAlpha = a.coerceIn(0.05f, 0.60f)))
                        },
                        valueRange = 0.05f..0.60f,
                        modifier = Modifier.testTag("settings_wallpaper_alpha_slider")
                    )
                }
            }
        }

        // 3. Positive Quote & Banner Color Theme
        if (showAll || selectedCategory == SettingsHubCategory.QUOTE) item {
            SettingsCard(
                icon = Icons.Rounded.AutoAwesome,
                title = AppStrings.quoteHeading(lang),
                accent = Color(0xFFD97706)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = AppStrings.showBannerLabel(lang),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateText,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.showQuoteBanner,
                        onCheckedChange = { onSettingsChanged(settings.copy(showQuoteBanner = it)) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = AppStrings.showLoginQuoteLabel(lang),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateText,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.showPositiveOnLogin,
                        onCheckedChange = { onSettingsChanged(settings.copy(showPositiveOnLogin = it)) }
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BannerTheme.entries.forEach { theme ->
                        val selected = settings.bannerTheme == theme
                        Surface(
                            color = Color.Transparent,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                if (selected) 3.dp else 1.dp,
                                if (selected) CrimsonRed else SlateBorder
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable {
                                    onSettingsChanged(settings.copy(bannerTheme = theme))
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(bannerBrush(theme))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = theme.label(lang),
                                    color = if (theme == BannerTheme.ELECTRIC_YELLOW) Color(0xFF090D16) else Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customQuoteDraft,
                    onValueChange = { customQuoteDraft = it },
                    label = { Text(AppStrings.customQuoteLabel(lang), fontSize = 11.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSettingsChanged(settings.copy(customQuote = customQuoteDraft.trim()))
                        onShowToast(AppStrings.savedToast(lang), false)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = SlateText),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(AppStrings.saveQuoteBtn(lang), fontWeight = FontWeight.ExtraBold)
                }

                HorizontalDivider(color = SlateBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = "સ્ક્રીન ઓન થાય ત્યારે આખો સુવિચાર બતાવો",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText
                        )
                        Text(
                            text = "નકુલ, પંકજ અને સંદીપ ત્રણેયમાં 1500+ સુવિચાર — ક્લિક વગર લોક-સ્ક્રીન પર આખો દેખાશે.",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }
                    Switch(
                        checked = screenOnSuvichar,
                        onCheckedChange = { enabled ->
                            screenOnSuvichar = enabled
                            SuvicharManager.setScreenOnEnabled(context, enabled)
                            if (enabled) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    SuvicharScreenOnService.start(context)
                                    SuvicharScreenOnService.postNotification(context)
                                    SuvicharWidgetProvider.updateAll(context)
                                    onShowToast("સ્ક્રીન-ઓન સુવિચાર ચાલુ ✓", false)
                                }
                            } else {
                                SuvicharScreenOnService.stop(context)
                                onShowToast("સ્ક્રીન-ઓન સુવિચાર બંધ", false)
                            }
                        },
                        modifier = Modifier.testTag("settings_screen_on_suvichar_switch")
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission && screenOnSuvichar) {
                    OutlinedButton(
                        onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("નોટિફિકેશન પરવાનગી આપો", fontWeight = FontWeight.Bold, color = CrimsonRed)
                    }
                } else if (screenOnSuvichar) {
                    OutlinedButton(
                        onClick = {
                            val next = SuvicharManager.nextQuote(context, lang)
                            SuvicharScreenOnService.start(context)
                            SuvicharScreenOnService.postNotification(context, next)
                            SuvicharWidgetProvider.updateAll(context, next)
                            onShowToast("નવો આખો સુવિચાર લોક-સ્ક્રીન પર મોકલ્યો ✓", false)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_test_suvichar_button")
                    ) {
                        Text("નવો સુવિચાર લોક-સ્ક્રીન પર જુઓ", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 4. Text / Font Size quick card kept hidden inside Hub (already in Font & Layout card)
        if (false) item {
            SettingsCard(
                icon = Icons.Rounded.FormatSize,
                title = AppStrings.fontSizeHeading(lang),
                accent = EmeraldDark
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FontScaleOption.entries.forEach { opt ->
                        val selected = settings.fontScale == opt
                        Button(
                            onClick = {
                                onSettingsChanged(settings.copy(fontScale = opt))
                                onShowToast(AppStrings.savedToast(lang), false)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) EmeraldGreen else Color(0xFFF1F5F9),
                                contentColor = if (selected) Color.White else SlateText
                            ),
                            border = if (selected) BorderStroke(2.dp, RoyalNavy) else BorderStroke(1.dp, SlateBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(opt.label(lang), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // 4a. Fingerprint Unlock Card (per-staff device biometric login)
        if ((showAll || selectedCategory == SettingsHubCategory.SECURITY) && onSetFingerprintEnabled != null) {
            item {
                SettingsCard(
                    icon = Icons.Rounded.Fingerprint,
                    title = "ફિંગરપ્રિન્ટ લોગિન",
                    accent = Color(0xFF0F766E)
                ) {
                    val statusText = when (biometricStatus) {
                        BiometricAuthHelper.Status.AVAILABLE ->
                            if (fingerprintActive) "ચાલુ છે — આગલી વખતે ફિંગરપ્રિન્ટથી એપ ખોલો"
                            else "ચાલુ કરો એટલે પાસવર્ડ વગર ફિંગરપ્રિન્ટથી એપ ખુલશે"
                        BiometricAuthHelper.Status.NONE_ENROLLED ->
                            "આ ફોનમાં હજુ ફિંગરપ્રિન્ટ સેટ કરેલ નથી (Settings → Security)"
                        BiometricAuthHelper.Status.UNAVAILABLE ->
                            "આ ફોનમાં ફિંગરપ્રિન્ટ સેન્સર ઉપલબ્ધ નથી"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "ફિંગરપ્રિન્ટથી એપ ખોલો",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText
                            )
                            Text(
                                text = statusText,
                                fontSize = 11.sp,
                                color = SlateMuted
                            )
                        }
                        Switch(
                            checked = fingerprintActive,
                            enabled = biometricStatus == BiometricAuthHelper.Status.AVAILABLE || fingerprintActive,
                            onCheckedChange = { enable ->
                                if (!enable) {
                                    onSetFingerprintEnabled(false)
                                    fingerprintActive = false
                                    onShowToast("ફિંગરપ્રિન્ટ લોગિન બંધ કર્યું", false)
                                } else {
                                    val activity = BiometricAuthHelper.findFragmentActivity(context)
                                    if (activity == null) {
                                        onShowToast("ફિંગરપ્રિન્ટ શરૂ થઈ શક્યું નથી", true)
                                    } else {
                                        BiometricAuthHelper.promptFingerprint(
                                            activity = activity,
                                            title = "ફિંગરપ્રિન્ટ ચાલુ કરો",
                                            subtitle = "પુષ્ટિ કરવા તમારી ફિંગરપ્રિન્ટ લગાવો",
                                            negativeButtonText = "રદ કરો",
                                            onSuccess = {
                                                val ok = onSetFingerprintEnabled(true)
                                                if (ok) {
                                                    fingerprintActive = true
                                                    onShowToast("ફિંગરપ્રિન્ટ લોગિન ચાલુ થયું ✓", false)
                                                } else {
                                                    onShowToast("ફિંગરપ્રિન્ટ સેવ થઈ શક્યું નથી", true)
                                                }
                                            },
                                            onError = { msg, isCancel ->
                                                if (!isCancel) onShowToast(msg, true)
                                            }
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.testTag("settings_fingerprint_switch")
                        )
                    }
                }
            }
        }

        // 4b. Change My Password Card (Personal per-staff account)
        if ((showAll || selectedCategory == SettingsHubCategory.SECURITY) && onChangePassword != null) {
            item {
                SettingsCard(
                    icon = Icons.Rounded.Lock,
                    title = "મારો પાસવર્ડ બદલો (${AppConstants.STAFF_NAMES_GU[user.id] ?: user.name})",
                    accent = CrimsonRed
                ) {
                    if (customPwActive) {
                        Surface(
                            color = Color(0xFFECFDF5),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "✓ તમારો પર્સનલ પાસવર્ડ ચાલુ છે",
                                color = EmeraldDark,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                    val visual = if (showPw) VisualTransformation.None else PasswordVisualTransformation()
                    val trailingEye: @Composable () -> Unit = {
                        IconButton(onClick = { showPw = !showPw }) {
                            Icon(
                                imageVector = if (showPw) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "પાસવર્ડ બતાવો/છુપાવો"
                            )
                        }
                    }
                    OutlinedTextField(
                        value = currentPw,
                        onValueChange = { currentPw = it; pwStatusMsg = null },
                        label = { Text("હાલનો પાસવર્ડ", fontSize = 12.sp) },
                        singleLine = true,
                        visualTransformation = visual,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        trailingIcon = trailingEye,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_current_password_input")
                    )
                    OutlinedTextField(
                        value = newPw,
                        onValueChange = { newPw = it; pwStatusMsg = null },
                        label = { Text("નવો પાસવર્ડ (ઓછામાં ઓછા 4 અંક)", fontSize = 12.sp) },
                        singleLine = true,
                        visualTransformation = visual,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_new_password_input")
                    )
                    OutlinedTextField(
                        value = confirmPw,
                        onValueChange = { confirmPw = it; pwStatusMsg = null },
                        label = { Text("ફરીથી નવો પાસવર્ડ", fontSize = 12.sp) },
                        singleLine = true,
                        visualTransformation = visual,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_confirm_password_input")
                    )
                    pwStatusMsg?.let { (msg, isError) ->
                        Text(
                            text = msg,
                            color = if (isError) CrimsonRed else EmeraldDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            val (ok, msg) = onChangePassword(currentPw, newPw, confirmPw)
                            pwStatusMsg = msg to !ok
                            onShowToast(msg, !ok)
                            if (ok) {
                                customPwActive = true
                                currentPw = ""
                                newPw = ""
                                confirmPw = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_change_password_button")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("પાસવર્ડ બદલો", fontWeight = FontWeight.ExtraBold)
                    }
                    if (customPwActive && onResetPassword != null) {
                        OutlinedButton(
                            onClick = {
                                val (ok, msg) = onResetPassword(currentPw)
                                pwStatusMsg = msg to !ok
                                onShowToast(msg, !ok)
                                if (ok) {
                                    customPwActive = false
                                    currentPw = ""
                                    newPw = ""
                                    confirmPw = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_reset_password_button")
                        ) {
                            Text("મૂળ પાસવર્ડ પર પાછા જાઓ", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                    Text(
                        text = "આ પાસવર્ડ ફક્ત તમારા પોતાના એકાઉન્ટ માટે આ ફોનમાં બદલાશે. Google Sheet સિંક આપોઆપ ચાલુ રહેશે.",
                        color = SlateMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // 5. App Actions (Update, Sync, Reset Personal Settings, Logout)
        if (showAll || selectedCategory == SettingsHubCategory.APP) item {
            SettingsCard(
                icon = Icons.Rounded.Sync,
                title = AppStrings.appActionsHeading(lang),
                accent = RoyalNavy
            ) {
                if (isCreator && onManageApprovedEmails != null) {
                    Button(
                        onClick = onManageApprovedEmails,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("manage_approved_emails_button")
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("મંજૂર ઈમેલ (Nakul)", fontWeight = FontWeight.ExtraBold)
                    }
                }
                OutlinedButton(
                    onClick = {
                        onSyncNow()
                        onShowToast("ડેટા સિંક શરૂ થયો...", false)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(AppStrings.syncDataBtn(lang), fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(color = SlateBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onResetSettings()
                            customQuoteDraft = ""
                            onShowToast(AppStrings.savedToast(AppLanguage.GU), false)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(AppStrings.resetSettingsBtn(lang), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Button(
                        onClick = onLogout,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.7f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(AppStrings.logoutBtn(lang), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                }
                if (onSwitchGoogleAccount != null) {
                    OutlinedButton(
                        onClick = onSwitchGoogleAccount,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_switch_google_button")
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Google એકાઉન્ટ બદલો", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 5b. Locked Single WhatsApp Group Card (Editable ONLY by Nakul)
        if (showAll || selectedCategory == SettingsHubCategory.SECURITY) item {
            val activeGroupStatus = if (lockedWhatsAppGroupLink.isNotBlank()) {
                "🔒 ${lockedWhatsAppGroupLabel.ifBlank { "WhatsApp ગ્રુપ" }}"
            } else {
                whatsAppTargetConfig.summaryGu()
            }
            SettingsCard(
                icon = Icons.Rounded.Send,
                title = "🔒 ફક્ત એક જ WhatsApp ગ્રુપ લોક",
                accent = EmeraldDark
            ) {
                Text(
                    text = "હાલનું ગ્રુપ: $activeGroupStatus",
                    color = SlateText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (canEditLockedWhatsAppGroup) {
                        "ફક્ત નકુલ જ આ ગ્રુપ સિલેક્ટ કે બદલી શકે છે. અહીં લોક કરેલા એક જ ગ્રુપમાં બધાના ફોનમાંથી મેસેજ જશે."
                    } else {
                        "🔒 ફક્ત નકુલ જ WhatsApp ગ્રુપ સિલેક્ટ કે બદલી શકે છે. તમારા બધા મેસેજ ફક્ત આ જ ગ્રુપમાં જશે."
                    },
                    color = SlateMuted,
                    fontSize = 11.sp
                )
                Surface(
                    color = if (autoSelectOn) Color(0xFFECFDF5) else Color(0xFFFFFBEB),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (autoSelectOn) EmeraldGreen.copy(alpha = 0.5f) else Color(0xFFD97706).copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (autoSelectOn) {
                                "✓ ઓટો ગ્રુપ સિલેક્ટ ચાલુ છે (અન્ય ગ્રુપમાં નહીં જાય)"
                            } else {
                                "⚠️ ઓટો ગ્રુપ સિલેક્ટ બંધ છે — આ ફોનમાં એકવાર ચાલુ કરો"
                            },
                            color = if (autoSelectOn) EmeraldDark else Color(0xFF92400E),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!autoSelectOn) {
                            OutlinedButton(
                                onClick = { com.example.whatsapp.WhatsAppAutoSelectState.openAccessibilitySettings(context) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_enable_auto_select_button")
                            ) {
                                Text(
                                    text = "ઓટો ગ્રુપ સિલેક્ટ ચાલુ કરો",
                                    color = Color(0xFF92400E),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
                if (canEditLockedWhatsAppGroup) {
                    Button(
                        onClick = { showWhatsAppTargetDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_whatsapp_target_button")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("એક WhatsApp ગ્રુપ લોક કરો", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showWhatsAppTargetDialog && canEditLockedWhatsAppGroup) {
        WhatsAppTargetDialog(
            initialGroupLink = lockedWhatsAppGroupLink,
            initialGroupLabel = lockedWhatsAppGroupLabel,
            onDismiss = { showWhatsAppTargetDialog = false },
            onSaved = { updated ->
                whatsAppTargetConfig = updated
                showWhatsAppTargetDialog = false
            },
            onSaveLockedGroup = onSaveLockedWhatsAppGroup,
            onShowToast = onShowToast
        )
    }
}

@Composable
private fun SettingsCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    accent: Color,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val activeSettings = com.example.ui.LocalAppSettings.current
    val isDark = activeSettings.themeMode == com.example.data.AppThemeMode.DARK
    Card(
        shape = RoundedCornerShape(activeSettings.cardCornerStyle.radiusDp.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = activeSettings.cardElevationLevel.elevationDp.dp
        ),
        colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.cardBgColor(activeSettings)),
        border = BorderStroke(1.2.dp, if (isDark) Color(0xFF334155) else SlateBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = title,
                    color = if (isDark) Color.White else accent,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
            }
            content()
        }
    }
}

@Composable
fun WallpaperBackgroundLayer(
    preset: WallpaperPreset,
    customPath: String,
    alpha: Float = 1f,
    modifier: Modifier = Modifier
) {
    when {
        preset == WallpaperPreset.CUSTOM && customPath.isNotBlank() && File(customPath).exists() -> {
            AsyncImage(
                model = File(customPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = alpha,
                modifier = modifier
            )
        }
        preset == WallpaperPreset.SUNRISE -> {
            AsyncImage(
                model = R.drawable.img_login_wallpaper_1798257972257,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = alpha,
                modifier = modifier
            )
        }
        else -> {
            Box(
                modifier = modifier.background(wallpaperBrush(preset, alpha))
            )
        }
    }
}

@Composable
private fun WallpaperPreviewFill(preset: WallpaperPreset, customPath: String) {
    WallpaperBackgroundLayer(
        preset = preset,
        customPath = customPath,
        modifier = Modifier.fillMaxSize()
    )
}

fun wallpaperBrush(preset: WallpaperPreset, alpha: Float = 1f): Brush = when (preset) {
    WallpaperPreset.ROYAL_BLUE -> Brush.verticalGradient(
        listOf(
            Color(0xFF0F172A).copy(alpha = alpha),
            Color(0xFF1D4ED8).copy(alpha = alpha),
            Color(0xFF38BDF8).copy(alpha = alpha)
        )
    )
    WallpaperPreset.SUNSET_GOLD -> Brush.verticalGradient(
        listOf(
            Color(0xFF7C2D12).copy(alpha = alpha),
            Color(0xFFEA580C).copy(alpha = alpha),
            Color(0xFFFACC15).copy(alpha = alpha)
        )
    )
    WallpaperPreset.EMERALD_MINT -> Brush.verticalGradient(
        listOf(
            Color(0xFF064E3B).copy(alpha = alpha),
            Color(0xFF059669).copy(alpha = alpha),
            Color(0xFF6EE7B7).copy(alpha = alpha)
        )
    )
    WallpaperPreset.DARK_SLATE -> Brush.verticalGradient(
        listOf(
            Color(0xFF020617).copy(alpha = alpha),
            Color(0xFF1E293B).copy(alpha = alpha),
            Color(0xFF334155).copy(alpha = alpha)
        )
    )
    else -> Brush.verticalGradient(
        listOf(
            Color(0xFF1E3A8A).copy(alpha = alpha),
            Color(0xFF3B82F6).copy(alpha = alpha)
        )
    )
}

fun bannerBrush(theme: BannerTheme): Brush = when (theme) {
    BannerTheme.ELECTRIC_YELLOW -> Brush.horizontalGradient(
        listOf(Color(0xFFFFEA00), Color(0xFFFFF176), Color(0xFFFFC400))
    )
    BannerTheme.RAINBOW -> Brush.horizontalGradient(RichRainbowColors)
    BannerTheme.EMERALD -> Brush.horizontalGradient(
        listOf(Color(0xFF047857), Color(0xFF10B981), Color(0xFF059669))
    )
    BannerTheme.ROYAL_NAVY -> Brush.horizontalGradient(
        listOf(Color(0xFF0F172A), Color(0xFF1D4ED8), Color(0xFF2563EB))
    )
    BannerTheme.SUNSET -> Brush.horizontalGradient(
        listOf(Color(0xFFC2410C), Color(0xFFF97316), Color(0xFFEAB308))
    )
    BannerTheme.BERRY -> Brush.horizontalGradient(
        listOf(Color(0xFF9D174D), Color(0xFFDB2777), Color(0xFFF472B6))
    )
    BannerTheme.TEAL -> Brush.horizontalGradient(
        listOf(Color(0xFF115E59), Color(0xFF0F766E), Color(0xFF14B8A6))
    )
}
