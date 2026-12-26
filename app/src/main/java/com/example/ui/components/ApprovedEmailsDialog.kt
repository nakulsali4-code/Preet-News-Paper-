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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.AllowedEmail
import com.example.data.AllowedEmailsRepository
import com.example.data.CREATOR_EMAIL
import com.example.data.PRE_APPROVED_STAFF_EMAILS
import com.example.data.isValidEmailFormat
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

@Composable
fun ApprovedEmailsDialog(
    repository: AllowedEmailsRepository,
    onDismiss: () -> Unit,
    onShowToast: (String, Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    var emailInput by remember { mutableStateOf("") }
    var labelInput by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var approvedList by remember { mutableStateOf<List<AllowedEmail>>(emptyList()) }

    LaunchedEffect(repository) {
        isLoading = true
        loadError = null
        repository.observeAllApprovedEmails()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                loadError = (firestoreError ?: error).localizedMessage ?: "યાદી લોડ ન થઈ શકી"
                isLoading = false
            }
            .collect { list ->
                approvedList = list
                isLoading = false
            }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("approved_emails_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = RoyalNavy,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "મંજૂર ઈમેલ (Nakul)",
                            color = RoyalNavy,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "બંધ કરો")
                    }
                }

                // Always-allowed creator badge
                Surface(
                    color = Color(0xFFECFDF5),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = CREATOR_EMAIL,
                            color = EmeraldDark,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp
                        )
                        Text(
                            text = "ક્રિએટર — કાયમ મંજૂર (બદલી શકાય નહીં)",
                            color = EmeraldDark,
                            fontSize = 11.sp
                        )
                    }
                }

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("સ્ટાફ Gmail સરનામું", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("approve_email_input")
                )
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it.take(80) },
                    label = { Text("નામ / નોંધ (વૈકલ્પિક)", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("approve_label_input")
                )

                Button(
                    onClick = {
                        if (!isValidEmailFormat(emailInput)) {
                            onShowToast("માન્ય Gmail સરનામું લખો", true)
                            return@Button
                        }
                        isSaving = true
                        scope.launch {
                            val result = repository.addApprovedEmail(emailInput, labelInput)
                            isSaving = false
                            if (result.isSuccess) {
                                emailInput = ""
                                labelInput = ""
                                onShowToast("ઈમેલ મંજૂર થઈ ગયો ✓", false)
                            } else {
                                onShowToast(result.exceptionOrNull()?.localizedMessage ?: "સેવ ન થઈ શક્યું", true)
                            }
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("approve_email_submit_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ઈમેલ મંજૂર કરો", fontWeight = FontWeight.ExtraBold)
                    }
                }

                HorizontalDivider(color = SlateBorder)

                when {
                    isLoading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = RoyalNavy, modifier = Modifier.size(28.dp))
                        }
                    }
                    loadError != null -> {
                        Text(
                            text = loadError ?: "",
                            color = CrimsonRed,
                            fontSize = 12.sp
                        )
                    }
                    else -> {
                        val mergedList = remember(approvedList) {
                            val existingIds = approvedList.map { it.email }.toSet()
                            val defaults = PRE_APPROVED_STAFF_EMAILS
                                .filterKeys { it !in existingIds }
                                .map { (email, label) ->
                                    AllowedEmail(
                                        id = email,
                                        email = email,
                                        label = "$label (પહેલેથી મંજૂર)",
                                        active = true
                                    )
                                }
                            (approvedList + defaults).sortedBy { it.email }
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(mergedList, key = { it.email }) { entry ->
                                val isPersisted = approvedList.any { it.email == entry.email }
                                Surface(
                                    color = if (entry.active) Color(0xFFF8FAFC) else Color(0xFFFEF2F2),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (entry.active) SlateBorder else CrimsonRed.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.email,
                                                color = SlateText,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            if (entry.label.isNotBlank()) {
                                                Text(
                                                    text = entry.label,
                                                    color = SlateMuted,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = entry.active,
                                            onCheckedChange = { checked ->
                                                scope.launch {
                                                    val cleanLabel = PRE_APPROVED_STAFF_EMAILS[entry.email] ?: entry.label
                                                    val res = if (!isPersisted) {
                                                        val addRes = repository.addApprovedEmail(entry.email, cleanLabel)
                                                        if (addRes.isSuccess && !checked) {
                                                            repository.setEmailActive(entry.email, cleanLabel, false)
                                                        } else addRes
                                                    } else {
                                                        repository.setEmailActive(entry.email, entry.label, checked)
                                                    }
                                                    if (res.isFailure) {
                                                        onShowToast("બદલાવ સેવ ન થયો", true)
                                                    }
                                                }
                                            }
                                        )
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    val res = if (isPersisted && !PRE_APPROVED_STAFF_EMAILS.containsKey(entry.email)) {
                                                        repository.removeApprovedEmail(entry.email)
                                                    } else {
                                                        val cleanLabel = PRE_APPROVED_STAFF_EMAILS[entry.email] ?: entry.label
                                                        val addRes = if (!isPersisted) {
                                                            repository.addApprovedEmail(entry.email, cleanLabel)
                                                        } else Result.success(Unit)
                                                        if (addRes.isSuccess) {
                                                            repository.setEmailActive(entry.email, cleanLabel, false)
                                                        } else addRes
                                                    }
                                                    if (res.isSuccess) {
                                                        onShowToast(
                                                            if (PRE_APPROVED_STAFF_EMAILS.containsKey(entry.email)) "ઈમેલ બંધ થયો" else "ઈમેલ દૂર થયો",
                                                            false
                                                        )
                                                    } else {
                                                        onShowToast("દૂર ન થઈ શક્યો", true)
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "ઈમેલ દૂર કરો",
                                                tint = CrimsonRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
