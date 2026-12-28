package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WhatsAppTargetConfig
import com.example.data.WhatsAppTargetStore
import com.example.data.WhatsAppTargetType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText

@Composable
fun WhatsAppTargetDialog(
    onDismiss: () -> Unit,
    onSaved: (WhatsAppTargetConfig) -> Unit,
    onShowToast: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val initial = remember { WhatsAppTargetStore.load(context) }
    var targetType by remember { mutableStateOf(initial.type) }
    var label by remember { mutableStateOf(initial.label) }
    var phone by remember { mutableStateOf(initial.phoneDigits) }
    var groupLink by remember { mutableStateOf(initial.groupLink) }
    var errorMsg by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "WhatsApp નંબર / ગ્રુપ સેટ કરો",
                fontWeight = FontWeight.ExtraBold,
                color = RoyalNavy,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        WhatsAppTargetType.NUMBER to "📞 નંબર",
                        WhatsAppTargetType.GROUP to "👥 ગ્રુપ",
                        WhatsAppTargetType.ASK to "📋 પૂછો"
                    ).forEach { (type, text) ->
                        val selected = targetType == type
                        Button(
                            onClick = {
                                targetType = type
                                errorMsg = ""
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) EmeraldGreen else Color(0xFFF1F5F9),
                                contentColor = if (selected) Color.White else SlateText
                            ),
                            border = if (selected) BorderStroke(2.dp, AmberGold) else BorderStroke(1.dp, SlateBorder),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("wa_target_type_${type.id.lowercase()}")
                        ) {
                            Text(text, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                    }
                }

                when (targetType) {
                    WhatsAppTargetType.NUMBER -> {
                        OutlinedTextField(
                            value = label,
                            onValueChange = { label = it },
                            label = { Text("નામ (ફરજિયાત નથી)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it; errorMsg = "" },
                            label = { Text("WhatsApp નંબર (10 અંક)") },
                            placeholder = { Text("9876543210") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wa_target_phone_input")
                        )
                        Text(
                            text = "મેસેજ સીધો આ નંબરની WhatsApp ચેટમાં તૈયાર ખુલશે.",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }

                    WhatsAppTargetType.GROUP -> {
                        OutlinedTextField(
                            value = label,
                            onValueChange = { label = it },
                            label = { Text("ગ્રુપનું નામ") },
                            placeholder = { Text("Preet News Group") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = groupLink,
                            onValueChange = { groupLink = it; errorMsg = "" },
                            label = { Text("WhatsApp ગ્રુપ Invite લિંક") },
                            placeholder = { Text("https://chat.whatsapp.com/...") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wa_target_group_input")
                        )
                        Text(
                            text = "નોંધ: WhatsApp ની સુરક્ષા મુજબ ગ્રુપમાં આપોઆપ સેન્ડ થતું નથી — મેસેજ કોપી થઈને આ ગ્રુપ ખુલશે, ત્યાં પેસ્ટ કરીને મોકલી શકશો.",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }

                    WhatsAppTargetType.ASK -> {
                        Text(
                            text = "દર વખતે WhatsApp ખુલશે અને તમે જે નંબર કે ગ્રુપ પસંદ કરશો ત્યાં મેસેજ જશે.",
                            fontSize = 12.sp,
                            color = SlateText
                        )
                    }
                }

                if (errorMsg.isNotBlank()) {
                    Text(
                        text = errorMsg,
                        color = CrimsonRed,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (targetType) {
                        WhatsAppTargetType.NUMBER -> {
                            val normalized = WhatsAppTargetStore.normalizePhoneDigits(phone)
                            if (normalized.length < 10) {
                                errorMsg = "સાચો 10 અંકનો મોબાઇલ નંબર લખો"
                                return@Button
                            }
                            val cfg = WhatsAppTargetConfig(
                                type = WhatsAppTargetType.NUMBER,
                                phoneDigits = normalized,
                                label = label.trim()
                            )
                            WhatsAppTargetStore.save(context, cfg)
                            onShowToast("WhatsApp નંબર સેવ થયો ✓", false)
                            onSaved(cfg)
                            onDismiss()
                        }
                        WhatsAppTargetType.GROUP -> {
                            if (!WhatsAppTargetStore.isValidGroupLink(groupLink)) {
                                errorMsg = "માન્ય https://chat.whatsapp.com/... લિંક લખો"
                                return@Button
                            }
                            val cfg = WhatsAppTargetConfig(
                                type = WhatsAppTargetType.GROUP,
                                groupLink = groupLink.trim(),
                                label = label.trim()
                            )
                            WhatsAppTargetStore.save(context, cfg)
                            onShowToast("WhatsApp ગ્રુપ સેવ થયું ✓", false)
                            onSaved(cfg)
                            onDismiss()
                        }
                        WhatsAppTargetType.ASK -> {
                            val cfg = WhatsAppTargetConfig(type = WhatsAppTargetType.ASK)
                            WhatsAppTargetStore.save(context, cfg)
                            onShowToast("WhatsApp પસંદગી સેવ થઈ ✓", false)
                            onSaved(cfg)
                            onDismiss()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                modifier = Modifier.testTag("wa_target_save_button")
            ) {
                Text("સેવ કરો", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("રદ")
            }
        }
    )
}
