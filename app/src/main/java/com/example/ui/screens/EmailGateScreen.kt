package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RichRainbowColors
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText

sealed interface EmailGateState {
    data object Checking : EmailGateState
    data class NeedsSignIn(val isBusy: Boolean = false, val errorMessage: String? = null) : EmailGateState
    data class NotApproved(val email: String) : EmailGateState
    data class Error(val email: String, val message: String) : EmailGateState
    data class Approved(val email: String) : EmailGateState
}

@Composable
fun EmailGateScreen(
    gateState: EmailGateState,
    onGoogleSignIn: () -> Unit,
    onGoogleIdPicker: () -> Unit = onGoogleSignIn,
    onRetryCheck: () -> Unit,
    onSwitchAccount: () -> Unit
) {
    var quoteIndex by remember { mutableIntStateOf((0 until PositiveMorningQuotes.size).random()) }
    val quote = PositiveMorningQuotes[quoteIndex % PositiveMorningQuotes.size]
    val previewIcon = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_launcher_art_v2_1798257973446)
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.img_login_wallpaper_1798257972257,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A192F).copy(alpha = 0.62f),
                            Color(0xFF0A192F).copy(alpha = 0.40f),
                            Color(0xFF0A192F).copy(alpha = 0.78f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AsyncImage(
                    model = R.drawable.ic_launcher_art_v2_1798257973446,
                    contentDescription = stringResource(R.string.cd_app_logo),
                    placeholder = previewIcon,
                    error = previewIcon,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(22.dp))
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "PREET NEWS PAPER",
                    color = Color.White,
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.55f),
                            offset = Offset(0f, 3f),
                            blurRadius = 8f
                        )
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    onClick = {
                        if (PositiveMorningQuotes.size > 1) {
                            quoteIndex = (quoteIndex + 1) % PositiveMorningQuotes.size
                        }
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
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFFFEA00), Color(0xFFFFF176), Color(0xFFFFC400))
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = CrimsonRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = quote,
                            color = Color(0xFF090D16),
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.96f),
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (gateState) {
                            is EmailGateState.Checking -> {
                                CircularProgressIndicator(
                                    color = RoyalNavy,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "ઈમેલ ચકાસણી થઈ રહી છે...",
                                    color = RoyalNavy,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "કૃપા કરીને થોડી રાહ જુઓ",
                                    color = SlateMuted,
                                    fontSize = 12.5.sp
                                )
                            }

                            is EmailGateState.NeedsSignIn -> {
                                Icon(
                                    imageVector = Icons.Rounded.Email,
                                    contentDescription = null,
                                    tint = RoyalNavy,
                                    modifier = Modifier.size(42.dp)
                                )
                                Text(
                                    text = "મંજૂર ઈમેલથી લોગિન કરો",
                                    color = RoyalNavy,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    color = Color(0xFFECFDF5),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldDark,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "ફક્ત 1 વાર Google લોગિન કરો. એપ અનઇન્સ્ટોલ કરશો ત્યાં સુધી ફરી ઈમેલ માંગશે નહીં.",
                                            color = EmeraldDark,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                if (!gateState.errorMessage.isNullOrBlank()) {
                                    Surface(
                                        color = Color(0xFFFEF2F2),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = gateState.errorMessage,
                                            color = CrimsonRed,
                                            fontSize = 12.5.sp,
                                            lineHeight = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = onGoogleSignIn,
                                    enabled = !gateState.isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Transparent,
                                        disabledContainerColor = Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.horizontalGradient(RichRainbowColors))
                                        .testTag("google_sign_in_button")
                                ) {
                                    if (gateState.isBusy) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Email,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Google થી લોગિન કરો",
                                            color = Color.White,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }

                                if (!gateState.errorMessage.isNullOrBlank() && !gateState.isBusy) {
                                    OutlinedButton(
                                        onClick = onGoogleIdPicker,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("google_alt_sign_in_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SwitchAccount,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "બીજી રીતથી લોગિન કરો",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }

                                Text(
                                    text = "નોંધ: નકુલ દ્વારા મંજૂર કરેલા Gmail એકાઉન્ટથી જ એપ ખુલશે.",
                                    color = SlateMuted,
                                    fontSize = 11.5.sp,
                                    textAlign = TextAlign.Center
                                )
                            }

                            is EmailGateState.NotApproved -> {
                                Icon(
                                    imageVector = Icons.Rounded.Block,
                                    contentDescription = null,
                                    tint = CrimsonRed,
                                    modifier = Modifier.size(46.dp)
                                )
                                Text(
                                    text = "પરવાનગી મળી નથી",
                                    color = CrimsonRed,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    color = Color(0xFFFEF2F2),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = gateState.email,
                                        color = SlateText,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Text(
                                    text = "આ ઈમેલને એપ વાપરવાની પરવાનગી નથી. કૃપા કરીને નકુલ પાસે આ ઈમેલ મંજૂર કરાવો, અથવા બીજા મંજૂર Google એકાઉન્ટથી લોગિન કરો.",
                                    color = SlateText,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = onRetryCheck,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("retry_approval_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ફરીથી ચકાસો", fontWeight = FontWeight.ExtraBold)
                                }
                                OutlinedButton(
                                    onClick = onSwitchAccount,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("switch_google_account_button")
                                ) {
                                    Icon(Icons.Rounded.SwitchAccount, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("બીજું Google એકાઉન્ટ પસંદ કરો", fontWeight = FontWeight.Bold)
                                }
                            }

                            is EmailGateState.Error -> {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "ચકાસણી થઈ શકી નથી",
                                    color = RoyalNavy,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = gateState.message,
                                    color = SlateMuted,
                                    fontSize = 12.5.sp,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = onRetryCheck,
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ફરી પ્રયાસ કરો", fontWeight = FontWeight.ExtraBold)
                                }
                                OutlinedButton(
                                    onClick = onSwitchAccount,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("બીજું એકાઉન્ટ પસંદ કરો", fontWeight = FontWeight.Bold)
                                }
                            }

                            is EmailGateState.Approved -> {
                                CircularProgressIndicator(color = EmeraldGreen)
                            }
                        }
                    }
                }
            }
        }
    }
}
