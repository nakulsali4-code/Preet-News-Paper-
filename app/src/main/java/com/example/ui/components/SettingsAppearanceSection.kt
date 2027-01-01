package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppAccentTheme
import com.example.data.AppThemeMode
import com.example.data.BannerTheme
import com.example.data.BottomBarStyle
import com.example.data.CardCornerStyle
import com.example.data.CardElevationLevel
import com.example.data.DateDisplayFormat
import com.example.data.FontScaleOption
import com.example.data.HeaderStyle
import com.example.data.StartScreenTab
import com.example.data.UserAccount
import com.example.data.UserSettings
import com.example.ui.AppStrings
import com.example.ui.screens.bannerBrush
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.ui.theme.bottomBarContainerColor
import com.example.ui.theme.bottomBarIndicatorColor
import com.example.ui.theme.bottomBarSelectedColor
import com.example.ui.theme.bottomBarUnselectedColor
import com.example.ui.theme.cardBgColor
import com.example.ui.theme.effectivePrimaryColor
import com.example.ui.theme.headerBrush
import com.example.ui.theme.scaffoldBgColor
import kotlin.math.roundToInt

/**
 * Live mini-preview at the top of the Settings Hub so staff see EVERY color, header,
 * corner, shadow, font scale, and bottom bar tweak immediately before leaving Settings.
 */
@Composable
fun SettingsLivePreviewCard(
    user: UserAccount,
    settings: UserSettings,
    sampleQuote: String
) {
    val accent = effectivePrimaryColor(settings)
    val bgCol = scaffoldBgColor(settings)
    val cardCol = cardBgColor(settings)
    val textCol = if (settings.themeMode == AppThemeMode.DARK) Color(0xFFF1F5F9) else SlateText
    val corner = settings.cardCornerStyle.radiusDp.dp
    val elev = settings.cardElevationLevel.elevationDp.dp
    val quoteYellow = settings.bannerTheme == BannerTheme.ELECTRIC_YELLOW

    Card(
        shape = RoundedCornerShape(corner),
        elevation = CardDefaults.cardElevation(defaultElevation = elev),
        colors = CardDefaults.cardColors(containerColor = bgCol),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_live_preview_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Mini top header preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBrush(settings))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (settings.showHeaderLogo) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.9f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Newspaper,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Text(
                        text = "PREET NEWS PAPER",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (settings.showHeaderTabBadge) {
                        Surface(
                            color = Color.White.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = AppStrings.tabLabel(
                                    com.example.ui.AppTab.DASHBOARD,
                                    settings.language
                                ),
                                color = accent,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (settings.showHeaderLineBadge) {
                        Surface(color = AmberGold, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = user.name.take(8),
                                color = SlateText,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            // Mini quote banner preview
            if (settings.showQuoteBanner) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bannerBrush(settings.bannerTheme))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (settings.showQuoteStars) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (quoteYellow) CrimsonRed else Color(0xFFFFEA00),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = sampleQuote.ifBlank { "આજનો દિવસ શુભ રહે" },
                        color = if (quoteYellow) Color(0xFF090D16) else Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Mini content card preview
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (settings.compactSpacing) 8.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (settings.compactSpacing) 4.dp else 6.dp)
            ) {
                Surface(
                    color = cardCol,
                    shape = RoundedCornerShape(corner),
                    shadowElevation = elev,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "લાઇવ પ્રીવ્યૂ · ${settings.themeMode.label(settings.language)}",
                                color = textCol,
                                fontSize = 11.5.sp,
                                fontWeight = if (settings.boldTextMode) FontWeight.ExtraBold else FontWeight.Bold
                            )
                            Text(
                                text = "તારીખ: ${settings.dateDisplayFormat.example} · ફોન્ટ ${(settings.effectiveFontScale() * 100).roundToInt()}%",
                                color = if (settings.themeMode == AppThemeMode.DARK) Color(0xFF94A3B8) else SlateMuted,
                                fontSize = 10.sp,
                                fontWeight = if (settings.boldTextMode) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                        Surface(color = accent, shape = RoundedCornerShape(corner / 2)) {
                            Text(
                                text = "બટન",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Mini bottom bar preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bottomBarContainerColor(settings))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("ડેશબોર્ડ", "એન્ટ્રી", "બિલ").forEachIndexed { idx, lbl ->
                    val sel = idx == 0
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) bottomBarIndicatorColor(settings) else Color.Transparent)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (idx == 0) Icons.Rounded.Dashboard else Icons.Rounded.Newspaper,
                            contentDescription = null,
                            tint = if (sel) bottomBarSelectedColor(settings) else bottomBarUnselectedColor(settings),
                            modifier = Modifier.size(13.dp)
                        )
                        if (settings.showNavLabels) {
                            Text(
                                text = lbl,
                                color = if (sel) bottomBarSelectedColor(settings) else bottomBarUnselectedColor(settings),
                                fontSize = 9.sp,
                                fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsThemeColorsCard(
    settings: UserSettings,
    onSettingsChanged: (UserSettings) -> Unit,
    onShowToast: (String, Boolean) -> Unit
) {
    val lang = settings.language
    val accent = effectivePrimaryColor(settings)

    HubSectionCard(
        icon = Icons.Rounded.Palette,
        title = "આખી એપના રંગ અને થીમ",
        accent = accent,
        settings = settings
    ) {
        // 1. Light / Soft Cream / Dark Mode
        Text(
            text = "સ્ક્રીન મોડ (Light / Cream / Dark)",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (settings.themeMode == AppThemeMode.DARK) Color(0xFFE2E8F0) else SlateText
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppThemeMode.entries.forEach { mode ->
                val selected = settings.themeMode == mode
                Button(
                    onClick = {
                        onSettingsChanged(settings.copy(themeMode = mode))
                        onShowToast("${mode.label(lang)} ચાલુ ✓", false)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) accent else Color(0xFFF1F5F9),
                        contentColor = if (selected) Color.White else SlateText
                    ),
                    border = if (selected) BorderStroke(2.dp, AmberGold) else BorderStroke(1.dp, SlateBorder),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("theme_mode_${mode.id.lowercase()}")
                ) {
                    Text(
                        text = mode.label(lang),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))

        // 2. App Accent Theme Presets
        Text(
            text = "એપનો મુખ્ય રંગ (Accent Color)",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (settings.themeMode == AppThemeMode.DARK) Color(0xFFE2E8F0) else SlateText
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            AppAccentTheme.entries.filter { it != AppAccentTheme.CUSTOM }.forEach { preset ->
                val selected = settings.accentTheme == preset
                val chipCol = Color(preset.colorLong)
                Surface(
                    color = chipCol,
                    shape = RoundedCornerShape(10.dp),
                    border = if (selected) BorderStroke(2.5.dp, AmberGold) else BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable {
                            onSettingsChanged(
                                settings.copy(
                                    accentTheme = preset,
                                    customPrimaryHex = preset.colorLong
                                )
                            )
                            onShowToast("રંગ: ${preset.label(lang)} ✓", false)
                        }
                        .testTag("accent_${preset.id.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = preset.label(lang),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // 3. 18 Custom Color Swatches
        Text(
            text = "તમારો મનપસંદ રંગ પસંદ કરો (18 કલર)",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (settings.themeMode == AppThemeMode.DARK) Color(0xFFCBD5E1) else SlateMuted
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            AppAccentTheme.CUSTOM_SWATCHES.forEach { hex ->
                val isSelected = settings.effectiveAccentHex() == hex
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) AmberGold else Color.White,
                            shape = CircleShape
                        )
                        .clickable {
                            onSettingsChanged(
                                settings.copy(
                                    accentTheme = AppAccentTheme.CUSTOM,
                                    customPrimaryHex = hex
                                )
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "પસંદ કરેલ રંગ",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))

        // 4. Header Bar Gradient Style
        Text(
            text = "ઉપરની હેડર પટ્ટીનો રંગ",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (settings.themeMode == AppThemeMode.DARK) Color(0xFFE2E8F0) else SlateText
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HeaderStyle.entries.forEach { style ->
                val selected = settings.headerStyle == style
                val previewSettings = settings.copy(headerStyle = style)
                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    border = if (selected) BorderStroke(2.5.dp, AmberGold) else BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable {
                            onSettingsChanged(settings.copy(headerStyle = style))
                            onShowToast("હેડર: ${style.label(lang)} ✓", false)
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .background(headerBrush(previewSettings))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = style.label(lang),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))

        // 5. Bottom Navigation Bar Style
        Text(
            text = "નીચેના મેનૂ બારનો રંગ",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (settings.themeMode == AppThemeMode.DARK) Color(0xFFE2E8F0) else SlateText
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            BottomBarStyle.entries.forEach { style ->
                val selected = settings.bottomBarStyle == style
                val previewSettings = settings.copy(bottomBarStyle = style)
                Surface(
                    color = bottomBarContainerColor(previewSettings),
                    shape = RoundedCornerShape(10.dp),
                    border = if (selected) BorderStroke(2.5.dp, AmberGold) else BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable {
                            onSettingsChanged(settings.copy(bottomBarStyle = style))
                            onShowToast("મેનૂ બાર: ${style.label(lang)} ✓", false)
                        }
                ) {
                    Text(
                        text = style.label(lang),
                        color = bottomBarSelectedColor(previewSettings),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsFontAndLayoutCard(
    settings: UserSettings,
    onSettingsChanged: (UserSettings) -> Unit,
    onShowToast: (String, Boolean) -> Unit
) {
    val lang = settings.language
    val accent = effectivePrimaryColor(settings)
    val labelCol = if (settings.themeMode == AppThemeMode.DARK) Color(0xFFE2E8F0) else SlateText

    HubSectionCard(
        icon = Icons.Rounded.ViewQuilt,
        title = "ફોન્ટ, કાર્ડ અને નાની-નાની ડિઝાઇન",
        accent = accent,
        settings = settings
    ) {
        // Fine-grained font size slider (85% to 125%)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "અક્ષરની સાઇઝ",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = labelCol
            )
            Text(
                text = "${(settings.effectiveFontScale() * 100).roundToInt()}%",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
        }
        Slider(
            value = settings.effectiveFontScale(),
            onValueChange = { value ->
                val snapped = (value * 100f).roundToInt() / 100f
                onSettingsChanged(settings.copy(customFontScale = snapped))
            },
            valueRange = 0.85f..1.25f,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.testTag("settings_font_slider")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FontScaleOption.entries.forEach { opt ->
                val selected = kotlin.math.abs(settings.effectiveFontScale() - opt.factor) < 0.03f
                Button(
                    onClick = {
                        onSettingsChanged(settings.copy(fontScale = opt, customFontScale = opt.factor))
                        onShowToast(AppStrings.savedToast(lang), false)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) accent else Color(0xFFF1F5F9),
                        contentColor = if (selected) Color.White else SlateText
                    ),
                    border = if (selected) BorderStroke(2.dp, AmberGold) else BorderStroke(1.dp, SlateBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(opt.label(lang), fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                }
            }
        }

        HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))

        // Card Corner Radius
        Text("કાર્ડ અને બટનના ખૂણા", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = labelCol)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CardCornerStyle.entries.forEach { corner ->
                val selected = settings.cardCornerStyle == corner
                Button(
                    onClick = { onSettingsChanged(settings.copy(cardCornerStyle = corner)) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) accent else Color(0xFFF1F5F9),
                        contentColor = if (selected) Color.White else SlateText
                    ),
                    border = if (selected) BorderStroke(2.dp, AmberGold) else BorderStroke(1.dp, SlateBorder),
                    shape = RoundedCornerShape(corner.radiusDp.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(corner.label(lang), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Card Elevation / Shadow
        Text("કાર્ડની શેડો (ઉપસેલી અસર)", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = labelCol)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CardElevationLevel.entries.forEach { lvl ->
                val selected = settings.cardElevationLevel == lvl
                Button(
                    onClick = { onSettingsChanged(settings.copy(cardElevationLevel = lvl)) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) accent else Color(0xFFF1F5F9),
                        contentColor = if (selected) Color.White else SlateText
                    ),
                    border = if (selected) BorderStroke(2.dp, AmberGold) else BorderStroke(1.dp, SlateBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(lvl.label(lang), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))

        // Tiny detail toggles
        SettingSwitchRow("ઘાટા (Bold) અક્ષરો", settings.boldTextMode, labelCol) {
            onSettingsChanged(settings.copy(boldTextMode = it))
        }
        SettingSwitchRow("કોમ્પેક્ટ જગ્યા (વધુ વિગત એક સ્ક્રીન પર)", settings.compactSpacing, labelCol) {
            onSettingsChanged(settings.copy(compactSpacing = it))
        }
        SettingSwitchRow("નીચેના મેનૂમાં નામ બતાવો", settings.showNavLabels, labelCol) {
            onSettingsChanged(settings.copy(showNavLabels = it))
        }
        SettingSwitchRow("હેડરમાં લોગો બતાવો", settings.showHeaderLogo, labelCol) {
            onSettingsChanged(settings.copy(showHeaderLogo = it))
        }
        SettingSwitchRow("હેડરમાં ટેબનું નામ બતાવો", settings.showHeaderTabBadge, labelCol) {
            onSettingsChanged(settings.copy(showHeaderTabBadge = it))
        }
        SettingSwitchRow("હેડરમાં લાઇનનું નામ બતાવો", settings.showHeaderLineBadge, labelCol) {
            onSettingsChanged(settings.copy(showHeaderLineBadge = it))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAppBehaviorCard(
    settings: UserSettings,
    onSettingsChanged: (UserSettings) -> Unit,
    onShowToast: (String, Boolean) -> Unit
) {
    val lang = settings.language
    val accent = effectivePrimaryColor(settings)
    val labelCol = if (settings.themeMode == AppThemeMode.DARK) Color(0xFFE2E8F0) else SlateText

    HubSectionCard(
        icon = Icons.Rounded.Tune,
        title = "એપ વર્તન અને સુવિધાઓ",
        accent = accent,
        settings = settings
    ) {
        // Default Start Screen
        Text("લોગિન પછી સીધી કઈ સ્ક્રીન ખુલે?", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = labelCol)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            StartScreenTab.entries.forEach { tab ->
                val selected = settings.startScreenTab == tab
                Button(
                    onClick = {
                        onSettingsChanged(settings.copy(startScreenTab = tab))
                        onShowToast("શરૂઆતની સ્ક્રીન: ${tab.label(lang)} ✓", false)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) accent else Color(0xFFF1F5F9),
                        contentColor = if (selected) Color.White else SlateText
                    ),
                    border = if (selected) BorderStroke(2.dp, AmberGold) else BorderStroke(1.dp, SlateBorder),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(tab.label(lang), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))

        // Date format
        Text("તારીખ બતાવવાની રીત", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = labelCol)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DateDisplayFormat.entries.forEach { fmt ->
                val selected = settings.dateDisplayFormat == fmt
                Button(
                    onClick = { onSettingsChanged(settings.copy(dateDisplayFormat = fmt)) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) accent else Color(0xFFF1F5F9),
                        contentColor = if (selected) Color.White else SlateText
                    ),
                    border = if (selected) BorderStroke(2.dp, AmberGold) else BorderStroke(1.dp, SlateBorder),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(fmt.example, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text(fmt.labelGu, fontSize = 8.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))

        SettingSwitchRow("બટન દબાવતા હળવો વાઇબ્રેશન", settings.hapticOnTap, labelCol) {
            onSettingsChanged(settings.copy(hapticOnTap = it))
        }
        SettingSwitchRow("સુવિચાર પટ્ટી પર તારા બતાવો", settings.showQuoteStars, labelCol) {
            onSettingsChanged(settings.copy(showQuoteStars = it))
        }
        SettingSwitchRow("પીળા સુવિચારમાં ચમકતું એનિમેશન", settings.animateQuoteBanner, labelCol) {
            onSettingsChanged(settings.copy(animateQuoteBanner = it))
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    textColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun HubSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    accent: Color,
    settings: UserSettings,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val corner = settings.cardCornerStyle.radiusDp.dp
    val elev = settings.cardElevationLevel.elevationDp.dp
    Card(
        shape = RoundedCornerShape(corner),
        elevation = CardDefaults.cardElevation(defaultElevation = elev),
        colors = CardDefaults.cardColors(containerColor = cardBgColor(settings)),
        border = BorderStroke(1.2.dp, if (settings.themeMode == AppThemeMode.DARK) Color(0xFF334155) else SlateBorder)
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
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = title,
                    color = if (settings.themeMode == AppThemeMode.DARK) Color.White else accent,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
            }
            content()
        }
    }
}
