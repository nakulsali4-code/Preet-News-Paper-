package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConstants
import com.example.data.BusinessLogic
import com.example.ui.AppUiState
import com.example.ui.components.DatePickerField
import com.example.ui.components.TimePickerField
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.staffBgColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onSaveNotes: (String) -> Unit,
    onAddReminder: (date: String, time: String, text: String, forStaff: String) -> Unit,
    onDeleteReminder: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var notesText by remember { mutableStateOf(state.db.ownerNotes) }
    LaunchedEffect(state.db.ownerNotes) {
        if (notesText.isEmpty() && state.db.ownerNotes.isNotEmpty()) {
            notesText = state.db.ownerNotes
        }
    }

    var remDate by remember { mutableStateOf(BusinessLogic.todayIso()) }
    var remTime by remember { mutableStateOf("09:00") }
    var remText by remember { mutableStateOf("") }
    var remFor by remember { mutableStateOf("STAFF01") }
    var staffMenuExpanded by remember { mutableStateOf(false) }

    val targetOptions = listOf(
        "STAFF01" to "👤 સંદીપ માટે",
        "STAFF03" to "👤 નકુલ માટે",
        "STAFF02" to "👤 પંકજ માટે",
        "ALL" to "👥 બધા માટે"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("પાછા (ડેશબોર્ડ)", fontWeight = FontWeight.Bold)
            }
        }

        // Private Owner Notes
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("📝 માલિકની અંગત નોંધ", style = MaterialTheme.typography.titleMedium, color = RoyalNavy)
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        placeholder = { Text("અહીં નોંધ લખો...") },
                        minLines = 8,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val prefix = if (notesText.isNotEmpty()) "\n\n" else ""
                                notesText += "$prefix${BusinessLogic.todayDisplay()}: "
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("તારીખ ઉમેરો", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onSaveNotes(notesText) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("સેવ કરો", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // Add & Manage Scheduled Reminders
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("⏰ રિમાઇન્ડર ઉમેરો", style = MaterialTheme.typography.titleMedium, color = RoyalNavy)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DatePickerField(
                            label = "રિમાઇન્ડરની તારીખ",
                            dateIso = remDate,
                            onDateSelected = { remDate = it },
                            modifier = Modifier.weight(1.2f)
                        )
                        TimePickerField(
                            label = "સમય",
                            timeHm = remTime,
                            onTimeSelected = { remTime = it },
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    ExposedDropdownMenuBox(
                        expanded = staffMenuExpanded,
                        onExpandedChange = { staffMenuExpanded = !staffMenuExpanded }
                    ) {
                        val label = targetOptions.firstOrNull { it.first == remFor }?.second ?: "👤 સંદીપ માટે"
                        OutlinedTextField(
                            value = label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("કોના માટે?") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(staffMenuExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = staffMenuExpanded,
                            onDismissRequest = { staffMenuExpanded = false }
                        ) {
                            targetOptions.forEach { (id, text) ->
                                DropdownMenuItem(
                                    text = {
                                        Surface(
                                            color = staffBgColor(id),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = text,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        remFor = id
                                        staffMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = remText,
                        onValueChange = { remText = it },
                        label = { Text("શું યાદ અપાવવાનું?") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onAddReminder(remDate, remTime, remText, remFor)
                            remText = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("રિમાઇન્ડર ઉમેરો", fontWeight = FontWeight.ExtraBold)
                    }

                    val sortedRems = state.db.reminders.sortedBy { "${it.date} ${it.time}" }
                    if (sortedRems.isNotEmpty()) {
                        HorizontalDivider(color = SlateBorder)
                        sortedRems.forEach { r ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${r.date} ${r.time} · ${r.text}${if (r.doneMap.values.any { it }) " ✅" else ""}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Surface(
                                        color = staffBgColor(r.forStaff),
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text(
                                            text = AppConstants.STAFF_NAMES_GU[r.forStaff] ?: r.forStaff,
                                            fontSize = 10.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteReminder(r.id) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Delete reminder", tint = CrimsonRed)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
