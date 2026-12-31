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
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WhatsAppTargetStore
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText

/**
 * Confirmation prompt shown AFTER saving an entry, toggling stop/resume, or generating a line photo.
 * Directly opens WhatsApp with the message or photo pre-attached (NO manual copy-paste required).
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
    val hasLockedGroup = WhatsAppTargetStore.isValidGroupLink(lockedGroupLink)
    val groupDisplay = lockedGroupLabel.trim().ifBlank { "WhatsApp ગ્રુપ" }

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
                    Text(
                        text = "🔒 લોક કરેલું ગ્રુપ: $groupDisplay",
                        color = EmeraldDark,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = if (isPhoto) {
                        "નીચેનું બટન દબાવતા WhatsApp સીધું ફોટા સાથે ખુલશે — ફક્ત ગ્રુપ પસંદ કરી મોકલો."
                    } else {
                        "નીચેનું બટન દબાવતા WhatsApp સીધું મેસેજ લખેલો ખુલશે — કોપી-પેસ્ટ કરવાની જરૂર નથી."
                    },
                    color = SlateMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onSendDirect,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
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
                        text = confirmLabel,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasLockedGroup && onOpenLockedGroup != null) {
                        OutlinedButton(
                            onClick = onOpenLockedGroup,
                            border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("whatsapp_open_locked_group_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = "ગ્રુપ ખોલો",
                                tint = EmeraldDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ગ્રુપ ખોલો",
                                color = EmeraldDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(if (hasLockedGroup && onOpenLockedGroup != null) 0.7f else 1f)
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
        }
    )
}
