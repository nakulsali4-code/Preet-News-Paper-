package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WhatsAppTargetConfig
import com.example.data.WhatsAppTargetStore
import com.example.data.WhatsAppTargetType
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateMuted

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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "🔒 ફક્ત એક જ WhatsApp ગ્રુપ લોક",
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
                        text = "કોઈ પણ એન્ટ્રી સેવ કરશો ત્યારે મેસેજ બીજા કોઈ નંબર કે ગ્રુપમાં નહીં જાય — ફક્ત અહીં સેટ કરેલા એક જ ગ્રુપમાં ખુલશે.",
                        color = EmeraldDark,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp)
                    )
                }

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
                    label = { Text("WhatsApp ગ્રુપ Invite લિંક *") },
                    placeholder = { Text("https://chat.whatsapp.com/...") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wa_target_group_input")
                )
                Text(
                    text = "આ ગ્રુપ લિંક સંદીપ, પંકજ અને નકુલ ત્રણેયના ફોનમાં સિંક થઈ જશે.\n\nમેસેજ આપોઆપ કોપી થઈને સીધું આ જ ગ્રુપ ખુલશે — ત્યાં પેસ્ટ કરીને Send દબાવવાનું રહેશે. બીજે કશે શેર નહીં થાય.",
                    fontSize = 11.sp,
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
                    if (!WhatsAppTargetStore.isValidGroupLink(groupLink)) {
                        errorMsg = "માન્ય https://chat.whatsapp.com/... ગ્રુપ લિંક લખો"
                        return@Button
                    }
                    val cleanLink = groupLink.trim()
                    val cleanLabel = label.trim().ifBlank { "WhatsApp ગ્રુપ" }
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
                modifier = Modifier.testTag("wa_target_save_button")
            ) {
                Text("લોક & સેવ કરો", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("રદ")
            }
        }
    )
}
