package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.data.WhatsAppTargetStore
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.whatsapp.WhatsAppAutoSelectState

/**
 * Confirmation prompt shown AFTER saving an entry, toggling stop/resume, or generating a line photo.
 * Strictly locked to Nakul's single selected WhatsApp group:
 * - Blocks sending if no group is locked yet (so nothing can ever go to another group/number).
 * - Shows live auto-select status so WhatsApp selects ONLY the locked group automatically.
 */
@Composable
fun WhatsAppSendDialog(
    title: String,
    previewText: String,
    confirmLabel: String,
    isPhoto: Boolean = false,
    lockedGroupLink: String = "",
    lockedGroupLabel: String = "",
    onSendDirect: () -> Unit,
    onOpenLockedGroup: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val localTarget = remember { WhatsAppTargetStore.load(context) }
    val effectiveLink = when {
        WhatsAppTargetStore.isValidGroupLink(lockedGroupLink) -> lockedGroupLink.trim()
        WhatsAppTargetStore.isValidGroupLink(localTarget.groupLink) -> localTarget.groupLink.trim()
        else -> ""
    }
    val effectiveLabel = when {
        lockedGroupLabel.isNotBlank() -> lockedGroupLabel.trim()
        localTarget.label.isNotBlank() -> localTarget.label.trim()
        else -> ""
    }
    val hasLockedGroup = effectiveLink.isNotEmpty() && effectiveLabel.isNotEmpty()

    var autoSelectEnabled by remember { mutableStateOf(WhatsAppAutoSelectState.isServiceEnabled(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                autoSelectEnabled = WhatsAppAutoSelectState.isServiceEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(18.dp),
        containerColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isPhoto) Icons.Rounded.PhotoCamera else Icons.Rounded.Send,
                    contentDescription = null,
                    tint = EmeraldDark,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = title,
                    color = RoyalNavy,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = Color(0xFFF0FDF4),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = previewText,
                        color = SlateText,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (hasLockedGroup) {
                    Surface(
                        color = Color(0xFFECFDF5),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = EmeraldDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "ફક્ત આ જ ગ્રુપ: $effectiveLabel",
                                    color = EmeraldDark,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = if (autoSelectEnabled) {
                                    "✓ ઓટો ગ્રુપ સિલેક્ટ ચાલુ છે — અન્ય કોઈ ગ્રુપમાં નહીં જાય"
                                } else {
                                    "⚠️ ગ્રુપ જાતે સિલેક્ટ ન કરવું પડે તે માટે નીચેથી 'ઓટો ગ્રુપ સિલેક્ટ' ચાલુ કરો."
                                },
                                color = if (autoSelectEnabled) EmeraldDark else Color(0xFF92400E),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Surface(
                        color = Color(0xFFFEF2F2),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🔒 હજુ WhatsApp ગ્રુપ લોક થયું નથી.\nફક્ત નકુલ Settings → WhatsApp માં એક જ ગ્રુપ લોક કરી શકે છે. ગ્રુપ લોક થયા પછી જ મેસેજ મોકલી શકાશે.",
                            color = CrimsonRed,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onSendDirect,
                    enabled = hasLockedGroup,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldDark,
                        disabledContainerColor = SlateMuted.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("whatsapp_confirm_send_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = confirmLabel,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasLockedGroup) confirmLabel else "પહેલા ગ્રુપ લોક કરો",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp
                    )
                }

                if (hasLockedGroup && !autoSelectEnabled) {
                    OutlinedButton(
                        onClick = { WhatsAppAutoSelectState.openAccessibilitySettings(context) },
                        border = BorderStroke(1.dp, Color(0xFFD97706)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("whatsapp_enable_auto_select_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "ઓટો ગ્રુપ સિલેક્ટ ચાલુ કરો",
                            tint = Color(0xFF92400E),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ઓટો ગ્રુપ સિલેક્ટ ચાલુ કરો",
                            color = Color(0xFF92400E),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("whatsapp_confirm_dismiss_button")
                ) {
                    Text(
                        text = "પછી",
                        color = SlateMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    )
}
