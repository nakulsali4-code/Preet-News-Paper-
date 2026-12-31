package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.WhatsAppTargetConfig
import com.example.data.WhatsAppTargetStore
import com.example.data.WhatsAppTargetType
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateMuted
import com.example.whatsapp.WhatsAppAutoSelectState

@Composable
fun WhatsAppTargetDialog(
    initialGroupLink: String = "",
    initialGroupLabel: String = "",
    onDismiss: () -> Unit,
    onSaved: (WhatsAppTargetConfig) -> Unit,
    onSaveLockedGroup: ((link: String, label: String) -> Unit)? = null,
    onShowToast: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val initial = remember(initialGroupLink, initialGroupLabel) {
        val local = WhatsAppTargetStore.load(context)
        if (WhatsAppTargetStore.isValidGroupLink(initialGroupLink)) {
            local.copy(
                type = WhatsAppTargetType.GROUP,
                groupLink = initialGroupLink,
                label = initialGroupLabel.ifBlank { local.label }
            )
        } else {
            local.copy(type = WhatsAppTargetType.GROUP)
        }
    }
    var label by remember { mutableStateOf(initial.label) }
    var groupLink by remember { mutableStateOf(initial.groupLink) }
    var errorMsg by remember { mutableStateOf("") }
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
            Text(
                text = "🔒 ફક્ત એક જ WhatsApp ગ્રુપ લોક (નકુલ)",
                fontWeight = FontWeight.ExtraBold,
                color = RoyalNavy,
                fontSize = 16.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = Color(0xFFECFDF5),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "ફક્ત નકુલ જ આ ગ્રુપ સિલેક્ટ કે બદલી શકે છે. અહીં જે ગ્રુપનું સાચું નામ અને લિંક લોક કરશો, સંદીપ, પંકજ અને નકુલ ત્રણેયના ફોનમાં મેસેજ ફક્ત તે જ એક ગ્રુપમાં જશે.",
                        color = EmeraldDark,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it; errorMsg = "" },
                    label = { Text("WhatsApp ગ્રુપનું સાચું નામ *") },
                    placeholder = { Text("જેવું WhatsApp માં દેખાય છે તેવું જ") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wa_target_label_input")
                )
                OutlinedTextField(
                    value = groupLink,
                    onValueChange = { groupLink = it; errorMsg = "" },
                    label = { Text("WhatsApp ગ્રુપ Invite લિંક *") },
                    placeholder = { Text("https://chat.whatsapp.com/...") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wa_target_group_input")
                )

                Surface(
                    color = if (autoSelectEnabled) Color(0xFFECFDF5) else Color(0xFFFFFBEB),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (autoSelectEnabled) EmeraldGreen.copy(alpha = 0.5f) else Color(0xFFD97706).copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (autoSelectEnabled) {
                                "✓ ઓટો ગ્રુપ સિલેક્ટ ચાલુ છે"
                            } else {
                                "⚠️ ઓટો ગ્રુપ સિલેક્ટ બંધ છે — જાતે સિલેક્ટ ન કરવું પડે તે માટે ચાલુ કરો"
                            },
                            color = if (autoSelectEnabled) EmeraldDark else Color(0xFF92400E),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (!autoSelectEnabled) {
                            OutlinedButton(
                                onClick = { WhatsAppAutoSelectState.openAccessibilitySettings(context) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("wa_target_enable_auto_button")
                            ) {
                                Text(
                                    text = "ઓટો ગ્રુપ સિલેક્ટ ચાલુ કરો",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF92400E)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "મહત્વનું: 'ગ્રુપનું નામ' WhatsApp માં દેખાય છે તે જ અક્ષરે-અક્ષર લખવું, એટલે મોકલતી વખતે અન્ય કોઈ ગ્રુપ સિલેક્ટ નહીં થાય.",
                    fontSize = 10.5.sp,
                    color = SlateMuted
                )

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
                    val cleanLabel = label.trim()
                    if (cleanLabel.isEmpty()) {
                        errorMsg = "WhatsApp માં દેખાય છે તેવું જ ગ્રુપનું સાચું નામ લખો"
                        return@Button
                    }
                    if (!WhatsAppTargetStore.isValidGroupLink(groupLink)) {
                        errorMsg = "માન્ય https://chat.whatsapp.com/... ગ્રુપ લિંક લખો"
                        return@Button
                    }
                    val cleanLink = groupLink.trim()
                    val cfg = WhatsAppTargetConfig(
                        type = WhatsAppTargetType.GROUP,
                        groupLink = cleanLink,
                        label = cleanLabel
                    )
                    WhatsAppTargetStore.save(context, cfg)
                    onSaveLockedGroup?.invoke(cleanLink, cleanLabel)
                    onShowToast("ફક્ત '$cleanLabel' ગ્રુપ લોક થઈ ગયું ✓", false)
                    onSaved(cfg)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("wa_target_save_button")
            ) {
                Text("લોક & સેવ કરો", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("રદ")
            }
        }
    )
}
