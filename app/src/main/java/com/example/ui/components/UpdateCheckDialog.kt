package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.AppUpdater
import com.example.data.UpdateCheckResult
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import kotlinx.coroutines.launch

@Composable
fun UpdateCheckDialog(
    onDismiss: () -> Unit,
    onSyncDataNow: () -> Unit,
    onShowToast: (String, Boolean) -> Unit,
    onSaveTargetCloud: (suspend (String) -> Result<Unit>)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isChecking by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var targetInput by remember { mutableStateOf(AppUpdater.getSavedTarget(context)) }

    fun runCheck() {
        isChecking = true
        result = null
        scope.launch {
            result = AppUpdater.checkLatestUpdate(context)
            isChecking = false
        }
    }

    LaunchedEffect(Unit) {
        runCheck()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = EmeraldDark,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "એપ અપડેટ",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = RoyalNavy
                    )
                    Text(
                        text = "હાલનું વર્ઝન: v${BuildConfig.VERSION_NAME}",
                        fontSize = 11.sp,
                        color = SlateMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Status card
                when {
                    isChecking -> {
                        Surface(
                            color = Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = RoyalNavy,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "નવું અપડેટ ચેક થઈ રહ્યું છે...",
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalNavy,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    result is UpdateCheckResult.Found -> {
                        val found = result as UpdateCheckResult.Found
                        val hasNewer = found.tagName == "ડાયરેક્ટ લિંક" ||
                            AppUpdater.isNewerVersion(found.tagName, BuildConfig.VERSION_NAME)
                        if (!hasNewer) {
                            Surface(
                                color = Color(0xFFEFF6FF),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, RoyalNavy.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "✅ તમારી એપ અપ-ટૂ-ડેટ છે!",
                                        color = RoyalNavy,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "હાલનું વર્ઝન (v${BuildConfig.VERSION_NAME}) જ લેટેસ્ટ છે. કોઈ નવું અપડેટ બાકી નથી.",
                                        color = SlateMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        } else {
                            Surface(
                                color = Color(0xFFECFDF5),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, EmeraldGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "✅ નવું અપડેટ ઉપલબ્ધ છે!",
                                        color = EmeraldDark,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = buildString {
                                            append("વર્ઝન: ${found.tagName}")
                                            if (found.publishedDate.isNotBlank()) {
                                                append(" · ${found.publishedDate}")
                                            }
                                        },
                                        color = SlateText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "નીચે બટન દબાવો — GitHub ખોલ્યા વગર સીધી APK ડાઉનલોડ થઈ જશે.",
                                        color = SlateMuted,
                                        fontSize = 11.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Button(
                                        onClick = {
                                            AppUpdater.markTagHandled(context, found.tagName)
                                            val ok = AppUpdater.openDownloadUrl(context, found.downloadUrl)
                                            if (!ok) {
                                                onShowToast("ડાઉનલોડ લિંક ખુલી શકી નથી", true)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("download_apk_update_button")
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("APK ડાઉનલોડ કરો", fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }

                    result is UpdateCheckResult.NotFound -> {
                        val msg = (result as UpdateCheckResult.NotFound).message
                        Surface(
                            color = AmberSoft,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, AmberGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                color = Color(0xFF78350F),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    result is UpdateCheckResult.Error -> {
                        val msg = (result as UpdateCheckResult.Error).message
                        Surface(
                            color = Color(0xFFFEF2F2),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CrimsonRed),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                color = CrimsonRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // Quick actions: Re-check + Live Data Sync
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { runCheck() },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ફરી ચેક", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onSyncDataNow()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ડેટા સિંક", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = SlateBorder)

                // Repo/URL settings toggle
                TextButton(
                    onClick = { showSettings = !showSettings },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showSettings) "અપડેટ લિંક છુપાવો" else "અપડેટ લિંક / રિપોઝિટરી સેટ કરો",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = RoyalNavy
                    )
                }

                if (showSettings) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = targetInput,
                            onValueChange = { targetInput = it },
                            label = { Text("GitHub (owner/repo) અથવા https:// APK લિંક", fontSize = 11.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (AppUpdater.saveTarget(context, targetInput)) {
                                    val savedSlug = AppUpdater.getSavedTarget(context)
                                    scope.launch {
                                        val cloudRes = onSaveTargetCloud?.invoke(savedSlug)
                                        if (cloudRes == null || cloudRes.isSuccess) {
                                            onShowToast("અપડેટ લિંક બધા ફોન માટે સેવ થઈ ગઈ ✅", false)
                                        } else {
                                            onShowToast("અહીં સેવ થઈ (ક્લાઉડ સિંક નિષ્ફળ)", true)
                                        }
                                        showSettings = false
                                        runCheck()
                                    }
                                } else {
                                    onShowToast("માન્ય owner/repo અથવા https:// લિંક નાખો", true)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = SlateText),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("લિંક સેવ કરો અને ચેક કરો", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("બંધ કરો", fontWeight = FontWeight.Bold)
            }
        }
    )
}

/**
 * Automatic 1-tap update prompt shown to every approved staff member
 * only when a newer release APK is available on the shared update source.
 */
@Composable
fun AutoUpdatePromptDialog(
    update: UpdateCheckResult.Found,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onLater,
        containerColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = EmeraldDark,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = "નવું અપડેટ આવ્યું છે!",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = RoyalNavy
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = Color(0xFFECFDF5),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, EmeraldGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = buildString {
                                append("નવું વર્ઝન: ${update.tagName}")
                                if (update.publishedDate.isNotBlank()) {
                                    append(" · ${update.publishedDate}")
                                }
                            },
                            color = EmeraldDark,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp
                        )
                        Text(
                            text = "હાલનું વર્ઝન: v${BuildConfig.VERSION_NAME}",
                            color = SlateMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = "નીચે 'અપડેટ કરો' દબાવો — જૂની એપ અનઇન્સ્ટોલ કર્યા વગર સીધી અપડેટ થઈ જશે. તમારું લોગિન અને ડેટા સલામત રહેશે.",
                    color = SlateText,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateNow,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("auto_update_now_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("અપડેટ કરો", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onLater,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("auto_update_later_button")
            ) {
                Text("પછી", fontWeight = FontWeight.Bold, color = SlateMuted)
            }
        }
    )
}

/**
 * Eye-catching clickable banner pinned at the very top of the screen
 * whenever a newer APK release is available.
 */
@Composable
fun TopUpdateAvailableBanner(
    update: UpdateCheckResult.Found,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = EmeraldDark,
        border = BorderStroke(2.dp, AmberGold),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("top_update_available_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = "નવું અપડેટ",
                tint = AmberGold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "નવું અપડેટ આવ્યું છે (${update.tagName}) — અહીં ક્લિક કરીને અપડેટ કરો",
                color = Color.White,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                color = AmberGold,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "અપડેટ",
                    color = SlateText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Mandatory full-screen update gate.
 * Shown whenever a genuinely newer APK version exists; cannot be dismissed
 * or bypassed with the Back button until the new version is installed.
 */
@Composable
fun ForceUpdateScreen(
    update: UpdateCheckResult.Found,
    isRechecking: Boolean,
    onUpdateNow: () -> Unit,
    onRecheck: () -> Unit
) {
    androidx.activity.compose.BackHandler(enabled = true) {
        // Intentionally blocked until user installs the required update.
    }

    Surface(
        color = RoyalNavy,
        modifier = Modifier
            .fillMaxWidth()
            .then(Modifier.fillMaxSize())
            .testTag("force_update_screen")
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .verticalScroll(androidx.compose.foundation.rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = EmeraldGreen.copy(alpha = 0.2f),
                    shape = androidx.compose.foundation.shape.CircleShape,
                    border = BorderStroke(2.dp, AmberGold),
                    modifier = Modifier.size(88.dp)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = "અપડેટ જરૂરી છે",
                            tint = AmberGold,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "PREET NEWS PAPER",
                    color = AmberGold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "નવું અપડેટ જરૂરી છે!",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = Color(0xFFECFDF5),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, EmeraldGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = buildString {
                                        append("નવું વર્ઝન: ${update.tagName}")
                                        if (update.publishedDate.isNotBlank()) {
                                            append(" · ${update.publishedDate}")
                                        }
                                    },
                                    color = EmeraldDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "તમારું હાલનું વર્ઝન: v${BuildConfig.VERSION_NAME}",
                                    color = SlateMuted,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Text(
                            text = "એપમાં નવો ફેરફાર આવ્યો છે. જ્યાં સુધી તમે અપડેટ નહીં કરો ત્યાં સુધી એપ શરૂ થશે નહીં.\n\nતમારું લોગિન અને બધો ડેટા સલામત રહેશે.",
                            color = SlateText,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )

                        Button(
                            onClick = onUpdateNow,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("force_update_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "હમણાં અપડેટ કરો",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp
                            )
                        }

                        OutlinedButton(
                            onClick = onRecheck,
                            enabled = !isRechecking,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("force_update_recheck_button")
                        ) {
                            if (isRechecking) {
                                CircularProgressIndicator(
                                    color = RoyalNavy,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ચેક થઈ રહ્યું છે...", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ફરીથી ચેક કરો", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen blocker shown while a new APK build / update is actively running on GitHub Actions.
 * Prevents opening the app or making any entries until the build finishes and the latest update is installed.
 */
@Composable
fun BuildInProgressBlockScreen(
    build: com.example.data.BuildInProgress,
    isRechecking: Boolean,
    onRecheck: () -> Unit
) {
    androidx.activity.compose.BackHandler(enabled = true) {
        // Intentionally blocked while update/build is in progress.
    }

    Surface(
        color = RoyalNavy,
        modifier = Modifier
            .fillMaxSize()
            .testTag("build_in_progress_block_screen")
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .verticalScroll(androidx.compose.foundation.rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = AmberGold.copy(alpha = 0.2f),
                    shape = androidx.compose.foundation.shape.CircleShape,
                    border = BorderStroke(2.dp, AmberGold),
                    modifier = Modifier.size(88.dp)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = AmberGold,
                            strokeWidth = 4.dp,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "PREET NEWS PAPER",
                    color = AmberGold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "એપ અપડેટ / બિલ્ડ ચાલુ છે",
                    color = Color.White,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = Color(0xFFFFFBEB),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, Color(0xFFD97706)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "⏳ ${build.runName.ifBlank { "નવું APK બિલ્ડ થઈ રહ્યું છે" }}",
                                    color = Color(0xFF92400E),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Text(
                                    text = "સ્થિતિ: ${build.status}",
                                    color = SlateMuted,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        Text(
                            text = "હાલમાં એપ અપડેટ / બિલ્ડ થઈ રહી છે.\n\nઆ સમય દરમિયાન કોઈ પણ પ્રકારની એન્ટ્રી કરી શકાશે નહીં અને એપ ખુલશે નહીં.\n\nબિલ્ડ પૂરું થાય એટલે અહીંથી જ સીધું નવું અપડેટ ડાઉનલોડ કરવાનો વિકલ્પ આવી જશે.",
                            color = SlateText,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )

                        OutlinedButton(
                            onClick = onRecheck,
                            enabled = !isRechecking,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("build_block_recheck_button")
                        ) {
                            if (isRechecking) {
                                CircularProgressIndicator(
                                    color = RoyalNavy,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ચેક થઈ રહ્યું છે...", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "ફરીથી ચેક કરો",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ફરીથી ચેક કરો", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

