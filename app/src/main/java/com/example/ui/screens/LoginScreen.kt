package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppConstants
import com.example.data.BannerTheme
import com.example.data.BiometricAuthHelper
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PersonalPasswordStore
import com.example.data.PersonalSettingsStore
import com.example.data.SuvicharManager
import com.example.suvichar.SuvicharWidgetProvider
import com.example.ui.AppStrings
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RichRainbowColors
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.staffBgColor

internal val PositiveMorningQuotes = listOf(
    "દરેક નવી સવાર નવી સફળતા અને ખુશીઓ લઈને આવે છે! 🌅",
    "મહેનત અને પ્રામાણિકતા ક્યારેય વ્યર્થ નથી જતી. ✨",
    "આજનો દિવસ તમારા માટે શ્રેષ્ઠ અને શુભ રહે! 🙏",
    "નાની શરૂઆતથી જ મોટી સફળતા મળે છે. આગળ વધતા રહો! 🚀",
    "સકારાત્મક વિચાર એ સફળ દિવસની સાચી ચાવી છે. ☀️",
    "સમયસરનું કામ અને મીઠી વાણી હંમેશા જીત અપાવે છે. 🌿",
    "વિશ્વાસ રાખો, આજે કંઈક સુંદર બનવાનું છે! 💫",
    "દરેક સવારે એક નવી તક તમારી રાહ જુએ છે. 🌻"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    isLoading: Boolean,
    errorMessage: String,
    allowAccountSwitch: Boolean = false,
    onLogin: (userId: String, password: String) -> Unit,
    onFingerprintLogin: (userId: String) -> Unit = {},
    onOpenUpdate: () -> Unit = {}
) {
    val context = LocalContext.current
    val savedStaffId = remember { PersonalPasswordStore.getLastStaffId(context) }
    val nakulMultiEnabled = remember { PersonalPasswordStore.isNakulMultiAccountEnabled(context) }
    val canSwitchAccounts = allowAccountSwitch || savedStaffId == "STAFF03" || nakulMultiEnabled
    val defaultAccount = remember(savedStaffId) {
        AppConstants.STAFF_ACCOUNTS.firstOrNull { it.id == savedStaffId }
            ?: AppConstants.STAFF_ACCOUNTS.first()
    }
    val hasLockedStaff = !canSwitchAccounts && savedStaffId != null && AppConstants.STAFF_ACCOUNTS.any { it.id == savedStaffId }
    var selectedAccount by remember { mutableStateOf(defaultAccount) }
    var expanded by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var bioError by remember { mutableStateOf("") }
    var autoBioPrompted by remember { mutableStateOf(false) }

    val biometricAvailable = remember { BiometricAuthHelper.canUseBiometric(context) }
    val fingerprintEnabledForSelected = remember(selectedAccount.id) {
        PersonalPasswordStore.isFingerprintEnabled(context, selectedAccount.id)
    }

    fun triggerFingerprint(userId: String) {
        val activity = BiometricAuthHelper.findFragmentActivity(context)
        if (activity == null) {
            bioError = "આ ફોનમાં ફિંગરપ્રિન્ટ સપોર્ટ ઉપલબ્ધ નથી."
            return
        }
        bioError = ""
        val staffGu = AppConstants.STAFF_NAMES_GU[userId] ?: userId
        BiometricAuthHelper.promptFingerprint(
            activity = activity,
            title = "PREET NEWS PAPER",
            subtitle = "$staffGu · ફિંગરપ્રિન્ટથી ખોલો",
            negativeButtonText = "પાસવર્ડ વાપરો",
            onSuccess = { onFingerprintLogin(userId) },
            onError = { msg, isCancel ->
                if (!isCancel) bioError = msg
            }
        )
    }

    LaunchedEffect(biometricAvailable, defaultAccount.id) {
        if (!autoBioPrompted && biometricAvailable && !isLoading &&
            PersonalPasswordStore.isFingerprintEnabled(context, defaultAccount.id)
        ) {
            autoBioPrompted = true
            triggerFingerprint(defaultAccount.id)
        }
    }

    // Each staff member sees their own personal wallpaper, language & quote
    val personalSettings = remember(selectedAccount.id) {
        PersonalSettingsStore.load(context, selectedAccount.id)
    }
    val lang = personalSettings.language
    val liveQuote by SuvicharManager.currentQuoteFlow.collectAsStateWithLifecycle()
    LaunchedEffect(lang) {
        SuvicharManager.ensureInitialized(context, lang)
    }
    var quoteOverridden by remember(personalSettings.customQuote) { mutableStateOf(false) }
    val quote = if (personalSettings.customQuote.isNotBlank() && !quoteOverridden) {
        personalSettings.customQuote
    } else {
        liveQuote.ifBlank { SuvicharManager.getCurrentQuote(context, lang) }
    }
    val previewIcon = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_launcher_art_v2_1798257973446)
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen personal wallpaper loaded per staff member
        WallpaperBackgroundLayer(
            preset = personalSettings.wallpaperPreset,
            customPath = personalSettings.customWallpaperPath,
            modifier = Modifier.fillMaxSize()
        )
        // Soft readability gradient scrim over wallpaper
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A192F).copy(alpha = 0.58f),
                            Color(0xFF0A192F).copy(alpha = 0.34f),
                            Color(0xFF0A192F).copy(alpha = 0.70f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Updated glossy app icon photo
                AsyncImage(
                    model = R.drawable.ic_launcher_art_v2_1798257973446,
                    contentDescription = stringResource(R.string.cd_app_logo),
                    placeholder = previewIcon,
                    error = previewIcon,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(22.dp))
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Welcome to\nPREET NEWS PAPER",
                    color = Color.White,
                    fontSize = 26.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.displaySmall.copy(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.55f),
                            offset = Offset(0f, 3f),
                            blurRadius = 8f
                        )
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = AppStrings.welcomeSubtitle(lang),
                    color = Color.White.copy(alpha = 0.96f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )

                if (personalSettings.showPositiveOnLogin) {
                    Spacer(modifier = Modifier.height(12.dp))

                    // Eye-catching personal positive motivational quote shown on every app open
                    val isLightBanner = personalSettings.bannerTheme == BannerTheme.ELECTRIC_YELLOW
                    Surface(
                        onClick = {
                            val next = SuvicharManager.nextQuote(context, lang)
                            SuvicharWidgetProvider.updateAll(context, next)
                            quoteOverridden = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        border = BorderStroke(2.dp, CrimsonRed),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bannerBrush(personalSettings.bannerTheme))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (isLightBanner) CrimsonRed else Color(0xFFFFEA00),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = quote,
                                color = if (isLightBanner) Color(0xFF0F172A) else Color.White,
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.96f),
                    shadowElevation = 12.dp
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "PREET NEWS PAPER",
                            color = RoyalNavy,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        if (hasLockedStaff) {
                            val pillColor = staffBgColor(selectedAccount.id)
                            val staffGu = AppConstants.STAFF_NAMES_GU[selectedAccount.id] ?: selectedAccount.name
                            val lineGu = selectedAccount.line?.let { AppConstants.LINE_SHORT_GU[it] ?: it }
                            Surface(
                                color = pillColor,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .testTag("login_locked_staff_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "👤 $staffGu",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    if (lineGu != null) {
                                        Text(
                                            text = lineGu,
                                            color = Color.White.copy(alpha = 0.92f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        } else {
                            // First login on a new device, or Nakul's multi-account login across all 3 accounts
                            if (canSwitchAccounts && savedStaffId != null) {
                                Surface(
                                    color = Color(0xFFECFDF5),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_multi_account_badge")
                                ) {
                                    Text(
                                        text = "🔓 નકુલ · ત્રણેય એકાઉન્ટમાં લોગિન કરો",
                                        color = Color(0xFF065F46),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            ExposedDropdownMenuBox(
                                expanded = expanded,
                                onExpandedChange = { expanded = !expanded }
                            ) {
                                OutlinedTextField(
                                    value = AppConstants.STAFF_NAMES_GU[selectedAccount.id] ?: selectedAccount.name,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(AppStrings.selectStaffLabel(lang)) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(staffBgColor(selectedAccount.id))
                                        )
                                    },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                        .testTag("login_staff_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = expanded,
                                    onDismissRequest = { expanded = false }
                                ) {
                                    AppConstants.STAFF_ACCOUNTS.forEach { acc ->
                                        val pillColor = staffBgColor(acc.id)
                                        val labelGu = AppConstants.STAFF_NAMES_GU[acc.id] ?: acc.name
                                        DropdownMenuItem(
                                            text = {
                                                Surface(
                                                    color = pillColor,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = labelGu,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 14.sp,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                    )
                                                }
                                            },
                                            onClick = {
                                                if (selectedAccount.id != acc.id) {
                                                    password = ""
                                                    bioError = ""
                                                }
                                                selectedAccount = acc
                                                expanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AppConstants.STAFF_ACCOUNTS.forEach { acc ->
                                    val isSel = acc.id == selectedAccount.id
                                    val bg = staffBgColor(acc.id)
                                    Surface(
                                        color = if (isSel) bg else bg.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = if (isSel) BorderStroke(2.dp, Color(0xFF0F172A)) else null,
                                        onClick = {
                                            if (selectedAccount.id != acc.id) {
                                                password = ""
                                                bioError = ""
                                            }
                                            selectedAccount = acc
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("login_staff_btn_${acc.id.lowercase()}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = AppConstants.STAFF_NAMES_GU[acc.id] ?: acc.name,
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(AppStrings.passwordLabel(lang)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (!isLoading) onLogin(selectedAccount.id, password)
                                }
                            ),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = stringResource(R.string.cd_lock)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_password_input")
                        )

                        Button(
                            onClick = { onLogin(selectedAccount.id, password) },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent
                            ),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.horizontalGradient(RichRainbowColors))
                                .testTag("login_submit_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = AppStrings.openBtn(lang),
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        if (biometricAvailable && fingerprintEnabledForSelected) {
                            Button(
                                onClick = { triggerFingerprint(selectedAccount.id) },
                                enabled = !isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("login_fingerprint_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = "ફિંગરપ્રિન્ટથી ખોલો",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ફિંગરપ્રિન્ટથી ખોલો",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        if (selectedAccount.id == "STAFF03" || canSwitchAccounts) {
                            Button(
                                onClick = onOpenUpdate,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("login_update_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = AppStrings.updateBtn(lang),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = AppStrings.updateBtn(lang),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        val shownError = errorMessage.ifBlank { bioError }
                        if (shownError.isNotBlank()) {
                            Text(
                                text = shownError,
                                color = CrimsonRed,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "સંસ્કરણ ${AppConstants.APP_VERSION}",
                                color = SlateMuted,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
