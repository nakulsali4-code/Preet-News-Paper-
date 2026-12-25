package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveHousePapers
import com.example.data.BusinessLogic
import com.example.data.PaperEntry
import com.example.ui.AppUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PaperBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EntryHistorySection(
    state: AppUiState,
    onEditEntry: (PaperEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onDeleteHouse: (buildingId: String, houseNumber: String) -> Unit,
    onShowToast: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val db = state.db
    val line = state.activeLine()

    var selectedBuildingFilter by remember { mutableStateOf("") } // "" = none, "ALL" = all, else buildingId
    var searchQuery by remember { mutableStateOf("") }
    val expandedWings = remember { mutableStateMapOf<String, Boolean>() }

    var houseHistoryTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var deleteHouseCandidate by remember { mutableStateOf<Pair<String, String>?>(null) }
    var deleteEntryCandidate by remember { mutableStateOf<PaperEntry?>(null) }

    val lineBuildings = remember(db.buildings, db.paperEntries, line) {
        db.buildings
            .filter { it.lineName == line && db.paperEntries.any { e -> e.buildingId == it.buildingId } }
            .sortedBy { it.buildingName.lowercase() }
    }

    val activeHouses = remember(db.paperEntries, line, selectedBuildingFilter, searchQuery) {
        if (selectedBuildingFilter.isBlank()) emptyList()
        else {
            val base = db.paperEntries.filter {
                it.lineName == line && (selectedBuildingFilter == "ALL" || it.buildingId == selectedBuildingFilter)
            }
            val q = searchQuery.trim().lowercase()
            BusinessLogic.computeActiveHouseMap(base).filter { h ->
                if (q.isEmpty()) true
                else {
                    val (cn, cm) = BusinessLogic.customerInfoOf(db, h.buildingId, h.houseNumber)
                    "${h.buildingName} ${h.houseNumber} $cn $cm".lowercase().contains(q)
                }
            }
        }
    }

    val recentHistoryEntries = remember(db.paperEntries, line, searchQuery) {
        val q = searchQuery.trim().lowercase()
        db.paperEntries
            .filter { e ->
                e.lineName == line && (q.isEmpty() ||
                    "${e.buildingName} ${e.houseNumber} ${e.workerName} ${e.custName} ${e.entryDate}".lowercase().contains(q))
            }
            .sortedByDescending { it.createdAt.ifBlank { it.entryDate } }
            .take(120)
    }

    fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "WhatsApp / Share"))
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Active Houses grouped by Building -> Wing
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "ચાલુ પેપર યાદી ($line)",
                    color = RoyalNavy,
                    style = MaterialTheme.typography.titleMedium
                )

                var bldgExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = bldgExpanded,
                    onExpandedChange = { bldgExpanded = !bldgExpanded }
                ) {
                    val label = when (selectedBuildingFilter) {
                        "" -> "-- બિલ્ડિંગ / દુકાન પસંદ કરો --"
                        "ALL" -> "📋 બધા બિલ્ડિંગ"
                        else -> lineBuildings.firstOrNull { it.buildingId == selectedBuildingFilter }?.buildingName ?: "--"
                    }
                    OutlinedTextField(
                        value = label,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(bldgExpanded) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = bldgExpanded,
                        onDismissRequest = { bldgExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("📋 બધા બિલ્ડિંગ", fontWeight = FontWeight.Bold) },
                            onClick = {
                                selectedBuildingFilter = "ALL"
                                bldgExpanded = false
                            }
                        )
                        lineBuildings.forEach { b ->
                            DropdownMenuItem(
                                text = { Text(b.buildingName, fontWeight = FontWeight.SemiBold) },
                                onClick = {
                                    selectedBuildingFilter = b.buildingId
                                    bldgExpanded = false
                                }
                            )
                        }
                    }
                }

                if (selectedBuildingFilter.isBlank()) {
                    Text(
                        text = "ઉપરથી બિલ્ડિંગ પસંદ કરો",
                        color = SlateMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else if (activeHouses.isEmpty()) {
                    Text(
                        text = "કોઈ ચાલુ પેપર નથી.",
                        color = SlateMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    val byBuilding = activeHouses.groupBy { it.buildingId }
                    byBuilding.forEach { (bid, houses) ->
                        val bName = houses.first().buildingName
                        Text(
                            text = "🏢 $bName",
                            color = RoyalNavy,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        val byWing = houses.groupBy { BusinessLogic.wingOfHouse(it.houseNumber) }
                            .toSortedMap()
                        byWing.forEach { (wing, wHouses) ->
                            val key = "$bid|$wing"
                            val isOpen = expandedWings[key] == true || searchQuery.isNotBlank()
                            Surface(
                                color = Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { expandedWings[key] = !isOpen }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${if (wing.isNotEmpty()) "WING $wing" else "બધા ઘર"} · ${wHouses.size} ઘર",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Icon(
                                            imageVector = if (isOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = "Expand",
                                            tint = SlateMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = isOpen) {
                                        Column {
                                            wHouses.forEach { h ->
                                                val (cn, cm) = BusinessLogic.customerInfoOf(db, h.buildingId, h.houseNumber)
                                                HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 6.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    IconButton(onClick = { houseHistoryTarget = h.buildingId to h.houseNumber }) {
                                                        Icon(Icons.Rounded.History, contentDescription = "History", tint = RoyalNavy, modifier = Modifier.size(18.dp))
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = h.houseNumber,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 13.sp
                                                        )
                                                        if (cn.isNotBlank() || cm.isNotBlank()) {
                                                            Text(
                                                                text = listOfNotNull(cn.takeIf { it.isNotBlank() }, cm.takeIf { it.isNotBlank() }).joinToString(" · "),
                                                                fontSize = 11.sp,
                                                                color = SlateMuted
                                                            )
                                                        }
                                                        FlowRow(
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                                            modifier = Modifier.padding(top = 2.dp)
                                                        ) {
                                                            h.papers.forEach { PaperBadge(it) }
                                                        }
                                                    }
                                                    IconButton(onClick = { onEditEntry(h.lastEntry) }) {
                                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = Color(0xFFB45309), modifier = Modifier.size(18.dp))
                                                    }
                                                    IconButton(onClick = { deleteHouseCandidate = h.buildingId to h.houseNumber }) {
                                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CrimsonRed, modifier = Modifier.size(18.dp))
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
        }

        // Full Searchable History + WhatsApp Share
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("શોધો (બિલ્ડિંગ, મકાન, નામ)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val today = BusinessLogic.todayIso()
                            val todays = db.paperEntries.filter {
                                (it.createdAt.ifBlank { it.entryDate }) == today && it.lineName == line
                            }
                            if (todays.isEmpty()) {
                                onShowToast("આજની કોઈ એન્ટ્રી નથી", true)
                            } else {
                                shareText(todays.joinToString("\n\n") { BusinessLogic.formatEntryWhatsAppText(it) })
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.heightIn(min = 50.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share today", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("આજની", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (recentHistoryEntries.isEmpty()) {
                    Text(
                        text = "કોઈ એન્ટ્રી નથી",
                        color = SlateMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    recentHistoryEntries.forEach { e ->
                        HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${e.buildingName} · ${e.houseNumber}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = e.entryDate,
                                    color = SlateMuted,
                                    fontSize = 11.sp
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = e.workerName,
                                    fontSize = 11.sp,
                                    color = SlateMuted,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                                StatusPill(isStopped = e.isStopped)
                                Spacer(modifier = Modifier.width(4.dp))
                                FlowRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    e.activeOrStoppedPapers().forEach { PaperBadge(it) }
                                }
                                IconButton(onClick = { onEditEntry(e) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = Color(0xFFB45309), modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { deleteEntryCandidate = e }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CrimsonRed, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { shareText(BusinessLogic.formatEntryWhatsAppText(e)) }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share", tint = EmeraldGreen, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // House History Modal Sheet
    houseHistoryTarget?.let { (bid, house) ->
        ModalBottomSheet(onDismissRequest = { houseHistoryTarget = null }) {
            val hEntries = db.paperEntries
                .filter { it.buildingId == bid && it.houseNumber == house }
                .sortedByDescending { it.createdAt.ifBlank { it.entryDate } }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "📜 $house · ઇતિહાસ (${hEntries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = RoyalNavy
                )
                if (hEntries.isEmpty()) {
                    Text("કોઈ એન્ટ્રી નથી", color = SlateMuted)
                } else {
                    hEntries.forEach { e ->
                        HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${e.entryDate} · ${e.workerName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(top = 3.dp)
                                ) {
                                    StatusPill(isStopped = e.isStopped)
                                    e.activeOrStoppedPapers().forEach { PaperBadge(it) }
                                }
                            }
                            IconButton(onClick = {
                                houseHistoryTarget = null
                                onEditEntry(e)
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = Color(0xFFB45309))
                            }
                            IconButton(onClick = { deleteEntryCandidate = e }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CrimsonRed)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    deleteHouseCandidate?.let { (bid, house) ->
        ConfirmActionDialog(
            title = "મકાન $house કાઢી નાખો?",
            message = "આ મકાનની બધી એન્ટ્રી અને ગ્રાહક વિગત કાઢી નાખવી છે?",
            confirmText = "હા, કાઢો",
            onDismiss = { deleteHouseCandidate = null },
            onConfirm = { onDeleteHouse(bid, house) }
        )
    }

    deleteEntryCandidate?.let { e ->
        ConfirmActionDialog(
            title = "એન્ટ્રી કાઢી નાખો?",
            message = "${e.buildingName} ${e.houseNumber} (${e.entryDate}) ની એન્ટ્રી કાઢવી છે?",
            confirmText = "હા, કાઢો",
            onDismiss = { deleteEntryCandidate = null },
            onConfirm = { onDeleteEntry(e.entryId) }
        )
    }
}
