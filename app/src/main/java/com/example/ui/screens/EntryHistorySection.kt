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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.BusinessLogic
import com.example.data.PaperEntry
import com.example.ui.AppUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PaperBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.ui.theme.staffBgColor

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

    var searchQuery by remember { mutableStateOf("") }
    val expandedBuildings = remember { mutableStateMapOf<String, Boolean>() }
    val expandedWings = remember { mutableStateMapOf<String, Boolean>() }

    var houseHistoryTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var deleteHouseCandidate by remember { mutableStateOf<Pair<String, String>?>(null) }
    var deleteEntryCandidate by remember { mutableStateOf<PaperEntry?>(null) }

    // Only show buildings / societies / shops that actually have entries on this line
    val buildingsWithEntries = remember(db.buildings, db.paperEntries, line, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val lineEntries = db.paperEntries.filter { it.lineName == line }
        val orderIds = BusinessLogic.orderedPlaceIdsForLine(db, lineEntries)
        db.buildings
            .filter { b ->
                if (b.lineName != line) return@filter false
                val bEntries = lineEntries.filter { it.buildingId == b.buildingId }
                if (bEntries.isEmpty()) return@filter false
                if (q.isEmpty()) true
                else {
                    b.buildingName.lowercase().contains(q) || bEntries.any { e ->
                        "${e.houseNumber} ${e.workerName} ${e.custName} ${e.entryDate}".lowercase().contains(q)
                    }
                }
            }
            .sortedBy { orderIds.indexOf(it.buildingId).let { idx -> if (idx == -1) Int.MAX_VALUE else idx } }
    }

    fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "WhatsApp / Share"))
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Search bar + Share Today button
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("શોધો (બિલ્ડિંગ, સોસાયટી, મકાન)", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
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
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.heightIn(min = 50.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share today", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("આજની", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Only Building / Society names list — tap any name to expand its houses & entries with Edit/Delete
        if (buildingsWithEntries.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Text(
                    text = "આ લાઇનમાં કોઈ બિલ્ડિંગ કે સોસાયટીની એન્ટ્રી નથી.",
                    color = SlateMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            buildingsWithEntries.forEach { building ->
                val bEntries = remember(db.paperEntries, building.buildingId) {
                    db.paperEntries
                        .filter { it.buildingId == building.buildingId }
                        .sortedByDescending { it.createdAt.ifBlank { it.entryDate } }
                }
                val isSoc = building.type == "society"
                val preserveOrder = building.type != "building"
                val activeHouses = remember(bEntries, preserveOrder) {
                    BusinessLogic.computeActiveHouseMap(
                        entries = bEntries,
                        preserveOrderBuildingIds = if (preserveOrder) setOf(building.buildingId) else emptySet()
                    )
                }
                val q = searchQuery.trim().lowercase()
                val filteredEntries = remember(bEntries, q) {
                    if (q.isEmpty() || building.buildingName.lowercase().contains(q)) bEntries
                    else bEntries.filter {
                        "${it.houseNumber} ${it.workerName} ${it.custName} ${it.entryDate}".lowercase().contains(q)
                    }
                }
                val isOpen = expandedBuildings[building.buildingId] == true || q.isNotEmpty()
                val prefix = when (building.type) {
                    "society" -> "🏘️ "
                    "shop" -> "🏪 "
                    else -> "🏢 "
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.2.dp, if (isOpen) RoyalNavy else SlateBorder)
                ) {
                    Column {
                        // Building / Society clickable header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isOpen) Color(0xFFEFF6FF) else Color.White)
                                .clickable { expandedBuildings[building.buildingId] = !isOpen }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$prefix${building.buildingName}",
                                    color = RoyalNavy,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "ચાલુ ઘર: ${activeHouses.size} · કુલ એન્ટ્રી: ${bEntries.size}",
                                    color = SlateMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(
                                imageVector = if (isOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Open building",
                                tint = RoyalNavy,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Expanded content: Active houses (by wing) + Entry history, each with Edit & Delete
                        AnimatedVisibility(visible = isOpen) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Active Houses by Wing
                                if (activeHouses.isNotEmpty()) {
                                    Text(
                                        text = "ચાલુ પેપર (${activeHouses.size} ઘર)",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        color = EmeraldDark
                                    )
                                    val isSociety = building.type == "society"
                                    val isShop = building.type == "shop"
                                    val grouped = activeHouses.groupBy { BusinessLogic.wingOfHouse(it.houseNumber) }
                                    val byWing = if (isSociety || isShop) {
                                        grouped
                                    } else {
                                        grouped.toSortedMap(BusinessLogic::compareGroupCodes)
                                    }
                                    byWing.forEach { (wing, wHouses) ->
                                        val wKey = "${building.buildingId}|$wing"
                                        val wOpen = expandedWings[wKey] ?: (byWing.size == 1 || q.isNotEmpty())
                                        Surface(
                                            color = Color(0xFFF8FAFC),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.7f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { expandedWings[wKey] = !wOpen }
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    val grpText = when {
                                                        isShop -> "દુકાન"
                                                        wing.isEmpty() -> "બધા ઘર"
                                                        isSociety -> BusinessLogic.formatGroupLabel(wing, true)
                                                        else -> "WING $wing"
                                                    }
                                                    Text(
                                                        text = "$grpText · ${wHouses.size} ઘર",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        color = SlateText
                                                    )
                                                    Icon(
                                                        imageVector = if (wOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                        contentDescription = "Expand wing",
                                                        tint = SlateMuted,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                AnimatedVisibility(visible = wOpen) {
                                                    Column {
                                                        wHouses.forEach { h ->
                                                            val (cn, cm) = BusinessLogic.customerInfoOf(db, h.buildingId, h.houseNumber)
                                                            HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(start = 4.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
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
                                                                            fontSize = 10.sp,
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

                                // Entry History inside this Building/Society with Edit & Delete
                                HorizontalDivider(color = SlateBorder)
                                Text(
                                    text = "📜 એન્ટ્રી ઇતિહાસ (${filteredEntries.size})",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = RoyalNavy
                                )
                                filteredEntries.take(60).forEach { e ->
                                    Surface(
                                        color = Color(0xFFF8FAFC),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 4.dp, end = 2.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(end = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = e.houseNumber,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.sp
                                                    )
                                                    Surface(
                                                        color = staffBgColor(e.workerName.ifBlank { e.staffId }),
                                                        shape = RoundedCornerShape(5.dp)
                                                    ) {
                                                        Text(
                                                            text = e.workerName.ifBlank { e.staffId },
                                                            color = Color.White,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 9.sp,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(e.entryDate, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Surface(
                                        color = staffBgColor(e.workerName.ifBlank { e.staffId }),
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text(
                                            text = e.workerName.ifBlank { e.staffId },
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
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
